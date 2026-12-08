package com.group14.user;

import com.google.gson.JsonObject;
import com.group14.admin.LiveAdminWorkspace;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.AccountHandlers;
import com.group14.server.network.ChatServer;
import com.group14.server.network.Dispatcher;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.RegistrationRequest;
import com.group14.server.services.account.RegistrationService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.services.AccountClient;
import com.group14.user.services.GroupClient;
import com.group14.user.services.GroupClient.Group;
import com.group14.user.services.GroupClient.Member;
import com.group14.user.transport.ClientTransport;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

/** Verifies that three live JavaFX clients refresh group state through TLS events. */
public final class M2UiCheck extends Application {
    private static final String PASSWORD = "M2 UI check password";
    private int checks;

    @Override public void start(Stage stage) {
        Platform.runLater(() -> {
            try {
                exercise(stage);
                System.out.println("PASS M2UiCheck: " + checks + " checks");
                Platform.exit();
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.exit(1);
            }
        });
    }

    private void exercise(Stage stage) throws Exception {
        var db = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        var registration = new RegistrationService(db);
        int ownerId = account(registration, "m2.ui.owner");
        int memberId = account(registration, "m2.ui.member");
        int otherId = account(registration, "m2.ui.other");
        int adminId = account(registration, "m2.ui.admin");
        try (var connection = db.openConnection();
             var statement = connection.prepareStatement("UPDATE public.users SET role='ADMIN' WHERE user_id=?")) {
            statement.setInt(1, adminId);
            statement.executeUpdate();
        }
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(email,password)->{throw new AssertionError("No live mail");},prompt->{throw new AssertionError("No provider");});
        var trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        var listener = TLSUtil.createSSLServerSocket(
                TLSUtil.serverContext("certs/server-keystore.p12", "group14secret"), 0);
        try (var server = new ChatServer(listener, dispatcher, new ChatServer.Settings(8, 32, 16, 100, 90000, 5000))) {
            server.start();
            AccountClient.Connector connector = callbacks -> new ClientTransport(
                    TLSUtil.connect(trust, "localhost", server.port(), 5000), callbacks, 10000, 30000, 32, 64);
            try (var owner = new AccountClient(Platform::runLater, message -> {}, connector);
                 var member = new AccountClient(Platform::runLater, message -> {}, connector);
                 var admin = new LiveAdminWorkspace(connector)) {
                login(owner, "m2.ui.owner");
                login(member, "m2.ui.member");
                var actions = new GroupClient(owner);
                int groupId = actions.createGroup("M2 UI original", List.of(memberId, otherId))
                        .get(10, TimeUnit.SECONDS).groupId();
                try (var ownerPane = new LiveGroupPane(owner, ownerId);
                     var memberPane = new LiveGroupPane(member, memberId)) {
                    var scene = new Scene(ownerPane, 1060, 650);
                    scene.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
                    stage.setScene(scene);stage.show();
                    var memberStage=new Stage();var memberScene=new Scene(memberPane,1060,650);memberScene.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());memberStage.setScene(memberScene);memberStage.show();
                    var adminStage=new Stage();adminStage.setScene(new Scene(admin,1100,680));adminStage.show();admin.applyCss();admin.layout();
                    var fields = admin.lookupAll(".text-field").stream()
                            .filter(TextField.class::isInstance).map(TextField.class::cast).toList();
                    fields.stream().filter(field -> !(field instanceof PasswordField)).findFirst().orElseThrow()
                            .setText("m2.ui.admin");
                    fields.stream().filter(PasswordField.class::isInstance).findFirst().orElseThrow().setText(PASSWORD);
                    button(admin, "Đăng nhập").fire();
                    await(() -> button(admin, "Nhóm chat") != null, "administrator login");
                    await(()->!table(admin,"#adminUsersTable").getItems().isEmpty(),"live Admin users load");
                    ((TextField)admin.lookup("#adminUserQuery")).setText("m2.ui.member");button(admin,"Tải / lọc").fire();
                    await(()->table(admin,"#adminUsersTable").getItems().size()==1&&table(admin,"#adminUsersTable").getItems().getFirst().get("userId").getAsInt()==memberId,"Admin filter reads real user from server");
                    snapshot(admin,"admin-users-unified.png");
                    ((TextField)admin.lookup("#adminUserQuery")).clear();button(admin,"Tải / lọc").fire();
                    await(()->table(admin,"#adminUsersTable").getItems().size()>=4,"Admin clearing filter restores users");
                    button(admin,"Lịch sử đăng nhập").fire();await(()->table(admin,"#adminUsersTable").getItems().stream().anyMatch(row->row.has("loginId")),"Admin login audit still loads");
                    button(admin,"Thống kê bạn bè").fire();await(()->table(admin,"#adminUsersTable").getItems().stream().anyMatch(row->row.has("friendsWithTwoHops")),"Admin friend statistics still load");
                    button(admin,"Biểu đồ đăng ký").fire();await(()->admin.lookup(".bar-chart") instanceof BarChart<?,?> chart&&!chart.getData().isEmpty()&&chart.getData().getFirst().getData().size()==12,"Admin registration chart keeps all twelve months");
                    var registrationChart=(BarChart<?,?>)admin.lookup(".bar-chart");
                    check("Tháng".equals(registrationChart.getXAxis().getLabel())&&"Số tài khoản".equals(registrationChart.getYAxis().getLabel()),"Live registration chart identifies both axes");
                    snapshot(admin,"admin-chart-unified.png");
                    button(admin, "Nhóm chat").fire();

                    await(() -> groupIn(ownerPane, groupId) && groupIn(memberPane, groupId)
                            && adminGroup(admin, groupId) != null, "three windows load the group");
                    selectGroup(ownerPane, groupId);
                    selectGroup(memberPane, groupId);
                    table(admin, "#adminM2Rows").getSelectionModel().select(adminGroup(admin, groupId));
                    await(() -> memberIn(memberPane, otherId, "MEMBER") && adminRole(admin, memberId, "MEMBER"),
                            "client and administrator load roster");
                    selectMember(memberPane, otherId);
                    check(button(memberPane, "Loại thành viên").isDisabled(), "member cannot remove another member");

                    actions.renameGroup(groupId, "M2 UI renamed").get(10, TimeUnit.SECONDS);
                    await(() -> title(ownerPane).startsWith("M2 UI renamed") && title(memberPane).startsWith("M2 UI renamed")
                            && adminGroup(admin, groupId) != null
                            && adminGroup(admin, groupId).get("name").getAsString().equals("M2 UI renamed"),
                            "commit refreshes the name on all three windows");
                    actions.setRole(groupId, memberId, "ADMIN").get(10, TimeUnit.SECONDS);
                    await(() -> memberIn(memberPane, memberId, "ADMIN") && adminRole(admin, memberId, "ADMIN"),
                            "both views refresh a committed role promotion");
                    selectMember(memberPane, otherId);
                    check(!button(memberPane, "Loại thành viên").isDisabled(), "group admin can remove a member");

                    actions.removeMember(groupId, memberId).get(10, TimeUnit.SECONDS);
                    await(() -> !groupIn(memberPane, groupId) && button(memberPane, "Loại thành viên").isDisabled(),
                            "removed member loses group controls");

                    button(admin, "Biểu đồ hoạt động").fire();
                    await(() -> admin.lookup(".bar-chart") instanceof BarChart<?, ?> chart
                            && !chart.getData().isEmpty() && chart.getData().getFirst().getData().size() == 12,
                            "activity chart includes 12 months");
                    button(admin, "Báo cáo spam").fire();
                    check(table(admin, "#adminM2Rows") != null, "administrator opens the report table");
                    reportFromConversation(owner, member, ownerId, memberStage, admin);
                }
            }
        }
    }

    private void reportFromConversation(AccountClient owner, AccountClient peer, int ownerId,
            Stage content, Parent admin) throws Exception {
        var open = new JsonObject();
        open.addProperty("targetUserId", ownerId);
        String conversation = peer.request("CONVERSATIONS.OPEN_DIRECT", open).get(10, TimeUnit.SECONDS)
                .get("conversationId").getAsString();
        var message = new JsonObject();
        message.addProperty("conversationId", conversation);
        message.addProperty("clientMessageId", java.util.UUID.randomUUID().toString());
        message.addProperty("content", "B07 live UI check");
        peer.request("MESSAGES.SEND", message).get(10, TimeUnit.SECONDS);
        try (var chat = new LiveDirectPane(new com.group14.user.services.ChatClient(owner),ownerId,(id,encrypted)->{},LiveDirectPane.Drafts.empty())) {
            chat.connectSpam(new com.group14.user.services.SpamClient(owner));
            content.setScene(new Scene(chat,1060,650));chat.applyCss();chat.layout();
            var available = M2UiCheck.<com.group14.user.services.ChatClient.Conversation>list(chat, "#liveConversations");
            await(() -> available.getItems().stream().anyMatch(row -> row.id()==Long.parseLong(conversation)),
                    "live chat lists the received DIRECT conversation");
            available.getItems().stream().filter(row -> row.id()==Long.parseLong(conversation)).findFirst()
                    .ifPresent(available.getSelectionModel()::select);
            await(() -> !M2UiCheck.<com.group14.user.services.ChatClient.Message>list(chat, "#liveMessages").getItems().isEmpty(),
                    "received DIRECT message appears in the live chat");
            await(()->!button(chat,"Báo cáo spam").isDisabled(),"report uses real peer metadata");
            button(chat,"Báo cáo spam").fire();
            await(()->Window.getWindows().stream().anyMatch(w->w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane d&&"spamReportDialog".equals(d.getId())),"report dialog opened");
            var dialog=Window.getWindows().stream().filter(w->w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane d&&"spamReportDialog".equals(d.getId())).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElseThrow();
            button(dialog,"Gửi báo cáo").fire();
            await(() -> chat.lookupAll(".label").stream().filter(Label.class::isInstance).map(Label.class::cast)
                    .anyMatch(label -> label.getText().startsWith("Đã gửi báo cáo")), "report submitted from live chat");
            button(admin, "Áp dụng").fire();
            await(() -> table(admin, "#adminM2Rows").getItems().stream().anyMatch(row ->
                    row.get("reportedUsername").getAsString().equals("m2.ui.member")), "admin sees the real report");
        }
    }

    private static int account(RegistrationService registration, String name) throws Exception {
        return registration.register(new RegistrationRequest(name, PASSWORD, name, name + "@example.test",
                null, null, "OTHER"));
    }

    private static void login(AccountClient client, String name) throws Exception {
        var payload = new JsonObject();
        payload.addProperty("username", name);
        payload.addProperty("password", PASSWORD);
        client.request("AUTH.LOGIN", payload).get(10, TimeUnit.SECONDS);
    }

    private static void snapshot(Parent pane,String file)throws Exception{
        pane.applyCss();pane.layout();var img=pane.snapshot(null,null);var image=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(image,"png",new java.io.File("target/"+file));
    }
    @SuppressWarnings("unchecked")
    private static <T> ListView<T> list(Parent pane, String selector) {
        return (ListView<T>) pane.lookup(selector);
    }

    @SuppressWarnings("unchecked")
    private static TableView<JsonObject> table(Parent pane, String selector) {
        return (TableView<JsonObject>) pane.lookup(selector);
    }

    private static boolean groupIn(Parent pane, int id) {
        return M2UiCheck.<Group>list(pane, "#liveGroups").getItems().stream().anyMatch(group -> group.groupId() == id);
    }

    private static void selectGroup(Parent pane, int id) {
        var groups = M2UiCheck.<Group>list(pane, "#liveGroups");
        groups.getItems().stream().filter(group -> group.groupId() == id).findFirst()
                .ifPresent(groups.getSelectionModel()::select);
    }

    private static boolean memberIn(Parent pane, int id, String role) {
        return M2UiCheck.<Member>list(pane, "#liveGroupMembers").getItems().stream()
                .anyMatch(member -> member.userId() == id && member.role().equals(role));
    }

    private static void selectMember(Parent pane, int id) {
        var members = M2UiCheck.<Member>list(pane, "#liveGroupMembers");
        members.getItems().stream().filter(member -> member.userId() == id).findFirst()
                .ifPresent(members.getSelectionModel()::select);
    }

    private static JsonObject adminGroup(Parent pane, int id) {
        var rows = table(pane, "#adminM2Rows");
        return rows == null ? null : rows.getItems().stream()
                .filter(row -> row.get("groupId").getAsInt() == id).findFirst().orElse(null);
    }

    private static boolean adminRole(Parent pane, int id, String role) {
        var rows = table(pane, "#adminGroupMembers");
        return rows != null && rows.getItems().stream().anyMatch(row -> row.get("userId").getAsInt() == id
                && role.equals(row.get("role").getAsString()));
    }

    private static String title(Parent pane) {
        return ((Label) pane.lookup("#liveGroupTitle")).getText();
    }

    private static Button button(Parent pane, String text) {
        return pane.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> text.equals(button.getText())).findFirst().orElse(null);
    }

    private void await(BooleanSupplier ready, String description) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        while (!ready.getAsBoolean() && System.nanoTime() < deadline) {
            var key = new Object();
            var pause = new PauseTransition(Duration.millis(40));
            pause.setOnFinished(event -> Platform.exitNestedEventLoop(key, null));
            pause.play();
            Platform.enterNestedEventLoop(key);
        }
        check(ready.getAsBoolean(), description);
    }

    private void check(boolean valid, String description) {
        if (!valid) {
            throw new AssertionError(description);
        }
        checks++;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
