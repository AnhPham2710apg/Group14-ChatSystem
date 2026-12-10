import com.group14.user.*;
import com.group14.user.transport.ClientTransport;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import javafx.application.*;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Stage;

/** Launches UserApp against real TLS/PG16, drives JavaFX controls, never mocks authentication. */
public final class ReleaseAccountUiCheck {

    private static java.nio.file.Path evidence;
    private static final CountDownLatch done=new CountDownLatch(1);
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private void boundary(Class<?> type,String jar)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server leaked into client");}catch(ClassNotFoundException expected){check(true,"No Server classes in client role");}
        check(java.nio.file.Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals(jar),"Application loaded from extracted role JAR");
        java.nio.file.Files.writeString(evidence.resolve(jar+".pid"),Long.toString(ProcessHandle.current().pid()));
    }
    private int checks;
    private Stage stage;
    private UserApp application;
    private com.group14.user.services.AccountClient admin;
    private void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    private Parent root() { return stage.getScene().getRoot(); }
    private void capture(String name)throws Exception {
        Parent view=root();view.applyCss();view.layout();
        var image=view.snapshot(null,null);var output=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        javax.imageio.ImageIO.write(output,"png",evidence.resolve("account-"+name+".png").toFile());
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
        if(stage.getScene()!=null){root().applyCss(); root().layout();}
    }
    private boolean textShown(String fragment) {
        return root().lookupAll(".label").stream().anyMatch(n -> n instanceof Label l && l.isVisible() && l.getText().contains(fragment));
    }
    public void start(Stage stage) { this.stage = stage; Platform.runLater(() -> {
        try {
            boundary(UserApp.class,"ChatUser.jar");
            admin=new com.group14.user.services.AccountClient(Platform::runLater,x->{});
            var login=new com.google.gson.JsonObject();login.addProperty("username","admin");login.addProperty("password","DemoV1!2026");
            var auth=admin.request("AUTH.LOGIN",login);waitFor(auth::isDone);auth.join();
            try(var fixture=new com.group14.user.services.AccountClient(Runnable::run,x->{})){
                var p=new com.google.gson.JsonObject();p.addProperty("username","ui.profile.duplicate");p.addProperty("password","UiPassword!2026");p.addProperty("fullName","Duplicate email");p.addProperty("email","ui.duplicate@example.test");p.addProperty("gender","OTHER");fixture.request("AUTH.REGISTER",p).get(20,TimeUnit.SECONDS);
            }
            application=new UserApp();application.start(stage);
            capture("login");button("Quên mật khẩu").fire();pulse();capture("reset-password");button("Hủy").fire();pulse();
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
            var find=new com.google.gson.JsonObject();find.addProperty("query","ui.real.account");
            var request=admin.request("ADMIN.USERS.LIST",find);waitFor(request::isDone);int id=request.join().getAsJsonArray("items").get(0).getAsJsonObject().get("userId").getAsInt();
            var change=new com.google.gson.JsonObject();change.addProperty("targetUserId",id);change.addProperty("newPassword","UiPassword!2026");
            var revoke=admin.request("ADMIN.USERS.SET_PASSWORD",change);waitFor(revoke::isDone);revoke.join();
            waitFor(() -> root() instanceof AuthWorkspace);
            input("username","ui.real.account"); input("password","UiPassword!2026"); button("Đăng nhập").fire();
            waitFor(() -> !(root() instanceof AuthWorkspace));
            check(((TextField)root().lookup("#messageInput")).getText().equals("Bản nháp sau mất phiên"),"Reauthentication restores same-user draft");
            button("Đăng xuất").fire(); waitFor(() -> root() instanceof AuthWorkspace);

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
            java.nio.file.Files.writeString(evidence.resolve("disconnect.ready"),"ok"); waitFor(() -> root() instanceof AuthWorkspace);
            check(textShown("Mất kết nối"),"Disconnect returns to login with explanation");
            System.out.println("PASS ReleaseAccountUiCheck: " + checks + " checks");
        } catch(Throwable failure) { failure.printStackTrace(); ReleaseAccountUiCheck.failure.set(failure); }
        finally { if(application!=null)application.stop(); if(admin!=null)admin.close();stage.close();Platform.exit();done.countDown(); }
    }); }

    public static void main(String[]args)throws Exception{
        evidence=java.nio.file.Path.of(args[0]);java.nio.file.Files.createDirectories(evidence);
        Platform.startup(()->new ReleaseAccountUiCheck().start(new Stage()));
        if(!done.await(240,TimeUnit.SECONDS)){System.err.println("FAIL ReleaseAccountUiCheck watchdog");System.exit(1);}
        if(failure.get()!=null)System.exit(1);
    }
}
