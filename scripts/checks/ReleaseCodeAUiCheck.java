import com.google.gson.*;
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

/** Adapted from CodeAUiCheck: real UserApp from the RC JAR; authenticated API fixtures replace SQL/server setup. */
public final class ReleaseCodeAUiCheck {

    private static java.nio.file.Path evidence;
    private static final CountDownLatch done=new CountDownLatch(1);
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private void boundary(Class<?> type,String jar)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server leaked into client");}catch(ClassNotFoundException expected){check(true,"No Server classes in client role");}
        check(java.nio.file.Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals(jar),"Application loaded from extracted role JAR");
        java.nio.file.Files.writeString(evidence.resolve(jar+".pid"),Long.toString(ProcessHandle.current().pid()));
    }
    private static final String PASSWORD="WorkspaceM2!2026";
    private Stage stage;private UserApp app;private AccountClient peer,admin;private int checks;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);}
    private Parent root(){var r=stage.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier predicate){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),"Workspace UI condition reached");if(stage.getScene()!=null)root();}
    private <T>T await(CompletableFuture<T> future){waitFor(future::isDone);return future.join();}
    private static JsonObject p(Object...values){var o=new JsonObject();for(int i=0;i<values.length;i+=2){if(values[i+1] instanceof Number n)o.addProperty(values[i].toString(),n);else o.addProperty(values[i].toString(),values[i+1].toString());}return o;}
    private static Button button(Parent root,String text){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&(text.equals(b.getText())||text.equals(b.getAccessibleText()))).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    private DialogPane dialog(String id){return List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane d&&id.equals(d.getId())).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);}
    private void login(){((TextField)root().lookup("#username")).setText("workspace.owner");((TextField)root().lookup("#password")).setText(PASSWORD);button(root(),"Đăng nhập").fire();waitFor(()->stage.getScene().getRoot().lookup("#liveDirectChat")!=null);}
    private LiveDirectPane chat(){return (LiveDirectPane)root().lookup("#liveDirectChat");}
    private TextField draft(){return (TextField)root().lookup("#messageInput");}
    @SuppressWarnings("unchecked")private static <T>ListView<T> list(Parent root,String id){return (ListView<T>)root.lookup(id);}
    private void snapshot(String file)throws Exception{snapshot(root(),file);}
    private static boolean shown(Node node){for(Node n=node;n!=null;n=n.getParent())if(!n.isVisible())return false;return true;}


    private void auditButtons(Parent view,String context){
        view.applyCss();view.layout();
        for(var node:view.lookupAll(".button"))if(node instanceof Button b&&shown(b)&&b.getWidth()>0&&!b.getText().isBlank()){
            var rendered=b.lookup(".text");
            if(rendered instanceof javafx.scene.text.Text text)check(text.getText().equals(b.getText()),"Button label fits on "+context+": "+b.getText());
        }
    }


    private void snapshot(Parent view,String file)throws Exception{view.applyCss();view.layout();var img=view.snapshot(null,null);var output=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(output,"png",evidence.resolve(file).toFile());}
    public void start(Stage stage){this.stage=stage;Platform.runLater(()->{try{

            boundary(UserApp.class,"ChatUser.jar");
            peer=new AccountClient(Platform::runLater,x->{});admin=new AccountClient(Platform::runLater,x->{});
            await(admin.request("AUTH.LOGIN",p("username","admin","password","DemoV1!2026")));
            try(var seed=new AccountClient(Platform::runLater,x->{})){
                await(seed.request("AUTH.REGISTER",p("username","workspace.owner","password",PASSWORD,"fullName","Workspace Owner","email","workspace.owner@example.test","gender","OTHER")));
                await(seed.request("AUTH.REGISTER",p("username","workspace.member","password",PASSWORD,"fullName","Workspace Member","email","workspace.member@example.test","gender","OTHER")));
            }
            int owner=await(admin.request("ADMIN.USERS.LIST",p("query","workspace.owner"))).getAsJsonArray("items").get(0).getAsJsonObject().get("userId").getAsInt();
            int member=await(peer.request("AUTH.LOGIN",p("username","workspace.member","password",PASSWORD))).getAsJsonObject("user").get("userId").getAsInt();
            var peerChat=new ChatClient(peer);long conversation=await(peerChat.openDirect(owner));await(peerChat.send(conversation,UUID.randomUUID(),"Received DIRECT message for spam acceptance"));
            app=new UserApp();app.start(stage);login();chat().open(member,"Workspace Member");waitFor(()->chat().conversation()==conversation);draft().setText("DIRECT draft survives group view");
            waitFor(()->!ReleaseCodeAUiCheck.<Object>list(root(),"#liveMessages").getItems().isEmpty());
            check(!root().lookup("#llmDetails").isVisible()&&!root().lookup("#llmDetails").isManaged(),"UserApp shows the AI icon instead of expanded tools by default");auditButtons(root(),"User chat");snapshot("chat-ai-collapsed.png");
            ((ToggleButton)root().lookup("#llmToggle")).fire();check(root().lookup("#llmDetails").isVisible()&&draft().getText().equals("DIRECT draft survives group view"),"AI icon expands tools without changing the chat draft");snapshot("chat-ai-expanded.png");
            ((ToggleButton)root().lookup("#llmToggle")).fire();
            try(var ownerApi=new AccountClient(Platform::runLater,x->{})){
                await(ownerApi.request("AUTH.LOGIN",p("username","workspace.owner","password",PASSWORD)));
                int invitation=await(ownerApi.request("FRIEND_REQUESTS.SEND",p("targetUserId",member))).get("friendshipId").getAsInt();
                await(peer.request("FRIEND_REQUESTS.ACCEPT",p("friendshipId",invitation)));
            }
            button(root(),"Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null);
            ((CheckBox)root().lookupAll(".check-box").stream().findFirst().orElseThrow()).setSelected(true);
            waitFor(()->ReleaseCodeAUiCheck.<SocialClient.Person>list(root(),"#socialPeople").getItems().stream().anyMatch(p->p.userId()==member));
            check(button((Parent)root().lookup("#socialDirectoryTabs"),"Bạn bè").getStyleClass().contains("social-tab-active"),"Friends tab is selected in V1 social navigation");auditButtons(root(),"User friends");snapshot("social-online-unified.png");
            var socialAction=root().lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&cell.getItem() instanceof SocialClient.Person p&&p.userId()==member).map(n->button((Parent)n,"Tạo nhóm")).findFirst().orElseThrow();
            var cancelError=new AtomicReference<Throwable>();var cancelled=new AtomicBoolean();var cancelTimer=new javafx.animation.Timeline();
            cancelTimer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{var form=dialog("createGroupDialog");if(form==null)return;var selected=ReleaseCodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems();check(selected.size()==1&&selected.getFirst().userId()==member,"Online social action seeds the real selected user");cancelled.set(true);cancelTimer.stop();((Button)form.lookupButton(ButtonType.CANCEL)).fire();}catch(Throwable t){cancelError.set(t);cancelTimer.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));cancelTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);cancelTimer.play();socialAction.fire();waitFor(()->cancelled.get()||cancelError.get()!=null);cancelTimer.stop();if(cancelError.get()!=null)throw new AssertionError(cancelError.get());waitFor(()->dialog("createGroupDialog")==null);
            check(ReleaseCodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().isEmpty(),"Cancelled social create leaves no group");socialAction.fire();pulse();check(dialog("createGroupDialog")==null,"Detached social action is ignored");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Social cancellation preserves DIRECT draft");System.out.println("PASS UI online selection/cancel/stale action/draft");
            button(root(),"Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null);
            ((CheckBox)root().lookupAll(".check-box").stream().findFirst().orElseThrow()).setSelected(true);
            waitFor(()->ReleaseCodeAUiCheck.<SocialClient.Person>list(root(),"#socialPeople").getItems().stream().anyMatch(p->p.userId()==member));
            var onlineAction=root().lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&cell.getItem() instanceof SocialClient.Person person&&person.userId()==member).map(n->button((Parent)n,"Tạo nhóm")).findFirst().orElseThrow();
            var onlineError=new AtomicReference<Throwable>();var onlineChosen=new AtomicBoolean();var onlineTimer=new javafx.animation.Timeline();
            onlineTimer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{var form=dialog("createGroupDialog");if(form==null)return;var selected=ReleaseCodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems();check(selected.size()==1&&selected.getFirst().userId()==member,"Online create keeps selected identity through confirmation");((TextField)form.lookup("#newGroupName")).setText("Online social group");onlineChosen.set(true);onlineTimer.stop();button(form,"Tạo nhóm").fire();}catch(Throwable t){onlineError.set(t);onlineTimer.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));onlineTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);onlineTimer.play();onlineAction.fire();waitFor(()->onlineChosen.get()||onlineError.get()!=null);onlineTimer.stop();if(onlineError.get()!=null)throw new AssertionError(onlineError.get());waitFor(()->dialog("createGroupDialog")==null);
            waitFor(()->ReleaseCodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().stream().anyMatch(g->g.name().equals("Online social group")));
            check(await(new GroupClient(peer).groups(null)).items().stream().anyMatch(g->g.name().equals("Online social group")),"Online action commits a group visible to the real selected member");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Online create preserves DIRECT draft");
            button(root(),"Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null);
            button(root(),"Tìm người").fire();((TextField)root().lookup("#socialQuery")).setText("workspace.member");
            waitFor(()->ReleaseCodeAUiCheck.<SocialClient.Person>list(root(),"#socialPeople").getItems().stream().anyMatch(p->p.userId()==member));
            check(button(root(),"Tìm người").getStyleClass().contains("social-tab-active"),"Search tab tracks actual directory state");auditButtons(root(),"User search");snapshot("social-search-unified.png");
            var searchAction=root().lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&cell.getItem() instanceof SocialClient.Person p&&p.userId()==member).map(n->button((Parent)n,"Tạo nhóm")).findFirst().orElseThrow();
            var driverError=new AtomicReference<Throwable>();var chosen=new AtomicBoolean();var tick=new javafx.animation.Timeline();
            tick.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{
                var form=dialog("createGroupDialog");if(form==null)return;((TextField)form.lookup("#newGroupName")).setText("Workspace group");
                var selected=ReleaseCodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems();check(selected.size()==1&&selected.getFirst().userId()==member,"Search action seeds actual result before server create");check(ReleaseCodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems().size()==1,"Member picker selects a real named person");chosen.set(true);tick.stop();button(form,"Tạo nhóm").fire();
            }catch(Throwable error){driverError.set(error);tick.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));tick.setCycleCount(javafx.animation.Animation.INDEFINITE);tick.play();
            var watchdog=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(18));watchdog.setOnFinished(e->{tick.stop();var form=dialog("createGroupDialog");if(form!=null){for(var w:List.copyOf(Window.getWindows()))if(w.getScene()!=null&&w.getScene().getRoot()==form)w.hide();}});watchdog.play();searchAction.fire();waitFor(()->chosen.get()||driverError.get()!=null);watchdog.stop();tick.stop();if(driverError.get()!=null)throw new AssertionError("Picker driver",driverError.get());check(chosen.get(),"Create group dialog was driven by names, not raw IDs");
            waitFor(()->ReleaseCodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().stream().anyMatch(g->g.name().equals("Workspace group")));
            waitFor(()->ReleaseCodeAUiCheck.<GroupClient.Member>list(root(),"#liveGroupMembers").getItems().size()==2);check(await(new GroupClient(peer).groups(null)).items().stream().anyMatch(g->g.name().equals("Workspace group")),"Real member sees committed group");auditButtons(root(),"User groups");snapshot("m2-workspace-group.png");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Group navigation preserves DIRECT draft");
            button(root(),"Nhóm").fire();waitFor(()->!ReleaseCodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().isEmpty());list(root(),"#liveGroups").getSelectionModel().selectFirst();waitFor(()->!button(root(),"Thêm thành viên").isDisabled());
            var requested=new AtomicBoolean();var lock=new AtomicReference<CompletableFuture<JsonObject>>();var revokeTimer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{if(dialog("addMembersDialog")!=null&&requested.compareAndSet(false,true))lock.set(admin.request("ADMIN.USERS.SET_STATE",p("targetUserId",owner,"state","LOCKED")));}));revokeTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);revokeTimer.play();button(root(),"Thêm thành viên").fire();revokeTimer.stop();check(requested.get(),"Admin lock triggered while actual member picker was open");await(lock.get());waitFor(()->stage.getScene().getRoot() instanceof AuthWorkspace);check(dialog("addMembersDialog")==null,"Session revocation closes group dialog and detaches picker");
            await(admin.request("ADMIN.USERS.SET_STATE",p("targetUserId",owner,"state","ACTIVE")));login();chat().open(member,"Workspace Member");waitFor(()->chat().conversation()==conversation);check(draft().getText().equals("DIRECT draft survives group view"),"Relogin after group-view revocation restores correct DIRECT draft");
            waitFor(()->!button(root(),"Báo cáo spam").isDisabled());button(root(),"Báo cáo spam").fire();waitFor(()->dialog("spamReportDialog")!=null);button(dialog("spamReportDialog"),"Gửi báo cáo").fire();
            waitFor(()->root().lookupAll(".label").stream().anyMatch(n->n instanceof Label label&&label.getText().startsWith("Đã gửi báo cáo #")));check(await(admin.request("ADMIN.SPAM.LIST",p("username","workspace.owner"))).getAsJsonArray("items").size()==1,"Actual chat submitted report for its real peer");

            snapshot("code-a-user-final.png");
            System.out.println("PASS ReleaseCodeAUiCheck: "+checks+" (packaged UserApp; social selection/group/cancel/revoke/draft/spam; API peer fixture)");
        }catch(Throwable e){failure.set(e);e.printStackTrace();}
        finally{if(app!=null)app.stop();if(peer!=null)peer.close();if(admin!=null)admin.close();stage.close();Platform.exit();done.countDown();}
    });}

    public static void main(String[]args)throws Exception{
        evidence=java.nio.file.Path.of(args[0]);java.nio.file.Files.createDirectories(evidence);
        Platform.startup(()->new ReleaseCodeAUiCheck().start(new Stage()));
        if(!done.await(240,TimeUnit.SECONDS)){System.err.println("FAIL ReleaseCodeAUiCheck watchdog");System.exit(1);}
        if(failure.get()!=null)System.exit(1);
    }
}
