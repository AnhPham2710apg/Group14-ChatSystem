package com.group14.user.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import java.io.File;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.*;

/** Giao diện minh họa V1; dữ liệu chỉ tồn tại trong phiên chạy. */
public class MainChatController {
    @FXML private TextField searchField, messageInput;
    @FXML private ListView<String> conversationListView;
    @FXML private Label chatTargetName, statusLabel, chatAvatar, detailAvatar, detailNameLabel,
            detailEmailLabel, detailDescription, suggestionLabel, encryptionLabel, pinnedLabel, replyLabel, attachmentLabel, encryptionChip;
    @FXML private ScrollPane messagesScrollPane, detailsPane;
    @FXML private Region chatStatusDot;
    @FXML private ToggleButton detailsToggle;
    @FXML private Button rewriteButton;
    @FXML private ToggleGroup filterGroup;
    @FXML private VBox messagesContainer, groupActions, personActions, memberPreview;
    @FXML private HBox pinnedBar, replyBar, suggestionOverlay, attachmentBar;
    @FXML private Text suggestionPrefix, suggestionSuffix;

    private final ObservableList<String> conversations = FXCollections.observableArrayList(
            "Nhóm Đồ Án Nhóm 14", "Phạm Nhựt Anh", "Bùi Nguyễn Đăng Khoa", "Phạm Thị Dung");
    private final Map<String, List<String>> messages = new LinkedHashMap<>();
    private final Map<String, Boolean> encryptedGroups = new HashMap<>(Map.of("Nhóm Đồ Án Nhóm 14", true));
    private final Map<String, Integer> groupMemberCounts = new HashMap<>(Map.of("Nhóm Đồ Án Nhóm 14", 3));
    private final Map<String, String> pinnedMessages = new HashMap<>();
    private final List<File> attachments = new ArrayList<>();
    // Dữ liệu mẫu V1: trạng thái online, giờ tin cuối, số tin chưa đọc.
    private final Map<String, Boolean> online = Map.of("Phạm Nhựt Anh", true, "Bùi Nguyễn Đăng Khoa", true, "Phạm Thị Dung", false);
    private final Map<String, String> lastTimes = new HashMap<>(Map.of("Nhóm Đồ Án Nhóm 14", "10:42", "Phạm Nhựt Anh", "10:25", "Bùi Nguyễn Đăng Khoa", "Hôm qua", "Phạm Thị Dung", "Thứ 2"));
    private final Map<String, Integer> unread = new HashMap<>(Map.of("Bùi Nguyễn Đăng Khoa", 1));
    private String filter = "all";
    private String suggestion = "";
    private boolean acceptingSuggestion;

    @FXML public void initialize() {
        messages.put(conversations.get(0), new ArrayList<>(List.of("Nhựt Anh: Cả nhóm ơi, mình cùng chốt giao diện nhé!", "Bạn: Mình sẽ chuẩn bị phần chat và nhóm.", "Đăng Khoa: Được nhé, mình sẽ xem lại cùng mọi người.")));
        messages.put(conversations.get(1), new ArrayList<>(List.of("Nhựt Anh: Minh ơi, bạn xem giúp mình phần thiết kế nhé.", "Bạn: Ừ, mình đang hoàn thiện giao diện chat.")));
        messages.put(conversations.get(2), new ArrayList<>(List.of("Đăng Khoa: Chiều nay mình cùng trao đổi nhé.")));
        messages.put(conversations.get(3), new ArrayList<>(List.of("Phạm Thị Dung: Cảm ơn bạn, mình xem sau nhé.")));
        conversationListView.setItems(conversations);
        conversationListView.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null) { setGraphic(null); setText(null); return; }
                Label avatar = new Label(initials(name));
                avatar.getStyleClass().addAll("avatar", "list-avatar");
                if (isGroup(name)) avatar.getStyleClass().add("group-avatar");
                Label title = new Label(name);
                title.getStyleClass().add("conversation-name");
                title.setMinWidth(0);
                title.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(title, Priority.ALWAYS);
                Label time = new Label(lastTimes.getOrDefault(name, "Mới"));
                time.getStyleClass().add("conversation-time");
                time.setMinWidth(Region.USE_PREF_SIZE);
                List<String> items = messages.getOrDefault(name, List.of());
                Label preview = new Label(items.isEmpty() ? "Bắt đầu cuộc trò chuyện" : items.get(items.size() - 1));
                preview.getStyleClass().add("conversation-preview");
                preview.setMinWidth(0);
                preview.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(preview, Priority.ALWAYS);
                HBox bottom = new HBox(6, preview);
                bottom.setAlignment(Pos.CENTER_LEFT);
                int count = unread.getOrDefault(name, 0);
                if (count > 0) {
                    Label badge = new Label(String.valueOf(count));
                    badge.getStyleClass().add("unread-badge");
                    badge.setMinWidth(Region.USE_PREF_SIZE);
                    bottom.getChildren().add(badge);
                }
                VBox text = new VBox(3, new HBox(6, title, time), bottom);
                text.setMinWidth(0);
                HBox.setHgrow(text, Priority.ALWAYS);
                HBox row = new HBox(10, withStatus(avatar, online.get(name), false), text);
                if (count > 0) row.getStyleClass().add("unread");
                row.setMinWidth(0);
                row.prefWidthProperty().bind(list.widthProperty().subtract(24));
                row.maxWidthProperty().bind(row.prefWidthProperty());
                row.setAlignment(Pos.CENTER_LEFT);
                setText(null); setGraphic(row);
            }
        });
        conversationListView.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> { if(!updatingConversationFilter)showConversation(selected); });
        searchField.textProperty().addListener((obs, old, value) -> applyFilter());
        rewriteButton.visibleProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> messageInput.getText() != null && !messageInput.getText().trim().isEmpty(), messageInput.textProperty()));
        rewriteButton.managedProperty().bind(rewriteButton.visibleProperty());
        messageInput.textProperty().addListener((obs, old, value) -> updateSuggestion(value));
        messageInput.caretPositionProperty().addListener((obs, old, value) -> updateSuggestion(messageInput.getText()));
        messageInput.widthProperty().addListener((obs, old, value) -> updateSuggestion(messageInput.getText()));
        // Event filter runs before TextField's own Tab handling, which would move focus first.
        messageInput.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            // Only plain Tab accepts; Shift+Tab and other combos keep normal focus traversal.
            boolean plainTab = event.getCode() == KeyCode.TAB && !event.isShiftDown() && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown();
            if (plainTab && !suggestion.isEmpty()) {
                String completion = suggestion;
                acceptingSuggestion = true;
                messageInput.appendText(completion);
                acceptingSuggestion = false;
                clearSuggestion();
                event.consume();
            }
        });
        conversationListView.getSelectionModel().selectFirst();
    }

    private boolean isGroup(String name) { return name != null && name.startsWith("Nhóm "); }
    private String initials(String name) {
        String[] parts = name.split("\\s+");
        return parts.length > 1 ? (parts[parts.length - 2].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT) : name.substring(0, 1).toUpperCase(Locale.ROOT);
    }
    /** Bọc avatar kèm chấm trạng thái; isOnline == null (nhóm) thì không hiện chấm. */
    private StackPane withStatus(Label avatar, Boolean isOnline, boolean small) {
        StackPane box = new StackPane(avatar);
        box.setAlignment(Pos.BOTTOM_RIGHT);
        if (isOnline != null) {
            Region dot = new Region();
            dot.getStyleClass().addAll("status-dot", isOnline ? "online" : "offline");
            if (small) dot.getStyleClass().add("small-dot");
            box.getChildren().add(dot);
        }
        return box;
    }
    private boolean updatingConversationFilter;
    private String current() { return conversationListView.getSelectionModel().getSelectedItem(); }
    private void showConversation(String selected) {
        if (selected == null) return;
        boolean group = isGroup(selected);
        messageInput.clear(); clearSuggestion();
        handleToggleDetails();
        chatTargetName.setText(selected);
        detailNameLabel.setText(selected);
        String initials = initials(selected);
        chatAvatar.setText(initials);
        detailAvatar.setText(initials);
        Boolean isOnline = online.get(selected);
        statusLabel.setText(group ? groupMemberCounts.getOrDefault(selected, 0) + " thành viên" : Boolean.TRUE.equals(isOnline) ? "Đang trực tuyến" : "Ngoại tuyến · Truy cập 2 giờ trước");
        chatStatusDot.setVisible(isOnline != null);
        chatStatusDot.getStyleClass().removeAll("online", "offline");
        chatStatusDot.getStyleClass().add(Boolean.TRUE.equals(isOnline) ? "online" : "offline");
        boolean encrypted = group && encryptedGroups.getOrDefault(selected, false);
        encryptionChip.setVisible(encrypted); encryptionChip.setManaged(encrypted);
        unread.remove(selected);
        conversationListView.refresh();
        detailEmailLabel.setText(group ? "Cuộc trò chuyện nhóm" : "Cuộc trò chuyện cá nhân");
        detailDescription.setText(group ? groupMemberCounts.getOrDefault(selected, 0) + " thành viên" : "Bạn bè · Dữ liệu minh họa cho V1");
        encryptionLabel.setVisible(group); encryptionLabel.setManaged(group);
        encryptionLabel.setText(encrypted ? "Mã hóa đầu cuối: Đã bật (minh họa)" : "Mã hóa đầu cuối: Chưa bật");
        groupActions.setVisible(group); groupActions.setManaged(group);
        memberPreview.setVisible(selected.equals("Nhóm Đồ Án Nhóm 14"));
        memberPreview.setManaged(memberPreview.isVisible());
        personActions.setVisible(!group); personActions.setManaged(!group);
        handleCancelReply();
        handleRemoveAttachments();
        updatePinnedBar();
        renderMessages();
    }

    private void renderMessages() {
        messagesContainer.getChildren().clear();
        String selected = current();
        if (selected == null) return;
        Label day = new Label("Hôm nay");
        day.getStyleClass().add("date-divider");
        HBox dayRow = new HBox(day);
        dayRow.setAlignment(Pos.CENTER);
        messagesContainer.getChildren().add(dayRow);
        List<String> conversationMessages = messages.getOrDefault(selected, List.of());
        boolean group = isGroup(selected);
        String previousSender = null;
        for (int i = 0; i < conversationMessages.size(); i++) {
            String message = conversationMessages.get(i);
            boolean sent = message.startsWith("Bạn: ");
            String sender = message.contains(": ") ? message.split(": ", 2)[0] : "";
            boolean firstOfRun = !sender.equals(previousSender); // tin đầu của một chuỗi cùng người gửi
            previousSender = sender;
            Label bubble = new Label(message.contains(": ") ? message.split(": ", 2)[1] : message);
            bubble.setWrapText(true); bubble.setMaxWidth(420);
            bubble.getStyleClass().add(sent ? "bubble-sent" : "bubble-received");
            Label time = new Label(sent ? "Vừa xong" : "10:2" + Math.min(i, 9));
            time.getStyleClass().add("message-time");
            VBox block = new VBox(3);
            if (!sent && group && firstOfRun) {
                Label name = new Label(sender);
                name.getStyleClass().add("sender-name");
                block.getChildren().add(name);
            }
            block.setAlignment(sent ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            if (firstOfRun && i > 0) block.setPadding(new javafx.geometry.Insets(8, 0, 0, 0));
            MenuButton actions = new MenuButton();
            SVGPath dots = new SVGPath(); // 3 chấm dọc, căn giữa theo bong bóng
            dots.setContent("M12 7a1.6 1.6 0 1 0 0-3.2 1.6 1.6 0 0 0 0 3.2z M12 13.6a1.6 1.6 0 1 0 0-3.2 1.6 1.6 0 0 0 0 3.2z M12 20.2a1.6 1.6 0 1 0 0-3.2 1.6 1.6 0 0 0 0 3.2z");
            dots.getStyleClass().add("dots-icon");
            actions.setGraphic(dots);
            actions.setAccessibleText("Tùy chọn tin nhắn");
            actions.setTooltip(new Tooltip("Tùy chọn tin nhắn"));
            actions.getStyleClass().add("message-actions");
            MenuItem reply = new MenuItem("Trả lời");
            reply.setGraphic(menuIcon("M9 7L4 12l5 5 M4 12h8c4 0 7 2 8 6"));
            reply.setOnAction(event -> { replyLabel.setText(message); replyBar.setManaged(true); replyBar.setVisible(true); messageInput.requestFocus(); });
            MenuItem edit = new MenuItem("Sao chép để sửa");
            edit.setGraphic(menuIcon("M4 20h4l11-11-4-4L4 16v4z M13.5 6.5l4 4"));
            edit.setOnAction(event -> editMessage(message));
            MenuItem pin = new MenuItem("Ghim tin nhắn");
            pin.setGraphic(menuIcon("M8 4h8l-1 6 3 3v2H6v-2l3-3-1-6z M12 15v6"));
            pin.setOnAction(event -> { pinnedMessages.put(selected, message); updatePinnedBar(); });
            MenuItem forward = new MenuItem("Chuyển tiếp");
            forward.setGraphic(menuIcon("M15 7l5 5-5 5 M20 12h-8c-4 0-7 2-8 6"));
            forward.setOnAction(event -> forwardMessage(selected, message));
            actions.getItems().addAll(reply, edit, pin, forward);
            HBox bubbleLine = sent ? new HBox(4, actions, bubble) : new HBox(4, bubble, actions);
            bubbleLine.setAlignment(Pos.CENTER);
            block.getChildren().addAll(bubbleLine, time);
            HBox row;
            if (sent) row = new HBox(block);
            else {
                Label avatar = new Label(initials(sender));
                avatar.getStyleClass().addAll("avatar", "list-avatar", "message-avatar");
                avatar.setVisible(firstOfRun);
                HBox.setMargin(avatar, new javafx.geometry.Insets(0, 0, 20, 0)); // ngang đáy bong bóng, bỏ qua dòng giờ
                row = new HBox(8, avatar, block);
            }
            row.getStyleClass().add("message-row");
            row.setAlignment(sent ? Pos.BOTTOM_RIGHT : Pos.BOTTOM_LEFT);
            messagesContainer.getChildren().add(row);
        }
        messagesScrollPane.setVvalue(1);
    }

    private SVGPath menuIcon(String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path); icon.getStyleClass().add("action-icon");
        return icon;
    }

    @FXML private void handleSendMessage() {
        String text = messageInput.getText().trim();
        if ((text.isEmpty() && attachments.isEmpty()) || current() == null) return;
        String reply = replyBar.isVisible() ? "↪ " + replyLabel.getText() + "\n" : "";
        String files = attachments.isEmpty() ? "" : (text.isEmpty() ? "" : "\n") + "Tệp mẫu: " + String.join(", ", attachments.stream().map(File::getName).toList());
        messages.computeIfAbsent(current(), key -> new ArrayList<>()).add("Bạn: " + reply + text + files);
        messageInput.clear(); handleCancelReply(); handleRemoveAttachments(); renderMessages(); conversationListView.refresh();
    }
    @FXML private void handleAttachFiles() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn tệp đính kèm");
        List<File> selected = chooser.showOpenMultipleDialog(messageInput.getScene().getWindow());
        if (selected == null || selected.isEmpty()) return;
        attachments.clear(); attachments.addAll(selected);
        attachmentLabel.setText(String.join(", ", attachments.stream().map(File::getName).toList()));
        attachmentBar.setVisible(true); attachmentBar.setManaged(true);
    }
    @FXML private void handleRemoveAttachments() {
        attachments.clear(); attachmentLabel.setText("");
        attachmentBar.setVisible(false); attachmentBar.setManaged(false);
    }
    private void updateSuggestion(String input) {
        String text = input == null ? "" : input;
        boolean show = !acceptingSuggestion && text.trim().length() >= 3 && messageInput.getCaretPosition() == text.length();
        suggestion = show ? " sẽ gửi thông tin cho bạn sớm nhé." : "";
        suggestionPrefix.setText(text);
        suggestionSuffix.setText(suggestion);
        suggestionPrefix.setFont(messageInput.getFont());
        suggestionSuffix.setFont(messageInput.getFont());
        show = show && suggestionPrefix.getLayoutBounds().getWidth() + suggestionSuffix.getLayoutBounds().getWidth() < messageInput.getWidth() - 34;
        if (!show) suggestion = "";
        suggestionOverlay.setVisible(show); suggestionOverlay.setManaged(show);
        suggestionLabel.setText("Nhấn Tab để dùng gợi ý · AI minh họa");
        suggestionLabel.setVisible(show); suggestionLabel.setManaged(show);
    }
    private void clearSuggestion() {
        suggestion = "";
        suggestionOverlay.setVisible(false); suggestionOverlay.setManaged(false);
        suggestionLabel.setVisible(false); suggestionLabel.setManaged(false);
    }
    @FXML private void handleRewriteMessage() {
        String input = messageInput.getText();
        if (input == null || input.trim().isEmpty()) return;
        String text = input.trim().replaceAll("\\s+", " ");
        String sentence = text.substring(0, text.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT)
                + text.substring(text.offsetByCodePoints(0, 1));
        if (!sentence.matches(".*[.!?…]$")) sentence += ".";
        // shortcut: biến đổi chuỗi minh họa cục bộ, thay bằng LLM khi triển khai nghiệp vụ V2.
        String politeText = text.matches(".*[.!?…]$") ? text : text + ".";
        String[] versions = {"Chào bạn, " + politeText + " Cảm ơn bạn!", text.split("(?<=[.!?…])\\s+", 2)[0], sentence};
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("AI chỉnh câu · Minh họa");
        dialog.getDialogPane().getStyleClass().add("rewrite-dialog");
        dialog.setHeaderText("Chỉnh câu đang soạn");
        TextArea original = new TextArea(input);
        original.setEditable(false); original.setWrapText(true); original.setPrefRowCount(2);
        original.setAccessibleText("Bản gốc");
        TextArea result = new TextArea(versions[0]);
        result.setEditable(false); result.setWrapText(true); result.setPrefRowCount(3);
        result.setAccessibleText("Kết quả AI minh họa");
        ToggleGroup tones = new ToggleGroup();
        HBox choices = new HBox(12);
        String[] names = {"Lịch sự", "Ngắn gọn", "Viết hoa, dấu câu"};
        for (int i = 0; i < names.length; i++) {
            RadioButton choice = new RadioButton(names[i]);
            choice.setToggleGroup(tones); choice.setUserData(versions[i]);
            choices.getChildren().add(choice);
        }
        tones.selectToggle(tones.getToggles().get(0));
        tones.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected != null) result.setText((String) selected.getUserData());
        });
        Label notice = new Label("Kết quả minh họa, chưa gọi LLM. Chỉ biến đổi chuỗi cục bộ.");
        notice.setWrapText(true);
        dialog.getDialogPane().setContent(new VBox(10, new Label("Bản gốc"), original,
                new Label("Giọng văn / cách chỉnh"), choices, new Label("Kết quả AI"), result, notice));
        ButtonType use = new ButtonType("Dùng bản này", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(use, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == use ? result.getText() : null);
        styled(dialog).showAndWait().ifPresent(value -> {
            messageInput.setText(value); messageInput.requestFocus(); messageInput.positionCaret(value.length());
        });
    }
    private void editMessage(String message) {
        String[] parts = message.split(": ", 2);
        TextInputDialog dialog = new TextInputDialog(parts.length == 2 ? parts[1] : message);
        dialog.setTitle("Sao chép để sửa"); dialog.setHeaderText("Chỉnh nội dung trước khi sao chép vào ô soạn");
        dialog.setContentText("Nội dung đề xuất:");
        styled(dialog).showAndWait().ifPresent(text -> { messageInput.setText(text); messageInput.requestFocus(); });
    }
    @FXML private void handleCancelReply() { replyBar.setVisible(false); replyBar.setManaged(false); }
    @FXML private void handleUnpin() { if (current() != null) pinnedMessages.remove(current()); updatePinnedBar(); }
    private void updatePinnedBar() {
        String message = pinnedMessages.get(current());
        pinnedBar.setVisible(message != null); pinnedBar.setManaged(message != null);
        pinnedLabel.setText(message == null ? "" : message);
    }
    private void forwardMessage(String source, String message) {
        List<String> targets = conversations.stream().filter(name -> !name.equals(source)).toList();
        if (targets.isEmpty()) { previewNotice(); return; }
        ChoiceDialog<String> dialog = new ChoiceDialog<>(targets.get(0), targets);
        dialog.setTitle("Chuyển tiếp · Minh họa"); dialog.setHeaderText("Chọn hội thoại nhận tin nhắn");
        dialog.setContentText("Chuyển đến:");
        styled(dialog).showAndWait().ifPresent(target -> { messages.computeIfAbsent(target, key -> new ArrayList<>()).add("Bạn: [Chuyển tiếp] " + message); conversationListView.refresh(); });
    }
    @FXML private void handleFilterAll(javafx.event.ActionEvent e) { setFilter("all", e); }
    @FXML private void handleFilterOnline(javafx.event.ActionEvent e) { setFilter("person", e); }
    @FXML private void handleFilterGroups(javafx.event.ActionEvent e) { setFilter("group", e); }
    private void setFilter(String value, javafx.event.ActionEvent e) {
        ((ToggleButton) e.getSource()).setSelected(true); // luôn giữ một tab được chọn
        filter = value; applyFilter();
    }
    private void selectAllFilter() { filter = "all"; filterGroup.selectToggle(filterGroup.getToggles().get(0)); }
    @FXML private void handleToggleDetails() {
        boolean show = detailsToggle.isSelected() && current() != null;
        detailsPane.setVisible(show); detailsPane.setManaged(show);
    }
    private Runnable openFriends = this::previewNotice;
    private Runnable openProfile = this::previewNotice;
    private Runnable openChat = () -> {};
    private boolean compactViewport;
    /** Auto-collapse only when entering compact mode; the toggle may reopen details. */
    public void fitPreviewWidth(double width) {
        boolean compact=width>0 && width<1040;
        boolean enteringCompact=compact && !compactViewport;
        compactViewport=compact; // Set before changing layout to avoid reentrant collapse.
        if(enteringCompact){detailsToggle.setSelected(false);handleToggleDetails();}
    }
    public void setNavigation(Runnable friends, Runnable profile, Runnable chat) { openFriends=friends;openProfile=profile;openChat=chat; }
    @FXML private void handleOpenChat() { openChat.run(); }
    @FXML private void handleOpenFriends() { openFriends.run(); }
    @FXML private void handleOpenProfile() { openProfile.run(); }
    public void openPreviewPerson(String username, String name) {
        String title=name;
        if(!conversations.contains(title)){conversations.add(title);messages.put(title,new ArrayList<>());}
        selectAllFilter();searchField.clear();applyFilter();conversationListView.getSelectionModel().select(title);
    }
    private String preselectedGroupMember;
    private String preselectedGroupName;
    public void createPreviewGroup(String username, String name) {
        preselectedGroupMember=name;
        preselectedGroupName=name;
        try { handleCreateGroup(); } finally { preselectedGroupMember=null; preselectedGroupName=null; }
    }
    private void applyFilter() {
        String selected = current();
        String query = searchField.getText().toLowerCase(Locale.ROOT).trim();
        updatingConversationFilter=true;
        try {
        conversationListView.setItems(conversations.filtered(name -> name.toLowerCase(Locale.ROOT).contains(query)
                && (filter.equals("all") || (filter.equals("group") == isGroup(name)))));
        if (selected != null && conversationListView.getItems().contains(selected)) conversationListView.getSelectionModel().select(selected);
        else if (!conversationListView.getItems().isEmpty()) conversationListView.getSelectionModel().selectFirst();
        } finally { updatingConversationFilter=false; }
        if(!Objects.equals(selected,current()) && current()!=null)showConversation(current());
        if(conversationListView.getItems().isEmpty()) { messageInput.clear();clearSuggestion();
        messagesContainer.getChildren().clear(); chatTargetName.setText("Không có hội thoại"); statusLabel.setText("Hãy thử tìm kiếm khác");
            chatAvatar.setText(""); chatStatusDot.setVisible(false);
            detailsPane.setVisible(false); detailsPane.setManaged(false);
            encryptionChip.setVisible(false); encryptionChip.setManaged(false);
            pinnedBar.setVisible(false); pinnedBar.setManaged(false); }
    }
    @FXML private void handleSearchHistory() {
        Dialog<Void> dialog = new Dialog<>(); dialog.setTitle("Tìm trong lịch sử"); dialog.setHeaderText("Tìm tin nhắn mẫu");
        TextField query = new TextField(); query.setPromptText("Nhập nội dung cần tìm");
        ComboBox<String> scope = new ComboBox<>(FXCollections.observableArrayList("Hội thoại hiện tại", "Tất cả hội thoại")); scope.getSelectionModel().selectFirst();
        ListView<String> results = new ListView<>(); results.setPrefHeight(180);
        Button search = new Button("Tìm kiếm"); search.getStyleClass().add("primary");
        search.setOnAction(event -> { results.getItems().clear(); String term = query.getText().trim().toLowerCase(Locale.ROOT); if (term.isEmpty()) return;
            messages.forEach((name, items) -> { if (scope.getValue().equals("Tất cả hội thoại") || name.equals(current()))
                items.stream().filter(m -> m.toLowerCase(Locale.ROOT).contains(term)).forEach(m -> results.getItems().add(name + " — " + m)); }); });
        results.setOnMouseClicked(event -> { if (event.getClickCount() == 2 && results.getSelectionModel().getSelectedItem() != null) {
            String name = results.getSelectionModel().getSelectedItem().split(" — ", 2)[0]; selectAllFilter(); searchField.clear(); applyFilter(); conversationListView.getSelectionModel().select(name); dialog.close(); }});
        dialog.getDialogPane().setContent(new VBox(10, new Label("Phạm vi"), scope, new Label("Nội dung tìm kiếm"), query, search, new Label("Kết quả · nhấp đúp để mở hội thoại"), results));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE); styled(dialog).showAndWait();
    }
    @FXML private void handleSelectMessages() {
        if (current() == null) return;
        Dialog<ButtonType> dialog = new Dialog<>(); dialog.setTitle("Chọn tin nhắn"); dialog.setHeaderText("Xóa tin nhắn mẫu trong phiên này");
        VBox choices = new VBox(8); List<CheckBox> checks = new ArrayList<>();
        for (String message : messages.getOrDefault(current(), List.of())) { CheckBox check = new CheckBox(message); check.setWrapText(true); checks.add(check); choices.getChildren().add(check); }
        ScrollPane scroll = new ScrollPane(choices); scroll.setFitToWidth(true); scroll.setPrefSize(430, 230); dialog.getDialogPane().setContent(scroll);
        ButtonType delete = new ButtonType("Xóa đã chọn", ButtonBar.ButtonData.OK_DONE); dialog.getDialogPane().getButtonTypes().addAll(delete, ButtonType.CANCEL);
        styled(dialog).getDialogPane().lookupButton(delete).getStyleClass().add("danger-button"); // sau styled() vì đổi nút tạo lại Button
        if (styled(dialog).showAndWait().orElse(ButtonType.CANCEL) == delete) { List<String> list = messages.get(current()); for (int i = checks.size() - 1; i >= 0; i--) if (checks.get(i).isSelected()) { if (Objects.equals(pinnedMessages.get(current()), list.get(i))) handleUnpin(); list.remove(i); } renderMessages(); conversationListView.refresh(); }
    }
    @FXML private void handleClearHistory() {
        if (current() == null) return;
        ButtonType clear = new ButtonType("Xóa toàn bộ", ButtonBar.ButtonData.OK_DONE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Xóa toàn bộ tin nhắn mẫu của hội thoại này? Thay đổi chỉ áp dụng trong phiên này.", ButtonType.CANCEL, clear);
        alert.setTitle("Xóa lịch sử"); alert.setHeaderText("Xóa lịch sử trò chuyện");
        styled(alert).getDialogPane().lookupButton(clear).getStyleClass().add("danger-button");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) == clear) { messages.get(current()).clear(); handleUnpin(); renderMessages(); conversationListView.refresh(); }
    }
    @FXML private void handleCreateGroup() {
        Dialog<ButtonType> dialog = new Dialog<>(); dialog.setTitle("Tạo nhóm"); dialog.setHeaderText("Tạo nhóm trò chuyện · Minh họa");
        TextField name = new TextField(); name.setPromptText("Tên nhóm");
        ListView<String> members = new ListView<>(FXCollections.observableArrayList("Phạm Nhựt Anh", "Bùi Nguyễn Đăng Khoa", "Phạm Thị Dung")); members.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        // Fixed 44px rows: list shows every sample member without scrolling (10 = padding + border).
        members.setFixedCellSize(44); members.setPrefHeight(members.getItems().size() * 44 + 10);
        // Each row shows a tick box; a plain click toggles that member, no Ctrl needed.
        members.setCellFactory(list -> new ListCell<>() {
            private final CheckBox box = new CheckBox();
            {
                box.setMouseTransparent(true); box.setFocusTraversable(false);
                addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                    if (isEmpty()) return;
                    // Only the primary button toggles; other buttons are swallowed so they cannot change ticks.
                    if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY) { e.consume(); return; }
                    getListView().requestFocus();
                    if (isSelected()) getListView().getSelectionModel().clearSelection(getIndex());
                    else getListView().getSelectionModel().select(getIndex());
                    getListView().getFocusModel().focus(getIndex());
                    e.consume();
                });
            }
            @Override protected void updateItem(String item, boolean empty) { super.updateItem(item, empty); setText(empty ? null : item); setGraphic(empty ? null : box); }
            @Override public void updateSelected(boolean selected) { super.updateSelected(selected); box.setSelected(selected); }
        });
        // Arrow keys move row focus without dropping ticks; Space toggles the focused row.
        members.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            int i = members.getFocusModel().getFocusedIndex();
            switch (e.getCode()) {
                case UP, DOWN -> {
                    int next = Math.max(0, Math.min(members.getItems().size() - 1, i + (e.getCode() == KeyCode.UP ? -1 : 1)));
                    members.getFocusModel().focus(next); members.scrollTo(next);
                }
                case SPACE -> {
                    if (i < 0) return;
                    if (members.getSelectionModel().isSelected(i)) members.getSelectionModel().clearSelection(i);
                    else members.getSelectionModel().select(i);
                    members.getFocusModel().focus(i); // clearSelection can move focus; keep it on this row
                }
                default -> { return; }
            }
            e.consume();
        });
        if(preselectedGroupMember!=null) {
            members.getItems().remove(preselectedGroupName);
            members.getItems().add(0,preselectedGroupMember);
            members.getSelectionModel().select(0);
            members.scrollTo(0);
        }
        CheckBox encrypted = new CheckBox("Nhóm mã hóa (minh họa)"); Label note = new Label("Chọn ít nhất một tên đăng nhập.");
        VBox content = new VBox(8, new Label("Tên nhóm"), name, new Label("Chọn thành viên"), members, encrypted, note); dialog.getDialogPane().setContent(content);
        ButtonType create = new ButtonType("Tạo nhóm", ButtonBar.ButtonData.OK_DONE); dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);
        Button button = (Button) dialog.getDialogPane().lookupButton(create); button.setDisable(true);
        dialog.setOnShown(e -> name.requestFocus()); // otherwise focus lands on "Hủy" and typing goes nowhere
        Runnable validate = () -> button.setDisable(name.getText().isBlank() || members.getSelectionModel().isEmpty());
        name.textProperty().addListener((o,a,b) -> validate.run()); members.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener<String>) c -> validate.run());
        if (styled(dialog).showAndWait().orElse(ButtonType.CANCEL) == create) { String title = "Nhóm " + name.getText().trim(); if (!conversations.contains(title)) { conversations.add(title); messages.put(title, new ArrayList<>()); encryptedGroups.put(title, encrypted.isSelected()); groupMemberCounts.put(title, members.getSelectionModel().getSelectedItems().size() + 1); } selectAllFilter(); searchField.clear(); applyFilter(); conversationListView.getSelectionModel().select(title); }
    }
    @FXML private void handleRenameGroup() {
        String oldName = current();
        if (!isGroup(oldName)) return;
        TextInputDialog dialog = new TextInputDialog(oldName); dialog.setTitle("Đổi tên nhóm"); dialog.setHeaderText("Đổi tên nhóm trong phiên này"); dialog.setContentText("Tên nhóm:");
        styled(dialog).showAndWait().ifPresent(value -> {
            String title = value.trim();
            if (title.isEmpty()) return;
            if (!title.startsWith("Nhóm ")) title = "Nhóm " + title;
            if (title.substring(5).isBlank() || conversations.contains(title)) return;
            int index = conversations.indexOf(oldName);
            messages.put(title, messages.remove(oldName));
            if (encryptedGroups.containsKey(oldName)) encryptedGroups.put(title, encryptedGroups.remove(oldName));
            if (pinnedMessages.containsKey(oldName)) pinnedMessages.put(title, pinnedMessages.remove(oldName));
            if (lastTimes.containsKey(oldName)) lastTimes.put(title, lastTimes.remove(oldName));
            if (unread.containsKey(oldName)) unread.put(title, unread.remove(oldName));
            if (groupMemberCounts.containsKey(oldName)) groupMemberCounts.put(title, groupMemberCounts.remove(oldName));
            selectAllFilter(); searchField.clear();
            conversations.set(index, title);
            applyFilter(); conversationListView.getSelectionModel().select(title);
        });
    }
    @FXML private void handleMembers() {
        Dialog<Void> dialog = new Dialog<>(); dialog.setTitle("Quản lý thành viên"); dialog.setHeaderText("Chỉ admin được xóa thành viên · Minh họa");
        ListView<String> list = new ListView<>(FXCollections.observableArrayList("Phạm Nhựt Anh · Admin", "Nguyễn Tiến Minh · Thành viên", "Bùi Nguyễn Đăng Khoa · Thành viên")); list.setPrefHeight(130);
        Button add = new Button("Thêm thành viên"), admin = new Button("Gán admin"), remove = new Button("Xóa thành viên");
        remove.getStyleClass().add("danger-outline");
        add.setOnAction(e -> previewNotice()); admin.setOnAction(e -> previewNotice()); remove.setOnAction(e -> previewNotice());
        dialog.getDialogPane().setContent(new VBox(10, list, new HBox(8, add, admin, remove))); dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE); styled(dialog).showAndWait();
    }
    /** Áp style chung cho dialog: CSS của User, nút tiếng Việt, bỏ icon mặc định, căn giữa trên cửa sổ app. */
    private <D extends Dialog<?>> D styled(D dialog) {
        return com.group14.common.ui.AppDialogs.prepare(dialog,
            messageInput.getScene() == null ? null : messageInput.getScene().getWindow());
    }

    @FXML private void handleReportSpam() {
        if(current()!=null && !isGroup(current())) SpamReportDialogController.showPreview(messageInput.getScene().getWindow(),current());
    }
    private void previewNotice() { Alert alert = new Alert(Alert.AlertType.INFORMATION, "Đây là giao diện minh họa. Chức năng thực tế sẽ được tích hợp sau."); alert.setTitle("Thông báo"); alert.setHeaderText("Chức năng V2"); styled(alert).showAndWait(); }
}
