import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Full UserApp group navigation + real spam/Admin locking, no replacement conversation workspace. */
public final class M2WorkspaceUiCheck extends Application {
    private static final String PASSWORD="WorkspaceM2!2026";
    private Stage stage;private UserApp app;private ChatServer server;private AccountClient peer,admin;private JdbcDatabase db;private int checks;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);}
    private Parent root(){var r=stage.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier predicate){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),"Workspace UI condition reached");if(stage.getScene()!=null)root();}
    private <T>T await(CompletableFuture<T> future){waitFor(future::isDone);return future.join();}
    private static JsonObject p(Object...values){var o=new JsonObject();for(int i=0;i<values.length;i+=2){if(values[i+1] instanceof Number n)o.addProperty(values[i].toString(),n);else o.addProperty(values[i].toString(),values[i+1].toString());}return o;}
    private static Button button(Parent root,String text){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    private DialogPane dialog(String id){return List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane d&&id.equals(d.getId())).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);}
    private void login(){((TextField)root().lookup("#username")).setText("workspace.owner");((TextField)root().lookup("#password")).setText(PASSWORD);button(root(),"Đăng nhập").fire();waitFor(()->stage.getScene().getRoot().lookup("#liveDirectChat")!=null);}
    private LiveDirectPane chat(){return (LiveDirectPane)root().lookup("#liveDirectChat");}
    private TextField draft(){return (TextField)root().lookup("#messageInput");}
    @SuppressWarnings("unchecked")private static <T>ListView<T> list(Parent root,String id){return (ListView<T>)root.lookup(id);}
    private long count(String sql,int id)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(sql)){s.setInt(1,id);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
    private void snapshot(String file)throws Exception{var img=root().snapshot(null,null);var output=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(output,"png",new java.io.File("target/"+file));}
    @Override public void start(Stage stage){this.stage=stage;Platform.runLater(()->{
        try{
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);
            int owner=reg.register(new RegistrationRequest("workspace.owner",PASSWORD,"Workspace Owner","workspace.owner@example.test","",null,"OTHER"));
            int member=reg.register(new RegistrationRequest("workspace.member",PASSWORD,"Workspace Member","workspace.member@example.test","",null,"OTHER"));
            int moderator=reg.register(new RegistrationRequest("workspace.admin",PASSWORD,"Workspace Admin","workspace.admin@example.test","",null,"OTHER"));
            try(var c=db.openConnection();var s=c.prepareStatement("UPDATE users SET role='ADMIN' WHERE user_id=?")){s.setInt(1,moderator);s.executeUpdate();}
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),ServerMain.createDispatcher(db,new SessionRegistry(),(e,pw)->{throw new AssertionError("No SMTP");},prompt->{throw new AssertionError("No provider");}),ChatServer.Settings.fromConfig());server.start();
            AccountClient.Connector connector=callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,15000,60000,64,64);
            peer=new AccountClient(Platform::runLater,s->{},connector);admin=new AccountClient(Platform::runLater,s->{},connector);
            await(peer.request("AUTH.LOGIN",p("username","workspace.member","password",PASSWORD)));await(admin.request("AUTH.LOGIN",p("username","workspace.admin","password",PASSWORD)));
            var peerChat=new ChatClient(peer);long conversation=await(peerChat.openDirect(owner));await(peerChat.send(conversation,UUID.randomUUID(),"Received DIRECT message for spam acceptance"));
            app=new UserApp(connector);app.start(stage);login();chat().open(member,"Workspace Member");waitFor(()->chat().conversation()==conversation);draft().setText("DIRECT draft survives group view");
            button(root(),"Nhóm").fire();waitFor(()->root().lookup("#liveGroups")!=null);check(root().lookup("#liveDirectChat")==null,"Only group page is attached while managing groups");
            var driverError=new AtomicReference<Throwable>();var chosen=new AtomicBoolean();var tick=new javafx.animation.Timeline();
            tick.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{
                var form=dialog("createGroupDialog");if(form==null)return;((TextField)form.lookup("#newGroupName")).setText("Workspace group");
                var memberQuery=(TextField)form.lookup("#memberQuery");
                if(!memberQuery.getText().equals("workspace.member"))memberQuery.setText("workspace.member");
                var matches=M2WorkspaceUiCheck.<SocialClient.Person>list(form,"#memberResults");var person=matches.getItems().stream().filter(v->v.userId()==member).findFirst().orElse(null);if(person==null)return;
                matches.getSelectionModel().select(person);button(form,"Chọn thành viên").fire();check(M2WorkspaceUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems().size()==1,"Member picker selects a real named person");chosen.set(true);tick.stop();button(form,"Tạo nhóm").fire();
            }catch(Throwable error){driverError.set(error);tick.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));tick.setCycleCount(javafx.animation.Animation.INDEFINITE);tick.play();
            var watchdog=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(18));watchdog.setOnFinished(e->{tick.stop();var form=dialog("createGroupDialog");if(form!=null){for(var w:List.copyOf(Window.getWindows()))if(w.getScene()!=null&&w.getScene().getRoot()==form)w.hide();}});watchdog.play();button(root(),"Tạo nhóm").fire();watchdog.stop();tick.stop();if(driverError.get()!=null)throw new AssertionError("Picker driver",driverError.get());check(chosen.get(),"Create group dialog was driven by names, not raw IDs");
            waitFor(()->M2WorkspaceUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().stream().anyMatch(g->g.name().equals("Workspace group")));
            waitFor(()->M2WorkspaceUiCheck.<GroupClient.Member>list(root(),"#liveGroupMembers").getItems().size()==2);check(await(new GroupClient(peer).groups(null)).items().stream().anyMatch(g->g.name().equals("Workspace group")),"Real member sees committed group");snapshot("m2-workspace-group.png");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Group navigation preserves DIRECT draft");
            button(root(),"Nhóm").fire();waitFor(()->!M2WorkspaceUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().isEmpty());list(root(),"#liveGroups").getSelectionModel().selectFirst();waitFor(()->!button(root(),"Thêm thành viên").isDisabled());
            var requested=new AtomicBoolean();var lock=new AtomicReference<CompletableFuture<JsonObject>>();var revokeTimer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{if(dialog("addMembersDialog")!=null&&requested.compareAndSet(false,true))lock.set(admin.request("ADMIN.USERS.SET_STATE",p("targetUserId",owner,"state","LOCKED")));}));revokeTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);revokeTimer.play();button(root(),"Thêm thành viên").fire();revokeTimer.stop();check(requested.get(),"Admin lock triggered while actual member picker was open");await(lock.get());waitFor(()->stage.getScene().getRoot() instanceof AuthWorkspace);check(dialog("addMembersDialog")==null,"Session revocation closes group dialog and detaches picker");
            await(admin.request("ADMIN.USERS.SET_STATE",p("targetUserId",owner,"state","ACTIVE")));login();chat().open(member,"Workspace Member");waitFor(()->chat().conversation()==conversation);check(draft().getText().equals("DIRECT draft survives group view"),"Relogin after group-view revocation restores correct DIRECT draft");
            waitFor(()->!button(root(),"Báo cáo spam").isDisabled());button(root(),"Báo cáo spam").fire();waitFor(()->dialog("spamReportDialog")!=null);button(dialog("spamReportDialog"),"Gửi báo cáo").fire();
            waitFor(()->root().lookupAll(".label").stream().anyMatch(n->n instanceof Label label&&label.getText().startsWith("Đã gửi báo cáo #")));check(count("SELECT count(*) FROM spam_reports WHERE reporter_id=?",owner)==1,"Actual chat submitted report for its real peer");
            try(var adminView=new com.group14.admin.LiveAdminWorkspace(connector)){
                var adminStage=new Stage();adminStage.setScene(new Scene(adminView,1120,760));adminStage.show();adminView.applyCss();adminView.layout();
                ((TextField)adminView.lookup("#adminLoginUsername")).setText("workspace.admin");((TextField)adminView.lookup("#adminLoginPassword")).setText(PASSWORD);button(adminView,"Đăng nhập").fire();
                waitFor(()->adminView.lookup("#adminUsersTable")!=null);button(adminView,"Báo cáo spam").fire();
                waitFor(()->adminView.lookup("#adminM2Rows") instanceof TableView<?> table&&!table.getItems().isEmpty());
                @SuppressWarnings("unchecked") var reports=(TableView<JsonObject>)adminView.lookup("#adminM2Rows");reports.getSelectionModel().select(reports.getItems().stream().filter(r->r.get("reporterUsername").getAsString().equals("workspace.owner")).findFirst().orElseThrow());
                var closedConfirmation=new AtomicBoolean();var closer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{if(dialog("resolveSpamDialog")!=null){closedConfirmation.set(true);adminView.close();}}));closer.setCycleCount(javafx.animation.Animation.INDEFINITE);closer.play();button(adminView,"Khóa tài khoản").fire();closer.stop();
                check(closedConfirmation.get()&&dialog("resolveSpamDialog")==null,"Closing Admin view dismisses its pending report confirmation");
                check(count("SELECT count(*) FROM users WHERE user_id=? AND status='ACTIVE'",member)==1,"Closing confirmation does not lock the reported user");adminStage.close();
            }
            check(count("SELECT count(*) FROM app_open_events WHERE user_id=?",owner)==1,"One application launch across same-actor relogin");snapshot("m2-workspace-direct.png");
            System.out.println("PASS M2WorkspaceUiCheck: "+checks+" (UserApp group picker/navigation, real Admin revocation, DIRECT draft/spam/launch)");
        }catch(Throwable error){error.printStackTrace();System.exit(1);}
        finally{if(app!=null)app.stop();if(peer!=null)peer.close();if(admin!=null)admin.close();if(server!=null)server.close();stage.close();Platform.exit();}
    });}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(180000);System.err.println("FAIL M2WorkspaceUiCheck watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
