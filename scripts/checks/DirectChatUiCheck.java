import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.social.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.AccountClient;
import com.group14.user.services.ChatClient;
import com.group14.user.services.ChatClient.*;
import com.group14.user.services.GroupClient;
import com.group14.user.transport.ClientTransport;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

/** Two real UserApp windows: social -> DIRECT -> send/event/history and draft/view lifecycle. */
public final class DirectChatUiCheck extends Application {
    private int checks;
    private Stage a,b;
    private UserApp appA,appB;
    private ChatServer server;
    private int aId,bId,cId;
    private static final String PASSWORD="UiDirect!2026";
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));p.setOnFinished(e->Platform.exitNestedEventLoop(key,null));p.play();Platform.enterNestedEventLoop(key);}
    private Parent root(Stage s){var r=s.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier condition){long end=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(20);while(!condition.getAsBoolean()&&System.nanoTime()<end)pulse();check(condition.getAsBoolean(),"UI condition completed");root(a);root(b);}
    private Button button(Stage s,String text){return root(s).lookupAll(".button").stream().filter(n->n instanceof Button v&&(text.equals(v.getText())||text.equals(v.getAccessibleText()))).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    private void login(Stage s,String name){((TextField)root(s).lookup("#username")).setText(name);((TextField)root(s).lookup("#password")).setText(PASSWORD);button(s,"Đăng nhập").fire();waitFor(()->s.getScene().getRoot().lookup("#liveDirectChat")!=null);}
    private LiveDirectPane pane(Stage s){return (LiveDirectPane)root(s).lookup("#liveDirectChat");}
    @SuppressWarnings("unchecked")private ListView<Message> messages(Stage s){return (ListView<Message>)root(s).lookup("#liveMessages");}
    @SuppressWarnings("unchecked")private ListView<Conversation> conversations(Stage s){return (ListView<Conversation>)root(s).lookup("#liveConversations");}
    @SuppressWarnings("unchecked")private ListView<Hit> hits(){return (ListView<Hit>)root(a).lookup("#chatSearchResults");}
    private TextField input(Stage s){return (TextField)root(s).lookup("#messageInput");}
    private void send(Stage s,String text){input(s).setText(text);((Button)root(s).lookup("#sendMessage")).fire();}
    private void rail(Stage s,String destination){var n=root(s).lookupAll(".rail-button").stream().filter(v->destination.equals(v.getAccessibleText())).findFirst().orElseThrow();((Button)n).fire();}
    private void snapshot(Stage s,String name)throws Exception{var img=root(s).snapshot(null,null);var image=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);var reader=img.getPixelReader();for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setRGB(x,y,reader.getArgb(x,y));javax.imageio.ImageIO.write(image,"png",new java.io.File("target/"+name));}
    private <T>T await(CompletableFuture<T> f){waitFor(f::isDone);return f.join();}
    private Hit searchAll(String text){
        var query=(TextField)root(a).lookup("#chatSearch");
        if(!query.getParent().isVisible())button(a,"Tìm trong lịch sử").fire();
        ((CheckBox)query.getParent().lookup(".check-box")).setSelected(true);
        query.setText(text);button(a,"Tìm").fire();
        waitFor(()->hits().getItems().stream().anyMatch(h->h.snippet().contains(text)));
        return hits().getItems().stream().filter(h->h.snippet().contains(text)).findFirst().orElseThrow();
    }
    private boolean selected(Hit hit){
        var message=messages(a).getSelectionModel().getSelectedItem();
        return pane(a).conversation()==hit.conversation()&&message!=null&&message.id()==hit.message();
    }
    private void seedLaterMessagesAndConversations(JdbcDatabase db,long id)throws Exception{
        try(var conn=db.openConnection()){
            try(var s=conn.prepareStatement("""
                    INSERT INTO messages(conversation_id,sender_id,content)
                    SELECT ?,?, 'Newer than AROUND ' || i FROM generate_series(1,35) i""")){
                s.setLong(1,id);s.setInt(2,bId);s.executeUpdate();
            }
            try(var s=conn.prepareStatement("""
                    WITH new_users AS (
                        INSERT INTO users(username,password_hash,full_name,email)
                        SELECT 'uidirect.page.' || i, password_hash, 'Newer chat ' || i, 'uidirect.page.' || i || '@example.test'
                        FROM users CROSS JOIN generate_series(1,50) i WHERE user_id=?
                        RETURNING user_id
                    ), new_chats AS (
                        INSERT INTO conversations(type,user_low_id,user_high_id)
                        SELECT 'DIRECT', ?, user_id FROM new_users RETURNING conversation_id
                    )
                    INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id)
                    SELECT conversation_id,?,1 FROM new_chats""")){
                s.setInt(1,aId);s.setInt(2,aId);s.setInt(3,aId);s.executeUpdate();
            }
            try(var s=conn.prepareStatement("""
                    INSERT INTO messages(conversation_id,sender_id,content)
                    SELECT c.conversation_id,?, 'Newer conversation for paging'
                    FROM conversations c JOIN users peer ON peer.user_id=c.user_high_id
                    WHERE c.user_low_id=? AND peer.username LIKE 'uidirect.page.%'""")){
                s.setInt(1,aId);s.setInt(2,aId);s.executeUpdate();
            }
        }
    }
    @Override public void start(Stage initial){a=initial;Platform.runLater(()->{
        try{
            var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);
            aId=reg.register(new RegistrationRequest("uidirect.a",PASSWORD,"UI Direct A","uidirect.a@example.test","",null,"OTHER"));
            bId=reg.register(new RegistrationRequest("uidirect.b",PASSWORD,"UI Direct B","uidirect.b@example.test","",null,"OTHER"));
            cId=reg.register(new RegistrationRequest("uidirect.c",PASSWORD,"UI Direct C","uidirect.c@example.test","",null,"OTHER"));
            var friends=new FriendshipService(db);friends.accept(bId,1,friends.send(aId,1,bId).friendshipId());
            var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No SMTP");},p->{throw new AssertionError("No provider");});
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig());server.start();
            appA=new UserApp(cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),cb,20000,60000,64,64));
            appB=new UserApp(cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),cb,20000,60000,64,64));
            b=new Stage();appA.start(a);appB.start(b);login(a,"uidirect.a");login(b,"uidirect.b");
            waitFor(()->conversations(a).getItems().isEmpty()&&conversations(b).getItems().isEmpty());
            rail(a,"Bạn bè");waitFor(()->root(a).lookup("#socialPeople") instanceof ListView<?> list&&!list.getItems().isEmpty());
            button(a,"Chat").fire();waitFor(()->pane(a)!=null&&pane(a).conversation()>0);long id=pane(a).conversation();
            waitFor(()->conversations(a).getItems().size()==1);check(conversations(b).getItems().isEmpty(),"B does not see empty DIRECT opened by A");
            a.toFront();send(a,"UI hello DIRECT");waitFor(()->messages(a).getItems().size()==1&&conversations(b).getItems().size()==1);
            conversations(b).getSelectionModel().selectFirst();waitFor(()->messages(b).getItems().size()==1);check(messages(b).getItems().getFirst().content().equals("UI hello DIRECT"),"B displays real committed content");
            b.toFront();send(b,"UI reply from B");waitFor(()->messages(a).getItems().size()==2&&messages(b).getItems().size()==2);
            check(input(a).getText().isEmpty()&&input(b).getText().isEmpty(),"Successful sends clear only original draft");
            input(a).setText("draft A-B kept");rail(a,"Bạn bè");button(a,"← Quay lại trò chuyện").fire();check(input(a).getText().equals("draft A-B kept"),"Social navigation preserves draft");
            pane(a).open(cId,"UI Direct C");waitFor(()->pane(a).conversation()!=id);check(input(a).getText().isEmpty(),"New conversation has its own draft");input(a).setText("draft A-C");
            send(b,"event for another conversation");waitFor(()->input(b).getText().isEmpty());for(int i=0;i<12;i++)pulse();
            check(pane(a).conversation()!=id&&input(a).getText().equals("draft A-C")&&messages(a).getItems().isEmpty(),"Event/list refresh cannot switch current conversation or overwrite draft");
            var original=conversations(a).getItems().stream().filter(c->c.id()==id).findFirst().orElseThrow();conversations(a).getSelectionModel().select(original);waitFor(()->pane(a).conversation()==id&&messages(a).getItems().size()==3);check(input(a).getText().equals("draft A-B kept"),"Switching back restores per-conversation draft");
            ((TextField)root(a).lookup("#chatSearch")).setText("reply");button(a,"Tìm").fire();waitFor(()->root(a).lookup("#chatSearchResults") instanceof ListView<?> list&&!list.getItems().isEmpty());
            ((ListView<?>)root(a).lookup("#chatSearchResults")).getSelectionModel().selectFirst();waitFor(()->messages(a).getSelectionModel().getSelectedItem()!=null);check(messages(a).getSelectionModel().getSelectedItem().content().equals("UI reply from B"),"Search selects actual message via AROUND");
            button(a,"Ẩn tin đã chọn").fire();waitFor(()->messages(a).getItems().size()==2);check(messages(b).getItems().size()==3,"Hide does not remove peer copy");
            var blocks=new BlockService(db);blocks.add(bId,1,aId);send(a,"kept on block");waitFor(()->!((Button)root(a).lookup("#retryMessage")).isDisabled());check(input(a).getText().equals("kept on block"),"Rejected send keeps text and pending nonce");
            blocks.remove(bId,1,aId);((Button)root(a).lookup("#retryMessage")).fire();waitFor(()->messages(b).getItems().stream().anyMatch(m->"kept on block".equals(m.content()))&&input(a).getText().isEmpty());
            check(messages(b).getItems().stream().filter(m->"kept on block".equals(m.content())).count()==1,"Manual retry renders one message");
            input(a).setText("draft during local filtering");
            var filter=(TextField)root(a).lookup("#conversationFilter");filter.setText("no matching conversation");
            check(conversations(a).getItems().isEmpty()&&pane(a).conversation()==id&&input(a).getText().equals("draft during local filtering"),"Filtering the loaded list preserves active conversation and draft");
            filter.clear();check(!conversations(a).getItems().isEmpty(),"Clearing filter restores loaded conversations");
            var details=(Button)root(a).lookup("#toggleChatDetails");details.fire();details.fire();
            check(input(a).getText().equals("draft during local filtering"),"Details toggle preserves draft");
            pane(a).open(cId,"UI Direct C");waitFor(()->pane(a).conversation()!=id);
            var groupFilter=pane(a).getLeft().lookupAll(".toggle-button").stream().filter(n->n instanceof ToggleButton t&&t.getText().equals("Nhóm")).map(n->(ToggleButton)n).findFirst().orElseThrow();
            groupFilter.fire();
            check(conversations(a).getItems().isEmpty(),"Live type filter hides the DIRECT conversations");
            filter.setText("hidden by keyword");
            var filteredHit=searchAll("event for another conversation");
            check(conversations(a).getItems().isEmpty(),"Type and text filters hide the cached search target");
            hits().getSelectionModel().select(filteredHit);waitFor(()->selected(filteredHit));
            check(!groupFilter.isSelected(),"Search clears the type filter");
            check(filter.getText().isEmpty(),"Search clears the text filter");
            check(input(a).getText().equals("draft during local filtering"),"Search restores the target draft: "+input(a).getText());

            try(var account=new AccountClient(Platform::runLater,s->{},cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),cb,20000,60000,64,64))){
                var login=new JsonObject();login.addProperty("username","uidirect.c");login.addProperty("password",PASSWORD);
                await(account.request("AUTH.LOGIN",login));
                var groups=new GroupClient(account);
                var group=await(groups.createGroup("Search access fixture",List.of(aId)));
                await(new ChatClient(account).send(Long.parseLong(group.conversationId()),UUID.randomUUID(),"search permission fixture"));
                var allowed=searchAll("search permission fixture");
                hits().getSelectionModel().select(allowed);waitFor(()->selected(allowed));
                conversations(a).getSelectionModel().select(conversations(a).getItems().stream().filter(c->c.id()==id).findFirst().orElseThrow());
                waitFor(()->pane(a).conversation()==id);
                var revoked=searchAll("search permission fixture");
                await(groups.removeMember(group.groupId(),aId));
                hits().getSelectionModel().select(revoked);
                waitFor(()->((Label)root(a).lookup("#chatNotice")).getText().contains("Không có quyền xem nhóm"));
                check(pane(a).conversation()==id&&input(a).getText().equals("draft during local filtering"),
                        "Revoked search target leaves the active conversation and draft in place");
            }

            seedLaterMessagesAndConversations(db,id);
            pane(a).open(cId,"UI Direct C");waitFor(()->pane(a).conversation()!=id&&conversations(a).getItems().size()==50
                    &&conversations(a).getItems().stream().noneMatch(c->c.id()==id));
            check(input(a).getText().equals("draft A-C"),"Search navigation preserves the draft of the previous conversation");
            var laterPage=searchAll("UI hello DIRECT");
            hits().getSelectionModel().select(laterPage);
            long switched=conversations(a).getItems().getFirst().id();
            conversations(a).getSelectionModel().selectFirst();
            waitFor(()->pane(a).conversation()==switched&&messages(a).getItems().size()==1);
            for(int i=0;i<12;i++)pulse();
            check(pane(a).conversation()==switched,"Pending search cannot replace a manual conversation switch");
            filter.setText("UI Direct");
            var pagedHit=searchAll("UI hello DIRECT");hits().getSelectionModel().select(pagedHit);waitFor(()->selected(pagedHit));
            check(filter.getText().equals("UI Direct"),"Paged search preserves a matching filter");
            check(conversations(a).getSelectionModel().getSelectedItem().id()==id,"Search finds and selects a conversation beyond the first page");
            check(input(a).getText().equals("draft during local filtering"),"Paged search restores the target draft");
            check(messages(a).getItems().stream().noneMatch(m->m.content().equals("Newer than AROUND 35")),"Search displays an old AROUND range");
            snapshot(a,"t8-search-around.png");

            button(b,"Tải lại").fire();waitFor(()->messages(b).getItems().stream().anyMatch(m->m.content().equals("Newer than AROUND 35")));
            int peerMessages=messages(b).getItems().size();
            button(a,"Xóa lịch sử phía tôi").fire();
            var clearDialog=Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot())
                    .filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElseThrow();
            check(clearDialog.getContentText().contains("toàn bộ lịch sử phía bạn"),"CLEAR explains actor-local full history deletion");
            ((Button)clearDialog.lookupButton(ButtonType.OK)).fire();
            waitFor(()->messages(a).getItems().isEmpty()||messages(a).getItems().stream().anyMatch(m->m.content().equals("Newer than AROUND 35")));
            check(messages(a).getItems().isEmpty(),"CLEAR from old AROUND also removes newer messages");
            check(messages(b).getItems().size()==peerMessages,"CLEAR from old AROUND preserves the peer's complete view");
            send(b,"after UI CLEAR");waitFor(()->messages(a).getItems().size()==1&&messages(b).getItems().size()==peerMessages+1);
            check(messages(a).getItems().getFirst().content().equals("after UI CLEAR"),"Only the newly sent message appears after CLEAR");
            send(b,"bulk keep middle");waitFor(()->input(b).getText().isEmpty()&&messages(a).getItems().size()==2);
            send(b,"bulk hide last");waitFor(()->input(b).getText().isEmpty()&&messages(a).getItems().size()==3);
            waitFor(()->messages(b).getItems().stream().anyMatch(m->m.content().equals("bulk hide last")));
            messages(a).getSelectionModel().clearSelection();messages(a).getSelectionModel().selectIndices(0,2);
            check(messages(a).getSelectionModel().getSelectedItems().size()==2,"User can select two non-adjacent messages");
            button(a,"Ẩn tin đã chọn").fire();waitFor(()->messages(a).getItems().size()==1);
            check(messages(a).getItems().getFirst().content().equals("bulk keep middle"),"Bulk HIDE removes only the selected actor-local rows");
            button(b,"Tải lại").fire();waitFor(()->messages(b).getItems().stream().anyMatch(m->m.content().equals("bulk hide last")));
            check(messages(b).getItems().stream().map(Message::content).collect(java.util.stream.Collectors.toSet()).containsAll(List.of("after UI CLEAR","bulk keep middle","bulk hide last")),
                    "Bulk HIDE preserves peer history and unselected content");
            snapshot(a,"t8-history-after-clear.png");
            snapshot(a,"direct-chat-user-a.png");snapshot(b,"direct-chat-user-b.png");
            conversations(a).getItems().add(new Conversation(Long.MAX_VALUE,"GROUP","Unsupported group fixture",0));conversations(a).getSelectionModel().selectLast();
            check(pane(a).conversation()==0&&((Button)root(a).lookup("#sendMessage")).isDisabled(),"Unsupported group selection disables previous DIRECT instead of sending to wrong peer");
            var old=pane(a);var saved=old.snapshot();check(saved.text().values().contains("draft A-C"),"Snapshot retains other-conversation draft");
            button(a,"Đăng xuất").fire();waitFor(()->a.getScene().getRoot() instanceof AuthWorkspace);check(root(a).lookup("#liveDirectChat")==null,"Logout detaches live chat");
            send(b,"event after A logout");waitFor(()->input(b).getText().isEmpty());check(a.getScene().getRoot() instanceof AuthWorkspace,"Late event does not replace authentication");
            System.out.println("PASS DirectChatUiCheck: "+checks+" (two UserApp windows, real AUTH/TLS/PG16; automatic UI check)");
        }catch(Throwable error){error.printStackTrace();System.exit(1);}
        finally{if(appA!=null)appA.stop();if(appB!=null)appB.stop();if(server!=null)server.close();if(a!=null)a.close();if(b!=null)b.close();Platform.exit();}
    });}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(150000);System.err.println("FAIL DirectChatUiCheck watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
