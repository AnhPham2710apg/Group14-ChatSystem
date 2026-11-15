package com.group14.user.controllers;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Window;

/** Dialog độc lập: chỉ hiển thị xác nhận, chưa gửi báo cáo thật. */
public class SpamReportDialogController {
    public enum ReportReason {
        SPAM("Tin nhắn rác / quảng cáo"), HARASSMENT("Quấy rối"), SCAM("Lừa đảo"), OTHER("Lý do khác");
        private final String label;
        ReportReason(String label) { this.label=label; }
        @Override public String toString() { return label; }
    }
    @FXML private Label personLabel;
    @FXML private Label reasonDetailLabel;
    @FXML private ComboBox<ReportReason> reasonChoice;
    @FXML private TextArea reasonField;

    @FXML private void initialize() {
        reasonChoice.getItems().setAll(ReportReason.values());
        reasonChoice.getSelectionModel().selectFirst();
        reasonChoice.valueProperty().addListener((o,old,value) -> updateDetailLabel());
        updateDetailLabel();
    }

    private void updateDetailLabel() {
        reasonDetailLabel.setText(reasonChoice.getValue()==ReportReason.OTHER
            ? "Mô tả lý do khác (bắt buộc)" : "Mô tả thêm (tùy chọn)");
    }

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
            dialog.getDialogPane().lookupButton(send).disableProperty().bind(
                javafx.beans.binding.Bindings.createBooleanBinding(
                    () -> controller.reasonChoice.getValue()==null ||
                        (controller.reasonChoice.getValue()==ReportReason.OTHER && controller.reasonField.getText().isBlank()),
                    controller.reasonChoice.valueProperty(),controller.reasonField.textProperty()));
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
