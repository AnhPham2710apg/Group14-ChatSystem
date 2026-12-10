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
    private final javafx.beans.property.ObjectProperty<Directory> directory = new javafx.beans.property.SimpleObjectProperty<>(Directory.FRIENDS);
    private final java.util.Map<Directory,Button> tabs = new java.util.EnumMap<>(Directory.class);
    private final Label section = new Label();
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
        setId("liveSocial");getStyleClass().add("live-social");
        getStylesheets().add(getClass().getResource("/com/group14/user/styles/user-style.css").toExternalForm());
        var modes=new FlowPane(3,3);modes.setId("socialDirectoryTabs");modes.getStyleClass().add("social-tabs");modes.setMaxWidth(480);
        for(var mode:Directory.values()){
            var tab=new Button(switch(mode){case FRIENDS->"Bạn bè";case REQUESTS->"Lời mời";case SEARCH->"Tìm người";case BLOCKS->"Đã chặn";});
            tab.getStyleClass().add("social-tab");tab.setOnAction(e->{if(!closed)directory.setValue(mode);});tabs.put(mode,tab);modes.getChildren().add(tab);
        }
        query.setPromptText("Tên hoặc tên đăng nhập"); query.setId("socialQuery");query.getStyleClass().add("search-input");query.setMaxWidth(Double.MAX_VALUE);
        people.setId("socialPeople"); people.setPlaceholder(new Label("Không có kết quả."));
        people.setCellFactory(ignored -> new PersonCell()); VBox.setVgrow(people, Priority.ALWAYS);
        Button refresh = new Button("Tải lại"); refresh.setOnAction(e -> reload());
        more.setDisable(true); more.setOnAction(e -> load(true));
        var header=new VBox(12,heading(),modes);header.getStyleClass().add("live-social-header");
        section.getStyleClass().add("section-heading");
        var filters=new FlowPane(12,8,query,online,refresh);query.setPrefWidth(360);
        var content=new VBox(12,section,filters,people,more,feedback);content.getStyleClass().add("live-social-content");VBox.setVgrow(content,Priority.ALWAYS);
        getChildren().setAll(header,content);feedback.setWrapText(true);feedback.getStyleClass().add("muted");
        debounce.setOnFinished(e -> load(false));
        query.textProperty().addListener((o,a,b) -> reload());
        directory.addListener((o,a,b) -> { updateDirectory();reload(); });
        online.selectedProperty().addListener((o,a,b) -> reload());
        subscription = client.subscribe(() -> Platform.runLater(this::reload));
        updateDirectory();reload();
    }
    private void updateDirectory(){
        tabs.forEach((mode,button)->{button.getStyleClass().remove("social-tab-active");if(mode==directory.getValue())button.getStyleClass().add("social-tab-active");});
        online.setVisible(directory.getValue()==Directory.FRIENDS);online.setManaged(directory.getValue()==Directory.FRIENDS);
        section.setText(switch(directory.getValue()){case FRIENDS->"Danh sách bạn bè";case REQUESTS->"Lời mời kết bạn";case SEARCH->"Tìm người dùng";case BLOCKS->"Người dùng đã chặn";});
    }
    private static Label heading(){var label=new Label("Bạn bè");label.getStyleClass().add("application-page-title");return label;}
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
    private Button action(String label, Runnable work) { var b = new Button(label); if("Chat".equals(label)||"Đồng ý".equals(label)||"Kết bạn".equals(label))b.getStyleClass().add("primary"); if("Chặn".equals(label)||"Hủy kết bạn".equals(label))b.getStyleClass().add("danger-outline"); b.setOnAction(e -> {if(!closed&&!mutating)work.run();}); return b; }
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
            var name = new Label(p.fullName());name.setWrapText(true);name.getStyleClass().add("social-person-name");
            var meta=new Label("@"+p.username()+("FRIEND".equals(p.relationship())?(p.online()?" · Trực tuyến":" · Ngoại tuyến"):""));meta.setWrapText(true);meta.getStyleClass().add("muted");
            var identity=new VBox(4,name,meta);identity.setMinWidth(0);HBox.setHgrow(identity,Priority.ALWAYS);
            var buttons = new FlowPane(6,6);buttons.setPrefWrapLength(360);buttons.setMaxWidth(390);buttons.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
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
            var avatar=new Label(p.fullName().isBlank()?"?":new String(Character.toChars(p.fullName().codePointAt(0))).toUpperCase(java.util.Locale.ROOT));avatar.getStyleClass().add("social-avatar");var row=new HBox(14,avatar,identity,buttons);row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);setGraphic(row);
        }
    }
    @Override public void close() {
        closed = true; revision++; debounce.stop(); people.getItems().clear();
        if(confirmation!=null){confirmation.close();confirmation=null;}
        try { if (subscription != null) subscription.close(); } catch (Exception ignored) { }
    }
}
