import com.group14.common.security.TLSUtil;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.llm.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Native JavaFX controls against local TLS/PG16; provider is explicitly a deterministic test double. */
public final class CompletionUiCheck extends Application {
    private int checks;
    private static final AtomicReference<Throwable> backgroundFailure=new AtomicReference<>();
    private Stage stage;
    private ChatServer server;
    private AccountClient account;
    private SocialPane social;
    private LlmComposer composer;
    private PresencePublisher presence;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var pause=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));pause.setOnFinished(e->Platform.exitNestedEventLoop(key,null));pause.play();Platform.enterNestedEventLoop(key);}
    private void waitFor(BooleanSupplier predicate){long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);while(!predicate.getAsBoolean()&&System.nanoTime()<until)pulse();check(predicate.getAsBoolean(),"UI operation finished");stage.getScene().getRoot().applyCss();stage.getScene().getRoot().layout();}
    private Button button(javafx.scene.Parent root,String label){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&label.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+label));}
    private DialogPane consent(){return consent("llmConsent");}
    private DialogPane consent(String id){
        for(var window:java.util.List.copyOf(Window.getWindows()))if(window.isShowing()&&window.getScene()!=null)
            for(var node:window.getScene().getRoot().lookupAll("#"+id))if(node instanceof DialogPane pane)return pane;
        return null;
    }
    @Override public void start(Stage stage){this.stage=stage;Platform.runLater(()->{
        var release=new CountDownLatch(1);
        try{
            var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            var registration=new RegistrationService(db);
            int actor=registration.register(new RegistrationRequest("ui.completion","Ui-completion-pass!","UI Completion","ui.completion@example.test","",null,"OTHER"));
            int peer=registration.register(new RegistrationRequest("ui.completion.peer","Ui-completion-pass!","UI Peer","ui.completion.peer@example.test","",null,"OTHER"));
            long conversation;
            try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',?,?) RETURNING conversation_id")){
                s.setInt(1,actor);s.setInt(2,peer);try(var r=s.executeQuery()){r.next();conversation=r.getLong(1);}
            }
            try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(?,?,1),(?,?,1)")){
                s.setLong(1,conversation);s.setInt(2,actor);s.setLong(3,conversation);s.setInt(4,peer);s.executeUpdate();
            }
            var entered=new AtomicBoolean();var returned=new AtomicBoolean();
            var generatedReset=new AtomicReference<String>();
            var dispatcher=AccountHandlers.install(new Dispatcher(new SessionRegistry(),id->false),db,
                new PasswordResetService(db,(email,password)->generatedReset.set(password)));
            SocialDirectoryHandlers.install(dispatcher,db);FriendshipHandlers.install(dispatcher,db);BlockHandlers.install(dispatcher,db);
            presence=new PresencePublisher(dispatcher,db);
            LlmHandlers.install(dispatcher,new LlmService(db,p->{entered.set(true);if(!release.await(15,TimeUnit.SECONDS))throw new AssertionError("Provider barrier");returned.set(true);return "Old suggestion";}));
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig());server.start();
            account=new AccountClient(Platform::runLater,reason->{},callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,10000,60000,64,64));
            var authentication=new AuthWorkspace(account,ignored->{});
            stage.setScene(new Scene(authentication,960,680));stage.show();
            authentication.showPage(com.group14.preview.anh.PreviewPage.RESET_PASSWORD);
            authentication.applyCss();authentication.layout();
            ((TextField)authentication.lookup("#username")).setText("ui.completion");
            ((TextField)authentication.lookup("#email")).setText("ui.completion@example.test");
            button(authentication,"Yêu cầu đặt lại").fire();
            waitFor(()->authentication.currentPage()==com.group14.preview.anh.PreviewPage.LOGIN);
            check(generatedReset.get()!=null,"Live reset form calls server mail dependency");
            var login=new com.google.gson.JsonObject();login.addProperty("username","ui.completion");login.addProperty("password","Ui-completion-pass!");
            var logged=account.request("AUTH.LOGIN",login);waitFor(logged::isDone);logged.join();
            social=new SocialPane(new SocialClient(account),null);stage.getScene().setRoot(social);
            @SuppressWarnings("unchecked") var list=(ListView<SocialClient.Person>)social.lookup("#socialPeople");
            button(social,"Tìm người").fire();
            ((TextField)social.lookup("#socialQuery")).setText("ui.completion.peer");
            waitFor(()->list.getItems().size()==1);check(list.getItems().getFirst().userId()==peer,"Search uses real user ID");
            check(!list.getItems().getFirst().online(),"Stranger presence is private");button(social,"Kết bạn").fire();
            waitFor(()->list.getItems().size()==1&&list.getItems().getFirst().relationship().equals("PENDING_OUT"));
            check(list.getItems().getFirst().friendshipId()!=null,"Pending relation comes from server");
            try(var peerClient=new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),Runnable::run,10000,60000,64,64)){
                var peerCredentials=new com.google.gson.JsonObject();peerCredentials.addProperty("username","ui.completion.peer");peerCredentials.addProperty("password","Ui-completion-pass!");
                peerClient.request("AUTH.LOGIN",peerCredentials).get(10,TimeUnit.SECONDS);
                var acceptRequest=new com.google.gson.JsonObject();acceptRequest.addProperty("friendshipId",list.getItems().getFirst().friendshipId());
                peerClient.request("FRIEND_REQUESTS.ACCEPT",acceptRequest).get(10,TimeUnit.SECONDS);
                waitFor(()->list.getItems().size()==1&&list.getItems().getFirst().relationship().equals("FRIEND"));
                var target=new com.google.gson.JsonObject();target.addProperty("targetUserId",actor);
                peerClient.request("FRIENDS.REMOVE",target).get(10,TimeUnit.SECONDS);
                peerClient.request("FRIEND_REQUESTS.SEND",target).get(10,TimeUnit.SECONDS);
                button(social,"Lời mời").fire();waitFor(()->list.getItems().size()==1);
                button(social,"Từ chối").fire();waitFor(()->list.getItems().isEmpty()&&!list.isDisabled());
                peerClient.request("FRIEND_REQUESTS.SEND",target).get(10,TimeUnit.SECONDS);
                waitFor(()->list.getItems().size()==1);button(social,"Đồng ý").fire();waitFor(()->list.getItems().isEmpty()&&!list.isDisabled());
                button(social,"Bạn bè").fire();waitFor(()->list.getItems().size()==1&&list.getItems().getFirst().online());
                check(list.getItems().getFirst().userId()==peer,"Accepted online friend is visible");
            }
            waitFor(()->list.getItems().size()==1&&!list.getItems().getFirst().online());
            button(social,"Hủy kết bạn").fire();waitFor(()->consent("socialConsent")!=null);
            ((Button)consent("socialConsent").lookupButton(ButtonType.OK)).fire();waitFor(()->list.getItems().isEmpty()&&!list.isDisabled());
            button(social,"Tìm người").fire();waitFor(()->list.getItems().size()==1);
            button(social,"Chặn").fire();waitFor(()->consent("socialConsent")!=null);
            ((Button)consent("socialConsent").lookupButton(ButtonType.OK)).fire();waitFor(()->list.getItems().isEmpty()&&!list.isDisabled());
            button(social,"Đã chặn").fire();waitFor(()->list.getItems().size()==1);
            button(social,"Bỏ chặn").fire();waitFor(()->list.getItems().isEmpty()&&!list.isDisabled());
            button(social,"Đã chặn").fire();waitFor(()->list.getItems().isEmpty());social.close();
            ((TextField)social.lookup("#socialQuery")).setText("another query");pulse();check(list.getItems().isEmpty(),"Closed pane stays cleared");
            var draft=new TextField("Original draft");composer=new LlmComposer(new LlmClient(account),draft);
            stage.getScene().setRoot(new VBox(12,draft,composer));stage.getScene().getRoot().applyCss();
            check(!composer.lookup("#llmDetails").isVisible()&&!composer.lookup("#llmDetails").isManaged(),"AI tools start collapsed without reserving panel space");
            check(button(composer,"Gợi ý trả lời").isDisabled(),"AI disabled without real conversation");
            composer.conversation(conversation,true);check(button(composer,"Sửa văn phong").isDisabled(),"E2EE disables AI controls");
            composer.conversation(conversation,false);
            ((ToggleButton)composer.lookup("#llmToggle")).fire();
            check(!entered.get()&&composer.lookup("#llmDetails").isVisible(),"Opening AI tools does not call a provider");
            button(composer,"Sửa văn phong").fire();waitFor(()->consent()!=null);
            ((ToggleButton)composer.lookup("#llmToggle")).fire();
            check(consent()==null&&!entered.get()&&draft.getText().equals("Original draft"),"Collapsing AI dismisses consent and preserves draft without generation");
            ((ToggleButton)composer.lookup("#llmToggle")).fire();
            button(composer,"Sửa văn phong").fire();waitFor(()->consent()!=null);
            composer.conversation(0,false);check(consent()==null&&!entered.get(),"Conversation change closes consent without calling provider");
            composer.conversation(conversation,false);
            var accept=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(30),e->{
                for(var window:java.util.List.copyOf(Window.getWindows()))if(window.isShowing()&&window.getScene()!=null){
                    for(var node:window.getScene().getRoot().lookupAll("#llmConsent"))if(node instanceof DialogPane pane){
                        var ok=pane.lookupButton(ButtonType.OK);if(ok instanceof Button b)b.fire();
                    }
                }
            }));accept.setCycleCount(javafx.animation.Animation.INDEFINITE);accept.play();
            ((ToggleButton)composer.lookup("#llmToggle")).fire();
            button(composer,"Sửa văn phong").fire();waitFor(entered::get);accept.stop();
            check(draft.getText().equals("Original draft"),"Request never changes or sends draft");
            ((ToggleButton)composer.lookup("#llmToggle")).fire();check(!composer.lookup("#llmDetails").isManaged(),"Collapsing pending AI removes the panel");
            ((ToggleButton)composer.lookup("#llmToggle")).fire();
            check(composer.lookupAll(".label").stream().noneMatch(n->n instanceof Label label&&label.getText().contains("Đang chờ AI")),"Reopening a cancelled request does not display a stale waiting state");
            ((ToggleButton)composer.lookup("#llmToggle")).fire();
            draft.setText("New draft while waiting");release.countDown();waitFor(returned::get);
            // Let the real transport response/callback drain without using it as an ordering guess.
            var ping=account.request("AUTH.LOGOUT",new com.google.gson.JsonObject());waitFor(ping::isDone);
            check(draft.getText().equals("New draft while waiting"),"Late response preserves new draft");
            check(button(composer,"Dùng gợi ý").isDisabled(),"Stale suggestion cannot be applied");
            composer.conversation(conversation,false);composer.close();check(button(composer,"Gợi ý trả lời").isDisabled(),"Closed composer rejects further actions");
            try(var second=new AccountClient(Platform::runLater,reason->{},callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,10000,60000,64,64))){
                var peerLogin=new com.google.gson.JsonObject();peerLogin.addProperty("username","ui.completion.peer");peerLogin.addProperty("password","Ui-completion-pass!");
                var pendingLogin=second.request("AUTH.LOGIN",peerLogin);waitFor(pendingLogin::isDone);pendingLogin.join();
                var freshDraft=new TextField("Draft stays until Apply");
                var freshComposer=new LlmComposer(new LlmClient(second),freshDraft);freshComposer.conversation(conversation,false);
                stage.getScene().setRoot(new VBox(12,freshDraft,freshComposer));stage.getScene().getRoot().applyCss();
                ((ToggleButton)freshComposer.lookup("#llmToggle")).fire();
                accept.play();button(freshComposer,"Sửa văn phong").fire();waitFor(()->!button(freshComposer,"Dùng gợi ý").isDisabled());accept.stop();
                check(freshDraft.getText().equals("Draft stays until Apply"),"Successful suggestion does not replace draft automatically");
                button(freshComposer,"Dùng gợi ý").fire();check(freshDraft.getText().equals("Old suggestion"),"Apply explicitly replaces draft");
                freshComposer.close();
            }
            if(backgroundFailure.get()!=null)throw new AssertionError("Unexpected background exception",backgroundFailure.get());
            System.out.println("PASS CompletionUiCheck: "+checks+" checks");
        }catch(Throwable e){e.printStackTrace();System.exit(1);}
        finally{release.countDown();if(composer!=null)composer.close();if(social!=null)social.close();if(account!=null)account.close();if(presence!=null)presence.close();if(server!=null)server.close();Platform.exit();}
    });}
    public static void main(String[]args){
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{backgroundFailure.compareAndSet(null,error);System.err.println("Completion UI background failure on "+thread.getName());error.printStackTrace();});
        Thread.ofPlatform().daemon().name("ui-check-watchdog").start(()->{
            try{Thread.sleep(90000);System.err.println("FAIL CompletionUiCheck: 90-second watchdog");System.exit(1);}
            catch(InterruptedException e){Thread.currentThread().interrupt();}
        });
        launch(args);
    }
}
