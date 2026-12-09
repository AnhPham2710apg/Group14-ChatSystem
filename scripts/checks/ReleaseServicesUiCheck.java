import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import com.group14.preview.anh.PreviewPage;
import com.group14.user.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import javafx.application.*;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.*;

/** RC UserApp in a client-only JVM. Explicit fixture/live mode; reset material arrives on private stdin.
 * Server adapter observation runs in a different role-JAR process. Never print private IPC events.
 */
public final class ReleaseServicesUiCheck  {
    private static final AtomicReference<Throwable> backgroundFailure = new AtomicReference<>();
    private static boolean fixtureProviders;
    private final AtomicInteger providerCalls = new AtomicInteger(), mailCalls = new AtomicInteger();
    private final AtomicInteger providerSuccesses = new AtomicInteger();
    private final AtomicReference<String> providerFailure = new AtomicReference<>();
    private final AtomicLong nextProviderAt = new AtomicLong();
    private final AtomicReference<String> pendingPassword = new AtomicReference<>();
    private Stage stage;
    private UserApp app;
    private AccountClient seed;
    private static JsonObject settings;
    private static java.nio.file.Path evidence;
    private static ReleaseServicesUiCheck running;
    private static final CountDownLatch done=new CountDownLatch(1);
    private final AtomicInteger pendingCount=new AtomicInteger(-1);
    private int checks;
    private int failures;

    private void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private Parent root() { var r = stage.getScene().getRoot(); r.applyCss(); r.layout(); return r; }
    private void pulse() {
        Object key = new Object();
        var pause = new javafx.animation.PauseTransition(javafx.util.Duration.millis(30));
        pause.setOnFinished(e -> Platform.exitNestedEventLoop(key, null));
        pause.play(); Platform.enterNestedEventLoop(key);
    }
    private void waitFor(BooleanSupplier condition) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(50);
        while (!condition.getAsBoolean() && System.nanoTime() < end) pulse();
        check(condition.getAsBoolean(), "Live UI operation completed within bound");
        if (stage.getScene() != null) root();
    }
    private <T> T await(CompletableFuture<T> future) { waitFor(future::isDone); return future.join(); }
    private Button button(String label) {
        return root().lookupAll(".button").stream()
                .filter(n -> n instanceof Button b && label.equals(b.getText()))
                .map(n -> (Button)n).findFirst().orElseThrow(() -> new AssertionError("Missing control " + label));
    }
    private void input(String id, String value) { ((TextField)root().lookup("#" + id)).setText(value); }
    private TextField draft() { return (TextField)root().lookup("#messageInput"); }
    private DialogPane consent() {
        for (var window : List.copyOf(Window.getWindows()))
            if (window.isShowing() && window.getScene() != null)
                for (var node : window.getScene().getRoot().lookupAll("#llmConsent"))
                    if (node instanceof DialogPane pane) return pane;
        return null;
    }
    private static JsonObject loginPayload(String user, String password) {
        var p = new JsonObject(); p.addProperty("username", user); p.addProperty("password", password); return p;
    }
    private AccountClient client(){return new AccountClient(Runnable::run,x->{});}
    private void startApp()throws Exception{if(app!=null)app.stop();app=new UserApp();app.start(stage);root();}
    private void loginUi(String user, String password) {
        input("username", user); input("password", password); button("Đăng nhập").fire();
        waitFor(() -> root().lookup("#liveDirectChat") != null);
    }
    private long scalar(String sql,long id)throws Exception{
        if(sql.contains("messages"))return await(new ChatClient(seed).history(id,null)).items().size();
        pendingCount.set(-1);System.out.println("RC_TO_SERVER CHECK_PENDING");System.out.flush();waitFor(()->pendingCount.get()>=0);return pendingCount.get();
    }
    private void snapshot(String filename) throws Exception {
        var image = root().snapshot(null, null);
        var output = new java.awt.image.BufferedImage((int)image.getWidth(), (int)image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < output.getHeight(); y++) for (int x = 0; x < output.getWidth(); x++) output.setRGB(x, y, image.getPixelReader().getArgb(x, y));
        javax.imageio.ImageIO.write(output, "png", evidence.resolve(filename).toFile());
    }
    private void generate(String action, String original, int expectedCalls, long conversation, long rowsBefore) throws Exception {
        // LlmService admits one request per actor per10s. Respect its contract between the two UI actions.
        if (providerCalls.get() > 0) waitFor(() -> System.nanoTime() - nextProviderAt.get() >= 0);
        draft().setText(original); button(action).fire(); waitFor(() -> consent() != null);
        check(providerCalls.get() == expectedCalls - 1, "Provider is not called before UI consent");
        ((Button)consent().lookupButton(ButtonType.OK)).fire();
        waitFor(() -> providerFailure.get()!=null || providerCalls.get()==expectedCalls && !button("Dùng gợi ý").isDisabled());
        check(providerFailure.get() == null, "Provider returned an applicable suggestion");
        check(providerCalls.get() == expectedCalls && draft().getText().equals(original), "Real generation preserves draft until Apply");
        var result = (TextArea)root().lookup("#llmDetails").lookup(".text-area");
        String suggestion = result.getText();
        check(!suggestion.isBlank() && suggestion.length() <= 4000, "Real suggestion is nonempty and bounded");
        check(scalar("SELECT count(*) FROM messages WHERE conversation_id=?", conversation) == rowsBefore, "AI does not send a chat message");
        button("Dùng gợi ý").fire();
        check(draft().getText().equals(suggestion), "Explicit Apply copies the displayed result into draft");
    }
    public void start(Stage stage) {
        this.stage = stage;
        Platform.runLater(() -> {
            try {
                try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server application leaked into User role");}catch(ClassNotFoundException expected){check(true,"User-only role classpath");}
                check(java.nio.file.Path.of(UserApp.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals("ChatUser.jar"),"UserApp loaded from extracted RC JAR");
                String user=settings.get("username").getAsString(),original=settings.get("password").getAsString(),inbox=settings.get("inbox").getAsString();
                int actor=settings.get("actor").getAsInt(),peer=settings.get("peer").getAsInt();settings=null;
                seed = client(); await(seed.request("AUTH.LOGIN", loginPayload(user, original)));
                long conversation = await(new ChatClient(seed).openDirect(peer));
                await(new ChatClient(seed).send(conversation, UUID.randomUUID(), "Can we review the synthetic draft tomorrow?"));
                long before = scalar("SELECT count(*) FROM messages WHERE conversation_id=?", conversation);
                startApp(); loginUi(user, original);
                @SuppressWarnings("unchecked") var conversations = (ListView<ChatClient.Conversation>)root().lookup("#liveConversations");
                waitFor(() -> !conversations.getItems().isEmpty()); conversations.getSelectionModel().selectFirst();
                waitFor(() -> ((LiveDirectPane)root().lookup("#liveDirectChat")).conversation() == conversation);
                waitFor(() -> ((ListView<?>)root().lookup("#liveMessages")).getItems().size() == before);
                check(!root().lookup("#llmDetails").isManaged(), "AI starts collapsed in real UserApp");
                draft().setText("Please review the synthetic draft tomorrow."); snapshot("live-ui-ai-collapsed.png");
                ((ToggleButton)root().lookup("#llmToggle")).fire();
                check(providerCalls.get() == 0, "Expanding AI makes no provider call"); snapshot("live-ui-ai-expanded.png");
                button("Sửa văn phong").fire(); waitFor(() -> consent() != null);
                ((Button)consent().lookupButton(ButtonType.CANCEL)).fire();
                check(providerCalls.get() == 0 && draft().getText().equals("Please review the synthetic draft tomorrow."), "Cancel consent preserves draft without a provider call");
                try {
                    generate("Sửa văn phong", "Please review the synthetic draft tomorrow.", 1, conversation, before);
                    generate("Gợi ý trả lời", "I can review the synthetic draft.", 2, conversation, before);
                    System.out.println("PASS " + (fixtureProviders ? "fixture" : "live") + " UserApp Gemini rewrite/suggest, consent/cancel/apply and no implicit SEND");
                } catch (Throwable failure) {
                    failures++;
                    System.err.println("FAIL live Gemini UI: " + failure.getClass().getSimpleName()
                            + "; providerCalls=" + providerCalls.get() + "; providerSuccesses=" + providerSuccesses.get()
                            + "; providerCategory=" + Objects.toString(providerFailure.get(), "none"));
                    if (failure instanceof AssertionError) System.err.println("  assertion=" + failure.getMessage());
                }
                startApp(); button("Quên mật khẩu").fire(); input("username", user); input("email", inbox);
                button("Yêu cầu đặt lại").fire();
                waitFor(() -> root() instanceof AuthWorkspace a && a.currentPage() == PreviewPage.LOGIN && pendingPassword.get() != null);
                check(mailCalls.get() == 1, "Actual SMTP accepted exactly one UI reset email");
                loginUi(user, original); check(true, "Old password remains usable before activation through UI");
                startApp(); String next = pendingPassword.getAndSet(null); loginUi(user, next); next = null;
                try { await(seed.request("ACCOUNT.GET", new JsonObject())); throw new AssertionError("Old session unexpectedly valid"); }
                catch (CompletionException failure) {
                    check(failure.getCause() instanceof ClientTransport.RemoteError r && Set.of("UNAUTHENTICATED", "SESSION_REVOKED").contains(r.code()), "UI activation revokes the old authenticated session");
                }
                try (var old = client()) {
                    try { await(old.request("AUTH.LOGIN", loginPayload(user, original))); throw new AssertionError("Old password unexpectedly accepted"); }
                    catch (CompletionException failure) {
                        check(failure.getCause() instanceof ClientTransport.RemoteError r && r.code().equals("INVALID_CREDENTIALS"), "Old password rejected after UI activation");
                    }
                }
                check(scalar("SELECT count(*) FROM password_reset_pending WHERE user_id=?", actor) == 0, "UI activation consumes pending reset reservation");
                check(backgroundFailure.get() == null, "No unexpected background UI exception");
                System.out.println("PASS " + (fixtureProviders ? "fixture" : "live") + " UserApp SMTP reset form, old/new password activation, session revocation and consumed pending reservation");
                check(failures == 0, "All live UI feature groups passed");
                System.out.println("PASS ReleaseServicesUiCheck: " + checks + " checks; providerMode=" + (fixtureProviders ? "fixture" : "live") + "; TLS/PG16 and UserApp controls");
                System.out.println(fixtureProviders ? "LIMIT: provider fixture only; separate RC role JAR JVMs, not live SMTP/Gemini"
                        : "LIMIT: separate RC role JAR JVMs with Server test assembler; SMTP accepted and reset password passes only through private process pipes; inbox delivery needs human confirmation");
            } catch (Throwable failure) {
                // Deliberately omit exception messages/requests/generated content from a live-provider log.
                System.err.println("FAIL ReleaseServicesUiCheck: " + failure.getClass().getSimpleName()
                        + "; providerCalls=" + providerCalls.get() + "; acceptedMail=" + mailCalls.get());
                for (var frame : failure.getStackTrace()) System.err.println("  at " + frame);
                backgroundFailure.compareAndSet(null,failure);
            } finally {
                pendingPassword.set(null); if (app != null) app.stop(); if (seed != null) seed.close();
                stage.close();Platform.exit();done.countDown();
            }
        });
    }
    public static void main(String[]args)throws Exception{
        if(!"1".equals(System.getenv("RC_PRIVATE_SERVICE_IPC"))||System.console()!=null)throw new IllegalStateException("Use the guarded private-process wrapper; never log Server stdout");
        if(args.length!=2||!Set.of("fixture","live").contains(args[0]))throw new IllegalArgumentException("Explicit fixture/live mode and evidence directory required");
        fixtureProviders=args[0].equals("fixture");evidence=java.nio.file.Path.of(args[1]);java.nio.file.Files.createDirectories(evidence);
        var ready=new CountDownLatch(1);running=new ReleaseServicesUiCheck();
        Thread.setDefaultUncaughtExceptionHandler((t,e)->backgroundFailure.compareAndSet(null,e));
        Thread.ofPlatform().daemon().start(()->{try(var in=new java.io.BufferedReader(new java.io.InputStreamReader(System.in,java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=in.readLine())!=null){var event=JsonParser.parseString(line).getAsJsonObject();switch(event.get("type").getAsString()){
            case "settings"->{settings=event;ready.countDown();}
            case "mail"->{running.mailCalls.set(event.get("count").getAsInt());running.pendingPassword.set(event.get("password").getAsString());}
            case "call"->{running.providerCalls.set(event.get("count").getAsInt());running.nextProviderAt.set(System.nanoTime()+TimeUnit.SECONDS.toNanos(10));}
            case "success"->running.providerSuccesses.incrementAndGet();
            case "failure"->running.providerFailure.set(event.get("code").getAsString());
            case "pending"->running.pendingCount.set(event.get("count").getAsInt());
            default->throw new IllegalArgumentException("Unexpected private IPC event");
        }}}catch(Throwable e){backgroundFailure.compareAndSet(null,e);ready.countDown();}});
        if(!ready.await(30,TimeUnit.SECONDS)||settings==null)throw new AssertionError("Private service settings unavailable");
        Platform.startup(()->running.start(new Stage()));
        if(!done.await(240,TimeUnit.SECONDS)){System.err.println("FAIL ReleaseServicesUiCheck watchdog");System.exit(1);}
        if(backgroundFailure.get()!=null)System.exit(1);
    }
}
