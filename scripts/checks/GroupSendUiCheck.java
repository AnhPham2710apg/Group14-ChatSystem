import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import com.google.gson.JsonObject;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Three UserApp windows use real GROUP send; member removal/rejoin updates chat permissions and history. */
public final class GroupSendUiCheck extends Application {
    private static final String PASSWORD="GroupUi!2026";private int checks;
    private final List<Stage> windows=new ArrayList<>();private final List<UserApp> apps=new ArrayList<>();private ChatServer server;private AccountClient owner;private JdbcDatabase db;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private void waitFor(BooleanSupplier predicate){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),"GROUP UI condition reached");windows.forEach(this::root);}
    private <T>T await(CompletableFuture<T> f){waitFor(f::isDone);return f.join();}
    private Parent root(Stage s){var r=s.getScene().getRoot();r.applyCss();r.layout();return r;}
    private Button button(Stage s,String id){return (Button)root(s).lookup(id);}
    @SuppressWarnings("unchecked")private ListView<ChatClient.Conversation> conversations(Stage s){return (ListView<ChatClient.Conversation>)root(s).lookup("#liveConversations");}
    @SuppressWarnings("unchecked")private ListView<ChatClient.Message> messages(Stage s){return (ListView<ChatClient.Message>)root(s).lookup("#liveMessages");}
    private TextField input(Stage s){return (TextField)root(s).lookup("#messageInput");}
    private void choose(Stage s,long id){var c=conversations(s).getItems().stream().filter(v->v.id()==id).findFirst().orElseThrow();conversations(s).getSelectionModel().select(c);}
    private void send(Stage s,String text){
        input(s).setText(text);
        if(button(s,"#sendMessage").isDisabled())System.out.println("GROUP UI: waiting for send permission refresh before clicking: "+text);
        waitFor(()->!button(s,"#sendMessage").isDisabled());
        button(s,"#sendMessage").fire();
    }
    private boolean has(Stage s,String text){return messages(s).getItems().stream().anyMatch(m->text.equals(m.content()));}
    private Label keyStatus(Stage stage){return (Label)root(stage).lookup("#groupKeyStatus");}
    private DialogPane dialog(Stage owner, String selector) {
        return Window.getWindows().stream().filter(window -> window instanceof Stage stage && stage.getOwner() == owner)
                .map(Window::getScene).filter(Objects::nonNull).map(Scene::getRoot)
                .filter(view -> view instanceof DialogPane && view.lookup(selector) != null)
                .map(DialogPane.class::cast).findFirst().orElse(null);
    }
    private void dialogButton(DialogPane dialog, String caption) {
        dialog.getButtonTypes().stream().map(dialog::lookupButton).filter(node -> node instanceof Button button
                && caption.equals(button.getText())).map(Button.class::cast).findFirst().orElseThrow().fire();
    }
    private String openDevice(Stage stage) {
        waitFor(() -> button(stage,"#openDeviceKeys").isVisible() && !button(stage,"#openDeviceKeys").isDisabled());
        button(stage,"#openDeviceKeys").fire();
        waitFor(() -> dialog(stage,"#deviceStorePassword") != null);
        var unlock = dialog(stage,"#deviceStorePassword");
        ((PasswordField)unlock.lookup("#deviceStorePassword")).setText(PASSWORD+"-fixture");
        dialogButton(unlock,"Mở khóa");
        waitFor(() -> button(stage,"#openDeviceKeys").getText().equals("Dấu vân tay thiết bị")
                && !button(stage,"#openDeviceKeys").isDisabled());
        button(stage,"#openDeviceKeys").fire();
        waitFor(() -> dialog(stage,"#localDeviceFingerprint") != null);
        var own = dialog(stage,"#localDeviceFingerprint");
        String fingerprint = ((TextField)own.lookup("#localDeviceFingerprint")).getText();
        dialogButton(own,"Đóng");
        return fingerprint;
    }
    private void verifyPeer(Stage stage, String fingerprint, boolean rejectFirst) {
        waitFor(() -> !button(stage,"#verifyGroupDevice").isDisabled());
        button(stage,"#verifyGroupDevice").fire();
        waitFor(() -> dialog(stage,"#verifyGroupDeviceFingerprint") != null);
        var peer = dialog(stage,"#verifyGroupDeviceFingerprint");
        var input = (TextField)peer.lookup("#verifyGroupDeviceFingerprint");
        if (rejectFirst) {
            input.setText(Base64.getEncoder().encodeToString(new byte[32]));
            dialogButton(peer,"Xác minh");
            check(dialog(stage,"#verifyGroupDeviceFingerprint") != null,"Incorrect fingerprint is rejected");
        }
        input.setText(fingerprint);
        dialogButton(peer,"Xác minh");
        waitFor(() -> dialog(stage,"#verifyGroupDeviceFingerprint") == null);
    }
    private boolean rendered(Stage stage, String value) {
        return root(stage).lookupAll(".label").stream().anyMatch(node -> node instanceof Label label
                && value.equals(label.getText())
                && (label.getStyleClass().contains("bubble-received") || label.getStyleClass().contains("bubble-sent")));
    }
    private void openUser(Stage stage,String user,String password,AccountClient.Connector connector){
        var app=new UserApp(connector);
        apps.add(app);
        app.start(stage);
        windows.add(stage);
        ((TextField)root(stage).lookup("#username")).setText(user);
        ((TextField)root(stage).lookup("#password")).setText(password);
        root(stage).lookupAll(".button").stream().filter(n->n instanceof Button b&&b.getText().equals("Đăng nhập"))
                .map(n->(Button)n).findFirst().orElseThrow().fire();
        waitFor(()->root(stage).lookup("#liveDirectChat")!=null);
    }
    private static JsonObject login(String name){var p=new JsonObject();p.addProperty("username",name);p.addProperty("password",PASSWORD);return p;}
    private void snapshot(Stage stage, String filename) throws Exception {
        var image = root(stage).snapshot(null, null);
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        var pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, javafx.scene.image.PixelFormat.getIntArgbInstance(),
                pixels, 0, width);
        var output = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        output.setRGB(0, 0, width, height, pixels, 0, width);
        javax.imageio.ImageIO.write(output, "png", new java.io.File("target", filename));
    }
    @Override public void start(Stage first){Platform.runLater(()->{
        try{
            System.setProperty("group14.device.home",java.nio.file.Files.createTempDirectory(
                    java.nio.file.Path.of("target"),"group-ui-device-").toAbsolutePath().toString());
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);var ids=new ArrayList<Integer>();
            for(String name:List.of("owner","member","third"))ids.add(reg.register(new RegistrationRequest("groupui."+name,PASSWORD,"Group UI "+name,"groupui."+name+"@example.test","",null,"OTHER")));
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No mail");},p->{throw new AssertionError("No provider");}),ChatServer.Settings.fromConfig());server.start();
            AccountClient.Connector connector=callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,15000,60000,64,64);
            owner=new AccountClient(Platform::runLater,s->{},connector);await(owner.request("AUTH.LOGIN",login("groupui.owner")));var groups=new GroupClient(owner);var group=await(groups.createGroup("Three users GROUP",List.of(ids.get(1),ids.get(2))));long id=Long.parseLong(group.conversationId());
            int i=0;for(String name:List.of("owner","member","third")){var stage=i++==0?first:new Stage();openUser(stage,"groupui."+name,PASSWORD,connector);waitFor(()->conversations(stage).getItems().stream().anyMatch(c->c.id()==id));choose(stage,id);}
            Stage a=windows.get(0),b=windows.get(1),c=windows.get(2);waitFor(()->!button(a,"#sendMessage").isDisabled()||((LiveDirectPane)root(a).lookup("#liveDirectChat")).conversation()==id);
            input(a).setText("first UI GROUP");waitFor(()->!button(a,"#sendMessage").isDisabled());button(a,"#sendMessage").fire();waitFor(()->has(a,"first UI GROUP")&&has(b,"first UI GROUP")&&has(c,"first UI GROUP"));
            send(b,"member reply GROUP");waitFor(()->has(a,"member reply GROUP")&&has(c,"member reply GROUP"));check(button(a,"#reportSpam").isDisabled(),"Spam action is disabled for GROUP");
            input(b).setText("member draft kept after kick");await(groups.removeMember(group.groupId(),ids.get(1)));waitFor(()->button(b,"#sendMessage").isDisabled()&&messages(b).getItems().isEmpty());check(input(b).getText().equals("member draft kept after kick"),"Removal preserves own draft while detaching unauthorized live content");
            send(a,"while member absent");waitFor(()->has(c,"while member absent"));check(!has(b,"while member absent"),"Removed client does not display new message");
            await(groups.addMembers(group.groupId(),List.of(ids.get(1))));waitFor(()->!button(b,"#sendMessage").isDisabled()&&has(b,"first UI GROUP"));check(!has(b,"while member absent"),"Rejoin UI shows old authorized history and hides absent interval");send(b,"member returned");waitFor(()->has(a,"member returned")&&has(c,"member returned"));
            snapshot(a, "group-send-ui.png");
            var encrypted=await(groups.createGroup("Encrypted guard fixture",List.of(ids.get(1))));long encryptedId=Long.parseLong(encrypted.conversationId());
            var previous = new ChatClient(owner);
            await(previous.send(encryptedId, UUID.randomUUID(), "visible before mode change"));
            try(var connection=db.openConnection();var statement=connection.prepareStatement("UPDATE chat_groups SET is_encrypted=true WHERE group_id=?")){statement.setInt(1,encrypted.groupId());statement.executeUpdate();}
            waitFor(()->conversations(a).getItems().stream().anyMatch(v->v.id()==encryptedId));choose(a,encryptedId);input(a).setText("must never send plaintext");waitFor(()->keyStatus(a).isVisible()&&keyStatus(a).getText().contains("thiết bị này"));
            waitFor(()->has(a,"visible before mode change"));
            check(button(a,"#sendMessage").isDisabled()&&input(a).getText().equals("must never send plaintext"),"Encrypted group blocks sending without dropping its draft or authorized history");
            button(a,"#refreshChat").fire();
            waitFor(()->keyStatus(a).isVisible()&&keyStatus(a).getText().contains("thiết bị này"));
            check(has(a,"visible before mode change")&&input(a).getText().equals("must never send plaintext"),"Permission reload leaves history and draft available");
            choose(a,id);
            waitFor(()->!keyStatus(a).isVisible()&&has(a,"first UI GROUP"));
            check(!input(a).getText().equals("must never send plaintext"),"Encrypted draft stays scoped to its conversation");
            choose(a,encryptedId);
            waitFor(()->keyStatus(a).isVisible()&&input(a).getText().equals("must never send plaintext"));
            button(b,"#refreshChat").fire();
            waitFor(()->conversations(b).getItems().stream().anyMatch(v->v.id()==encryptedId));
            choose(b,encryptedId);
            waitFor(()->keyStatus(b).isVisible()&&keyStatus(b).getText().contains("chủ nhóm cấp khóa"));
            check(button(b,"#sendMessage").isDisabled(),"Member without a key cannot send");

            String ownerFingerprint = openDevice(a);
            String memberFingerprint = openDevice(b);
            verifyPeer(a,memberFingerprint,true);
            verifyPeer(b,ownerFingerprint,false);
            waitFor(() -> !button(a,"#publishGroupKey").isDisabled());
            button(a,"#publishGroupKey").fire();
            waitFor(() -> keyStatus(a).getText().contains("Đã nhận khóa") && keyStatus(b).getText().contains("Đã nhận khóa"));
            String encryptedText = "Tin nhóm mã hóa 🔑";
            send(a,encryptedText);
            waitFor(() -> messages(a).getItems().stream().anyMatch(m -> m.encryptedContent()!=null)
                    && messages(b).getItems().stream().anyMatch(m -> m.encryptedContent()!=null));
            waitFor(() -> rendered(a,encryptedText) && rendered(b,encryptedText));
            check(messages(b).getItems().stream().anyMatch(m -> m.encrypted() && m.content()==null && m.encryptedContent()!=null),
                    "Both workspaces show authenticated ciphertext while transport content stays null");
            snapshot(b,"group-keys-active.png");

            await(groups.removeMember(encrypted.groupId(),ids.get(1)));
            waitFor(() -> button(b,"#sendMessage").isDisabled() && !rendered(b,encryptedText)
                    && !button(a,"#publishGroupKey").isDisabled());
            button(a,"#publishGroupKey").fire();
            waitFor(() -> keyStatus(a).getText().contains("Đã nhận khóa"));
            send(a,"Tin được gửi khi thành viên vắng mặt");
            waitFor(() -> rendered(a,"Tin được gửi khi thành viên vắng mặt"));
            await(groups.addMembers(encrypted.groupId(),List.of(ids.get(1))));
            waitFor(() -> !button(a,"#publishGroupKey").isDisabled());
            button(a,"#publishGroupKey").fire();
            waitFor(() -> keyStatus(a).getText().contains("Đã nhận khóa") && keyStatus(b).getText().contains("Đã nhận khóa"));
            waitFor(() -> rendered(b,encryptedText));
            check(rendered(b,encryptedText) && !rendered(b,"Tin được gửi khi thành viên vắng mặt"),
                    "After rejoin the same running device can read old authorized history and never renders the gap");
            apps.remove(1).stop();
            b.close();
            windows.remove(b);
            var reopened = new Stage();
            openUser(reopened,"groupui.member",PASSWORD,connector);
            waitFor(() -> conversations(reopened).getItems().stream().anyMatch(v->v.id()==encryptedId));
            choose(reopened,encryptedId);
            check(openDevice(reopened).equals(memberFingerprint),"Reopened User app unlocks the same registered device");
            verifyPeer(reopened,ownerFingerprint,false);
            waitFor(() -> rendered(reopened,encryptedText) && keyStatus(reopened).getText().contains("Đã nhận khóa"));
            check(!rendered(reopened,"Tin được gửi khi thành viên vắng mặt"),
                    "A newly opened workspace reads previously authorized encrypted history and hides the gap");

            // Reopen the same recipient after the old signer leaves: history still needs OOB trust.
            await(groups.leaveGroup(encrypted.groupId(),ids.get(1)));
            apps.removeLast().stop();
            reopened.close(); windows.remove(reopened);
            var recovered = new Stage();
            openUser(recovered,"groupui.member",PASSWORD,connector);
            waitFor(() -> conversations(recovered).getItems().stream().anyMatch(v -> v.id()==encryptedId));
            choose(recovered,encryptedId);
            check(openDevice(recovered).equals(memberFingerprint),"Creator-left recovery keeps the same active recipient device");
            waitFor(() -> keyStatus(recovered).getText().contains("xác minh"));
            check(!rendered(recovered,encryptedText),"Historical envelopes do not auto-trust the departed signer");
            try (var historySession = new AccountClient(Platform::runLater, warning -> {}, connector)) {
                await(historySession.request("AUTH.LOGIN",login("groupui.member")));
                var historical = await(new KeyClient(historySession).mine(encrypted.groupId()));
                check(historical.stream().anyMatch(item -> item.sender().userId()==ids.get(0)),
                        "MINE supplies the historical signer only with an authorized envelope");
            }
            verifyPeer(recovered,ownerFingerprint,true);
            waitFor(() -> rendered(recovered,encryptedText));
            check(!rendered(recovered,"Tin được gửi khi thành viên vắng mặt"),
                    "Historical signer verification does not reveal the rejoin gap");
            check(button(recovered,"#sendMessage").isDisabled(),"A retired key does not enable sending before new-owner rotation");
            waitFor(() -> !button(recovered,"#publishGroupKey").isDisabled());
            button(recovered,"#publishGroupKey").fire();
            waitFor(() -> keyStatus(recovered).getText().contains("Đã nhận khóa"));
            send(recovered,"Tin sau khi người cấp khóa cũ rời nhóm");
            waitFor(() -> rendered(recovered,"Tin sau khi người cấp khóa cũ rời nhóm"));
            snapshot(recovered,"group-history-creator-left-recovered.png");

            try (var memberSession = new AccountClient(Platform::runLater, warning -> {}, connector)) {
                await(memberSession.request("AUTH.LOGIN",login("groupui.member")));
                var memberKeys = new KeyClient(memberSession);
                var device = await(memberKeys.list(List.of(ids.get(1)))).getFirst();
                await(memberKeys.revoke(device.deviceId()));
            }
            input(recovered).setText("Bản nháp sau khi thu hồi thiết bị");
            button(recovered,"#refreshChat").fire();
            waitFor(() -> keyStatus(recovered).getText().contains("chưa có khóa khả dụng"));
            check(button(recovered,"#sendMessage").isDisabled() && input(recovered).getText().contains("thu hồi"),
                    "Refreshing after device revocation disables encrypted send and preserves the draft");

            var demo=new Stage();
            openUser(demo,"khoa.demo","DemoV1!2026",connector);
            waitFor(()->conversations(demo).getItems().stream().anyMatch(v->"Encrypted demo".equals(v.title())));
            long legacy=conversations(demo).getItems().stream().filter(v->"Encrypted demo".equals(v.title()))
                    .findFirst().orElseThrow().id();
            choose(demo,legacy);
            waitFor(()->messages(demo).getItems().stream().anyMatch(ChatClient.Message::encrypted));
            waitFor(()->!root(demo).lookupAll(".encrypted-message-placeholder").isEmpty());
            check(messages(demo).getItems().stream().filter(ChatClient.Message::encrypted).allMatch(m->m.content()==null),
                    "V1 encrypted rows render a missing-key placeholder with no plaintext");
            snapshot(demo, "group-keys-missing.png");
            double regularWidth = demo.getScene().getWidth();
            double regularHeight = demo.getScene().getHeight();
            demo.setWidth(Math.max(demo.getMinWidth(), demo.getWidth() - 100));
            demo.setHeight(Math.max(demo.getMinHeight(), demo.getHeight() - 80));
            waitFor(() -> {
                var status = keyStatus(demo);
                var bounds = status.localToScene(status.getBoundsInLocal());
                return demo.getScene().getWidth() < regularWidth && demo.getScene().getHeight() < regularHeight
                        && status.isManaged() && bounds.getMaxX() <= demo.getScene().getWidth()
                        && bounds.getMaxY() <= demo.getScene().getHeight();
            });
            snapshot(demo, "group-keys-missing-compact.png");
            System.out.println("PASS GroupSendUiCheck: "+checks+" (regular GROUP, rejoin, encrypted key status and V1 placeholder)");
        }catch(Throwable e){e.printStackTrace();System.exit(1);}finally{apps.forEach(UserApp::stop);if(owner!=null)owner.close();if(server!=null)server.close();windows.forEach(Stage::close);Platform.exit();}
    });}
    private static JsonObject encryptedPayload(int member){var p=new JsonObject();p.addProperty("name","Encrypted guard");var ids=new com.google.gson.JsonArray();ids.add(member);p.add("memberUserIds",ids);p.addProperty("encrypted",true);return p;}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(180000);System.err.println("FAIL GROUP UI watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
