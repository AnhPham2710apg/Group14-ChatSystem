import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.TableView;
import javafx.scene.image.WritableImage;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;

/** Review checks and screenshots with sample data at the minimum scene size. */
public class AdminStatsReviewCheck extends Application {
    private static final String OUTPUT = "docs/v1/screenshots/khoa-admin/";
    private final AtomicReference<Throwable> dialogFailure = new AtomicReference<>();

    @Override public void start(Stage stage) throws Exception {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/com/group14/preview/khoa/admin-preview.fxml"));
            stage.setScene(new Scene(root, 900, 620));
            stage.show();
            new File(OUTPUT).mkdirs();
            checkPage(stage, "Báo cáo spam", "b02-spam-900x620.png");
            checkPage(stage, "Đăng ký mới", "b03-registrations-900x620.png");
            checkPage(stage, "Hoạt động", "b05-activity-900x620.png");
            button(root, "Nhóm chat").fire();
            layout(stage.getScene().getRoot());
            TableView<?> groups = (TableView<?>) root.lookup(".table-view");
            if (groups == null || groups.getItems().size() != 3) throw new AssertionError("Missing sample groups");
            groups.getSelectionModel().select(0);
            checkDialog(root, "Xem thành viên", 4, "b01-members.png");
            checkDialog(root, "Xem quản trị viên", 2, "b01-admins.png");
            groups.getSelectionModel().select(1);
            checkDialog(root, "Xem quản trị viên", 1, null);
            System.out.println("AdminStatsReviewCheck: PASS");
        } finally {
            stage.close();
            Platform.exit();
        }
    }

    private void checkPage(Stage stage, String name, String image) throws Exception {
        Parent root = stage.getScene().getRoot();
        button(root, name).fire();
        layout(root);
        if (root.lookup(".table-view") == null) throw new AssertionError(name + ": table missing");
        for (Node n : root.lookupAll(".label")) {
            if (!n.isVisible()) continue;
            for (Node child : n.lookupAll(".text")) {
                if (child instanceof Text text && (text.getText().contains("…") || text.getText().contains("..."))) {
                    throw new AssertionError(name + ": clipped text " + text.getText());
                }
            }
        }
        save(root.snapshot(null, null), image);
    }

    private void checkDialog(Parent root, String button, int expected, String image) {
        dialogFailure.set(null);
        Platform.runLater(() -> {
            DialogPane pane = null;
            try {
                for (Window window : Window.getWindows()) {
                    if (window.isShowing() && window.getScene() != null && window.getScene().getRoot() instanceof DialogPane p) {
                        pane = p;
                        break;
                    }
                }
                if (pane == null) throw new AssertionError("Dialog missing: " + button);
                layout(pane);
                TableView<?> people = (TableView<?>) pane.lookup("#groupPeopleTable");
                if (people == null || people.getItems().size() != expected || people.getColumns().size() != 3)
                    throw new AssertionError("Incorrect list: " + button);
                if ("Xem quản trị viên".equals(button)) {
                    for (int i = 0; i < people.getItems().size(); i++) {
                        Object role = people.getColumns().get(2).getCellObservableValue(i).getValue();
                        if (!"OWNER".equals(role) && !"ADMIN".equals(role))
                            throw new AssertionError("Non-admin shown in admin list: " + role);
                    }
                }
                if (image != null) save(pane.snapshot(null, null), image);
            } catch (Throwable error) {
                dialogFailure.set(error);
            } finally {
                if (pane != null) ((Button) pane.lookupButton(pane.getButtonTypes().get(0))).fire();
            }
        });
        button(root, button).fire();
        if (dialogFailure.get() != null) throw new AssertionError(dialogFailure.get());
    }

    private static Button button(Parent root, String title) {
        return root.lookupAll(".button").stream().filter(n -> n instanceof Button b && title.equals(b.getText()))
                .map(n -> (Button) n).findFirst().orElseThrow(() -> new AssertionError("Missing button " + title));
    }
    private static void layout(Parent root) { root.applyCss(); root.layout(); }
    private static void save(WritableImage image, String filename) throws Exception {
        ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", new File(OUTPUT + filename));
    }
    public static void main(String[] args) { launch(args); }
}
