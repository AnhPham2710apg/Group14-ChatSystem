import com.google.gson.JsonObject;
import com.group14.common.protocol.KeyProtocol.Device;
import com.group14.user.AuthWorkspace;
import com.group14.user.UserApp;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** One real UserApp per process, exclusively from the extracted candidate User ZIP. */
public final class ReleaseE2eePairUiCheck {
    private static final String OWNER="rc.e2ee.owner", MEMBER="rc.e2ee.member", PASSWORD="RcUi-fixture!2026";
    private static final String GROUP="RC E2EE two UserApp JVMs", HELLO="RC mã hóa xin chào 🔑", REPLY="RC trả lời mã hóa ✅";
    private static final String GAP="RC secret during absence", REJOIN="RC sau khi vào lại", REOPEN="RC sau mở lại JVM", FINAL="RC sau người cấp khóa rời nhóm";
    private static Stage window;private static UserApp app;private static Path sync;private static Properties fixture;
    private static String mode;private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static Parent root(){var r=window.getScene().getRoot();r.applyCss();r.layout();return r;}
    private static void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private static void waitFor(BooleanSupplier condition,String why){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(40);while(!condition.getAsBoolean()&&System.nanoTime()<end)pulse();check(condition.getAsBoolean(),why);root();}
    private static void signal(String name,String value)throws Exception{Path tmp=sync.resolve(name+"."+ProcessHandle.current().pid()+".tmp");Files.writeString(tmp,value);Files.move(tmp,sync.resolve(name),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
    private static void marker(String name)throws Exception{signal(name,"ok");}
    private static String read(String name){try{return Files.readString(sync.resolve(name));}catch(Exception e){throw new CompletionException(e);}}
    private static void awaitMarker(String name){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(100);while(!Files.exists(sync.resolve(name))&&System.nanoTime()<end)pulse();check(Files.exists(sync.resolve(name)),"Peer process phase: "+name);}
    private static Button control(String id){return (Button)root().lookup(id);}
    private static Button caption(String value){return root().lookupAll(".button").stream().filter(n->n instanceof Button b&&value.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked")private static ListView<ChatClient.Conversation> conversations(){return (ListView<ChatClient.Conversation>)root().lookup("#liveConversations");}
    @SuppressWarnings("unchecked")private static ListView<ChatClient.Message> messages(){return (ListView<ChatClient.Message>)root().lookup("#liveMessages");}
    private static TextField draft(){return (TextField)root().lookup("#messageInput");}
    private static Label keyStatus(){return (Label)root().lookup("#groupKeyStatus");}
    private static boolean visibleBubble(String text){return root().lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&text.equals(l.getText())&&(l.getStyleClass().contains("bubble-sent")||l.getStyleClass().contains("bubble-received")));}
    private static boolean rendered(String text){
        if(visibleBubble(text))return true;
        // ListView virtualizes off-screen cells; inspect every loaded row through real scrolling.
        for(int i=0;i<messages().getItems().size();i++){messages().scrollTo(i);pulse();root();if(visibleBubble(text))return true;}
        return false;
    }
    private static void send(String text){draft().setText(text);waitFor(()->!control("#sendMessage").isDisabled(),"Encrypted send permitted by an active verified epoch");control("#sendMessage").fire();waitFor(()->rendered(text)&&draft().getText().isEmpty(),"Encrypted send commits and only its original draft clears");}
    private static DialogPane dialog(String selector){return Window.getWindows().stream().filter(w->w instanceof Stage s&&s.getOwner()==window).map(Window::getScene).filter(Objects::nonNull).map(Scene::getRoot).filter(r->r instanceof DialogPane&&r.lookup(selector)!=null).map(DialogPane.class::cast).findFirst().orElse(null);}
    private static void dialogButton(DialogPane p,String text){p.getButtonTypes().stream().map(p::lookupButton).filter(n->n instanceof Button b&&text.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow().fire();}
    private static String openDevice(){
        waitFor(()->control("#openDeviceKeys")!=null&&control("#openDeviceKeys").isVisible()&&!control("#openDeviceKeys").isDisabled(),"Key controls available in actual UserApp");
        control("#openDeviceKeys").fire();waitFor(()->dialog("#deviceStorePassword")!=null,"Keystore password dialog opens");
        var p=dialog("#deviceStorePassword");((PasswordField)p.lookup("#deviceStorePassword")).setText(PASSWORD+"-store");dialogButton(p,"Mở khóa");
        waitFor(()->!control("#openDeviceKeys").isDisabled()&&control("#openDeviceKeys").getText().equals("Dấu vân tay thiết bị"),"Same local keystore unlocked and device registered");
        control("#openDeviceKeys").fire();waitFor(()->dialog("#localDeviceFingerprint")!=null,"Local fingerprint dialog opens");
        var own=dialog("#localDeviceFingerprint");String value=((TextField)own.lookup("#localDeviceFingerprint")).getText();dialogButton(own,"Đóng");return value;
    }
    @SuppressWarnings("unchecked")private static void verify(int user,String fingerprint,boolean wrongFirst){
        waitFor(()->!control("#verifyGroupDevice").isDisabled(),"Fingerprint verification available");control("#verifyGroupDevice").fire();
        waitFor(()->dialog("#verifyGroupDeviceFingerprint")!=null,"Verification opens even for departed historical signer");
        var p=dialog("#verifyGroupDeviceFingerprint");var choices=(ComboBox<Device>)p.lookup("#verifyGroupDeviceChoice");
        var candidate=choices.getItems().stream().filter(d->d.userId()==user).findFirst().orElseThrow(()->new AssertionError("Expected authorized signer is not offered"));choices.getSelectionModel().select(candidate);
        var value=(TextField)p.lookup("#verifyGroupDeviceFingerprint");
        if(wrongFirst){value.setText(Base64.getEncoder().encodeToString(new byte[32]));dialogButton(p,"Xác minh");check(dialog("#verifyGroupDeviceFingerprint")!=null,"Incorrect independent fingerprint remains rejected");}
        value.setText(fingerprint);dialogButton(p,"Xác minh");waitFor(()->dialog("#verifyGroupDeviceFingerprint")==null,"Correct independent fingerprint accepted");
    }
    private static void publish(){waitFor(()->control("#publishGroupKey").isVisible()&&!control("#publishGroupKey").isDisabled(),"Current owner can publish the pending epoch");control("#publishGroupKey").fire();waitFor(()->keyStatus().getText().contains("Đã nhận khóa"),"Owner receives the newly activated epoch");}
    private static void snapshot(String name)throws Exception{var image=root().snapshot(null,null);var out=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);var pixels=image.getPixelReader();for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,pixels.getArgb(x,y));javax.imageio.ImageIO.write(out,"png",sync.resolve(name).toFile());}
    private static <T>T await(CompletableFuture<T> f){waitFor(f::isDone,"Authenticated fixture API completed");return f.join();}
    private static JsonObject payload(String...pairs){var p=new JsonObject();for(int i=0;i<pairs.length;i+=2)p.addProperty(pairs[i],pairs[i+1]);return p;}
    private static int id(String key){return Integer.parseInt(fixture.getProperty(key));}
    private static void chooseGroup(){waitFor(()->conversations()!=null&&conversations().getItems().stream().anyMatch(c->c.id()==Long.parseLong(fixture.getProperty("conversation"))),"Shared encrypted group is loaded from Server JAR");conversations().getSelectionModel().select(conversations().getItems().stream().filter(c->c.id()==Long.parseLong(fixture.getProperty("conversation"))).findFirst().orElseThrow());}
    private static void encryptedFrames(){check(!messages().getItems().isEmpty()&&messages().getItems().stream().allMatch(ChatClient.Message::encrypted),"Fixture contains actual encrypted messages");check(messages().getItems().stream().filter(ChatClient.Message::encrypted).allMatch(m->m.content()==null&&m.encryptedContent()!=null),"Encrypted DTOs expose ciphertext without transport plaintext");check(root().lookup("#llmToggle") instanceof ToggleButton t&&t.isDisabled(),"AI entry exists and is disabled for E2EE");}
    private static void owner()throws Exception{
        waitFor(()->control("#groupEncryptionMode")!=null&&control("#groupEncryptionMode").isVisible(),"Owner encryption control available");control("#groupEncryptionMode").fire();
        waitFor(()->Window.getWindows().stream().anyMatch(w->w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane),"Encryption confirmation opens");
        var confirmation=Window.getWindows().stream().filter(w->w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElseThrow();((Button)confirmation.lookupButton(ButtonType.OK)).fire();
        waitFor(()->keyStatus()!=null&&keyStatus().isManaged(),"E2EE is enabled through UI");signal("owner.fingerprint",openDevice());
        awaitMarker("member.fingerprint");check(Long.parseLong(read("member1.pid"))!=ProcessHandle.current().pid(),"Owner and member are different UserApp JVMs");
        verify(id("member"),read("member.fingerprint"),false);publish();awaitMarker("member.verified");send(HELLO);
        waitFor(()->rendered(REPLY),"Reply decrypted from another UserApp JVM");encryptedFrames();snapshot("owner-active.png");awaitMarker("member.exchange");
        try(var api=new AccountClient(Runnable::run,s->{})){
            await(api.request("AUTH.LOGIN",payload("username",OWNER,"password",PASSWORD)));var groups=new GroupClient(api);
            await(groups.removeMember(id("group"),id("member")));awaitMarker("member.removed");publish();send(GAP);
            await(groups.addMembers(id("group"),List.of(id("member"))));publish();send(REJOIN);awaitMarker("member1.done");
            awaitMarker("member2.ready");waitFor(()->rendered(REOPEN),"New member JVM decrypts and replies using the same device");
            await(groups.leaveGroup(id("group"),id("member")));marker("owner.left");awaitMarker("member3.done");
            for(int i=0;i<15;i++)pulse();check(!rendered(FINAL),"Departed owner receives no new encrypted message");
            var denied=new KeyClient(api).mine(id("group"));waitFor(denied::isDone,"Departed owner key request finishes");
            try{denied.join();throw new AssertionError("Departed owner received new envelopes");}catch(CompletionException expected){check(expected.getCause() instanceof ClientTransport.RemoteError e&&e.code().equals("NOT_FOUND"),"MINE permission remains closed to the departed owner");}
        }
        marker("owner.done");
    }
    private static void member1()throws Exception{
        signal("member.fingerprint",openDevice());awaitMarker("owner.fingerprint");verify(id("owner"),read("owner.fingerprint"),true);
        waitFor(()->keyStatus().getText().contains("Đã nhận khóa"),"Member receives and unwraps verified epoch");marker("member.verified");
        draft().setText("member unsent draft");waitFor(()->rendered(HELLO),"Member renders plaintext only after local decryption");check(draft().getText().equals("member unsent draft"),"Incoming encrypted event preserves member draft");send(REPLY);encryptedFrames();snapshot("member-active.png");marker("member.exchange");
        waitFor(()->control("#sendMessage").isDisabled()&&!rendered(HELLO),"Removal disables sending and clears unauthorized live view");marker("member.removed");
        waitFor(()->rendered(REJOIN)&&rendered(HELLO),"Rejoin restores previously authorized encrypted history");check(!rendered(GAP),"Rejoin never reveals absence interval");marker("member1.done");
    }
    private static void member2()throws Exception{
        check(openDevice().equals(read("member.fingerprint")),"Reopened process retains original recipient device fingerprint");verify(id("owner"),read("owner.fingerprint"),false);
        waitFor(()->rendered(HELLO)&&rendered(REPLY)&&rendered(REJOIN),"Reopened process decrypts prior authorized history without cached keys");check(!rendered(GAP),"Reopened process still hides the absence gap");send(REOPEN);marker("member2.ready");awaitMarker("owner.left");marker("member2.done");
    }
    private static void recovered(boolean restored)throws Exception{
        check(openDevice().equals(read("member.fingerprint")),"Creator-left/restore uses the same persistent recipient store");
        waitFor(()->keyStatus()!=null&&keyStatus().isManaged(),"Encrypted key status available");check(!rendered(HELLO),"Historical sender is not auto-trusted after process restart");
        verify(id("owner"),read("owner.fingerprint"),true);waitFor(()->rendered(HELLO)&&rendered(REPLY)&&rendered(REJOIN)&&rendered(REOPEN),"Departed creator can be independently verified to recover authorized history");check(!rendered(GAP),"Creator-left/restore keeps absence ciphertext inaccessible");
        if(!restored){check(control("#sendMessage").isDisabled(),"Retired epoch cannot enable sending");publish();send(FINAL);marker("member3.done");awaitMarker("owner.done");}
        else waitFor(()->rendered(FINAL),"Encrypted final message survives database restore");check(messages().getItems().size()==5,"Only five authorized fixture messages exist; the absence-gap row is not returned");
        encryptedFrames();snapshot(restored?"member-restored.png":"member-creator-left.png");
    }
    private static void setup()throws Exception{
        try(var a=new AccountClient(Runnable::run,s->{});var b=new AccountClient(Runnable::run,s->{})){
            var pa=payload("username",OWNER,"password",PASSWORD,"fullName","RC E2EE Owner","email","rc.owner@example.test","gender","OTHER");
            var pb=payload("username",MEMBER,"password",PASSWORD,"fullName","RC E2EE Member","email","rc.member@example.test","gender","OTHER");
            int owner=a.request("AUTH.REGISTER",pa).get(20,TimeUnit.SECONDS).get("userId").getAsInt();int member=b.request("AUTH.REGISTER",pb).get(20,TimeUnit.SECONDS).get("userId").getAsInt();
            a.request("AUTH.LOGIN",payload("username",OWNER,"password",PASSWORD)).get(20,TimeUnit.SECONDS);
            var group=new GroupClient(a).createGroup(GROUP,List.of(member)).get(20,TimeUnit.SECONDS);
            var p=new Properties();p.setProperty("owner",Integer.toString(owner));p.setProperty("member",Integer.toString(member));p.setProperty("group",Integer.toString(group.groupId()));p.setProperty("conversation",group.conversationId());try(var out=Files.newOutputStream(sync.resolve("fixture.properties"))){p.store(out,"Public fixture IDs only; no private keys or passwords");}
        }
        System.out.println("PASS packaged E2EE UI fixture setup");
    }
    public static void main(String[]args)throws Exception{
        mode=args[0];sync=Path.of(args[1]);Files.createDirectories(sync);
        if(mode.equals("setup")){setup();return;}
        fixture=new Properties();try(var in=Files.newInputStream(sync.resolve("fixture.properties"))){fixture.load(in);}
        var failed=new AtomicReference<Throwable>();var done=new CountDownLatch(1);Thread.setDefaultUncaughtExceptionHandler((t,e)->{failed.compareAndSet(null,e);e.printStackTrace();});
        Platform.startup(()->Platform.runLater(()->{
            try{
                try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server classes leaked into User ZIP");}catch(ClassNotFoundException expected){check(true,"Client-only packaged classpath");}
                var source=Path.of(UserApp.class.getProtectionDomain().getCodeSource().getLocation().toURI());check(source.getFileName().toString().equals("ChatUser.jar"),"Real UserApp is loaded from candidate JAR, never source classes");
                signal(mode+".pid",Long.toString(ProcessHandle.current().pid()));app=new UserApp();window=new Stage();app.start(window);
                ((TextField)root().lookup("#username")).setText(mode.equals("owner")?OWNER:MEMBER);((TextField)root().lookup("#password")).setText(PASSWORD);caption("Đăng nhập").fire();
                waitFor(()->!(root() instanceof AuthWorkspace)&&conversations()!=null,"UserApp authenticates through packaged Server TLS");chooseGroup();
                if(mode.equals("owner"))owner();else if(mode.equals("member1"))member1();else if(mode.equals("member2"))member2();else recovered(mode.equals("restored"));
            }catch(Throwable e){failed.compareAndSet(null,e);e.printStackTrace();try{snapshot(mode+"-failure.png");}catch(Exception ignored){}}
            finally{if(app!=null)app.stop();if(window!=null)window.close();Platform.exit();done.countDown();}
        }));
        if(!done.await(mode.equals("owner")?480:220,TimeUnit.SECONDS)){System.err.println("FAIL packaged E2EE UserApp process watchdog: "+mode);System.exit(1);}
        if(failed.get()!=null)System.exit(1);
        System.out.println("PASS ReleaseE2eePairUiCheck "+mode+": "+checks+" (actual extracted UserApp JAR in an independent JVM, TLS/PG16/client crypto; pid="+ProcessHandle.current().pid()+")");
    }
}