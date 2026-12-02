import com.group14.common.security.TLSUtil;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.transport.ClientTransport;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javafx.application.*;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Stage;

/** Launches UserApp against real TLS/PG16, drives JavaFX controls, never mocks authentication. */
public final class AccountUiCheck extends Application {
    private int checks;
    private Stage stage;
    private UserApp application;
    private ChatServer server;
    private SessionRegistry registry;
    private void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    private Parent root() { return stage.getScene().getRoot(); }
    private Button button(String text) {
        return root().lookupAll(".button").stream().filter(n -> n instanceof Button b && text.equals(b.getText()))
                .map(n -> (Button)n).findFirst().orElseThrow(() -> new AssertionError("Missing " + text));
    }
    private void input(String id, String text) { ((TextField)root().lookup("#"+id)).setText(text); }
    private void pulse() {
        Object key = new Object();
        var pause = new javafx.animation.PauseTransition(javafx.util.Duration.millis(40));
        pause.setOnFinished(e -> Platform.exitNestedEventLoop(key, null)); pause.play(); Platform.enterNestedEventLoop(key);
    }
    private void waitFor(BooleanSupplier condition) {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (!condition.getAsBoolean() && System.nanoTime() < until) pulse();
        check(condition.getAsBoolean(), "UI async completion timed out");
        root().applyCss(); root().layout();
    }
    private boolean textShown(String fragment) {
        return root().lookupAll(".label").stream().anyMatch(n -> n instanceof Label l && l.isVisible() && l.getText().contains(fragment));
    }
    @Override public void start(Stage stage) { this.stage = stage; Platform.runLater(() -> {
        try {
            var db = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"), System.getenv("JDBC_CHECK_PASSWORD"));
            registry = new SessionRegistry();
            var dispatcher = AccountHandlers.install(new Dispatcher(registry, id -> false), db);
            var listener = TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12", "group14secret"), 0);
            var trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
            server = new ChatServer(listener, dispatcher, new ChatServer.Settings(4,32,8,64,90000,5000)); server.start();
            new com.group14.server.services.account.RegistrationService(db).register(
                    new com.group14.server.services.account.RegistrationRequest("ui.reject.proof","UiPassword!2026",
                            "Rejected UI proof","ui.reject.proof@example.test",null,null,"OTHER"));
            AccountNetworkCheck.installProofInvalidationTrigger(db);
            application = new UserApp(callbacks -> new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),callbacks,8000,30000,64,64));
            application.start(stage); pulse();
            check(root() instanceof AuthWorkspace, "Normal app entry requires authentication");
            Parent originalLogin=root();
            input("username","ui.reject.proof"); input("password","UiPassword!2026"); button("Đăng nhập").fire();
            waitFor(()->!button("Đăng nhập").isDisabled()); pulse();
            check(root()==originalLogin,"Post-bind login rejection keeps the existing form");
            check(((TextField)root().lookup("#username")).getText().equals("ui.reject.proof"),"Rejected proof retains entered username");
            check(textShown("Thông tin đăng nhập không hợp lệ"),"Rejected proof shows generic credential error, not session-ended notice");
            button("Tạo tài khoản").fire(); pulse();
            input("username","ui.real.account"); input("fullName","Người dùng UI thật"); input("email","ui.real.account@example.test");
            input("password","UiPassword!2026"); input("confirmPassword","wrong"); button("Đăng ký").fire();
            check(root().lookup("#validation").isVisible(),"Confirm mismatch caught locally");
            input("confirmPassword","UiPassword!2026"); button("Đăng ký").fire();
            check(button("Đăng ký").isDisabled(),"Form disabled while registration in flight");
            waitFor(() -> root() instanceof AuthWorkspace a && a.currentPage()==com.group14.preview.anh.PreviewPage.LOGIN);
            check(textShown("Tạo tài khoản thành công"),"Registration completion visible");
            input("username","ui.real.account"); input("password","wrong"); button("Đăng nhập").fire();
            waitFor(() -> !button("Đăng nhập").isDisabled());
            check(textShown("Thông tin đăng nhập không hợp lệ"),"Wrong password stays on form");
            check(((TextField)root().lookup("#username")).getText().equals("ui.real.account"),"Error retains username");
            input("password","UiPassword!2026"); button("Đăng nhập").fire();
            waitFor(() -> !(root() instanceof AuthWorkspace));
            check(textShown("Đã đăng nhập · Người dùng UI thật"),"Actual DB identity in workspace");
            var composer = (TextField)root().lookup("#messageInput"); composer.setText("Bản nháp sau mất phiên");
            ((Button)root().lookup(".rail-avatar")).fire(); pulse();
            check(((TextField)root().lookup("#username")).getText().equals("ui.real.account"),"Profile never impersonates seed identity");
            check(button("Lưu thông tin").isDisabled(),"Unwired profile cannot report a fake DB save");
            button("← Quay lại trò chuyện").fire(); pulse();
            int id;
            try(var c=db.openConnection();var s=c.createStatement();var rs=s.executeQuery("SELECT user_id FROM users WHERE username='ui.real.account'")){rs.next();id=rs.getInt(1);}
            // Event and async callback use the normal UI path.
            registry.revokeAll(id,"PASSWORD_CHANGED");
            waitFor(() -> root() instanceof AuthWorkspace);
            input("username","ui.real.account"); input("password","UiPassword!2026"); button("Đăng nhập").fire();
            waitFor(() -> !(root() instanceof AuthWorkspace));
            check(((TextField)root().lookup("#messageInput")).getText().equals("Bản nháp sau mất phiên"),"Reauthentication restores same-user draft");
            button("Đăng xuất").fire(); waitFor(() -> root() instanceof AuthWorkspace);
            check(!registry.isOnline(id),"Logout detaches server actor");
            input("username","ui.real.account"); input("password","UiPassword!2026"); button("Đăng nhập").fire();
            waitFor(() -> !(root() instanceof AuthWorkspace));
            check(((TextField)root().lookup("#messageInput")).getText().isEmpty(),"Explicit logout clears draft");
            server.close(); waitFor(() -> root() instanceof AuthWorkspace);
            check(textShown("Mất kết nối"),"Disconnect returns to login with explanation");
            System.out.println("PASS AccountUiCheck: " + checks + " checks");
        } catch(Throwable failure) { failure.printStackTrace(); System.exit(1); }
        finally { if(application!=null)application.stop(); if(server!=null)server.close(); Platform.exit(); }
    }); }
    public static void main(String[] args) { launch(args); }
}
