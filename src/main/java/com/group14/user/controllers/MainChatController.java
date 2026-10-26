package com.group14.user.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

/**
 * Controller màn hình Chat chính của Phân hệ Người dùng (User Client)
 * Phân công chính: Thành viên 2 (Trần Thị Bình - Track 2)
 */
public class MainChatController implements Initializable {

    @FXML private TextField searchField;
    @FXML private ListView<String> conversationListView;
    @FXML private Label chatTargetName;
    @FXML private Label statusLabel;
    @FXML private ScrollPane messagesScrollPane;
    @FXML private VBox messagesContainer;
    @FXML private TextField messageInput;

    @FXML private Label detailNameLabel;
    @FXML private Label detailEmailLabel;

    private final ObservableList<String> conversations = FXCollections.observableArrayList(
            "Trần Thị Bình (Online)",
            "Lê Văn Cường (Online)",
            "Phạm Thị Dung (Offline)",
            "Nhóm Đồ Án Nhóm 14"
    );

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        conversationListView.setItems(conversations);
        conversationListView.getSelectionModel().select(0);

        // Sự kiện khi chọn người chat khác nhau
        conversationListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                chatTargetName.setText(newVal);
                detailNameLabel.setText("Họ tên: " + newVal);
                statusLabel.setText(newVal.contains("Online") ? "🟢 Trực tuyến" : "⚪ Ngoại tuyến");
            }
        });

        // Tin nhắn mở đầu mẫu
        addReceivedMessage("Hệ thống đã kết nối thành công. Bạn có thể bắt đầu nhắn tin!");
    }

    @FXML
    public void handleSendMessage() {
        String text = messageInput.getText().trim();
        if (text.isEmpty()) return;

        addSentMessage(text);
        messageInput.clear();

        // TODO: [Track 2 - Bình] Gửi gói tin tin nhắn qua TCP Socket tới Server
    }

    @FXML
    public void handleAISuggestion() {
        // TODO: [Track 2 - Bình] Tích hợp gọi API mô hình LLM để gợi ý tin nhắn phản hồi
        messageInput.setText("Chào bạn, mình đã nhận được tin nhắn và sẽ phản hồi sớm!");
    }

    @FXML
    public void handleFilterAll() {
        conversationListView.setItems(conversations);
    }

    @FXML
    public void handleFilterOnline() {
        // TODO: [Track 2 - Bình] Lọc danh sách bạn bè đang trực tuyến
    }

    @FXML
    public void handleFilterGroups() {
        // TODO: [Track 2 - Bình] Lọc danh sách nhóm chat
    }

    @FXML
    public void handleReportSpam() {
        // TODO: [Track 2 - Bình] Gửi báo cáo spam người dùng này lên Server
        showAlert(Alert.AlertType.INFORMATION, "Thông báo", "Đã gửi báo cáo vi phạm.");
    }

    @FXML
    public void handleUnfriend() {
        // TODO: [Track 2 - Bình] Xử lý hủy kết bạn
    }

    @FXML
    public void handleBlock() {
        // TODO: [Track 2 - Bình] Xử lý chặn người dùng
    }

    @FXML
    public void handleClearHistory() {
        messagesContainer.getChildren().clear();
    }

    private void addSentMessage(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Label label = new Label(text + " (" + time + ")");
        label.getStyleClass().add("bubble-sent");

        HBox hbox = new HBox(label);
        hbox.setAlignment(Pos.CENTER_RIGHT);
        messagesContainer.getChildren().add(hbox);
        messagesScrollPane.setVvalue(1.0);
    }

    private void addReceivedMessage(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Label label = new Label(text + " (" + time + ")");
        label.getStyleClass().add("bubble-received");

        HBox hbox = new HBox(label);
        hbox.setAlignment(Pos.CENTER_LEFT);
        messagesContainer.getChildren().add(hbox);
        messagesScrollPane.setVvalue(1.0);
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
