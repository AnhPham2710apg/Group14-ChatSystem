import com.group14.preview.anh.AnhPreviewController;
import com.group14.preview.anh.PreviewPage;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AnhThemeCapture extends Application {
    private static final PreviewPage[] PAGES = {
        PreviewPage.USERS, PreviewPage.USER_CREATE, PreviewPage.USER_EDIT, PreviewPage.USER_DELETE,
        PreviewPage.USER_LOCK, PreviewPage.ADMIN_PASSWORD, PreviewPage.LOGIN_HISTORY, PreviewPage.USER_FRIENDS,
        PreviewPage.FRIEND_STATISTICS, PreviewPage.LOGIN, PreviewPage.REGISTER, PreviewPage.PROFILE,
        PreviewPage.CHANGE_PASSWORD, PreviewPage.RESET_PASSWORD
    };
    private static final String[] NAMES = {
        "a01-users", "a02-create-user", "a03-edit-user", "a04-delete-user", "a05-lock-user",
        "a07-admin-password", "a08-login-history", "a10-user-friends", "a11-friend-statistics",
        "a12-login", "a14-register", "a15-profile", "a16-change-password", "a17-reset-request"
    };

    @Override public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/group14/preview/anh/preview.fxml"));
        BorderPane root = loader.load();
        AnhPreviewController controller = loader.getController();
        stage.setScene(new Scene(root, 1000, 660));
        Path out = Path.of(getParameters().getRaw().get(0));
        Files.createDirectories(out);
        for (int i = 0; i < PAGES.length; i++) {
            controller.showPage(PAGES[i], "Có dữ liệu"); save(root, out, NAMES[i]);
        }
        controller.showPage(PreviewPage.USER_LOCK, "Có dữ liệu");
        // Use the actual selected row to open the locked account.
        controller.showPage(PreviewPage.USERS, "Có dữ liệu");
        var users = (javafx.scene.control.TableView<?>) root.lookup("#adminUsersTable");
        users.getSelectionModel().select(1);
        root.lookupAll(".button").stream().filter(n -> n instanceof javafx.scene.control.Button b && "Khóa / mở".equals(b.getText()))
            .map(javafx.scene.control.Button.class::cast).findFirst().orElseThrow().fire();
        save(root, out, "a06-unlock-user");
        controller.showPage(PreviewPage.LOGIN_HISTORY, "Có dữ liệu");
        root.lookupAll(".combo-box").stream().filter(ComboBox.class::isInstance).map(ComboBox.class::cast)
            .filter(box -> "Phạm vi".equals(box.getAccessibleText())).findFirst()
            .ifPresent(box -> box.setValue("minhhoa01"));
        save(root, out, "a09-user-logins");
        controller.showPage(PreviewPage.LOGIN, "Lỗi"); save(root, out, "a13-login-error");
        controller.showPage(PreviewPage.RESET_PASSWORD, "Thành công"); save(root, out, "a18-reset-result");
        controller.showPage(PreviewPage.USERS, "Rỗng"); save(root, out, "a19-users-empty");
        controller.showPage(PreviewPage.REGISTER, "Lỗi"); save(root, out, "a20-register-error");
        controller.showPage(PreviewPage.CHANGE_PASSWORD, "Lỗi"); save(root, out, "a21-password-error");
        controller.showPage(PreviewPage.REGISTER, "Có dữ liệu");
        root.resize(860, 540); root.applyCss(); root.layout();
        ImageIO.write(SwingFXUtils.fromFXImage(root.snapshot(null, null), null), "png", out.resolve("a22-register-min-size.png").toFile());
        System.out.println("PASS: 22 current JavaFX screenshots exported.");
        Platform.exit();
    }

    private static void save(BorderPane root, Path out, String name) throws Exception {
        root.resize(1200, 1000); root.applyCss(); root.layout();
        ImageIO.write(SwingFXUtils.fromFXImage(root.snapshot(null, null), null), "png", out.resolve(name + ".png").toFile());
    }
    public static void main(String[] args) { launch(args); }
}
