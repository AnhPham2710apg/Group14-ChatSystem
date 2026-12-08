package com.group14.user;

import com.group14.user.services.SocialClient;
import com.group14.user.services.SocialClient.*;
import javafx.application.Platform;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.function.Consumer;

/** Live social directory. A request revision protects page/query/session changes and pagination. */
public final class SocialPane extends VBox implements AutoCloseable {
    private final SocialClient client;
    private final Consumer<Person> openChat;
    private final Consumer<Person> createGroup;
    private final ComboBox<Directory> directory = new ComboBox<>();
    private final TextField query = new TextField();
    private final CheckBox online = new CheckBox("Chỉ bạn trực tuyến");
    private final ListView<Person> people = new ListView<>();
    private final Label feedback = new Label();
    private final Button more = new Button("Tải thêm");
    private final PauseTransition debounce = new PauseTransition(Duration.millis(250));
    private AutoCloseable subscription;
    private long revision;
    private boolean closed, mutating;
    private String cursor;
    private Alert confirmation;

    public SocialPane(SocialClient client, Consumer<Person> openChat) {
        this(client,openChat,null);
    }
    public SocialPane(SocialClient client, Consumer<Person> openChat, Consumer<Person> createGroup) {
        super(12); this.client = client; this.openChat = openChat;this.createGroup=createGroup;
        setId("liveSocial");getStyleClass().add("live-social"); setPadding(new javafx.geometry.Insets(20));
        directory.getItems().setAll(Directory.values()); directory.setValue(Directory.FRIENDS);
        directory.setConverter(new javafx.util.StringConverter<>() {
            public String toString(Directory d) { return d == null ? "" : switch(d) {
                case FRIENDS -> "Bạn bè"; case REQUESTS -> "Lời mời"; case SEARCH -> "Tìm người"; case BLOCKS -> "Đã chặn"; }; }
            public Directory fromString(String s) { throw new UnsupportedOperationException(); }
        });
        query.setPromptText("Tên hoặc tên đăng nhập"); query.setId("socialQuery");
        people.setId("socialPeople"); people.setPlaceholder(new Label("Không có kết quả."));
        people.setCellFactory(ignored -> new PersonCell()); VBox.setVgrow(people, Priority.ALWAYS);
        Button refresh = new Button("Tải lại"); refresh.setOnAction(e -> reload());
        more.setDisable(true); more.setOnAction(e -> load(true));
        getChildren().setAll(heading(), new HBox(10, directory, refresh), query, online, people, more, feedback);
        debounce.setOnFinished(e -> load(false));
        query.textProperty().addListener((o,a,b) -> reload());
        directory.valueProperty().addListener((o,a,b) -> { online.setVisible(b == Directory.FRIENDS); online.setManaged(b == Directory.FRIENDS); reload(); });
        online.selectedProperty().addListener((o,a,b) -> reload());
        subscription = client.subscribe(() -> Platform.runLater(this::reload));
        reload();
    }
    private static Label heading(){var label=new Label("Bạn bè và lời mời");label.getStyleClass().add("application-page-title");return label;}
    public void reload() {
        if (closed) return;
        revision++; cursor = null; people.getItems().clear(); more.setDisable(true);
        debounce.playFromStart();
    }
    private void load(boolean append) {
        if (closed || append && cursor == null) return;
        long expected = ++revision; more.setDisable(true); feedback.setText("Đang tải…");
        client.list(directory.getValue(), query.getText(), online.isSelected(), append ? cursor : null)
            .whenCompleteAsync((page,error) -> {
                if (closed || expected != revision) return;
                if (error != null) { feedback.setText("Không thể tải danh sách. Chọn Tải lại để thử lại."); return; }
                if (!append) people.getItems().clear();
                people.getItems().addAll(page.items()); cursor = page.nextCursor(); more.setDisable(cursor == null);
                feedback.setText(people.getItems().size() + " người dùng");
            }, Platform::runLater);
    }
    private void change(String action, int id) {
        if (mutating || closed) return;
        mutating = true; people.setDisable(true);
        client.change(action,id).whenCompleteAsync((v,error) -> {
            if (closed) return;
            mutating = false; people.setDisable(false);
            if (error == null) reload();
            else { feedback.setText("Không thể hoàn tất thao tác. Tải lại và thử lại."); reloadAfterConflict(); }
        }, Platform::runLater);
    }
    private void reloadAfterConflict() { revision++; cursor = null; people.getItems().clear(); more.setDisable(true); }
    private Button action(String label, Runnable work) { var b = new Button(label); b.setOnAction(e -> {if(!closed&&!mutating)work.run();}); return b; }
    private void confirm(String action, int id) {
        if(closed || mutating || confirmation!=null)return;
        var alert = new Alert(Alert.AlertType.CONFIRMATION,"Xác nhận thao tác với người dùng này?",ButtonType.CANCEL,ButtonType.OK);
        alert.getDialogPane().setId("socialConsent");confirmation=alert;
        if (getScene() != null) alert.initOwner(getScene().getWindow());
        alert.setOnHidden(e->{confirmation=null;if(!closed && alert.getResult()==ButtonType.OK)change(action,id);});
        com.group14.common.ui.AppDialogs.prepare(alert,getScene()==null?null:getScene().getWindow());alert.show();
    }
    private final class PersonCell extends ListCell<Person> {
        @Override protected void updateItem(Person p, boolean empty) {
            super.updateItem(p,empty); setText(null); setGraphic(null);
            if (empty || p == null) return;
            var name = new Label(p.fullName() + " · @" + p.username()
                + ("FRIEND".equals(p.relationship()) ? (p.online() ? " · Trực tuyến" : " · Ngoại tuyến") : ""));
            var buttons = new javafx.scene.layout.FlowPane(6,6);name.setWrapText(true);name.maxWidthProperty().bind(getListView().widthProperty().subtract(100));
            if (directory.getValue() == Directory.BLOCKS) buttons.getChildren().add(action("Bỏ chặn",() -> change("BLOCKS.REMOVE",p.userId())));
            else {
                if ("PENDING_IN".equals(p.relationship()) && p.friendshipId() != null) {
                    buttons.getChildren().addAll(action("Đồng ý",() -> change("FRIEND_REQUESTS.ACCEPT",p.friendshipId())),
                        action("Từ chối",() -> change("FRIEND_REQUESTS.REJECT",p.friendshipId())));
                } else if ("FRIEND".equals(p.relationship())) buttons.getChildren().add(action("Hủy kết bạn",() -> confirm("FRIENDS.REMOVE",p.userId())));
                else if ("NONE".equals(p.relationship())) buttons.getChildren().add(action("Kết bạn",() -> change("FRIEND_REQUESTS.SEND",p.userId())));
                else buttons.getChildren().add(new Label("Đã gửi lời mời"));
                if (openChat != null) buttons.getChildren().add(action("Chat",() -> openChat.accept(p)));
                if (createGroup != null) buttons.getChildren().add(action("Tạo nhóm",() -> createGroup.accept(p)));
                buttons.getChildren().add(action("Chặn",() -> confirm("BLOCKS.ADD",p.userId())));
            }
            var avatar=new Label(p.fullName().isBlank()?"?":new String(Character.toChars(p.fullName().codePointAt(0))).toUpperCase(java.util.Locale.ROOT));avatar.getStyleClass().add("social-avatar");setGraphic(new HBox(14,avatar,new VBox(8,name,buttons)));
        }
    }
    @Override public void close() {
        closed = true; revision++; debounce.stop(); people.getItems().clear();
        if(confirmation!=null){confirmation.close();confirmation=null;}
        try { if (subscription != null) subscription.close(); } catch (Exception ignored) { }
    }
}
