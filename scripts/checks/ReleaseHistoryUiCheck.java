import com.google.gson.*;
import com.group14.user.*;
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
/** Packaged UserApp social mutations and actor-local search/AROUND/CLEAR/multi-HIDE. API peer is a fixture. */
public final class ReleaseHistoryUiCheck {
    private static Stage window;private static UserApp app;private static int checks;private static Path evidence;
    private static final String PASSWORD="RcHistory!2026";
    private static Parent root(){var r=window.getScene().getRoot();r.applyCss();r.layout();return r;}
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private static void waitFor(BooleanSupplier condition,String why){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);while(!condition.getAsBoolean()&&System.nanoTime()<end)pulse();check(condition.getAsBoolean(),why);root();}
    private static <T>T await(CompletableFuture<T> f){waitFor(f::isDone,"Packaged fixture API completes");return f.join();}
    private static JsonObject p(Object...v){var o=new JsonObject();for(int i=0;i<v.length;i+=2){if(v[i+1] instanceof Number n)o.addProperty(v[i].toString(),n);else o.addProperty(v[i].toString(),v[i+1].toString());}return o;}
    private static Button button(String text){return root().lookupAll(".button").stream().filter(n->n instanceof Button b&&(text.equals(b.getText())||text.equals(b.getAccessibleText()))).map(Button.class::cast).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    @SuppressWarnings("unchecked")private static <T>ListView<T> list(String id){return (ListView<T>)root().lookup(id);}
    private static boolean person(String relationship){return ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().stream().anyMatch(x->x.username().equals("rc.history.peer")&&relationship.equals(x.relationship()));}
    private static boolean has(String text){return ReleaseHistoryUiCheck.<ChatClient.Message>list("#liveMessages").getItems().stream().anyMatch(m->text.equals(m.content()));}
    private static void searchPerson(){button("Tìm người").fire();((TextField)root().lookup("#socialQuery")).setText("rc.history.peer");waitFor(()->!ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().isEmpty(),"Search finds real peer identity");}
    private static DialogPane dialog(){return List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);}
    private static void confirm(String action){button(action).fire();waitFor(()->dialog()!=null,"Confirmation shown: "+action);((Button)dialog().lookupButton(ButtonType.OK)).fire();}
    private static List<ChatClient.Message> history(ChatClient chat,long id){var all=new ArrayList<ChatClient.Message>();String cursor=null;int pages=0;do{var page=await(chat.history(id,cursor));all.addAll(page.items());cursor=page.cursor();check(++pages<8,"History pagination bounded");}while(cursor!=null);return all;}
    private static void snapshot(String file)throws Exception{var img=root().snapshot(null,null);var out=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(out,"png",evidence.resolve(file).toFile());}
    private static void run()throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server in client role");}catch(ClassNotFoundException expected){check(true,"Client-only classpath");}
        check(Path.of(UserApp.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals("ChatUser.jar"),"UserApp loaded from RC JAR");
        app=new UserApp();window=new Stage();app.start(window);
        try(var a=new AccountClient(Platform::runLater,x->{});var b=new AccountClient(Platform::runLater,x->{});var c=new AccountClient(Platform::runLater,x->{})){
            int owner=await(a.request("AUTH.REGISTER",p("username","rc.history.reader","password",PASSWORD,"fullName","RC History Reader","email","rc.history.reader@example.test","gender","OTHER"))).get("userId").getAsInt();
            int peer=await(b.request("AUTH.REGISTER",p("username","rc.history.peer","password",PASSWORD,"fullName","RC History Peer","email","rc.history.peer@example.test","gender","OTHER"))).get("userId").getAsInt();
            int other=await(c.request("AUTH.REGISTER",p("username","rc.history.other","password",PASSWORD,"fullName","RC History Other","email","rc.history.other@example.test","gender","OTHER"))).get("userId").getAsInt();
            await(a.request("AUTH.LOGIN",p("username","rc.history.reader","password",PASSWORD)));await(b.request("AUTH.LOGIN",p("username","rc.history.peer","password",PASSWORD)));await(c.request("AUTH.LOGIN",p("username","rc.history.other","password",PASSWORD)));
            ((TextField)root().lookup("#username")).setText("rc.history.reader");((TextField)root().lookup("#password")).setText(PASSWORD);button("Đăng nhập").fire();waitFor(()->root().lookup("#liveDirectChat")!=null,"UI login completes");
            button("Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null,"Social navigation loads");searchPerson();waitFor(()->person("NONE"),"No initial friendship");button("Kết bạn").fire();
            var bs=new SocialClient(b);waitFor(()->person("PENDING_OUT"),"UI invitation commits");var incoming=await(bs.list(SocialClient.Directory.REQUESTS,"rc.history.reader",false,null)).items().getFirst();await(bs.change("FRIEND_REQUESTS.ACCEPT",incoming.friendshipId()));waitFor(()->person("FRIEND"),"Peer acceptance refreshes UI");
            confirm("Hủy kết bạn");waitFor(()->person("NONE"),"Unfriend commits through actual dialog");
            await(bs.change("FRIEND_REQUESTS.SEND",owner));button("Lời mời").fire();waitFor(()->person("PENDING_IN"),"Incoming invitation appears");button("Từ chối").fire();waitFor(()->ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().isEmpty(),"Reject removes invitation");
            await(bs.change("FRIEND_REQUESTS.SEND",owner));waitFor(()->person("PENDING_IN"),"New invitation appears after rejection");button("Đồng ý").fire();button("Bạn bè").fire();waitFor(()->person("FRIEND"),"UI accepts and lists friend");
            confirm("Chặn");waitFor(()->ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().isEmpty(),"Block removes friendship");check(await(bs.list(SocialClient.Directory.SEARCH,"rc.history.reader",false,null)).items().isEmpty(),"Peer cannot search an actor who blocked it");
            try{await(bs.change("FRIEND_REQUESTS.SEND",owner));throw new AssertionError("Blocked peer invited again");}catch(CompletionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&Set.of("FORBIDDEN","NOT_FOUND").contains(r.code()),"Blocked invitation is rejected by Server");}
            button("Đã chặn").fire();waitFor(()->!ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().isEmpty(),"Blocked directory shows peer");button("Bỏ chặn").fire();waitFor(()->ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().isEmpty(),"Unblock commits");
            await(bs.change("FRIEND_REQUESTS.SEND",owner));button("Lời mời").fire();waitFor(()->person("PENDING_IN"),"Post-unblock invitation appears");button("Đồng ý").fire();button("Bạn bè").fire();waitFor(()->person("FRIEND"),"Friend restored");
            check(ReleaseHistoryUiCheck.<SocialClient.Person>list("#socialPeople").getItems().getFirst().online(),"Online state reflects authenticated API peer fixture");snapshot("social-mutations.png");button("Chat").fire();
            var ca=new ChatClient(a);var cb=new ChatClient(b);long direct=await(ca.openDirect(peer));waitFor(()->((LiveDirectPane)root().lookup("#liveDirectChat")).conversation()==direct,"Social Chat opens the real conversation");
            check(await(cb.openDirect(owner))==direct,"Peer explicitly joins before sending the first DIRECT message");
            long old=0;for(int i=0;i<80;i++){var m=await(cb.send(direct,UUID.randomUUID(),i==0?"RC oldest target outside page":"RC history row "+i));if(i==0)old=m.id();}
            waitFor(()->has("RC history row 79"),"Newest message arrives");button("Tải lại").fire();waitFor(()->has("RC history row 79")&&!has("RC oldest target outside page"),"Old target is outside current history page");
            ((TextField)root().lookup("#messageInput")).setText("RC draft survives search");button("Tìm trong lịch sử").fire();var query=(TextField)root().lookup("#chatSearch");query.setText("RC oldest target outside page");button("Tìm").fire();waitFor(()->!ReleaseHistoryUiCheck.<ChatClient.Hit>list("#chatSearchResults").getItems().isEmpty(),"Current-conversation search finds unloaded old message");
            ReleaseHistoryUiCheck.<ChatClient.Hit>list("#chatSearchResults").getSelectionModel().selectFirst();long target=old;waitFor(()->ReleaseHistoryUiCheck.<ChatClient.Message>list("#liveMessages").getSelectionModel().getSelectedItem()!=null&&ReleaseHistoryUiCheck.<ChatClient.Message>list("#liveMessages").getSelectionModel().getSelectedItem().id()==target,"AROUND positions the selected old result");
            check(((TextField)root().lookup("#messageInput")).getText().equals("RC draft survives search"),"Search preserves unsent draft");snapshot("history-around-old.png");
            long cross=await(ca.openDirect(other));await(new ChatClient(c).openDirect(owner));await(new ChatClient(c).send(cross,UUID.randomUUID(),"RC cross conversation target"));
            ((TextField)root().lookup("#conversationFilter")).setText("no-conversation-matches");((CheckBox)query.getParent().lookup(".check-box")).setSelected(true);query.setText("RC cross conversation target");button("Tìm").fire();waitFor(()->ReleaseHistoryUiCheck.<ChatClient.Hit>list("#chatSearchResults").getItems().stream().anyMatch(h->h.conversation()==cross),"Global search finds target hidden by conversation filter");
            ReleaseHistoryUiCheck.<ChatClient.Hit>list("#chatSearchResults").getSelectionModel().selectFirst();waitFor(()->((LiveDirectPane)root().lookup("#liveDirectChat")).conversation()==cross,"Global search navigates actual conversation");check(((TextField)root().lookup("#conversationFilter")).getText().isEmpty(),"Global navigation clears incompatible filter");
            ((LiveDirectPane)root().lookup("#liveDirectChat")).open(peer,"RC History Peer");waitFor(()->((LiveDirectPane)root().lookup("#liveDirectChat")).conversation()==direct,"Return to history fixture");
            query=(TextField)root().lookup("#chatSearch");if(!query.getParent().isVisible())button("Tìm trong lịch sử").fire();((CheckBox)query.getParent().lookup(".check-box")).setSelected(false);query.setText("RC oldest target outside page");button("Tìm").fire();waitFor(()->!ReleaseHistoryUiCheck.<ChatClient.Hit>list("#chatSearchResults").getItems().isEmpty(),"Old search can be repeated before CLEAR");ReleaseHistoryUiCheck.<ChatClient.Hit>list("#chatSearchResults").getSelectionModel().selectFirst();waitFor(()->has("RC oldest target outside page"),"CLEAR starts from old AROUND view");
            confirm("Xóa lịch sử phía tôi");waitFor(()->ReleaseHistoryUiCheck.<ChatClient.Message>list("#liveMessages").getItems().isEmpty(),"CLEAR deletes all actor-local history including newer unloaded rows");check(history(ca,direct).isEmpty()&&history(cb,direct).size()==80,"CLEAR preserves all eighty peer messages");
            for(String text:List.of("RC hide first","RC keep middle","RC hide last"))await(cb.send(direct,UUID.randomUUID(),text));waitFor(()->ReleaseHistoryUiCheck.<ChatClient.Message>list("#liveMessages").getItems().size()==3,"Three new messages arrive after CLEAR");
            var messages=ReleaseHistoryUiCheck.<ChatClient.Message>list("#liveMessages");messages.getSelectionModel().selectIndices(0,2);check(messages.getSelectionModel().getSelectedItems().size()==2,"Two non-adjacent messages can be selected");button("Ẩn tin đã chọn").fire();waitFor(()->messages.getItems().size()==1&&has("RC keep middle"),"Multi-HIDE removes only selected rows");check(history(cb,direct).size()==83&&history(ca,direct).size()==1,"Multi-HIDE preserves complete peer history");snapshot("history-clear-hide.png");
        }
    }
    public static void main(String[]args)throws Exception{
        evidence=Path.of(args[0]);Files.createDirectories(evidence);var failed=new AtomicReference<Throwable>();var done=new CountDownLatch(1);
        Platform.startup(()->Platform.runLater(()->{try{run();}catch(Throwable e){failed.set(e);e.printStackTrace();try{snapshot("failure.png");}catch(Exception ignored){}}finally{if(app!=null)app.stop();if(window!=null)window.close();Platform.exit();done.countDown();}}));
        if(!done.await(240,TimeUnit.SECONDS)||failed.get()!=null)System.exit(1);System.out.println("PASS ReleaseHistoryUiCheck: "+checks+" (RC UserApp controls, social mutations/search/AROUND/CLEAR/multi-HIDE; API peer fixture)");
    }
}
