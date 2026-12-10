import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.preview.anh.PreviewPage;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.llm.GeminiProvider;
import com.group14.server.services.llm.LlmException;
import com.group14.server.services.llm.LlmProvider;
import com.group14.server.session.SessionRegistry;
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

/** Explicit opt-in: real UserApp/SMTP/Gemini over TLS on disposable PG16.
 * Server and UI share this test JVM; this does not certify packaged role isolation or full E2EE RC.
 * Reset activation observes the real mail adapter in memory, never reads the inbox or logs a password.
 */
public final class LiveServicesUiCheck extends Application {
    private static final AtomicReference<Throwable> backgroundFailure = new AtomicReference<>();
    private static boolean fixtureProviders;
    private final AtomicInteger providerCalls = new AtomicInteger(), mailCalls = new AtomicInteger();
    private final AtomicInteger providerSuccesses = new AtomicInteger();
    private final AtomicReference<String> providerFailure = new AtomicReference<>();
    private final AtomicLong nextProviderAt = new AtomicLong();
    private final AtomicReference<String> pendingPassword = new AtomicReference<>();
    private Stage stage;
    private UserApp app;
    private ChatServer server;
    private PresencePublisher presence;
    private AccountClient seed;
    private JdbcDatabase db;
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
    private AccountClient client() {
        return new AccountClient(Runnable::run, ignored -> {}, callbacks ->
                new ClientTransport(TLSUtil.createSSLSocket("localhost", server.port()), callbacks, 40000, 60000, 64, 64));
    }
    private void startApp() throws Exception {
        if (app != null) app.stop();
        app = new UserApp(callbacks -> new ClientTransport(TLSUtil.createSSLSocket("localhost", server.port()),
                callbacks, 40000, 60000, 64, 64));
        app.start(stage); root();
    }
    private void loginUi(String user, String password) {
        input("username", user); input("password", password); button("Đăng nhập").fire();
        waitFor(() -> root().lookup("#liveDirectChat") != null);
    }
    private long scalar(String sql, long id) throws Exception {
        try (var c = db.openConnection(); var s = c.prepareStatement(sql)) {
            s.setLong(1, id); try (var rows = s.executeQuery()) { rows.next(); return rows.getLong(1); }
        }
    }
    private void snapshot(String filename) throws Exception {
        var image = root().snapshot(null, null);
        var output = new java.awt.image.BufferedImage((int)image.getWidth(), (int)image.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < output.getHeight(); y++) for (int x = 0; x < output.getWidth(); x++) output.setRGB(x, y, image.getPixelReader().getArgb(x, y));
        javax.imageio.ImageIO.write(output, "png", new java.io.File("target/" + filename));
    }
    private void generate(String action, String original, int expectedCalls, long conversation, long rowsBefore) throws Exception {
        // LlmService admits one request per actor per10s. Respect its contract between the two UI actions.
        if (providerCalls.get() > 0) waitFor(() -> System.nanoTime() - nextProviderAt.get() >= 0);
        draft().setText(original); button(action).fire(); waitFor(() -> consent() != null);
        check(providerCalls.get() == expectedCalls - 1, "Provider is not called before UI consent");
        ((Button)consent().lookupButton(ButtonType.OK)).fire();
        waitFor(() -> !button("Dùng gợi ý").isDisabled() || providerFailure.get() != null);
        check(providerFailure.get() == null, "Provider returned an applicable suggestion");
        check(providerCalls.get() == expectedCalls && draft().getText().equals(original), "Real generation preserves draft until Apply");
        var result = (TextArea)root().lookup("#llmDetails").lookup(".text-area");
        String suggestion = result.getText();
        check(!suggestion.isBlank() && suggestion.length() <= 4000, "Real suggestion is nonempty and bounded");
        check(scalar("SELECT count(*) FROM messages WHERE conversation_id=?", conversation) == rowsBefore, "AI does not send a chat message");
        button("Dùng gợi ý").fire();
        check(draft().getText().equals(suggestion), "Explicit Apply copies the displayed result into draft");
    }
    @Override public void start(Stage stage) {
        this.stage = stage;
        Platform.runLater(() -> {
            try {
                db = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"), System.getenv("JDBC_CHECK_PASSWORD"));
                String suffix = UUID.randomUUID().toString().substring(0, 8), user = "live.ui." + suffix;
                String original = UUID.randomUUID() + "!Aa7";
                var registration = new RegistrationService(db);
                String inbox = fixtureProviders ? "fixture.ui@example.test" : System.getenv("CHAT_TEST_INBOX");
                int actor = registration.register(new RegistrationRequest(user, original, "Live UI fixture", inbox, "", null, "OTHER"));
                int peer = registration.register(new RegistrationRequest("live.peer." + suffix, original, "Synthetic peer", "peer." + suffix + "@example.test", "", null, "OTHER"));
                ResetMailer mailer = fixtureProviders ? (email, password) -> {} : new SmtpResetMailer();
                LlmProvider provider = fixtureProviders ? prompt -> "Fixture suggestion for the synthetic draft." : GeminiProvider.fromConfig();
                if (fixtureProviders) System.out.println("FIXTURE MODE: SMTP/Gemini are deterministic doubles; AUTH/TLS/PG16/UserApp remain real");
                var dispatcher = ServerMain.createDispatcher(db, new SessionRegistry(), (email, password) -> {
                    mailer.send(email, password); mailCalls.incrementAndGet(); pendingPassword.set(password);
                }, prompt -> {
                    providerCalls.incrementAndGet();
                    nextProviderAt.set(System.nanoTime() + TimeUnit.SECONDS.toNanos(10));
                    try { String value = provider.generate(prompt); providerSuccesses.incrementAndGet(); return value; }
                    catch (LlmException failure) { providerFailure.set(failure.code()); throw failure; }
                    catch (Exception failure) { providerFailure.set(failure.getClass().getSimpleName()); throw failure; }
                });
                presence = new PresencePublisher(dispatcher, db);
                server = new ChatServer(TLSUtil.createSSLServerSocket(0), dispatcher, ChatServer.Settings.fromConfig()); server.start();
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
                System.out.println("PASS LiveServicesUiCheck: " + checks + " checks; providerMode=" + (fixtureProviders ? "fixture" : "live") + "; TLS/PG16 and UserApp controls");
                System.out.println(fixtureProviders ? "LIMIT: provider fixture only; not live SMTP/Gemini or packaged/E2EE RC"
                        : "LIMIT: source single test JVM; SMTP submission and activation observed in memory, inbox delivery needs human confirmation; not full packaged/E2EE RC");
            } catch (Throwable failure) {
                // Deliberately omit exception messages/requests/generated content from a live-provider log.
                System.err.println("FAIL LiveServicesUiCheck: " + failure.getClass().getSimpleName()
                        + "; providerCalls=" + providerCalls.get() + "; acceptedMail=" + mailCalls.get());
                for (var frame : failure.getStackTrace()) System.err.println("  at " + frame);
                System.exit(1);
            } finally {
                pendingPassword.set(null); if (app != null) app.stop(); if (seed != null) seed.close();
                if (presence != null) presence.close(); if (server != null) server.close(); stage.close(); Platform.exit();
            }
        });
    }
    public static void main(String[] args) {
        if (args.length > 1 || args.length == 1 && !"--fixture-providers".equals(args[0])) throw new IllegalArgumentException("Unknown provider mode");
        fixtureProviders = args.length == 1;
        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> backgroundFailure.compareAndSet(null, failure));
        Thread.ofPlatform().daemon().start(() -> {
            try { Thread.sleep(240000); System.err.println("FAIL LiveServicesUiCheck watchdog"); System.exit(1); }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
        });
        launch(args);
    }
}
