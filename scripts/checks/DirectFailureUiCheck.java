import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.*;
import com.group14.user.services.ChatClient.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Actual UserApp with injected TLS transport faults, real login and database; no synthetic success response. */
public final class DirectFailureUiCheck extends Application {
    private static final String PASSWORD="UiFailure!2026";
    private Stage stage;private UserApp app;private ChatServer server;private TlsFaultRelay relay;private AccountClient peer;
    private JdbcDatabase db;private int actor,peerId,other;private int checks;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);}
    private Parent root(){var r=stage.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier predicate){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),"UI condition reached");if(stage.getScene()!=null)root();}
    private <T>T await(CompletableFuture<T> future){waitFor(future::isDone);return future.join();}
    private Button button(String label){return root().lookupAll(".button").stream().filter(n->n instanceof Button b&&label.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+label));}
    private LiveDirectPane pane(){return (LiveDirectPane)root().lookup("#liveDirectChat");}
    private TextField draft(){return (TextField)root().lookup("#messageInput");}
    private void login(String name){((TextField)root().lookup("#username")).setText(name);((TextField)root().lookup("#password")).setText(PASSWORD);button("Đăng nhập").fire();try{waitFor(()->stage.getScene().getRoot().lookup("#liveDirectChat")!=null);}catch(AssertionError error){System.err.println("Fault UI login did not complete for fixture "+name+": "+root().lookupAll(".label").stream().filter(n->n instanceof Label).map(n->((Label)n).getText()).toList());throw error;}}
    private void send(String text){draft().setText(text);((Button)root().lookup("#sendMessage")).fire();}
    private void readyRetry(){waitFor(()->root().lookup("#retryMessage") instanceof Button b&&!b.isDisabled());}
    private long nonceRows(UUID nonce)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement("SELECT count(*) FROM messages WHERE sender_id=? AND client_message_id=?")){s.setInt(1,actor);s.setObject(2,nonce);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
    private UUID pendingNonce(){return pane().snapshot().pending().getFirst().nonce();}
    @SuppressWarnings("unchecked")private ListView<Conversation> conversations(){return (ListView<Conversation>)root().lookup("#liveConversations");}
    private static com.google.gson.JsonObject credentials(String name){var p=new com.google.gson.JsonObject();p.addProperty("username",name);p.addProperty("password",PASSWORD);return p;}
    @Override public void start(Stage stage){this.stage=stage;Platform.runLater(()->{
        try{
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var registration=new RegistrationService(db);
            actor=registration.register(new RegistrationRequest("failureui.a",PASSWORD,"Failure UI A","failureui.a@example.test","",null,"OTHER"));
            peerId=registration.register(new RegistrationRequest("failureui.b",PASSWORD,"Failure UI B","failureui.b@example.test","",null,"OTHER"));
            other=registration.register(new RegistrationRequest("failureui.c",PASSWORD,"Failure UI C","failureui.c@example.test","",null,"OTHER"));
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No mail");},p->{throw new AssertionError("No provider");}),ChatServer.Settings.fromConfig());server.start();relay=new TlsFaultRelay(server::port);
            peer=new AccountClient(Platform::runLater,s->{},cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),cb,10000,60000,64,64));await(peer.request("AUTH.LOGIN",credentials("failureui.b")));
            var peerEvents=new LinkedBlockingQueue<Message>();var peerSubscription=new ChatClient(peer).subscribe(peerEvents::add,()->{});
            try{
                app=new UserApp(cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",relay.port()),cb,com.group14.common.config.AppConfig.getInt("client.request.timeout.ms",15000),60000,64,64));app.start(stage);
                // A slow successful LOGIN is not the SEND fault being injected. Match the app's
                // configured request budget; use the relay to control timeout faults explicitly.
                var slowLogin=relay.arm(TlsFaultRelay.Mode.HOLD_RESPONSE,"AUTH.LOGIN");
                var heldAt=new java.util.concurrent.atomic.AtomicLong();
                var releaseLogin=CompletableFuture.runAsync(()->{try{slowLogin.await();heldAt.set(System.nanoTime());}catch(Exception e){throw new CompletionException(e);}})
                        .thenRunAsync(slowLogin.release::countDown,CompletableFuture.delayedExecutor(3500,TimeUnit.MILLISECONDS));
                ((TextField)root().lookup("#username")).setText("failureui.a");((TextField)root().lookup("#password")).setText(PASSWORD);button("Đăng nhập").fire();
                waitFor(()->slowLogin.hit.getCount()==0);
                check(stage.getScene().getRoot() instanceof AuthWorkspace&&button("Đăng nhập").isDisabled(),"Delayed real LOGIN keeps the form pending without duplicate submission");
                waitFor(()->stage.getScene().getRoot().lookup("#liveDirectChat")!=null);
                check(releaseLogin.isDone()&&System.nanoTime()-heldAt.get()>=TimeUnit.MILLISECONDS.toNanos(3500),"LOGIN delayed beyond the old harness budget succeeds under the unchanged production timeout");
                System.out.println("PASS controlled AUTH.LOGIN response delay >=3500ms; request timeout="+com.group14.common.config.AppConfig.getInt("client.request.timeout.ms",15000)+"ms");
                pane().open(peerId,"Failure UI B");waitFor(()->pane().conversation()>0);long conversation=pane().conversation();
                var lost=relay.arm(TlsFaultRelay.Mode.CLOSE_AFTER_RESPONSE,"MESSAGES.SEND");send("stored but response lost");waitFor(()->lost.hit.getCount()==0);waitFor(()->stage.getScene().getRoot() instanceof AuthWorkspace);
                UUID nonce=UUID.fromString(lost.frame.getAsJsonObject("payload").getAsJsonObject("message").get("clientMessageId").getAsString());check(nonceRows(nonce)==1,"Lost-response UI send is committed once");
                waitFor(()->!peerEvents.isEmpty());peerEvents.clear();
                login("failureui.c");check(pane().snapshot().pending().isEmpty()&&draft().getText().isEmpty(),"Different actor never sees saved draft/pending nonce");
                button("Đăng xuất").fire();waitFor(()->stage.getScene().getRoot() instanceof AuthWorkspace);login("failureui.a");pane().open(peerId,"Failure UI B");waitFor(()->pane().conversation()==conversation);readyRetry();
                check(pendingNonce().equals(nonce)&&draft().getText().equals("stored but response lost"),"Fresh login restores same actor pending nonce and original draft");
                draft().setText("newer draft stays");button("Thử gửi lại").fire();waitFor(()->pane().snapshot().pending().isEmpty());check(draft().getText().equals("newer draft stays"),"Retry success does not overwrite edited draft");check(nonceRows(nonce)==1&&peerEvents.isEmpty(),"Post-commit retry adds no row or recipient event");
                var timeout=relay.arm(TlsFaultRelay.Mode.HOLD_RESPONSE,"MESSAGES.SEND");send("UI timeout after commit");waitFor(()->timeout.hit.getCount()==0);readyRetry();UUID timedNonce=pendingNonce();check(nonceRows(timedNonce)==1,"UI timeout retains nonce after real commit");
                draft().setText("draft edited after timeout");timeout.release.countDown();button("Thử gửi lại").fire();waitFor(()->pane().snapshot().pending().isEmpty());check(draft().getText().equals("draft edited after timeout")&&nonceRows(timedNonce)==1,"Late response and retry preserve edited draft without duplication");
                var before=relay.arm(TlsFaultRelay.Mode.CLOSE_BEFORE_REQUEST,"MESSAGES.SEND");send("UI offline before forward");waitFor(()->before.hit.getCount()==0);waitFor(()->stage.getScene().getRoot() instanceof AuthWorkspace);
                UUID unsent=UUID.fromString(before.frame.getAsJsonObject("payload").get("clientMessageId").getAsString());check(nonceRows(unsent)==0,"Pre-forward disconnect does not persist message");
                login("failureui.a");pane().open(peerId,"Failure UI B");waitFor(()->pane().conversation()==conversation);readyRetry();check(pendingNonce().equals(unsent),"Unsent nonce survives fresh login");button("Thử gửi lại").fire();waitFor(()->pane().snapshot().pending().isEmpty());check(nonceRows(unsent)==1&&draft().getText().isEmpty(),"Retry of unsent message saves once and clears unchanged draft");
                pane().open(other,"Failure UI C");waitFor(()->pane().conversation()!=conversation);long otherConversation=pane().conversation();
                waitFor(()->conversations().getItems().stream().anyMatch(c->c.id()==conversation)&&conversations().getItems().stream().anyMatch(c->c.id()==otherConversation));
                conversations().getSelectionModel().select(conversations().getItems().stream().filter(c->c.id()==conversation).findFirst().orElseThrow());waitFor(()->pane().conversation()==conversation);
                var held=relay.arm(TlsFaultRelay.Mode.HOLD_RESPONSE,"MESSAGES.SEND");send("response after switching chat");waitFor(()->held.hit.getCount()==0);
                conversations().getSelectionModel().select(conversations().getItems().stream().filter(c->c.id()==otherConversation).findFirst().orElseThrow());draft().setText("new conversation draft");held.release.countDown();
                waitFor(()->pane().snapshot().pending().isEmpty());check(pane().conversation()==otherConversation&&draft().getText().equals("new conversation draft"),"Late send response does not switch selection or clear another conversation draft");
                System.out.println("PASS DirectFailureUiCheck: "+checks+" (real UserApp/TLS/PG16, dropped/late SEND responses, account isolation and manual retry)");
            }finally{peerSubscription.close();}
        }catch(Throwable error){error.printStackTrace();System.exit(1);}
        finally{if(app!=null)app.stop();if(peer!=null)peer.close();if(relay!=null)relay.close();if(server!=null)server.close();stage.close();Platform.exit();}
    });}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(180000);System.err.println("FAIL DirectFailureUiCheck watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
