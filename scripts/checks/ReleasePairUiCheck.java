import com.group14.user.AuthWorkspace;
import com.group14.user.UserApp;
import com.group14.user.services.ChatClient.Conversation;
import com.group14.user.services.ChatClient.Message;
import com.group14.user.services.SocialClient.Person;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** One real UserApp per JVM, using extracted User.jar/lib and the separately running Server.jar. */
public final class ReleasePairUiCheck {
    private static Stage window;
    private static int checks;
    private static final String HELLO="packaged two-JVM UI hello", REPLY="packaged two-JVM UI reply";
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static Parent root(){var r=window.getScene().getRoot();r.applyCss();r.layout();return r;}
    private static void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private static void waitFor(BooleanSupplier condition,String why){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);while(!condition.getAsBoolean()&&System.nanoTime()<end)pulse();check(condition.getAsBoolean(),why);root();}
    private static Button button(String label){return root().lookupAll(".button").stream().filter(n->n instanceof Button b&&label.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+label));}
    @SuppressWarnings("unchecked") private static ListView<Conversation> conversations(){return (ListView<Conversation>)root().lookup("#liveConversations");}
    @SuppressWarnings("unchecked") private static ListView<Message> messages(){return (ListView<Message>)root().lookup("#liveMessages");}
    @SuppressWarnings("unchecked") private static ListView<Person> people(){return (ListView<Person>)root().lookup("#socialPeople");}
    private static TextField draft(){return (TextField)root().lookup("#messageInput");}
    private static boolean has(String text){return messages()!=null&&messages().getItems().stream().anyMatch(m->text.equals(m.content()));}
    private static void send(String text){draft().setText(text);((Button)root().lookup("#sendMessage")).fire();}
    private static void rail(String label){((Button)root().lookupAll(".rail-button").stream().filter(n->label.equals(n.getAccessibleText())).findFirst().orElseThrow()).fire();}
    private static void snapshot(Path path)throws Exception{
        var image=root().snapshot(null,null);var pixels=image.getPixelReader();
        var out=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,pixels.getArgb(x,y));
        javax.imageio.ImageIO.write(out,"png",path.toFile());
    }
    public static void main(String[]args)throws Exception{
        boolean peer=args[0].equals("peer");Path sync=Path.of(args[1]);
        var failure=new AtomicReference<Throwable>();var done=new CountDownLatch(1);
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{failure.compareAndSet(null,error);error.printStackTrace();});
        Platform.startup(()->Platform.runLater(()->{
            UserApp app=null;
            try{
                try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server classes leaked into client");}
                catch(ClassNotFoundException expected){check(true,"Extracted client application classes only");}
                app=new UserApp();window=new Stage();app.start(window);
                ((TextField)root().lookup("#username")).setText(peer?"package.friend":ReleaseApiCheck.USER);
                ((TextField)root().lookup("#password")).setText(peer?"PackageOld!2026":ReleaseApiCheck.PASSWORD);
                button("Đăng nhập").fire();
                waitFor(()->!(root() instanceof AuthWorkspace)&&conversations()!=null&&!conversations().getItems().isEmpty(),"Real packaged login loads conversations");
                var direct=conversations().getItems().stream().filter(c->"DIRECT".equals(c.type())).findFirst().orElseThrow();
                conversations().getSelectionModel().select(direct);
                waitFor(()->has("packaged process hello"),"Existing committed history loads through UI");
                if(peer){
                    draft().setText("peer unsent draft preserved");
                    Files.writeString(sync.resolve("peer.ready"),Long.toString(ProcessHandle.current().pid()));
                    waitFor(()->has(HELLO),"Peer UI receives sender JVM event");
                    check(draft().getText().equals("peer unsent draft preserved"),"Incoming event preserves unsent peer draft");
                    send(REPLY);waitFor(()->has(REPLY)&&draft().getText().isEmpty(),"Peer reply committed and draft cleared");
                    snapshot(sync.resolve("peer-chat.png"));
                    Files.writeString(sync.resolve("peer.complete"),"ok");
                    waitFor(()->Files.exists(sync.resolve("sender.verified")),"Sender confirms reply and online presence before peer closes");
                }else{
                    waitFor(()->Files.exists(sync.resolve("peer.ready")),"Independent peer JVM is logged in");
                    long peerPid=Long.parseLong(Files.readString(sync.resolve("peer.ready")));
                    check(peerPid!=ProcessHandle.current().pid(),"Two UserApp instances have different process IDs");
                    send(HELLO);waitFor(()->has(REPLY)&&draft().getText().isEmpty(),"Sender UI receives reply across client JVMs");
                    check(messages().getItems().stream().filter(m->HELLO.equals(m.content())).count()==1,"One committed sender message rendered");
                    snapshot(sync.resolve("sender-chat.png"));
                    draft().setText("sender draft survives social navigation");rail("Bạn bè");
                    waitFor(()->people()!=null&&people().getItems().stream().anyMatch(Person::online),"Friend online status reflects independent peer JVM");
                    waitFor(()->Files.exists(sync.resolve("peer.complete")),"Peer finished its UI assertions");
                    Files.writeString(sync.resolve("sender.verified"),"ok");
                    waitFor(()->people().getItems().size()==1&&!people().getItems().getFirst().online(),"Last peer socket close updates offline presence");
                    snapshot(sync.resolve("sender-social-offline.png"));
                    button("← Quay lại trò chuyện").fire();
                    check(draft().getText().equals("sender draft survives social navigation"),"Social navigation preserves per-conversation draft");
                }
            }catch(Throwable error){failure.compareAndSet(null,error);error.printStackTrace();}
            finally{try{if(app!=null)app.stop();if(window!=null)window.close();}catch(Throwable error){failure.compareAndSet(null,error);}Platform.exit();done.countDown();}
        }));
        if(!done.await(150,TimeUnit.SECONDS)){System.err.println("FAIL two-process packaged UI watchdog");System.exit(1);}
        if(failure.get()!=null)System.exit(1);
        System.out.println("PASS ReleasePairUiCheck "+args[0]+": "+checks+" (separate UserApp JVM; extracted User.jar/lib; real AUTH/TLS/PG16; no live SMTP/LLM)");
    }
}
