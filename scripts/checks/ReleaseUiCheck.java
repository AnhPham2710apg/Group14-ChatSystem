import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import com.group14.user.UserApp;
import com.group14.user.AuthWorkspace;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Packaged UI components, no SDK/module path or repository resources on the classpath. */
public final class ReleaseUiCheck {
    private static int checks;
    private static Stage window;
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private static final CountDownLatch done=new CountDownLatch(1);
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static Parent root(){return window.getScene().getRoot();}
    private static void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private static void waitFor(BooleanSupplier predicate){long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<until)pulse();check(predicate.getAsBoolean(),"Packaged UI reached expected state");root().applyCss();root().layout();}
    private static Button button(String label){return root().lookupAll(".button").stream().filter(n->n instanceof Button b&&label.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+label));}
    private static void snapshot(String path)throws Exception{
        var image=root().snapshot(null,null);var pixels=image.getPixelReader();
        var buffered=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<buffered.getHeight();y++)for(int x=0;x<buffered.getWidth();x++)buffered.setRGB(x,y,pixels.getArgb(x,y));
        javax.imageio.ImageIO.write(buffered,"png",new java.io.File(path));
    }
    public static void main(String[]args)throws Exception{
        boolean admin=args[0].equalsIgnoreCase("Admin");
        Platform.startup(()->Platform.runLater(()->{
            UserApp app=null;AutoCloseable workspace=null;
            try{
                try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server application leaked into client runtime");}
                catch(ClassNotFoundException expected){check(true,"No server application on packaged client classpath");}
                window=new Stage();
                if(admin){
                    Object live=Class.forName("com.group14.admin.LiveAdminWorkspace").getConstructor().newInstance();
                    workspace=(AutoCloseable)live;window.setScene(new Scene((Parent)live,1100,740));window.show();
                }else{app=new UserApp();app.start(window);}
                root().applyCss();root().layout();
                var directory=java.nio.file.Path.of(args[1]).toAbsolutePath().getParent();
                snapshot(directory.resolve(args[0]+"-login.png").toString());
                ((TextField)root().lookup(admin?"#adminLoginUsername":"#username")).setText(admin?"admin":ReleaseApiCheck.USER);
                ((TextField)root().lookup(admin?"#adminLoginPassword":"#password")).setText(admin?"DemoV1!2026":ReleaseApiCheck.PASSWORD);
                button("Đăng nhập").fire();
                if(admin){
                    waitFor(()->root().lookup("#adminUsersTable") instanceof TableView<?> table&&!table.getItems().isEmpty());
                    check(root().lookup("#adminUsersTable")!=null,"Packaged Admin loads database-backed table");
                }else{
                    waitFor(()->!(root() instanceof AuthWorkspace));
                    check(root().lookup("#messageInput")!=null,"Packaged User loads workspace");
                    var friends=root().lookupAll(".rail-button").stream().filter(n->"Bạn bè".equals(n.getAccessibleText())).findFirst().orElseThrow();
                    ((Button)friends).fire();waitFor(()->root().lookup("#socialPeople") instanceof ListView<?> list&&!list.getItems().isEmpty());
                    check(root().lookup("#liveSocial")!=null,"Packaged social adapter uses real account session");
                }
                snapshot(args[1]);
                System.out.println("PASS ReleaseUiCheck "+args[0]+": "+checks+" (login/social or admin smoke; chat has its own acceptance runner)");
            }catch(Throwable e){failure.set(e);e.printStackTrace();}
            finally{try{if(workspace!=null)workspace.close();if(app!=null)app.stop();if(window!=null)window.close();}catch(Exception e){failure.compareAndSet(null,e);}Platform.exit();done.countDown();}
        }));
        if(!done.await(90,TimeUnit.SECONDS)){System.err.println("FAIL packaged UI watchdog");System.exit(1);}
        if(failure.get()!=null)System.exit(1);
    }
}
