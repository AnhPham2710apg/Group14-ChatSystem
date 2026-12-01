package com.group14.user;

import com.group14.common.ui.AppDialogs;
import com.group14.user.services.AccountClient;
import com.group14.user.services.ConversationClient;
import com.group14.user.services.ConversationClient.Conversation;
import com.group14.user.services.ConversationClient.Message;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Reads C01/C04 conversations from the live server and reports a DIRECT peer from the chat view. */
final class LiveConversationPane extends SplitPane implements AutoCloseable {
    private record ReportInput(String reason, String detail) {}

    private final ConversationClient client;
    private final ListView<Conversation> conversations = new ListView<>();
    private final ListView<Message> messages = new ListView<>();
    private final Label title = new Label("Chọn một cuộc trò chuyện");
    private final Label status = new Label();
    private final Button report = new Button("Báo cáo spam");
    private final Button older = new Button("Tải tin cũ hơn");
    private final Button more = new Button("Tải thêm hội thoại");
    private final AutoCloseable groupEvents;
    private final AutoCloseable messageEvents;
    private String nextConversation;
    private String nextMessage;
    private int conversationRequest;
    private int messageRequest;
    private boolean closed;

    LiveConversationPane(AccountClient account, int actorId) {
        client = new ConversationClient(account);
        conversations.setId("liveConversations");
        messages.setId("liveMessages");
        Button refresh = new Button("Làm mới");
        refresh.setOnAction(event -> loadConversations(null));
        more.setOnAction(event -> loadConversations(nextConversation));
        older.setOnAction(event -> loadMessages(nextMessage));
        report.setOnAction(event -> showReport());
        report.setDisable(true);
        older.setDisable(true);
        more.setDisable(true);
        conversations.getSelectionModel().selectedItemProperty().addListener((observable, previous, current) ->
                selectConversation(current));
        messages.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Message item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String sender = item.senderUserId() == actorId ? "Bạn" : "Tài khoản #" + item.senderUserId();
                    String text = item.encrypted() ? "[Tin nhắn được mã hóa]" : item.content();
                    setText(sender + " · " + text);
                    setWrapText(true);
                }
            }
        });
        var left = new VBox(8, new Label("Hội thoại"), refresh, conversations, more);
        var right = new VBox(8, title, messages, new HBox(8, older, report), status);
        VBox.setVgrow(conversations, Priority.ALWAYS);
        VBox.setVgrow(messages, Priority.ALWAYS);
        left.setPadding(new Insets(12));
        right.setPadding(new Insets(12));
        status.setWrapText(true);
        getItems().addAll(left, right);
        setDividerPositions(.3);
        groupEvents = account.subscribe("GROUP.CHANGED", event -> loadConversations(null));
        messageEvents = account.subscribe("MESSAGE.CREATED", event -> {
            Conversation selected = conversations.getSelectionModel().getSelectedItem();
            if (selected != null && selected.conversationId().equals(event.get("conversationId").getAsString())) {
                loadMessages(null);
            } else {
                loadConversations(null);
            }
        });
        loadConversations(null);
    }

    private void loadConversations(String cursor) {
        int request = ++conversationRequest;
        Conversation selected = conversations.getSelectionModel().getSelectedItem();
        more.setDisable(true);
        client.conversations(cursor).whenCompleteAsync((page, error) -> {
            if (closed || request != conversationRequest) {
                return;
            }
            if (error != null) {
                status.setText(LiveGroupPane.message(error));
            } else {
                if (cursor == null) {
                    conversations.getItems().setAll(page.items());
                    if (selected != null) {
                        conversations.getItems().stream()
                                .filter(item -> item.conversationId().equals(selected.conversationId())).findFirst()
                                .ifPresent(conversations.getSelectionModel()::select);
                    }
                } else {
                    conversations.getItems().addAll(page.items());
                }
                nextConversation = page.nextCursor();
            }
            more.setDisable(nextConversation == null);
        }, Platform::runLater);
    }

    private void selectConversation(Conversation selected) {
        messageRequest++;
        nextMessage = null;
        messages.getItems().clear();
        older.setDisable(true);
        report.setDisable(selected == null || selected.peer() == null);
        if (selected == null) {
            title.setText("Chọn một cuộc trò chuyện");
        } else {
            title.setText(selected.peer() == null ? selected.title()
                    : selected.title() + " (@" + selected.peer().username() + " · #" + selected.peer().userId() + ")");
            loadMessages(null);
        }
    }

    private void loadMessages(String before) {
        Conversation selected = conversations.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        int request = ++messageRequest;
        older.setDisable(true);
        client.messages(selected.conversationId(), before).whenCompleteAsync((page, error) -> {
            if (closed || request != messageRequest) {
                return;
            }
            if (error != null) {
                status.setText(LiveGroupPane.message(error));
            } else {
                if (before == null) {
                    messages.getItems().setAll(page.items());
                    if (!page.items().isEmpty()) {
                        messages.scrollTo(messages.getItems().size() - 1);
                    }
                } else {
                    messages.getItems().addAll(0, page.items());
                }
                nextMessage = page.nextCursor();
            }
            older.setDisable(nextMessage == null);
        }, Platform::runLater);
    }

    private void showReport() {
        Conversation selected = conversations.getSelectionModel().getSelectedItem();
        if (selected == null || selected.peer() == null) {
            return;
        }
        var dialog = new Dialog<ReportInput>();
        dialog.setTitle("Báo cáo spam");
        dialog.setHeaderText("Báo cáo @" + selected.peer().username());
        var reasons = new ComboBox<String>();
        reasons.getItems().setAll("SPAM", "HARASSMENT", "SCAM", "OTHER");
        reasons.setValue("SPAM");
        var detail = new TextArea();
        detail.setPromptText("Mô tả bổ sung");
        detail.setPrefRowCount(3);
        dialog.getDialogPane().setContent(new VBox(8, new Label("Lý do"), reasons, detail));
        var send = new ButtonType("Gửi báo cáo", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(send, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(send).disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> "OTHER".equals(reasons.getValue()) && detail.getText().isBlank(),
                detail.textProperty(), reasons.valueProperty()));
        dialog.setResultConverter(button -> button == send ? new ReportInput(reasons.getValue(), detail.getText()) : null);
        AppDialogs.prepare(dialog, getScene().getWindow()).showAndWait().ifPresent(input -> {
            report.setDisable(true);
            status.setText("Đang gửi báo cáo…");
            client.reportSpam(selected.peer().userId(), input.reason(), input.detail()).whenCompleteAsync((id, error) -> {
                if (closed) {
                    return;
                }
                var active = conversations.getSelectionModel().getSelectedItem();
                report.setDisable(active == null || active.peer() == null);
                status.setText(error == null ? "Đã ghi nhận báo cáo #" + id : LiveGroupPane.message(error));
            }, Platform::runLater);
        });
    }

    @Override
    public void close() {
        closed = true;
        try {
            groupEvents.close();
            messageEvents.close();
        } catch (Exception unexpected) {
            System.err.println("Conversation subscriptions could not be closed.");
        }
    }
}
