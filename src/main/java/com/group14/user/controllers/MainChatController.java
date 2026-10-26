package com.group14.user.controllers;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class MainChatController implements Initializable {

    @FXML private ListView<String> conversationListView;
    @FXML private Label chatTargetName;
    @FXML private Label statusLabel;
    @FXML private ScrollPane messagesScrollPane;
    @FXML private VBox messagesContainer;
    @FXML private TextArea messageInput;

    @FXML private Label detailNameLabel;
    @FXML private Label detailEmailLabel;
    @FXML private Label detailAddressLabel;

    private final ObservableList<String> allConversations = FXCollections.observableArrayList(
            "🟢 Trần Thị Bình (Online)",
            "🟢 Lê Văn Cường (Online)",
            "⚪ Phạm Thị Dung (Offline)",
            "⚪ Hoàng Văn Em (Offline)",
            "👥 Nhóm Học Tập Java - 24KTPM2",
            "👥 Nhóm Đồ Án Cuối Kỳ - Nhóm 14"
    );

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        conversationListView.setItems(allConversations);
        conversationListView.getSelectionModel().select(0);

        // Lang nghe click chon nguoi chat khac
        conversationListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                switchConversation(newVal);
            }
        });

        // Nhan Enter de gui tin nhan (Shift+Enter de xuong dong)
        messageInput.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                handleSendMessage();
                event.consume();
            }
        });
    }

    private void switchConversation(String conversationTitle) {
        String cleanName = conversationTitle.replaceAll("^[🟢⚪👥]\\s*", "").replaceAll("\\s*\\(.*\\)", "");
        chatTargetName.setText(cleanName);
        detailNameLabel.setText("Họ tên: " + cleanName);

        if (conversationTitle.contains("Online")) {
            statusLabel.setText("🟢 Đang hoạt động");
            statusLabel.setStyle("-fx-text-fill: #10b981; -fx-font-size: 12px;");
            detailEmailLabel.setText("Email: " + cleanName.toLowerCase().replace(" ", "") + "@gmail.com");
            detailAddressLabel.setText("Địa chỉ: Quận 1, TP.HCM");
        } else if (conversationTitle.contains("Offline")) {
            statusLabel.setText("⚪ Ngoại tuyến (Đã xem 10 phút trước)");
            statusLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px;");
            detailEmailLabel.setText("Email: " + cleanName.toLowerCase().replace(" ", "") + "@gmail.com");
            detailAddressLabel.setText("Địa chỉ: TP. Thủ Đức, TP.HCM");
        } else {
            statusLabel.setText("👥 Nhóm trò chuyện (3 thành viên)");
            statusLabel.setStyle("-fx-text-fill: #0284c7; -fx-font-size: 12px;");
            detailEmailLabel.setText("Chế độ: Nhóm bảo mật");
            detailAddressLabel.setText("Mã hóa nhóm: Đang bật");
        }

        // Lam moi khung chat
        messagesContainer.getChildren().clear();
        addReceivedMessage("Xin chào! Rất vui được trò chuyện với bạn trên hệ thống Chat Nhóm 14.");
    }

    @FXML
    public void handleSendMessage() {
        String content = messageInput.getText().trim();
        if (content.isEmpty()) return;

        addSentMessage(content);
        messageInput.clear();

        // Tu dong phan hoi gia lap sau 1 giay (de trai nghiem chat nhu that)
        String currentTarget = chatTargetName.getText();
        PauseTransition delay = new PauseTransition(Duration.seconds(1.2));
        delay.setOnFinished(e -> {
            String reply = "Tôi đã nhận được tin nhắn: \"" + content + "\" từ bạn. Hệ thống Socket đang hoạt động rất tốt!";
            addReceivedMessage(reply);
        });
        delay.play();
    }

    private void addSentMessage(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Label label = new Label(text + "  (" + time + ")");
        label.getStyleClass().add("bubble-sent");
        label.setWrapText(true);

        HBox hbox = new HBox(label);
        hbox.setAlignment(Pos.CENTER_RIGHT);
        messagesContainer.getChildren().add(hbox);
        scrollToBottom();
    }

    private void addReceivedMessage(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Label label = new Label(text + "  (" + time + ")");
        label.getStyleClass().add("bubble-received");
        label.setWrapText(true);

        HBox hbox = new HBox(label);
        hbox.setAlignment(Pos.CENTER_LEFT);
        messagesContainer.getChildren().add(hbox);
        scrollToBottom();
    }

    private void scrollToBottom() {
        Platform.runLater(() -> messagesScrollPane.setVvalue(1.0));
    }

    @FXML
    public void handleAISuggestion() {
        String[] suggestions = {
                "Chào bạn, mình đã xem qua tài liệu rồi, chiều nay chúng ta họp nhé!",
                "Đồ án môn Java của Nhóm 14 đã hoàn thiện phần giao diện FXML rồi bạn ơi.",
                "Bạn kiểm tra lại pull request mới nhất trên GitHub giúp mình nhé!",
                "Chúc bạn một ngày làm việc hiệu quả và nhiều năng lượng!"
        };
        int rand = (int) (Math.random() * suggestions.length);
        messageInput.setText(suggestions[rand]);
        messageInput.requestFocus();
        messageInput.positionCaret(messageInput.getText().length());
    }

    @FXML
    public void handleFilterAll() {
        conversationListView.setItems(allConversations);
    }

    @FXML
    public void handleFilterOnline() {
        ObservableList<String> onlineList = allConversations.filtered(c -> c.contains("Online"));
        conversationListView.setItems(onlineList);
    }

    @FXML
    public void handleFilterGroups() {
        ObservableList<String> groupList = allConversations.filtered(c -> c.contains("Nhóm"));
        conversationListView.setItems(groupList);
    }

    @FXML
    public void handleReportSpam() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, 
                "Bạn có chắc chắn muốn báo cáo tài khoản [" + chatTargetName.getText() + "] vì hành vi gửi tin nhắn spam?",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Báo cáo vi phạm Spam");
        alert.setHeaderText("Xác nhận Báo cáo Spam");
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã gửi báo cáo spam lên Quản trị viên.");
            }
        });
    }

    @FXML
    public void handleUnfriend() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Bạn có chắc muốn hủy kết bạn với [" + chatTargetName.getText() + "]?",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Hủy kết bạn");
        alert.setHeaderText(null);
        alert.showAndWait().ifPresent(res -> {
            if (res == ButtonType.YES) {
                showAlert(Alert.AlertType.INFORMATION, "Thông báo", "Đã hủy kết bạn thành công.");
            }
        });
    }

    @FXML
    public void handleBlock() {
        Alert alert = new Alert(Alert.AlertType.WARNING,
                "Khi chặn, [" + chatTargetName.getText() + "] sẽ không thể gửi tin nhắn hay yêu cầu kết bạn lại. Tiếp tục?",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Chặn tài khoản");
        alert.setHeaderText("Xác nhận chặn người dùng");
        alert.showAndWait().ifPresent(res -> {
            if (res == ButtonType.YES) {
                showAlert(Alert.AlertType.INFORMATION, "Đã chặn", "Đã chặn tài khoản thành công.");
            }
        });
    }

    @FXML
    public void handleClearHistory() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Toàn bộ tin nhắn với [" + chatTargetName.getText() + "] sẽ bị xóa khỏi màn hình. Tiếp tục?",
                ButtonType.YES, ButtonType.NO);
        alert.setTitle("Xóa lịch sử chat");
        alert.setHeaderText(null);
        alert.showAndWait().ifPresent(res -> {
            if (res == ButtonType.YES) {
                messagesContainer.getChildren().clear();
                showAlert(Alert.AlertType.INFORMATION, "Đã xóa", "Đã làm sạch lịch sử trò chuyện.");
            }
        });
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
