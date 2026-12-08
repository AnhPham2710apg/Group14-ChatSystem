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
    private void send(Stage s,String text){input(s).setText(text);button(s,"#sendMessage").fire();}
    private boolean has(Stage s,String text){return messages(s).getItems().stream().anyMatch(m->text.equals(m.content()));}
    private static JsonObject login(String name){var p=new JsonObject();p.addProperty("username",name);p.addProperty("password",PASSWORD);return p;}
    private void snapshot(Stage s)throws Exception{var image=root(s).snapshot(null,null);var out=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,image.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(out,"png",new java.io.File("target/group-send-ui.png"));}
    @Override public void start(Stage first){Platform.runLater(()->{
        try{
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);var ids=new ArrayList<Integer>();
            for(String name:List.of("owner","member","third"))ids.add(reg.register(new RegistrationRequest("groupui."+name,PASSWORD,"Group UI "+name,"groupui."+name+"@example.test","",null,"OTHER")));
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No mail");},p->{throw new AssertionError("No provider");}),ChatServer.Settings.fromConfig());server.start();
            AccountClient.Connector connector=callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,15000,60000,64,64);
            owner=new AccountClient(Platform::runLater,s->{},connector);await(owner.request("AUTH.LOGIN",login("groupui.owner")));var groups=new GroupClient(owner);var group=await(groups.createGroup("Three users GROUP",List.of(ids.get(1),ids.get(2))));long id=Long.parseLong(group.conversationId());
            int i=0;for(String name:List.of("owner","member","third")){var stage=i++==0?first:new Stage();var app=new UserApp(connector);apps.add(app);app.start(stage);windows.add(stage);((TextField)root(stage).lookup("#username")).setText("groupui."+name);((TextField)root(stage).lookup("#password")).setText(PASSWORD);root(stage).lookupAll(".button").stream().filter(n->n instanceof Button b&&b.getText().equals("Đăng nhập")).map(n->(Button)n).findFirst().orElseThrow().fire();waitFor(()->stage.getScene().getRoot().lookup("#liveDirectChat")!=null);waitFor(()->conversations(stage).getItems().stream().anyMatch(c->c.id()==id));choose(stage,id);}
            Stage a=windows.get(0),b=windows.get(1),c=windows.get(2);waitFor(()->!button(a,"#sendMessage").isDisabled()||((LiveDirectPane)root(a).lookup("#liveDirectChat")).conversation()==id);
            input(a).setText("first UI GROUP");waitFor(()->!button(a,"#sendMessage").isDisabled());button(a,"#sendMessage").fire();waitFor(()->has(a,"first UI GROUP")&&has(b,"first UI GROUP")&&has(c,"first UI GROUP"));
            send(b,"member reply GROUP");waitFor(()->has(a,"member reply GROUP")&&has(c,"member reply GROUP"));check(button(a,"#reportSpam").isDisabled(),"Spam action is disabled for GROUP");
            input(b).setText("member draft kept after kick");await(groups.removeMember(group.groupId(),ids.get(1)));waitFor(()->button(b,"#sendMessage").isDisabled()&&messages(b).getItems().isEmpty());check(input(b).getText().equals("member draft kept after kick"),"Removal preserves own draft while detaching unauthorized live content");
            send(a,"while member absent");waitFor(()->has(c,"while member absent"));check(!has(b,"while member absent"),"Removed client does not display new message");
            await(groups.addMembers(group.groupId(),List.of(ids.get(1))));waitFor(()->!button(b,"#sendMessage").isDisabled()&&has(b,"first UI GROUP"));check(!has(b,"while member absent"),"Rejoin UI shows old authorized history and hides absent interval");send(b,"member returned");waitFor(()->has(a,"member returned")&&has(c,"member returned"));
            snapshot(a);
            var encrypted=await(groups.createGroup("Encrypted guard fixture",List.of(ids.get(1))));long encryptedId=Long.parseLong(encrypted.conversationId());
            var previous = new ChatClient(owner);
            await(previous.send(encryptedId, UUID.randomUUID(), "visible before mode change"));
            try(var connection=db.openConnection();var statement=connection.prepareStatement("UPDATE chat_groups SET is_encrypted=true WHERE group_id=?")){statement.setInt(1,encrypted.groupId());statement.executeUpdate();}
            waitFor(()->conversations(a).getItems().stream().anyMatch(v->v.id()==encryptedId));choose(a,encryptedId);input(a).setText("must never send plaintext");waitFor(()->root(a).lookup("#chatNotice") instanceof Label label&&label.getText().contains("Nhóm mã hóa"));
            waitFor(()->has(a,"visible before mode change"));
            check(button(a,"#sendMessage").isDisabled()&&input(a).getText().equals("must never send plaintext"),"Encrypted group blocks sending without dropping its draft or authorized history");
            System.out.println("PASS GroupSendUiCheck: "+checks+" (three UserApp windows, regular GROUP send/events, rejoin intervals, encrypted guard)");
        }catch(Throwable e){e.printStackTrace();System.exit(1);}finally{apps.forEach(UserApp::stop);if(owner!=null)owner.close();if(server!=null)server.close();windows.forEach(Stage::close);Platform.exit();}
    });}
    private static JsonObject encryptedPayload(int member){var p=new JsonObject();p.addProperty("name","Encrypted guard");var ids=new com.google.gson.JsonArray();ids.add(member);p.add("memberUserIds",ids);p.addProperty("encrypted",true);return p;}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(180000);System.err.println("FAIL GROUP UI watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
