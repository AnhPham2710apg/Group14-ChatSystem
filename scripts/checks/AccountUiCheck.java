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
    private void capture(String name)throws Exception {
        Parent view=root();view.applyCss();view.layout();
        var image=view.snapshot(null,null);var output=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        javax.imageio.ImageIO.write(output,"png",new java.io.File("target/audit-"+name+".png"));
    }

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
            ProfileHandlers.install(dispatcher,db);
            PasswordHandlers.install(dispatcher,db);
            var listener = TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12", "group14secret"), 0);
            var trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
            server = new ChatServer(listener, dispatcher, new ChatServer.Settings(4,32,8,64,90000,5000)); server.start();
            new com.group14.server.services.account.RegistrationService(db).register(
                    new com.group14.server.services.account.RegistrationRequest("ui.reject.proof","UiPassword!2026",
                            "Rejected UI proof","ui.reject.proof@example.test",null,null,"OTHER"));
            AccountNetworkCheck.installProofInvalidationTrigger(db);
            new com.group14.server.services.account.RegistrationService(db).register(
                    new com.group14.server.services.account.RegistrationRequest("ui.profile.duplicate","UiPassword!2026",
                            "Duplicate email","ui.duplicate@example.test",null,null,"OTHER"));
            application = new UserApp(callbacks -> new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),callbacks,8000,30000,64,64));
            application.start(stage); pulse();
            check(root() instanceof AuthWorkspace, "Normal app entry requires authentication");
            capture("login");button("Quên mật khẩu").fire();pulse();capture("reset-password");button("Hủy").fire();pulse();
            Parent originalLogin=root();
            input("username","ui.reject.proof"); input("password","UiPassword!2026"); button("Đăng nhập").fire();
            waitFor(()->!button("Đăng nhập").isDisabled()); pulse();
            check(root()==originalLogin,"Post-bind login rejection keeps the existing form");
            check(((TextField)root().lookup("#username")).getText().equals("ui.reject.proof"),"Rejected proof retains entered username");
            check(textShown("Thông tin đăng nhập không hợp lệ"),"Rejected proof shows generic credential error, not session-ended notice");
            button("Tạo tài khoản").fire(); pulse();capture("register");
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
            check(((Button)root().lookup(".rail-avatar")).getTooltip().getText().contains("Người dùng UI thật"),"V1 avatar tooltip exposes actual DB identity");
            var composer = (TextField)root().lookup("#messageInput"); composer.setText("Bản nháp sau mất phiên");
            check(root().lookup(".rail-avatar").getAccessibleText().contains("Người dùng UI thật"),"Authenticated avatar uses actual account instead of V1 seed identity");
            ((Button)root().lookup(".rail-avatar")).fire(); pulse();
            waitFor(()->root().lookup("#username")!=null);
            check(((TextField)root().lookup("#username")).getText().equals("ui.real.account"),"Profile never impersonates seed identity");
            check(!button("Lưu thông tin").isDisabled(),"Profile editor enabled after loading DB");capture("profile");
            input("fullName","  Hồ sơ đã lưu  ");input("email","ui.profile.saved@example.test");input("address","  Địa chỉ lưu thật  ");
            ((DatePicker)root().lookup("#dateOfBirth")).getEditor().setText("15/06/2005");
            ((ComboBox<?>)root().lookup("#gender")).getSelectionModel().select(2);
            button("Lưu thông tin").fire();check(button("Lưu thông tin").isDisabled(),"Save locks form while request is pending");
            waitFor(()->textShown("Đã lưu thông tin cá nhân"));
            check(((TextField)root().lookup("#fullName")).getText().equals("Hồ sơ đã lưu"),"Saved form uses normalized server result");
            check(((DatePicker)root().lookup("#dateOfBirth")).getValue().equals(java.time.LocalDate.of(2005,6,15)),"Saved DOB displayed correctly");
            check(((Button)root().lookup(".rail-avatar")).getTooltip().getText().contains("Hồ sơ đã lưu"),"V1 identity tooltip refreshes after committed profile save");
            check(root().lookup(".rail-avatar").getAccessibleText().contains("Hồ sơ đã lưu"),"Avatar identity refreshes after committed profile save");
            input("fullName","Không được ghi");input("email","UI.DUPLICATE@example.test");button("Lưu thông tin").fire();
            waitFor(()->textShown("Email đã được sử dụng"));
            check(!button("Lưu thông tin").isDisabled(),"Conflict re-enables editing");
            check(((TextField)root().lookup("#email")).getText().equals("UI.DUPLICATE@example.test"),"Conflict retains entered email");
            button("Hủy").fire();pulse();((Button)root().lookup(".rail-avatar")).fire();
            waitFor(()->root().lookup("#username")!=null);
            check(((TextField)root().lookup("#fullName")).getText().equals("Hồ sơ đã lưu"),"Rejected profile changes never persisted");
            input("fullName","Unsaved edit");button("Hủy").fire();pulse();((Button)root().lookup(".rail-avatar")).fire();
            waitFor(()->root().lookup("#username")!=null);
            check(((TextField)root().lookup("#fullName")).getText().equals("Hồ sơ đã lưu"),"Cancel discards unsaved profile edits");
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
            ((Button)root().lookup(".rail-avatar")).fire();waitFor(()->root().lookup("#username")!=null);
            check(((TextField)root().lookup("#email")).getText().equals("ui.profile.saved@example.test"),"Profile survives logout/login and reload");
            button("Đổi mật khẩu").fire();pulse();
            check(root().lookup("#currentPassword")!=null,"Live profile opens password form");capture("change-password");
            button("Hủy").fire();waitFor(()->root().lookup("#fullName")!=null);
            button("Đổi mật khẩu").fire();pulse();
            input("currentPassword","UiPassword!2026");input("password","NewUiPassword!2026");input("confirmPassword","wrong");
            button("Cập nhật mật khẩu").fire();check(root().lookup("#validation").isVisible(),"Password confirmation mismatch is shown locally");
            input("currentPassword","wrong");input("confirmPassword","NewUiPassword!2026");button("Cập nhật mật khẩu").fire();
            waitFor(()->!button("Cập nhật mật khẩu").isDisabled());
            check(textShown("Mật khẩu hiện tại không đúng"),"Server rejects wrong current password in live form");
            check(((TextField)root().lookup("#currentPassword")).getText().isEmpty()&&((TextField)root().lookup("#password")).getText().isEmpty(),"Submitted password fields are cleared");
            input("currentPassword","UiPassword!2026");input("password","NewUiPassword!2026");input("confirmPassword","NewUiPassword!2026");
            button("Cập nhật mật khẩu").fire();check(button("Cập nhật mật khẩu").isDisabled(),"Pending password change disables resubmission");
            waitFor(()->root() instanceof AuthWorkspace);
            input("username","ui.real.account");input("password","UiPassword!2026");button("Đăng nhập").fire();
            waitFor(()->!button("Đăng nhập").isDisabled());check(textShown("Thông tin đăng nhập không hợp lệ"),"Old password rejected after live change");
            input("password","NewUiPassword!2026");button("Đăng nhập").fire();waitFor(()->!(root() instanceof AuthWorkspace));
            check(((Button)root().lookup(".rail-avatar")).getTooltip().getText().contains("Hồ sơ đã lưu"),"New password logs back into same real account via V1 identity tooltip");
            server.close(); waitFor(() -> root() instanceof AuthWorkspace);
            check(textShown("Mất kết nối"),"Disconnect returns to login with explanation");
            System.out.println("PASS AccountUiCheck: " + checks + " checks");
        } catch(Throwable failure) { failure.printStackTrace(); System.exit(1); }
        finally { if(application!=null)application.stop(); if(server!=null)server.close(); Platform.exit(); }
    }); }
    public static void main(String[] args) { launch(args); }
}
