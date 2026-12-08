import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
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
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import java.util.prefs.Preferences;

/** Native JavaFX controls against local TLS/PG16; provider is explicitly a deterministic test double. */
public final class CompletionUiCheck extends Application {
    private int checks;
    private static final AtomicReference<Throwable> backgroundFailure=new AtomicReference<>();
    private Stage stage;
    private ChatServer server;
    private AccountClient account;
    private SocialPane social;
    private UserWorkspace workspace;
    private PresencePublisher presence;
    private final Preferences llmPrefs=Preferences.userNodeForPackage(UserWorkspace.class);
    private final List<String> fixturePrefs=new ArrayList<>();
    private record AiRequest(String action, JsonObject payload) {}
    private final List<AiRequest> aiRequests=new CopyOnWriteArrayList<>();
    private final AtomicLong lastGeneration=new AtomicLong();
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
    private <T> T await(CompletableFuture<T> future){waitFor(future::isDone);return future.join();}
    private void observeFor(long millis){long until=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(millis);while(System.nanoTime()<until)pulse();}
    private void lookupSettings(){((Button)workspace.root().lookup("#openSettings")).fire();layout();}
    private void layout(){stage.getScene().getRoot().applyCss();stage.getScene().getRoot().layout();}
    private CheckBox toggle(String id){return (CheckBox)workspace.root().lookup("#"+id);}
    @SuppressWarnings("unchecked") private ComboBox<String> voice(){return (ComboBox<String>)workspace.root().lookup("#llmStyle");}
    @SuppressWarnings("unchecked") private ListView<ChatClient.Conversation> conversations(){return (ListView<ChatClient.Conversation>)workspace.root().lookup("#liveConversations");}
    private void choose(long id){
        waitFor(()->conversations().getItems().stream().anyMatch(c->c.id()==id));
        conversations().getSelectionModel().select(conversations().getItems().stream().filter(c->c.id()==id).findFirst().orElseThrow());
    }
    private Button send(){return (Button)workspace.root().lookup("#sendMessage");}
    private String notice(){return ((Label)workspace.root().lookup("#chatNotice")).getText();}
    private void key(TextField input,KeyCode code){Event.fireEvent(input,new KeyEvent(KeyEvent.KEY_PRESSED,"","",code,false,false,false,false));}
    private void replyToConsent(ButtonType decision){waitFor(()->consent()!=null);((Button)consent().lookupButton(decision)).fire();}
    private void screenshot(String file) throws Exception {
        layout();
        var image=stage.getScene().getRoot().snapshot(null,null);
        var png=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        if(!ImageIO.write(png,"png",Path.of("target",file).toFile()))throw new AssertionError("PNG writer unavailable");
    }
    private void installObservedLlm(Dispatcher dispatcher,LlmService service){
        // CompletionCheck exercises the production handlers. Record each UI request here, including context-only calls.
        for(String action:List.of("LLM.CONTEXT","LLM.SUGGEST","LLM.REWRITE"))dispatcher.on(action,(connection,payload)->{
            aiRequests.add(new AiRequest(action,payload.deepCopy()));
            long id=payload.get("conversationId").getAsLong();
            var proof=connection.requireSession();
            var result=new JsonObject();
            try{
                if(action.equals("LLM.CONTEXT")){
                    result.add("messages",Protocol.GSON.toJsonTree(service.preview(proof.userId(),proof.authVersion(),id)));
                }else{
                    boolean rewrite=action.equals("LLM.REWRITE");
                    var ids=new ArrayList<Long>();
                    payload.getAsJsonArray("contextMessageIds").forEach(value->ids.add(value.getAsLong()));
                    String text=service.generate(proof.userId(),proof.authVersion(),id,payload.get("draft").getAsString(),
                        payload.get("style").getAsString(),ids,payload.get("consent").getAsBoolean(),rewrite);
                    if(rewrite)result.addProperty("rewrittenText",text);
                    else result.add("suggestions",Protocol.GSON.toJsonTree(List.of(text)));
                }
            }catch(LlmException e){throw new ProtocolException(e.code(),e.getMessage());}
            return result;
        });
    }
    private void openWorkspace(AccountClient client,int actor){
        try{workspace=new UserWorkspace();}catch(java.io.IOException e){throw new AssertionError(e);}
        workspace.connectDirect(new ChatClient(client),actor,LiveDirectPane.Drafts.empty());
        workspace.connectGroups(client,actor);
        workspace.connectLlm(new LlmClient(client));
        workspace.installSessionActions(new Button("Nhóm"),new Button("Đăng xuất"));
        var content=new BorderPane(workspace.root());
        content.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
        stage.getScene().setRoot(content);
        layout();
    }
    private boolean containsMessage(ChatClient client,long conversation,String text){
        return await(client.history(conversation,null)).items().stream().anyMatch(message->text.equals(message.content()));
    }
    private long requests(String action){return aiRequests.stream().filter(row->action.equals(row.action())).count();}
    private void waitForProvider(){waitFor(()->System.nanoTime()-lastGeneration.get()>=TimeUnit.MILLISECONDS.toNanos(10100));}

    private void checkAi(JdbcDatabase db,int actor,int peer,long conversation,AccountClient peerAccount,
                         AtomicBoolean entered,CountDownLatch release) throws Exception {
        var peerChat=new ChatClient(peerAccount);
        var encrypted=await(new GroupClient(account).createGroup("Nhóm kiểm chứng mã hóa",List.of(peer)));
        try(var connection=db.openConnection();var update=connection.prepareStatement("UPDATE chat_groups SET is_encrypted=true WHERE group_id=?")){
            update.setInt(1,encrypted.groupId());update.executeUpdate();
        }
        long encryptedId=Long.parseLong(encrypted.conversationId());
        openWorkspace(account,actor);
        var draft=(TextField)workspace.root().lookup("#messageInput");
        var attachment=(javafx.scene.Parent)workspace.root().lookup("#llmComposer");
        check(attachment!=null&&!attachment.isVisible()&&!attachment.isManaged()&&attachment.getChildrenUnmodifiable().isEmpty(),"Chat has only the invisible AI attachment");
        check(workspace.root().lookupAll(".combo-box").stream().noneMatch(javafx.scene.Node::isVisible)
            && workspace.root().lookupAll(".button").stream().noneMatch(n->n instanceof Button b&&b.getText().matches("Gợi ý trả lời|Sửa văn phong|Hủy AI|Dùng gợi ý")),"Chat renders no old AI controls");
        choose(conversation);
        observeFor(1000);
        check(aiRequests.isEmpty(),"Disabled AI makes no request on open");
        await(peerChat.send(conversation,UUID.randomUUID(),"Bạn gửi lịch giúp mình nhé."));
        observeFor(1000);
        check(aiRequests.isEmpty(),"Disabled AI makes no request on a peer message with blank draft");
        draft.setText("Tin gửi khi AI tắt");send().fire();waitFor(()->draft.getText().isEmpty());
        check(containsMessage(peerChat,conversation,"Tin gửi khi AI tắt")&&aiRequests.isEmpty(),"Disabled AI sends normally with no LLM actions");

        lookupSettings();
        check(!toggle("llmSuggest").isSelected()&&!toggle("llmRewrite").isSelected(),"Both switches default off");
        check("Trung tính".equals(voice().getConverter().toString(voice().getValue())),"Style uses shared localized labels");
        toggle("llmSuggest").fire();replyToConsent(ButtonType.CANCEL);
        check(!toggle("llmSuggest").isSelected()&&aiRequests.isEmpty(),"Cancel reverses first opt-in without an AI request");
        toggle("llmSuggest").fire();replyToConsent(ButtonType.OK);
        voice().getSelectionModel().select("FORMAL");
        workspace.showChat();
        waitFor(()->draft.getPromptText().equals("Gợi ý: Mình sẽ gửi lịch sớm. (Tab để dùng)"));
        check(requests("LLM.CONTEXT")==1&&requests("LLM.SUGGEST")==1&&draft.getText().isEmpty(),"Opening chat fetches context and displays a suggestion without editing draft");
        screenshot("t9-chat-suggestion.png");
        draft.requestFocus();key(draft,KeyCode.TAB);
        check(draft.getText().equals("Mình sẽ gửi lịch sớm.")&&!containsMessage(peerChat,conversation,draft.getText()),"Tab inserts suggestion without sending");
        draft.clear();
        await(peerChat.send(conversation,UUID.randomUUID(),"Nhớ thêm địa chỉ họp mới."));
        waitFor(()->draft.getPromptText().equals("Gợi ý: Mình sẽ gửi địa chỉ họp mới. (Tab để dùng)"));
        check(requests("LLM.CONTEXT")>=2&&requests("LLM.SUGGEST")>=2,"Peer MESSAGE.CREATED refreshes the suggestion despite cooldown");
        draft.setText("Bản nháp đang nhập");
        int beforeTyping=aiRequests.size();
        await(peerChat.send(conversation,UUID.randomUUID(),"Thêm tin khi đang soạn."));
        observeFor(1100);
        check(aiRequests.size()==beforeTyping&&draft.getText().equals("Bản nháp đang nhập"),"Peer message does not request AI while drafting");

        lookupSettings();toggle("llmRewrite").fire();replyToConsent(ButtonType.OK);
        screenshot("t9-settings.png");
        workspace.showChat();
        choose(encryptedId);
        waitFor(()->notice().contains("Nhóm mã hóa"));
        int beforeEncrypted=aiRequests.size();observeFor(1000);
        draft.setText("Bản nháp trong nhóm mã hóa");key(draft,KeyCode.ENTER);send().fire();
        observeFor(1000);
        check(aiRequests.size()==beforeEncrypted&&send().isDisabled()&&draft.getText().equals("Bản nháp trong nhóm mã hóa"),"Encrypted group never requests AI on open or send");

        workspace.close();openWorkspace(peerAccount,peer);lookupSettings();
        check(!toggle("llmSuggest").isSelected()&&!toggle("llmRewrite").isSelected()&&"NEUTRAL".equals(voice().getValue()),"Different account keeps its own defaults");
        workspace.close();openWorkspace(account,actor);lookupSettings();
        check(toggle("llmSuggest").isSelected()&&toggle("llmRewrite").isSelected()&&"FORMAL".equals(voice().getValue()),"Same account restores both toggles and voice in a new workspace");
        toggle("llmSuggest").fire();toggle("llmSuggest").fire();
        check(toggle("llmSuggest").isSelected()&&consent()==null,"Re-enable uses the prior consent");
        workspace.showChat();
        int beforeSelection=aiRequests.size();
        observeFor(1000);
        check(aiRequests.size()==beforeSelection,"Enabled settings make no AI requests before selecting a conversation");
        choose(conversation);
        var reopenedDraft=(TextField)workspace.root().lookup("#messageInput");
        checkRewrite(peerChat,conversation,reopenedDraft,entered,release);
        check(aiRequests.stream().filter(req->!req.action().equals("LLM.CONTEXT")).allMatch(req->
            req.payload().get("consent").getAsBoolean()&&req.payload().get("style").getAsString().equals("FORMAL")),"Every generation has the selected style and consent");
    }

    private void checkRewrite(ChatClient peerChat,long conversation,TextField draft,AtomicBoolean entered,CountDownLatch release){
        draft.setText("Bản nháp Enter");draft.requestFocus();
        waitForProvider();key(draft,KeyCode.ENTER);
        waitFor(()->draft.getText().equals("Đã chỉnh bản Enter."));
        check(notice().equals("Đã sửa văn phong. Nhấn gửi lần nữa để gửi.")
            && !containsMessage(peerChat,conversation,"Bản nháp Enter") && !containsMessage(peerChat,conversation,"Đã chỉnh bản Enter."),"First Enter rewrites but does not send");
        long rewriteCount=requests("LLM.REWRITE");
        key(draft,KeyCode.ENTER);waitFor(()->draft.getText().isEmpty());
        check(containsMessage(peerChat,conversation,"Đã chỉnh bản Enter.")&&requests("LLM.REWRITE")==rewriteCount,"Second Enter sends the exact rewrite without another AI request");

        draft.setText("Bản nháp nút gửi");waitForProvider();send().fire();
        waitFor(()->draft.getText().equals("Đã chỉnh bản nút gửi."));
        check(!containsMessage(peerChat,conversation,"Bản nháp nút gửi")&&!containsMessage(peerChat,conversation,"Đã chỉnh bản nút gửi."),"First Send click also rewrites and pauses");
        send().fire();waitFor(()->draft.getText().isEmpty());
        check(containsMessage(peerChat,conversation,"Đã chỉnh bản nút gửi."),"Second Send click sends the rewrite");

        draft.setText("Bản nháp gặp lỗi AI");waitForProvider();send().fire();
        waitFor(()->notice().startsWith("AI chưa khả dụng"));
        check(draft.getText().equals("Bản nháp gặp lỗi AI")&&!containsMessage(peerChat,conversation,draft.getText()),"Failed generation leaves original unsent");
        send().fire();waitFor(()->draft.getText().isEmpty());
        check(containsMessage(peerChat,conversation,"Bản nháp gặp lỗi AI"),"Second Send click after failure sends the original");

        draft.setText("Bản nháp kiểm tra phản hồi cũ");waitForProvider();key(draft,KeyCode.ENTER);
        waitFor(entered::get);
        draft.setText("Bản nháp mới trong lúc chờ");release.countDown();
        await(account.logout());
        observeFor(600);
        check(draft.getText().equals("Bản nháp mới trong lúc chờ"),"Late AI result does not overwrite a newer draft");
    }
    @Override public void start(Stage stage){this.stage=stage;Platform.runLater(()->{
        var release=new CountDownLatch(1);
        boolean failed=false;
        try{
            var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            int firstId=ThreadLocalRandom.current().nextInt(1_000_000_000,2_000_000_000);
            try(var c=db.openConnection();var sequence=c.prepareStatement("SELECT setval(pg_get_serial_sequence('users','user_id'),?,false)")){
                sequence.setInt(1,firstId);sequence.execute();
            }
            var registration=new RegistrationService(db);
            int actor=registration.register(new RegistrationRequest("ui.completion","Ui-completion-pass!","UI Completion","ui.completion@example.test","",null,"OTHER"));
            int peer=registration.register(new RegistrationRequest("ui.completion.peer","Ui-completion-pass!","UI Peer","ui.completion.peer@example.test","",null,"OTHER"));
            for(int id:new int[]{actor,peer}){
                String node="ai/"+id;
                check(!llmPrefs.nodeExists(node),"Fixture preferences must not overlap an existing account");
                fixturePrefs.add(node);
            }
            long conversation;
            try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',?,?) RETURNING conversation_id")){
                s.setInt(1,actor);s.setInt(2,peer);try(var r=s.executeQuery()){r.next();conversation=r.getLong(1);}
            }
            try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(?,?,1),(?,?,1)")){
                s.setLong(1,conversation);s.setInt(2,actor);s.setLong(3,conversation);s.setInt(4,peer);s.executeUpdate();
            }
            var entered=new AtomicBoolean();
            var generatedReset=new AtomicReference<String>();
            var dispatcher=AccountHandlers.install(new Dispatcher(new SessionRegistry(),id->false),db,
                new PasswordResetService(db,(email,password)->generatedReset.set(password)));
            SocialDirectoryHandlers.install(dispatcher,db);FriendshipHandlers.install(dispatcher,db);BlockHandlers.install(dispatcher,db);
            GroupHandlers.install(dispatcher,db);ConversationHandlers.install(dispatcher,db);MessageHandlers.install(dispatcher,db);
            presence=new PresencePublisher(dispatcher,db);
            installObservedLlm(dispatcher,new LlmService(db,p->{
                lastGeneration.set(System.nanoTime());
                if(p.contains("Bản nháp kiểm tra phản hồi cũ")){
                    entered.set(true);
                    if(!release.await(15,TimeUnit.SECONDS))throw new AssertionError("Provider barrier");
                    return "Bản sửa đã lỗi thời.";
                }
                if(p.contains("Bản nháp gặp lỗi AI"))throw new LlmException("DEPENDENCY_UNAVAILABLE","Provider double fails");
                if(p.contains("Bản nháp Enter"))return "Đã chỉnh bản Enter.";
                if(p.contains("Bản nháp nút gửi"))return "Đã chỉnh bản nút gửi.";
                if(p.contains("Nhớ thêm địa chỉ họp mới."))return "Mình sẽ gửi địa chỉ họp mới.";
                return "Mình sẽ gửi lịch sớm.";
            }));
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig());server.start();
            account=new AccountClient(Platform::runLater,reason->{},callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,10000,60000,64,64));
            var authentication=new AuthWorkspace(account,ignored->{});
            stage.setScene(new Scene(authentication,1060,690));stage.show();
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
            try(var second=new AccountClient(Platform::runLater,reason->{},callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,10000,60000,64,64))){
                var peerLogin=new com.google.gson.JsonObject();peerLogin.addProperty("username","ui.completion.peer");peerLogin.addProperty("password","Ui-completion-pass!");
                await(second.request("AUTH.LOGIN",peerLogin));
                checkAi(db,actor,peer,conversation,second,entered,release);
            }
            if(backgroundFailure.get()!=null)throw new AssertionError("Unexpected background exception",backgroundFailure.get());
            System.out.println("PASS CompletionUiCheck: "+checks+" checks");
        }catch(Throwable e){e.printStackTrace();failed=true;}
        finally{
            release.countDown();if(workspace!=null)workspace.close();if(social!=null)social.close();if(account!=null)account.close();if(presence!=null)presence.close();if(server!=null)server.close();
            try{
                for(String node:fixturePrefs)if(llmPrefs.nodeExists(node))llmPrefs.node(node).removeNode();
                llmPrefs.flush();
            }catch(java.util.prefs.BackingStoreException e){e.printStackTrace();failed=true;}
            if(failed)System.exit(1);
            Platform.exit();
        }
    });}
    public static void main(String[]args){
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{backgroundFailure.compareAndSet(null,error);System.err.println("Completion UI background failure on "+thread.getName());error.printStackTrace();});
        Thread.ofPlatform().daemon().name("ui-check-watchdog").start(()->{
            try{Thread.sleep(120000);System.err.println("FAIL CompletionUiCheck: 120-second watchdog");System.exit(1);}
            catch(InterruptedException e){Thread.currentThread().interrupt();}
        });
        launch(args);
    }
}
