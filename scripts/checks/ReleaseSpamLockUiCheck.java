import com.google.gson.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
/** Final B4d path: actual packaged Admin report-lock confirmation, session revoke and UI unlock. */
public final class ReleaseSpamLockUiCheck {
    private static Stage stage;private static Path evidence;private static AutoCloseable workspace;private static int checks;
    private static Parent root(){var r=stage.getScene().getRoot();r.applyCss();r.layout();return r;}
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private static void waitFor(BooleanSupplier predicate,String why){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),why);root();}
    private static <T>T await(CompletableFuture<T> f){waitFor(f::isDone,"RC API request completes");return f.join();}
    private static JsonObject p(Object...v){var o=new JsonObject();for(int i=0;i<v.length;i+=2){if(v[i+1] instanceof Number n)o.addProperty(v[i].toString(),n);else o.addProperty(v[i].toString(),v[i+1].toString());}return o;}
    private static Button button(String name){return root().lookupAll(".button").stream().filter(n->n instanceof Button b&&name.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked")private static TableView<JsonObject> table(String id){return (TableView<JsonObject>)root().lookup(id);}
    private static void confirm(String action){
        var done=new AtomicBoolean();var timer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(30),e->{var pane=List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);if(pane!=null){done.set(true);((Button)pane.lookupButton(ButtonType.OK)).fire();}}));
        timer.setCycleCount(javafx.animation.Animation.INDEFINITE);timer.play();button(action).fire();timer.stop();check(done.get(),"Actual confirmation submitted: "+action);
    }
    private static void snapshot(String name)throws Exception{var img=root().snapshot(null,null);var out=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(out,"png",evidence.resolve(name).toFile());}
    private static void run()throws Exception{
        Class<?> type=Class.forName("com.group14.admin.LiveAdminWorkspace");
        check(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals("ChatAdmin.jar"),"Admin UI loaded from RC JAR");
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server in Admin role");}catch(ClassNotFoundException expected){check(true,"No Server application on Admin classpath");}
        var view=(Parent)type.getConstructor().newInstance();workspace=(AutoCloseable)view;stage=new Stage();stage.setScene(new Scene(view,1120,760));stage.show();
        String password="RcSpamLock!2026";
        try(var reporter=new AccountClient(Platform::runLater,x->{});var target=new AccountClient(Platform::runLater,x->{});var admin=new AccountClient(Platform::runLater,x->{})){
            int a=await(reporter.request("AUTH.REGISTER",p("username","rc.spam.reporter","password",password,"fullName","RC Spam Reporter","email","rc.spam.reporter@example.test","gender","OTHER"))).get("userId").getAsInt();
            int b=await(target.request("AUTH.REGISTER",p("username","rc.spam.target","password",password,"fullName","RC Spam Target","email","rc.spam.target@example.test","gender","OTHER"))).get("userId").getAsInt();
            await(reporter.request("AUTH.LOGIN",p("username","rc.spam.reporter","password",password)));await(target.request("AUTH.LOGIN",p("username","rc.spam.target","password",password)));await(admin.request("AUTH.LOGIN",p("username","admin","password","DemoV1!2026")));
            var chat=new ChatClient(target);long direct=await(chat.openDirect(a));await(chat.send(direct,UUID.randomUUID(),"RC incoming message eligible for report"));int report=await(new SpamClient(reporter).report(b,"SPAM","RC report-lock fixture"));
            ((TextField)root().lookup("#adminLoginUsername")).setText("admin");((TextField)root().lookup("#adminLoginPassword")).setText("DemoV1!2026");button("Đăng nhập").fire();waitFor(()->root().lookup("#adminUsersTable")!=null,"Actual Admin login completes");button("Báo cáo spam").fire();
            waitFor(()->table("#adminM2Rows").getItems().stream().anyMatch(x->x.get("reportId").getAsInt()==report),"Fixture pending report appears beside unrelated reports");var rows=table("#adminM2Rows");rows.getSelectionModel().select(rows.getItems().stream().filter(x->x.get("reportId").getAsInt()==report).findFirst().orElseThrow());snapshot("spam-before-lock.png");confirm("Khóa tài khoản");waitFor(()->rows.getItems().stream().noneMatch(x->x.get("reportId").getAsInt()==report),"Processed report leaves pending list");
            var state=await(admin.request("ADMIN.USERS.LIST",p("query","rc.spam.target","status","LOCKED")));check(state.getAsJsonArray("items").size()==1,"Report lock commits account state");
            check(await(admin.request("ADMIN.SPAM.LIST",p("username","rc.spam.target","status","PROCESSED"))).getAsJsonArray("items").size()==1,"Report becomes PROCESSED in same operation");
            try{await(target.request("ACCOUNT.GET",new JsonObject()));throw new AssertionError("Revoked target still reads account");}catch(CompletionException e){check(e.getCause() instanceof java.io.IOException||e.getCause() instanceof ClientTransport.RemoteError r&&Set.of("SESSION_REVOKED","UNAUTHENTICATED").contains(r.code()),"Target session revoked after report-lock commit");}
            button("Người dùng").fire();((TextField)root().lookup("#adminUserQuery")).setText("rc.spam.target");button("Tải / lọc").fire();waitFor(()->table("#adminUsersTable").getItems().size()==1&&table("#adminUsersTable").getItems().getFirst().get("status").getAsString().equals("LOCKED"),"Admin user filter displays locked target");table("#adminUsersTable").getSelectionModel().selectFirst();confirm("Mở khóa");waitFor(()->table("#adminUsersTable").getItems().getFirst().get("status").getAsString().equals("ACTIVE"),"Admin unlock commits through UI");
            try(var fresh=new AccountClient(Platform::runLater,x->{})){await(fresh.request("AUTH.LOGIN",p("username","rc.spam.target","password",password)));check(true,"Unlocked target can authenticate a new session");}
            check(await(admin.request("ADMIN.SPAM.LIST",p("username","rc.spam.target","status","PROCESSED"))).getAsJsonArray("items").size()==1,"Unlock does not reopen the old processed report");snapshot("spam-target-unlocked.png");
        }
    }
    public static void main(String[]args)throws Exception{
        evidence=Path.of(args[0]);Files.createDirectories(evidence);var error=new AtomicReference<Throwable>();var done=new CountDownLatch(1);
        Platform.startup(()->Platform.runLater(()->{try{run();}catch(Throwable e){error.set(e);e.printStackTrace();}finally{try{if(workspace!=null)workspace.close();}catch(Exception e){error.compareAndSet(null,e);}if(stage!=null)stage.close();Platform.exit();done.countDown();}}));
        if(!done.await(150,TimeUnit.SECONDS)||error.get()!=null)System.exit(1);System.out.println("PASS ReleaseSpamLockUiCheck: "+checks+" (RC Admin report-lock/revoke/unlock via UI; API seed/proof)");
    }
}
