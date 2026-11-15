package com.group14.user.controllers;

import java.util.List;
import java.util.Locale;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Điều hướng và dữ liệu minh họa trong bộ nhớ; chưa gọi server hoặc CSDL. */
public class SocialPreviewController {
    private enum Page { FRIENDS, REQUESTS, SEARCH }
    private enum StatusFilter {
        ALL("Tất cả"), ONLINE("Trực tuyến"), OFFLINE("Ngoại tuyến");
        private final String label;
        StatusFilter(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }
    private record Person(String id, String name, boolean online) {}
    private final ObservableList<Person> friends = FXCollections.observableArrayList(
        new Person("lan.tran", "Trần Ngọc Lan", true),
        new Person("khoa.bui", "Bùi Nguyễn Đăng Khoa", true),
        new Person("anh.pham", "Phạm Nhựt Anh", false));
    private final ObservableList<Person> requests = FXCollections.observableArrayList(
        new Person("an.le", "Lê An", true), new Person("mai.nguyen", "Nguyễn Mai", false));
    private final ObservableList<Person> searchResults = FXCollections.observableArrayList(
        new Person("bao.nguyen", "Nguyễn Bảo", true), new Person("linh.tran", "Trần Linh", false));
    private final ObservableList<Person> displayed = FXCollections.observableArrayList();
    private final java.util.Set<String> sentRequests = new java.util.HashSet<>();
    private Page page = Page.FRIENDS;
    private java.util.function.BiConsumer<String,String> chat;
    private java.util.function.BiConsumer<String,String> createGroup;
    public void setNavigation(java.util.function.BiConsumer<String,String> chat, java.util.function.BiConsumer<String,String> createGroup){this.chat=chat;this.createGroup=createGroup;}


    @FXML private Button friendsButton, requestsButton, searchButton;
    @FXML private Label sectionTitle, sectionHint, feedbackLabel;
    @FXML private TextField queryField;
    @FXML private ListView<Person> peopleList;
    @FXML private HBox statusFilterBox;
    @FXML private ComboBox<StatusFilter> statusFilter;

    @FXML private void initialize() {
        peopleList.setItems(displayed);
        peopleList.setCellFactory(list -> new PersonCell());
        queryField.textProperty().addListener((obs, before, after) -> refresh());
        statusFilter.getItems().setAll(StatusFilter.values());
        statusFilter.getSelectionModel().select(StatusFilter.ALL);
        statusFilter.valueProperty().addListener((obs, before, after) -> refresh());
        showFriends();
    }
    @FXML private void showFriends() { setPage(Page.FRIENDS); }
    @FXML private void showRequests() { setPage(Page.REQUESTS); }
    @FXML private void showSearch() { setPage(Page.SEARCH); }

    private void setPage(Page next) {
        page = next;
        peopleList.getStyleClass().remove("friends-list");
        if (page == Page.FRIENDS) peopleList.getStyleClass().add("friends-list");
        queryField.clear(); feedbackLabel.setText("");
        for (Button button : List.of(friendsButton, requestsButton, searchButton)) button.getStyleClass().remove("social-tab-active");
        Button selected = switch (page) { case FRIENDS -> friendsButton; case REQUESTS -> requestsButton; case SEARCH -> searchButton; };
        selected.getStyleClass().add("social-tab-active");
        statusFilterBox.setVisible(page == Page.FRIENDS);
        statusFilterBox.setManaged(page == Page.FRIENDS);
        sectionTitle.setText(switch (page) { case FRIENDS -> "Danh sách bạn bè"; case REQUESTS -> "Lời mời kết bạn"; case SEARCH -> "Tìm người"; });
        sectionHint.setText(switch (page) {
            case FRIENDS -> "Xem trạng thái và các thao tác với bạn bè mẫu.";
            case REQUESTS -> "Lời mời được xử lý minh họa trong phiên xem trước.";
            case SEARCH -> "Tìm theo tên hoặc tên đăng nhập trong danh sách mẫu.";
        });
        queryField.setPromptText(page == Page.SEARCH ? "Tìm theo tên hoặc tên đăng nhập" : "Lọc theo tên");
        refresh();
    }
    private void refresh() {
        String term = queryField.getText() == null ? "" : queryField.getText().strip().toLowerCase(Locale.ROOT);
        List<Person> source = switch (page) { case FRIENDS -> friends; case REQUESTS -> requests; case SEARCH -> searchResults; };
        StatusFilter status = statusFilter.getValue();
        displayed.setAll(source.stream().filter(person -> page != Page.FRIENDS || status == null || status == StatusFilter.ALL
                || (status == StatusFilter.ONLINE && person.online()) || (status == StatusFilter.OFFLINE && !person.online()))
            .filter(person -> person.name().toLowerCase(Locale.ROOT).contains(term) || (page == Page.SEARCH && person.id().toLowerCase(Locale.ROOT).contains(term))).toList());
        String emptyText = term.isEmpty() ? switch (page) {
            case FRIENDS -> status == StatusFilter.ONLINE ? "Không có bạn bè mẫu đang trực tuyến."
                : status == StatusFilter.OFFLINE ? "Không có bạn bè mẫu đang ngoại tuyến." : "Chưa có bạn bè mẫu.";
            case REQUESTS -> "Không có lời mời mẫu."; case SEARCH -> "Không có người dùng mẫu.";
        } : "Không tìm thấy kết quả phù hợp.";
        peopleList.setPlaceholder(new Label(emptyText));
        peopleList.refresh();
    }
    private Button button(String title, Runnable action, boolean danger) {
        Button button = new Button(title); button.getStyleClass().add("social-action");
        if (danger) button.getStyleClass().add("social-danger");
        button.setOnAction(event -> action.run()); return button;
    }
    private void notice(String message) { feedbackLabel.setText(message + " · Minh họa, chưa kết nối ứng dụng."); }
    private void confirm(String message, Runnable action) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message + "\nThay đổi chỉ áp dụng trong bản xem trước.", ButtonType.CANCEL, ButtonType.OK);
        alert.setTitle("Xác nhận · Minh họa"); alert.setHeaderText(null);
        if (peopleList.getScene() != null && peopleList.getScene().getWindow() != null) alert.initOwner(peopleList.getScene().getWindow());
        if (com.group14.common.ui.AppDialogs.prepare(alert, peopleList.getScene().getWindow()).showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) { action.run(); refresh(); }
    }
    private class PersonCell extends ListCell<Person> {
        @Override protected void updateItem(Person person, boolean empty) {
            super.updateItem(person, empty);
            if (empty || person == null) { setGraphic(null); setText(null); return; }
            Label avatar = new Label(person.name().substring(0, 1).toUpperCase(Locale.ROOT)); avatar.getStyleClass().addAll("avatar", "list-avatar");
            Label name = new Label(person.name()); name.getStyleClass().add("social-name");
            Label sub = new Label("@" + person.id() + " · " + (person.online() ? "Trực tuyến" : "Ngoại tuyến")); sub.getStyleClass().add("social-muted");
            VBox info = new VBox(4, name, sub); HBox.setHgrow(info, Priority.ALWAYS); info.setMinWidth(100);
            HBox actions = new HBox(6); actions.setAlignment(Pos.CENTER_RIGHT);
            if (page == Page.REQUESTS) {
                actions.getChildren().addAll(button("Đồng ý", () -> { requests.remove(person); friends.add(person); feedbackLabel.setText("Đã đồng ý lời mời mẫu."); refresh(); }, false),
                    button("Từ chối", () -> { requests.remove(person); feedbackLabel.setText("Đã từ chối lời mời mẫu."); refresh(); }, false));
            } else {
                if (page == Page.SEARCH) {
                    Button request = button(sentRequests.contains(person.id()) ? "Đã gửi lời mời" : "Kết bạn", () -> { sentRequests.add(person.id()); feedbackLabel.setText("Đã gửi lời mời mẫu; không gửi yêu cầu thật."); refresh(); }, false);
                    request.setDisable(sentRequests.contains(person.id())); actions.getChildren().add(request);
                }
                actions.getChildren().addAll(button("Chat", () -> { if(chat!=null) chat.accept(person.id(),person.name()); else notice("Mở chat với " + person.name()); }, false), button("Tạo nhóm", () -> { if(createGroup!=null) createGroup.accept(person.id(),person.name()); else notice("Tạo nhóm với " + person.name()); }, false));
                if (page != Page.SEARCH) {
                    MenuItem unfriend = new MenuItem("Hủy kết bạn");
                    unfriend.setOnAction(e -> confirm("Hủy kết bạn với " + person.name() + "?", () -> { friends.remove(person); feedbackLabel.setText("Đã hủy kết bạn mẫu."); }));
                    MenuItem block = new MenuItem("Chặn");
                    block.setOnAction(e -> confirm("Chặn " + person.name() + "?", () -> { friends.remove(person); feedbackLabel.setText("Đã chặn tài khoản mẫu; chưa áp dụng quy tắc chặn thật."); }));
                    MenuButton more = new MenuButton("Khác", null, unfriend, block); more.getStyleClass().add("social-action"); actions.getChildren().add(more);
                }
            }
            HBox row = new HBox(12, avatar, info, actions); row.setAlignment(Pos.CENTER_LEFT);
            setText(null); setGraphic(row);
        }
    }
}
