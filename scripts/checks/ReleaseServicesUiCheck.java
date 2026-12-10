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
    private static boolean fixtureProviders, staleChecks, mailFailureChecks;
    private final AtomicInteger failedMailCalls=new AtomicInteger(),failedResetRows=new AtomicInteger(-1),failedResetDisabled=new AtomicInteger(-1);
    private final AtomicReference<String> failedResetPassword=new AtomicReference<>();
    private volatile ClientTransport observedTransport;
    private final AtomicBoolean armed = new AtomicBoolean();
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
    private void startApp()throws Exception{if(app!=null)app.stop();app=staleChecks?new UserApp(callbacks->{var t=ClientTransport.connect(callbacks);observedTransport=t;return t;}):new UserApp();app.start(stage);root();}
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
    // Read-only observation of the real pending generation future. No field/future is modified.
    // Its completion + a subsequent same-reader PING + FX queue fence makes late-callback checks
    // independent of sleeps or guessed callback ordering. The production transport factory is used.
    private List<CompletableFuture<?>> pending(ClientTransport transport) {
        try {
            var field=ClientTransport.class.getDeclaredField("pending");field.setAccessible(true);
            var values=((Map<?,?>)field.get(transport)).values();var futures=new ArrayList<CompletableFuture<?>>();
            for(var value:values){var accessor=value.getClass().getDeclaredMethod("future");accessor.setAccessible(true);futures.add((CompletableFuture<?>)accessor.invoke(value));}
            return futures;
        } catch(ReflectiveOperationException e){throw new AssertionError("RC pending-future observer no longer matches transport",e);}
    }
    private void fxFence(){var reached=new AtomicBoolean();Platform.runLater(()->reached.set(true));waitFor(reached::get);}
    private void selectConversation(long id){
        @SuppressWarnings("unchecked") var rows=(ListView<ChatClient.Conversation>)root().lookup("#liveConversations");
        waitFor(()->rows.getItems().stream().anyMatch(c->c.id()==id));
        rows.getSelectionModel().select(rows.getItems().stream().filter(c->c.id()==id).findFirst().orElseThrow());
        waitFor(()->((LiveDirectPane)root().lookup("#liveDirectChat")).conversation()==id);
    }
    private CompletableFuture<?> holdGeneration(String text,boolean fail){
        waitFor(()->System.nanoTime()-nextProviderAt.get()>=0);
        waitFor(()->pending(observedTransport).isEmpty());
        providerFailure.set(null);armed.set(false);System.out.println("RC_TO_SERVER "+(fail?"ARM_FAIL":"ARM"));System.out.flush();waitFor(armed::get);
        draft().setText(text);
        var toggle=(ToggleButton)root().lookup("#llmToggle");if(!toggle.isSelected())toggle.fire();
        int before=providerCalls.get();button("Sửa văn phong").fire();waitFor(()->consent()!=null);
        check(providerCalls.get()==before,"Held generation still requires consent");
        ((Button)consent().lookupButton(ButtonType.OK)).fire();waitFor(()->providerCalls.get()==before+1);
        waitFor(()->pending(observedTransport).size()==1);var response=pending(observedTransport).getFirst();
        check(!response.isDone(),"Real TLS generation request remains pending behind fixture gate");return response;
    }
    private void releaseAndDrain(CompletableFuture<?> response,ClientTransport transport,boolean failure){
        System.out.println("RC_TO_SERVER RELEASE");System.out.flush();waitFor(response::isDone);
        check(response.isCompletedExceptionally()==failure,"Generation has expected success/failure outcome");
        // Reader processes this response only after the generation response and its callback enqueue.
        await(transport.request("SYSTEM.PING",new JsonObject()));fxFence();
    }
    private void noApplicableSuggestion(String expected,String scope){
        check(draft().getText().equals(expected),scope+": draft preserved");
        check(button("Dùng gợi ý").isDisabled(),scope+": stale result cannot be applied");
        var result=(TextArea)root().lookup("#llmDetails").lookup(".text-area");
        check(!result.isVisible()&&result.getText().isEmpty(),scope+": result stays hidden and empty");
    }
    private void staleCallbacks(long conversation,long before,String peerUser,String original)throws Exception{
        var response=holdGeneration("Original held draft",false);
        draft().setText("Edited while generation is pending");releaseAndDrain(response,observedTransport,false);
        noApplicableSuggestion("Edited while generation is pending","Draft edit");
        System.out.println("PASS RC stale scenario: edit draft during held generation");

        int third=settingsThirdPeer;long other=await(new ChatClient(seed).openDirect(third));
        await(new ChatClient(seed).send(other,UUID.randomUUID(),"Synthetic second conversation"));
        response=holdGeneration("Old conversation request",false);
        selectConversation(other);draft().setText("Draft in another conversation");
        releaseAndDrain(response,observedTransport,false);
        noApplicableSuggestion("Draft in another conversation","Conversation switch");
        System.out.println("PASS RC stale scenario: switch real conversation while generation is held");

        selectConversation(conversation);response=holdGeneration("Keep draft after cancel",false);
        button("Hủy AI").fire();releaseAndDrain(response,observedTransport,false);
        noApplicableSuggestion("Keep draft after cancel","Cancel in flight");
        System.out.println("PASS RC stale scenario: cancel in-flight generation");

        response=holdGeneration("Keep draft after provider error",true);
        releaseAndDrain(response,observedTransport,true);
        noApplicableSuggestion("Keep draft after provider error","Provider failure");
        check(root().lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&l.getText().contains("AI chưa khả dụng")),"Fixture provider error has an actionable UI state");
        System.out.println("PASS RC stale scenario: provider failure preserves draft without Apply");

        response=holdGeneration("Old account request",false);var oldTransport=observedTransport;
        var oldComposer=(LlmComposer)root().lookup("#llmComposer");
        startApp();loginUi(peerUser,original);selectConversation(conversation);draft().setText("New account draft");
        check(!oldTransport.isConnected()&&response.isCompletedExceptionally(),"Stopping UserApp retires pending old-account transport");
        int finished=providerSuccesses.get();System.out.println("RC_TO_SERVER RELEASE");System.out.flush();
        waitFor(()->providerSuccesses.get()==finished+1);await(observedTransport.request("SYSTEM.PING",new JsonObject()));fxFence();
        noApplicableSuggestion("New account draft","New account after UserApp close");
        check(oldComposer.lookupAll(".button").stream().filter(n->n instanceof Button b&&b.getText().equals("Dùng gợi ý")).allMatch(javafx.scene.Node::isDisabled),"Closed old composer remains unusable");
        check(await(new ChatClient(seed).history(conversation,null)).items().size()==before,"Original conversation row count unchanged after five negative scenarios");
        System.out.println("PASS RC stale scenario: close old UserApp and log into another account before release");
        snapshot("fixture-stale-new-account.png");
        check(providerCalls.get()==7&&providerSuccesses.get()==6,"Exactly seven fixture generations, one injected failure");
        providerFailure.set(null);
    }
    private int settingsThirdPeer;
    private void failedResetState(){
        failedResetRows.set(-1);failedResetDisabled.set(-1);System.out.println("RC_TO_SERVER CHECK_FAILED_RESET");System.out.flush();
        waitFor(()->failedResetDisabled.get()>=0);
        check(failedResetRows.get()==1&&failedResetDisabled.get()==1,"Failed delivery leaves exactly one disabled pending reservation");
    }
    private void mailFailure(String user,String inbox,String original)throws Exception{
        try(var existing=client()){
            await(existing.request("AUTH.LOGIN",loginPayload(user,original)));
            startApp();button("Quên mật khẩu").fire();input("username",user);input("email",inbox);button("Yêu cầu đặt lại").fire();
            waitFor(()->root() instanceof AuthWorkspace a&&a.currentPage()==PreviewPage.LOGIN&&failedResetPassword.get()!=null);
            check(failedMailCalls.get()==1&&mailCalls.get()==0&&pendingPassword.get()==null,"Failed fixture delivery sends no accepted email or success password event");
            failedResetState();
            check(await(new ProfileClient(existing).get()).username().equals(user),"Mail failure preserves the old authenticated session");
            String blocked=failedResetPassword.getAndSet(null);
            try(var denied=client()){
                try{await(denied.request("AUTH.LOGIN",loginPayload(user,blocked)));throw new AssertionError("Undelivered reset password activated");}
                catch(CompletionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals("INVALID_CREDENTIALS"),"Undelivered generated password is rejected by the actual Server JAR");}
            }blocked=null;
            loginUi(user,original);check(true,"Original password still logs into UserApp after mail delivery failure");
            failedResetState();snapshot("fixture-mail-failure-old-password.png");
            check(await(new ProfileClient(existing).get()).username().equals(user),"Rejected undelivered password does not revoke the existing session");
            System.out.println("PASS RC mail-failure scenario: disabled pending, old password/session preserved, undelivered password rejected; provider/mailer fixture only");
        }
    }
    public void start(Stage stage) {
        this.stage = stage;
        Platform.runLater(() -> {
            try {
                try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server application leaked into User role");}catch(ClassNotFoundException expected){check(true,"User-only role classpath");}
                check(java.nio.file.Path.of(UserApp.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals("ChatUser.jar"),"UserApp loaded from extracted RC JAR");
                String user=settings.get("username").getAsString(),original=settings.get("password").getAsString(),inbox=settings.get("inbox").getAsString();
                int actor=settings.get("actor").getAsInt(),peer=settings.get("peer").getAsInt();String peerUser=settings.get("peerUsername").getAsString();if(staleChecks)settingsThirdPeer=settings.get("thirdPeer").getAsInt();String failedUser=mailFailureChecks?settings.get("failedUsername").getAsString():null,failedInbox=mailFailureChecks?settings.get("failedInbox").getAsString():null;settings=null;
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
                    if(staleChecks)staleCallbacks(conversation,before,peerUser,original);
                    System.out.println("PASS " + (fixtureProviders ? "fixture" : "live") + " UserApp Gemini rewrite/suggest, consent/cancel/apply and no implicit SEND");
                } catch (Throwable failure) {
                    failures++;
                    System.err.println("FAIL live Gemini UI: " + failure.getClass().getSimpleName()
                            + "; providerCalls=" + providerCalls.get() + "; providerSuccesses=" + providerSuccesses.get()
                            + "; providerCategory=" + Objects.toString(providerFailure.get(), "none"));
                    if (failure instanceof AssertionError) System.err.println("  assertion=" + failure.getMessage());
                }
                if(mailFailureChecks)mailFailure(failedUser,failedInbox,original);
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
                pendingPassword.set(null);failedResetPassword.set(null); if (app != null) app.stop(); if (seed != null) seed.close();
                stage.close();Platform.exit();done.countDown();
            }
        });
    }
    public static void main(String[]args)throws Exception{
        if(!"1".equals(System.getenv("RC_PRIVATE_SERVICE_IPC"))||System.console()!=null)throw new IllegalStateException("Use the guarded private-process wrapper; never log Server stdout");
        if(args.length!=2||!Set.of("fixture","fixture-stale","fixture-mail-failure","fixture-stale-mail-failure","live").contains(args[0]))throw new IllegalArgumentException("Explicit fixture/live mode and evidence directory required");
        staleChecks=args[0].contains("stale");mailFailureChecks=args[0].contains("mail-failure");fixtureProviders=!args[0].equals("live");evidence=java.nio.file.Path.of(args[1]);java.nio.file.Files.createDirectories(evidence);
        var ready=new CountDownLatch(1);running=new ReleaseServicesUiCheck();
        Thread.setDefaultUncaughtExceptionHandler((t,e)->backgroundFailure.compareAndSet(null,e));
        Thread.ofPlatform().daemon().start(()->{try(var in=new java.io.BufferedReader(new java.io.InputStreamReader(System.in,java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=in.readLine())!=null){var event=JsonParser.parseString(line).getAsJsonObject();switch(event.get("type").getAsString()){
            case "settings"->{settings=event;ready.countDown();}
            case "armed"->running.armed.set(true);
            case "mail"->{running.mailCalls.set(event.get("count").getAsInt());running.pendingPassword.set(event.get("password").getAsString());}
            case "call"->{running.providerCalls.set(event.get("count").getAsInt());running.nextProviderAt.set(System.nanoTime()+TimeUnit.SECONDS.toNanos(10));}
            case "success"->running.providerSuccesses.incrementAndGet();
            case "failure"->running.providerFailure.set(event.get("code").getAsString());
            case "mail-failure"->{running.failedMailCalls.set(event.get("count").getAsInt());running.failedResetPassword.set(event.get("password").getAsString());}
            case "failed-reset-state"->{running.failedResetRows.set(event.get("rows").getAsInt());running.failedResetDisabled.set(event.get("disabled").getAsInt());}
            case "pending"->running.pendingCount.set(event.get("count").getAsInt());
            default->throw new IllegalArgumentException("Unexpected private IPC event");
        }}}catch(Throwable e){backgroundFailure.compareAndSet(null,e);ready.countDown();}});
        if(!ready.await(30,TimeUnit.SECONDS)||settings==null)throw new AssertionError("Private service settings unavailable");
        Platform.startup(()->running.start(new Stage()));
        if(!done.await(240,TimeUnit.SECONDS)){System.err.println("FAIL ReleaseServicesUiCheck watchdog");System.exit(1);}
        if(backgroundFailure.get()!=null)System.exit(1);
    }
}
