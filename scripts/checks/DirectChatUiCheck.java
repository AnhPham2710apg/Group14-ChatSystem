import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.social.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.ChatClient.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Two real UserApp windows: social -> DIRECT -> send/event/history and draft/view lifecycle. */
public final class DirectChatUiCheck extends Application {
    private int checks;
    private Stage a,b;
    private UserApp appA,appB;
    private ChatServer server;
    private int aId,bId,cId;
    private static final String PASSWORD="UiDirect!2026";
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private Parent root(Stage s){var r=s.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier condition){long end=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(20);while(!condition.getAsBoolean()&&System.nanoTime()<end)pulse();check(condition.getAsBoolean(),"UI condition completed");root(a);root(b);}
    private Button button(Stage s,String text){return root(s).lookupAll(".button").stream().filter(n->n instanceof Button v&&text.equals(v.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    private void login(Stage s,String name){((TextField)root(s).lookup("#username")).setText(name);((TextField)root(s).lookup("#password")).setText(PASSWORD);button(s,"Đăng nhập").fire();waitFor(()->s.getScene().getRoot().lookup("#liveDirectChat")!=null);}
    private LiveDirectPane pane(Stage s){return (LiveDirectPane)root(s).lookup("#liveDirectChat");}
    @SuppressWarnings("unchecked")private ListView<Message> messages(Stage s){return (ListView<Message>)root(s).lookup("#liveMessages");}
    @SuppressWarnings("unchecked")private ListView<Conversation> conversations(Stage s){return (ListView<Conversation>)root(s).lookup("#liveConversations");}
    private TextField input(Stage s){return (TextField)root(s).lookup("#messageInput");}
    private void send(Stage s,String text){input(s).setText(text);((Button)root(s).lookup("#sendMessage")).fire();}
    private void rail(Stage s,String destination){var n=root(s).lookupAll(".rail-button").stream().filter(v->destination.equals(v.getAccessibleText())).findFirst().orElseThrow();((Button)n).fire();}
    private void snapshot(Stage s,String name)throws Exception{var img=root(s).snapshot(null,null);var image=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);var reader=img.getPixelReader();for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setRGB(x,y,reader.getArgb(x,y));javax.imageio.ImageIO.write(image,"png",new java.io.File("target/"+name));}
    @Override public void start(Stage initial){a=initial;Platform.runLater(()->{
        try{
            var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);
            aId=reg.register(new RegistrationRequest("uidirect.a",PASSWORD,"UI Direct A","uidirect.a@example.test","",null,"OTHER"));
            bId=reg.register(new RegistrationRequest("uidirect.b",PASSWORD,"UI Direct B","uidirect.b@example.test","",null,"OTHER"));
            cId=reg.register(new RegistrationRequest("uidirect.c",PASSWORD,"UI Direct C","uidirect.c@example.test","",null,"OTHER"));
            var friends=new FriendshipService(db);friends.accept(bId,1,friends.send(aId,1,bId).friendshipId());
            var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No SMTP");},p->{throw new AssertionError("No provider");});
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig());server.start();
            appA=new UserApp(cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),cb,20000,60000,64,64));
            appB=new UserApp(cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),cb,20000,60000,64,64));
            b=new Stage();appA.start(a);appB.start(b);login(a,"uidirect.a");login(b,"uidirect.b");
            waitFor(()->conversations(a).getItems().isEmpty()&&conversations(b).getItems().isEmpty());
            rail(a,"Bạn bè");waitFor(()->root(a).lookup("#socialPeople") instanceof ListView<?> list&&!list.getItems().isEmpty());
            button(a,"Chat").fire();waitFor(()->pane(a)!=null&&pane(a).conversation()>0);long id=pane(a).conversation();
            waitFor(()->conversations(a).getItems().size()==1);check(conversations(b).getItems().isEmpty(),"B does not see empty DIRECT opened by A");
            a.toFront();send(a,"UI hello DIRECT");waitFor(()->messages(a).getItems().size()==1&&conversations(b).getItems().size()==1);
            conversations(b).getSelectionModel().selectFirst();waitFor(()->messages(b).getItems().size()==1);check(messages(b).getItems().getFirst().content().equals("UI hello DIRECT"),"B displays real committed content");
            b.toFront();send(b,"UI reply from B");waitFor(()->messages(a).getItems().size()==2&&messages(b).getItems().size()==2);
            check(input(a).getText().isEmpty()&&input(b).getText().isEmpty(),"Successful sends clear only original draft");
            input(a).setText("draft A-B kept");rail(a,"Bạn bè");button(a,"← Quay lại trò chuyện").fire();check(input(a).getText().equals("draft A-B kept"),"Social navigation preserves draft");
            pane(a).open(cId,"UI Direct C");waitFor(()->pane(a).conversation()!=id);check(input(a).getText().isEmpty(),"New conversation has its own draft");input(a).setText("draft A-C");
            send(b,"event for another conversation");waitFor(()->input(b).getText().isEmpty());for(int i=0;i<12;i++)pulse();
            check(pane(a).conversation()!=id&&input(a).getText().equals("draft A-C")&&messages(a).getItems().isEmpty(),"Event/list refresh cannot switch current conversation or overwrite draft");
            var original=conversations(a).getItems().stream().filter(c->c.id()==id).findFirst().orElseThrow();conversations(a).getSelectionModel().select(original);waitFor(()->pane(a).conversation()==id&&messages(a).getItems().size()==3);check(input(a).getText().equals("draft A-B kept"),"Switching back restores per-conversation draft");
            ((TextField)root(a).lookup("#chatSearch")).setText("reply");button(a,"Tìm").fire();waitFor(()->root(a).lookup("#chatSearchResults") instanceof ListView<?> list&&!list.getItems().isEmpty());
            ((ListView<?>)root(a).lookup("#chatSearchResults")).getSelectionModel().selectFirst();waitFor(()->messages(a).getSelectionModel().getSelectedItem()!=null);check(messages(a).getSelectionModel().getSelectedItem().content().equals("UI reply from B"),"Search selects actual message via AROUND");
            button(a,"Ẩn tin đã chọn").fire();waitFor(()->messages(a).getItems().size()==2);check(messages(b).getItems().size()==3,"Hide does not remove peer copy");
            var blocks=new BlockService(db);blocks.add(bId,1,aId);send(a,"kept on block");waitFor(()->!((Button)root(a).lookup("#retryMessage")).isDisabled());check(input(a).getText().equals("kept on block"),"Rejected send keeps text and pending nonce");
            blocks.remove(bId,1,aId);((Button)root(a).lookup("#retryMessage")).fire();waitFor(()->messages(b).getItems().stream().anyMatch(m->"kept on block".equals(m.content()))&&input(a).getText().isEmpty());
            check(messages(b).getItems().stream().filter(m->"kept on block".equals(m.content())).count()==1,"Manual retry renders one message");
            input(a).setText("draft during local filtering");
            var filter=(TextField)root(a).lookup("#conversationFilter");filter.setText("no matching conversation");
            check(conversations(a).getItems().isEmpty()&&pane(a).conversation()==id&&input(a).getText().equals("draft during local filtering"),"Filtering the loaded list preserves active conversation and draft");
            filter.clear();check(!conversations(a).getItems().isEmpty(),"Clearing filter restores loaded conversations");
            var details=(Button)root(a).lookup("#toggleChatDetails");details.fire();details.fire();
            check(input(a).getText().equals("draft during local filtering"),"Details toggle preserves draft");
            snapshot(a,"direct-chat-user-a.png");snapshot(b,"direct-chat-user-b.png");
            conversations(a).getItems().add(new Conversation(Long.MAX_VALUE,"GROUP","Unsupported group fixture",0));conversations(a).getSelectionModel().selectLast();
            check(pane(a).conversation()==0&&((Button)root(a).lookup("#sendMessage")).isDisabled(),"Unsupported group selection disables previous DIRECT instead of sending to wrong peer");
            var old=pane(a);var saved=old.snapshot();check(saved.text().values().contains("draft A-C"),"Snapshot retains other-conversation draft");
            button(a,"Đăng xuất").fire();waitFor(()->a.getScene().getRoot() instanceof AuthWorkspace);check(root(a).lookup("#liveDirectChat")==null,"Logout detaches live chat");
            send(b,"event after A logout");waitFor(()->input(b).getText().isEmpty());check(a.getScene().getRoot() instanceof AuthWorkspace,"Late event does not replace authentication");
            System.out.println("PASS DirectChatUiCheck: "+checks+" (two UserApp windows, real AUTH/TLS/PG16; automatic UI check)");
        }catch(Throwable error){error.printStackTrace();System.exit(1);}
        finally{if(appA!=null)appA.stop();if(appB!=null)appB.stop();if(server!=null)server.close();if(a!=null)a.close();if(b!=null)b.close();Platform.exit();}
    });}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(150000);System.err.println("FAIL DirectChatUiCheck watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
