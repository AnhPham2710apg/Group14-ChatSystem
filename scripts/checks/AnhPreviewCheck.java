import com.group14.preview.anh.AnhPreviewController;
import com.group14.preview.anh.PreviewPage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

/** Runtime checks for the V1 gallery, not backend or manual keyboard tests. */
public final class AnhPreviewCheck {
    private static BorderPane root;
    private static AnhPreviewController controller;
    private static int checks;

    public static void main(String[] args) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean failed = new AtomicBoolean();
        Platform.startup(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(AnhPreviewCheck.class.getResource("/com/group14/preview/anh/preview.fxml"));
                root = loader.load(); controller = loader.getController();
                new Scene(root, 1000, 660);
                for (PreviewPage page : PreviewPage.values()) {
                    for (String state : new String[]{"Có dữ liệu", "Rỗng", "Lỗi", "Thành công"}) {
                        controller.showPage(page, state); layout();
                        require(controller.currentPage() == page, "Page did not open: " + page);
                        require(hasLabel(page.title()), "Title not rendered: " + page);
                        root.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                            .filter(AnhPreviewCheck::isShown).forEach(button -> require(
                                button.getText() != null && !button.getText().isBlank(),
                                "Visible button has no label on " + page + "/" + state));
                    }
                }
                for (PreviewPage page : PreviewPage.values()) {
                    for (int width : new int[]{1000, 860, 700}) {
                        controller.showPage(page, "Lỗi");
                        root.resize(width, 660);
                        for (int pass = 0; pass < 4; pass++) { root.applyCss(); root.layout(); }
                        checkGrids(page, width);
                        checkPair("password", "confirmPassword", width);
                        checkPair("dateOfBirth", "gender", width);
                    }
                }
                route(PreviewPage.USERS, "Thêm", PreviewPage.USER_CREATE);
                route(PreviewPage.USERS, "Sửa", PreviewPage.USER_EDIT);
                route(PreviewPage.USERS, "Xóa", PreviewPage.USER_DELETE);
                route(PreviewPage.USERS, "Khóa / mở", PreviewPage.USER_LOCK);
                route(PreviewPage.USERS, "Đổi mật khẩu", PreviewPage.ADMIN_PASSWORD);
                route(PreviewPage.USERS, "Lịch sử login", PreviewPage.LOGIN_HISTORY);
                route(PreviewPage.USERS, "Danh sách bạn", PreviewPage.USER_FRIENDS);
                route(PreviewPage.LOGIN, "Tạo tài khoản", PreviewPage.REGISTER);
                route(PreviewPage.LOGIN, "Quên mật khẩu", PreviewPage.RESET_PASSWORD);
                route(PreviewPage.RESET_PASSWORD, "Về đăng nhập", PreviewPage.LOGIN);
                route(PreviewPage.PROFILE, "Đổi mật khẩu", PreviewPage.CHANGE_PASSWORD);
                for (PreviewPage page : new PreviewPage[]{PreviewPage.USER_CREATE, PreviewPage.USER_DELETE, PreviewPage.CHANGE_PASSWORD}) {
                  for (String state : new String[]{"Có dữ liệu", "Lỗi", "Thành công"}) {
                    controller.showPage(page, state); layout(); click("Hủy");
                    require(hasLabel("Đã hủy thao tác mẫu. Không có dữ liệu được thay đổi."), "Cancel feedback missing");
                    require(controller.currentPage() == page, "Cancel unexpectedly changed page");
                    Label feedback = root.lookupAll(".label").stream().filter(Label.class::isInstance).map(Label.class::cast)
                        .filter(label -> label.getText().startsWith("Đã hủy thao tác mẫu.")).findFirst().orElseThrow();
                    require(feedback.getStyleClass().contains("caption") && !feedback.getStyleClass().contains("error")
                        && !feedback.getStyleClass().contains("success"), "Cancel feedback retained scenario style");
                  }
                }
                controller.showPage(PreviewPage.RESET_PASSWORD, "Có dữ liệu"); layout(); click("Yêu cầu đặt lại"); layout();
                require(hasLabel("Trạng thái thành công minh họa. Chưa ghi dữ liệu hoặc gửi email."), "Reset success feedback missing");
                for (PreviewPage page : PreviewPage.values()) {
                    controller.showPage(page, "Có dữ liệu"); root.resize(860, 540); root.applyCss(); root.layout(); root.snapshot(null, null);
                    require(!root.lookupAll(".scroll-pane").isEmpty(), "Small-size preview has no scroll container");
                }
                System.out.println("PASS: " + checks + " assertions; 56 page/state combinations, 11 button routes, cancel/reset feedback, 14 small-size snapshots, 42 responsive layouts with paired-field geometry and labels.");
                System.out.println("NOT COVERED: OS keyboard/Tab, manual interaction, backend, DB or email.");
            } catch (Throwable error) { failed.set(true); error.printStackTrace(); }
            finally { done.countDown(); }
        });
        done.await(); Platform.exit(); if (failed.get()) System.exit(1);
    }
    private static void route(PreviewPage from, String button, PreviewPage to) {
        controller.showPage(from, "Có dữ liệu"); layout(); click(button); layout();
        require(controller.currentPage() == to, "Wrong destination for " + from + "/" + button);
    }
    private static void click(String text) {
        Button button = root.lookupAll(".button").stream().filter(n -> n instanceof Button b && text.equals(b.getText()))
            .map(n -> (Button)n).findFirst().orElseThrow(() -> new AssertionError("Button missing: " + text));
        require(!button.isDisabled(), "Button unexpectedly disabled: " + text); button.fire();
    }
    private static boolean hasLabel(String text) {
        return root.lookupAll(".label").stream().anyMatch(n -> n instanceof Label l && text.equals(l.getText()));
    }
    private static boolean isShown(javafx.scene.Node node) {
        for (var current = node; current != null; current = current.getParent()) {
            if (!current.isVisible()) return false;
        }
        return true;
    }
    private static void checkPair(String firstId, String secondId, int width) {
        var first = root.lookup("#" + firstId);
        var second = root.lookup("#" + secondId);
        if (first == null || second == null || !isShown(first) || !isShown(second)) return;
        var a = first.localToScene(first.getBoundsInLocal());
        var b = second.localToScene(second.getBoundsInLocal());
        require(Math.abs(a.getWidth() - b.getWidth()) < 1.1, "Unequal paired input widths: " + firstId);
        if (width == 1000) require(Math.abs(a.getMinY() - b.getMinY()) < 1.1, "Pair is not aligned: " + firstId);
        if (width == 700) require(b.getMinY() > a.getMaxY(), "Narrow form did not stack: " + firstId);
        for (var node : new javafx.scene.Node[]{first, second}) {
            require(root.lookupAll(".label").stream().anyMatch(label -> label instanceof Label l && l.getLabelFor() == node),
                "Input has no associated label: " + node.getId());
        }
    }
    private static void checkGrids(PreviewPage page, int width) {
        root.lookupAll("GridPane").stream().filter(javafx.scene.layout.GridPane.class::isInstance)
            .map(javafx.scene.layout.GridPane.class::cast).filter(AnhPreviewCheck::isShown).forEach(grid -> {
                var fields = grid.getChildren().stream().filter(node -> node.isManaged() && node.isVisible()).toList();
                for (int i = 0; i < fields.size(); i++) {
                    var a = fields.get(i).getBoundsInParent();
                    require(a.getMinX() >= -1 && a.getMaxX() <= grid.getWidth() + 1,
                        "Field exceeds grid: " + page + "/" + width);
                    for (int j = i + 1; j < fields.size(); j++) {
                        var b = fields.get(j).getBoundsInParent();
                        require(Math.min(a.getMaxX(), b.getMaxX()) - Math.max(a.getMinX(), b.getMinX()) < 1
                            || Math.min(a.getMaxY(), b.getMaxY()) - Math.max(a.getMinY(), b.getMinY()) < 1,
                            "Overlapping field groups: " + page + "/" + width);
                    }
                }
            });
    }
    private static void layout() { root.resize(1000,660); root.applyCss(); root.layout(); }
    private static void require(boolean condition, String message) { checks++; if (!condition) throw new AssertionError(message); }
}
