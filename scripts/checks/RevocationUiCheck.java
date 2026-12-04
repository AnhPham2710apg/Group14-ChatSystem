import com.google.gson.JsonObject;
import com.group14.admin.LiveAdminWorkspace;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.*;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;

/** A07 drives real Admin controls and two real UserApp windows through TLS/PG16. */
public final class RevocationUiCheck extends Application {
    private int checks;
    private final List<UserApp> apps=new ArrayList<>();
    private final List<Stage> windows=new ArrayList<>();
    private final AtomicReference<Throwable> modalFailure=new AtomicReference<>();
    private LiveAdminWorkspace admin;
    private Stage adminStage;
    private ChatServer server;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private Parent root(Stage stage){return stage.getScene().getRoot();}
    private Button button(Stage stage,String text){return root(stage).lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing button: "+text));}
    private void input(Stage stage,String id,String value){((TextField)root(stage).lookup("#"+id)).setText(value);}
    private boolean text(Stage stage,String needle){return root(stage).lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&l.isVisible()&&l.getText().contains(needle));}
    private void pulse(){Object key=new Object();var pause=new javafx.animation.PauseTransition(javafx.util.Duration.millis(30));pause.setOnFinished(e->Platform.exitNestedEventLoop(key,null));pause.play();Platform.enterNestedEventLoop(key);}
    private void waitFor(BooleanSupplier ready){long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!ready.getAsBoolean()&&System.nanoTime()<until){if(modalFailure.get()!=null)throw new AssertionError("Modal action failed",modalFailure.get());pulse();}check(ready.getAsBoolean(),"UI did not reach expected state");}
    private Stage user(com.group14.user.services.AccountClient.Connector connector)throws Exception{
        var app=new UserApp(connector);apps.add(app);var stage=new Stage();windows.add(stage);app.start(stage);return stage;
    }
    private void login(Stage stage,String username,String password){input(stage,"username",username);input(stage,"password",password);button(stage,"Đăng nhập").fire();waitFor(()->!(root(stage) instanceof AuthWorkspace));}
    @SuppressWarnings("unchecked") private TableView<JsonObject> table(){return (TableView<JsonObject>)admin.lookup("#adminUsersTable");}
    private void select(int id,String expectedState){
        waitFor(()->table()!=null&&table().getItems().stream().anyMatch(r->r.get("userId").getAsInt()==id&&r.get("status").getAsString().equals(expectedState)));
        table().getSelectionModel().select(table().getItems().stream().filter(r->r.get("userId").getAsInt()==id).findFirst().orElseThrow());
    }
    private void dialog(Consumer<DialogPane> fill){Platform.runLater(()->{
        DialogPane pane=null;
        try{
            for(Window window:List.copyOf(Window.getWindows()))if(window.isShowing()&&window instanceof Stage stage&&stage.getOwner()==adminStage){
                Node candidate=window.getScene().getRoot().lookup(".dialog-pane");if(candidate instanceof DialogPane d){pane=d;break;}
            }
            if(pane==null)throw new AssertionError("Admin modal has no owner/dialog pane");
            check(pane.getStyleClass().contains("app-dialog"),"Admin modal uses shared dialog style");
            fill.accept(pane);((Button)pane.lookupButton(ButtonType.OK)).fire();
        }catch(Throwable e){modalFailure.set(e);if(pane!=null)((Stage)pane.getScene().getWindow()).close();else Platform.exit();}
    });}
    private void state(String action,int id,String before,String after){select(id,before);dialog(p->{});button(adminStage,action).fire();waitFor(()->modalFailure.get()==null&&table().getItems().stream().anyMatch(r->r.get("userId").getAsInt()==id&&r.get("status").getAsString().equals(after)));}
    @Override public void start(Stage primary){Platform.setImplicitExit(false);Platform.runLater(()->{
        try{
            var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            var registration=new RegistrationService(db);
            int target=registration.register(new RegistrationRequest("rev.ui.target","UiRev!2026","UI target","rev.ui.target@example.test",null,null,"OTHER"));
            registration.register(new RegistrationRequest("rev.ui.other","UiRev!2026","UI other","rev.ui.other@example.test",null,null,"OTHER"));
            var registry=new SessionRegistry();var dispatcher=com.group14.server.ServerMain.createDispatcher(db,registry,
                (email,password)->{throw new java.io.IOException("External mail disabled in this UI check");},prompt->"Local acceptance response");
            var trusted=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
            server=new ChatServer(TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0),dispatcher,new ChatServer.Settings(4,32,8,64,90000,5000));server.start();
            com.group14.user.services.AccountClient.Connector connector=callbacks->new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),callbacks,12000,30000,64,64);
            Stage a=user(connector),b=user(connector);
            login(a,"rev.ui.target","UiRev!2026");login(b,"rev.ui.target","UiRev!2026");
            ((TextField)root(a).lookup("#messageInput")).setText("Private draft A");((TextField)root(b).lookup("#messageInput")).setText("Private draft B");
            admin=new LiveAdminWorkspace(connector);adminStage=new Stage();windows.add(adminStage);adminStage.setScene(new Scene(admin,1100,720));adminStage.show();
            input(adminStage,"adminLoginUsername","admin");input(adminStage,"adminLoginPassword","DemoV1!2026");button(adminStage,"Đăng nhập").fire();
            waitFor(()->admin.lookup("#adminUserQuery")!=null);input(adminStage,"adminUserQuery","rev.ui");button(adminStage,"Tải / lọc").fire();
            select(target,"ACTIVE");check(registry.connectionsOf(target).size()==2,"Two User windows are bound before Admin action");
            state("Khóa",target,"ACTIVE","LOCKED");waitFor(()->root(a) instanceof AuthWorkspace&&root(b) instanceof AuthWorkspace);
            check(!registry.isOnline(target),"Admin lock removes both User sessions");
            login(a,"rev.ui.other","UiRev!2026");check(((TextField)root(a).lookup("#messageInput")).getText().isEmpty(),"Target draft never leaks into another account");
            state("Mở khóa",target,"LOCKED","ACTIVE");check(root(b) instanceof AuthWorkspace,"Unlock does not revive an old window session");
            login(b,"rev.ui.target","UiRev!2026");check(((TextField)root(b).lookup("#messageInput")).getText().equals("Private draft B"),"Same-user draft survives lock and reauthentication");
            button(a,"Đăng xuất").fire();waitFor(()->root(a) instanceof AuthWorkspace);login(a,"rev.ui.target","UiRev!2026");
            check(((TextField)root(a).lookup("#messageInput")).getText().equals("Private draft A"),"Other account logout does not expose or erase target draft");
            select(target,"ACTIVE");dialog(p->((PasswordField)p.lookup("#adminNewPassword")).setText("UiRevNew!2026"));button(adminStage,"Đặt mật khẩu").fire();
            waitFor(()->root(a) instanceof AuthWorkspace&&root(b) instanceof AuthWorkspace);
            input(a,"username","rev.ui.target");input(a,"password","UiRev!2026");button(a,"Đăng nhập").fire();waitFor(()->!button(a,"Đăng nhập").isDisabled());
            check(text(a,"Thông tin đăng nhập không hợp lệ"),"Old password rejected after Admin-set password");
            login(a,"rev.ui.target","UiRevNew!2026");login(b,"rev.ui.target","UiRevNew!2026");
            check(registry.connectionsOf(target).size()==2,"Both windows can authenticate with new password");
            state("Xóa mềm",target,"ACTIVE","DELETED");waitFor(()->root(a) instanceof AuthWorkspace&&root(b) instanceof AuthWorkspace);
            input(b,"username","rev.ui.target");input(b,"password","UiRevNew!2026");button(b,"Đăng nhập").fire();waitFor(()->!button(b,"Đăng nhập").isDisabled());
            check(text(b,"Thông tin đăng nhập không hợp lệ"),"Deleted account cannot log back in");
            login(a,"rev.ui.other","UiRev!2026");check(((TextField)root(a).lookup("#messageInput")).getText().isEmpty(),"Deleted target state does not leak on account switch");
            check(modalFailure.get()==null,"All owned Admin modal actions completed");
            System.out.println("PASS RevocationUiCheck: "+checks+" checks");
        }catch(Throwable e){e.printStackTrace();System.exit(1);}
        finally{for(UserApp app:apps)app.stop();if(admin!=null)admin.close();if(server!=null)server.close();for(Stage window:windows)window.close();Platform.exit();}
    });}
    public static void main(String[]args){launch(args);}
}
