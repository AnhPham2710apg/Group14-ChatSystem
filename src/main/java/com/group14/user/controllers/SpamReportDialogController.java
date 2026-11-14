package com.group14.user.controllers;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Window;

/** Dialog độc lập: chỉ hiển thị xác nhận, chưa gửi báo cáo thật. */
public class SpamReportDialogController {
    @FXML private Label personLabel;
    @FXML private TextArea reasonField;

    public static void showPreview(Window owner, String displayName) {
        try {
            FXMLLoader loader = new FXMLLoader(SpamReportDialogController.class.getResource("/com/group14/user/views/spam-report-dialog.fxml"));
            Parent content = loader.load();
            SpamReportDialogController controller = loader.getController();
            controller.personLabel.setText(displayName);
            Dialog<ButtonType> dialog = new Dialog<>();
            if (owner != null) dialog.initOwner(owner);
            dialog.setTitle("Báo cáo spam"); dialog.setHeaderText("Báo cáo người dùng · Minh họa");
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().getStylesheets().add(SpamReportDialogController.class.getResource("/com/group14/user/styles/social-preview.css").toExternalForm());
            dialog.getDialogPane().getStyleClass().add("app-dialog");
            ButtonType send = new ButtonType("Gửi báo cáo", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, send);
            com.group14.common.ui.AppDialogs.prepare(dialog, owner).showAndWait().filter(send::equals).ifPresent(result -> {
                Alert alert = new Alert(Alert.AlertType.INFORMATION, "Đã ghi nhận thao tác minh họa. Không có báo cáo nào được gửi.", ButtonType.OK);
                if (owner != null) alert.initOwner(owner);
                alert.setTitle("Báo cáo spam"); alert.setHeaderText("Bản xem trước V1"); com.group14.common.ui.AppDialogs.prepare(alert, owner).showAndWait();
            });
        } catch (IOException e) {
            throw new IllegalStateException("Không tải được hộp thoại báo cáo spam", e);
        }
    }
}
