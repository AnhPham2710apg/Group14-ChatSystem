import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Full UserApp group navigation + real spam/Admin locking, no replacement conversation workspace. */
public final class CodeAUiCheck extends Application {
    private static final String PASSWORD="WorkspaceM2!2026";
    private Stage stage;private UserApp app;private ChatServer server;private AccountClient peer,admin;private JdbcDatabase db;private int checks;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);}
    private Parent root(){var r=stage.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier predicate){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),"Workspace UI condition reached");if(stage.getScene()!=null)root();}
    private <T>T await(CompletableFuture<T> future){waitFor(future::isDone);return future.join();}
    private static JsonObject p(Object...values){var o=new JsonObject();for(int i=0;i<values.length;i+=2){if(values[i+1] instanceof Number n)o.addProperty(values[i].toString(),n);else o.addProperty(values[i].toString(),values[i+1].toString());}return o;}
    private static Button button(Parent root,String text){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&(text.equals(b.getText())||text.equals(b.getAccessibleText()))).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    private DialogPane dialog(String id){return List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane d&&id.equals(d.getId())).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);}
    private void login(){((TextField)root().lookup("#username")).setText("workspace.owner");((TextField)root().lookup("#password")).setText(PASSWORD);button(root(),"Đăng nhập").fire();waitFor(()->stage.getScene().getRoot().lookup("#liveDirectChat")!=null);}
    private LiveDirectPane chat(){return (LiveDirectPane)root().lookup("#liveDirectChat");}
    private TextField draft(){return (TextField)root().lookup("#messageInput");}
    @SuppressWarnings("unchecked")private static <T>ListView<T> list(Parent root,String id){return (ListView<T>)root.lookup(id);}
    private long count(String sql,int id)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(sql)){s.setInt(1,id);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
    private void snapshot(String file)throws Exception{snapshot(root(),file);}
    private static boolean shown(Node node){for(Node n=node;n!=null;n=n.getParent())if(!n.isVisible())return false;return true;}
    private void adminPage(Parent view,String page){button(view,page).fire();pulse();view.applyCss();view.layout();}
    private void inspectAdminDialog(Parent view,String action,String imageName){
        var failure=new AtomicReference<Throwable>();var inspected=new AtomicBoolean();var timer=new javafx.animation.Timeline();
        timer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),event->{
            var pane=List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);
            if(pane==null)return;
            try{auditButtons(pane,action+" dialog");var cancel=(Button)pane.lookupButton(ButtonType.CANCEL);check(cancel.getBackground().getFills().getFirst().getFill().equals(javafx.scene.paint.Color.WHITE),"Dialog secondary button stays white: "+action);snapshot(pane,imageName);inspected.set(true);}
            catch(Throwable error){failure.set(error);}finally{timer.stop();((Button)pane.lookupButton(ButtonType.CANCEL)).fire();}
        }));timer.setCycleCount(javafx.animation.Animation.INDEFINITE);timer.play();button(view,action).fire();timer.stop();
        if(failure.get()!=null)throw new AssertionError("Admin dialog inspection",failure.get());check(inspected.get(),"Opened and cancelled live dialog: "+action);
    }
    private void auditButtons(Parent view,String context){
        view.applyCss();view.layout();
        for(var node:view.lookupAll(".button"))if(node instanceof Button b&&shown(b)&&b.getWidth()>0&&!b.getText().isBlank()){
            var rendered=b.lookup(".text");
            if(rendered instanceof javafx.scene.text.Text text)check(text.getText().equals(b.getText()),"Button label fits on "+context+": "+b.getText());
        }
    }
    private void submitAdminEditor(Parent view,boolean create){
        var failure=new AtomicReference<Throwable>();var submitted=new AtomicBoolean();var timer=new javafx.animation.Timeline();
        timer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),event->{
            var pane=List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);
            if(pane==null||pane.lookup("#adminGender")==null)return;
            try{
                if(create){for(var field:Map.of("username","audit.form.user","email","audit.form@example.test","address","UI fixture","dob","2005-06-15").entrySet())((TextField)pane.lookup("#adminEdit"+field.getKey())).setText(field.getValue());((PasswordField)pane.lookup("#adminCreatePassword")).setText(PASSWORD);}
                ((TextField)pane.lookup("#adminEditfullName")).setText(create?"Created through live Admin form":"Updated through live Admin form");
                @SuppressWarnings("unchecked") var gender=(ComboBox<String>)pane.lookup("#adminGender");gender.setValue(create?"FEMALE":"MALE");
                check(gender.getConverter().toString(gender.getValue()).equals(create?"Nữ":"Nam"),"Admin gender shows a localized label while keeping protocol value");
                timer.stop();submitted.set(true);((Button)pane.lookupButton(ButtonType.OK)).fire();
            }catch(Throwable error){failure.set(error);timer.stop();((Button)pane.lookupButton(ButtonType.CANCEL)).fire();}
        }));timer.setCycleCount(javafx.animation.Animation.INDEFINITE);timer.play();button(view,create?"Thêm":"Sửa").fire();timer.stop();
        if(failure.get()!=null)throw new AssertionError("Live Admin editor",failure.get());check(submitted.get(),"Submitted actual Admin editor");
    }
    private void auditTable(TableView<?> table,String context){
        table.applyCss();table.layout();
        for(var header:table.lookupAll(".column-header .label"))if(header instanceof Label label&&!label.getText().isBlank()){
            var rendered=label.lookup(".text");
            if(rendered instanceof javafx.scene.text.Text text)check(text.getText().equals(label.getText()),"Full rendered header on "+context+": "+label.getText());
        }
        var bars=table.lookupAll(".scroll-bar").stream().filter(n->n instanceof ScrollBar bar&&bar.getOrientation()==javafx.geometry.Orientation.HORIZONTAL&&bar.isVisible()).map(n->(ScrollBar)n).toList();
        if(!bars.isEmpty()&&!table.getItems().isEmpty()){
            var bar=bars.getFirst();bar.setValue(bar.getMax());pulse();table.applyCss();table.layout();
            String last=table.getVisibleLeafColumns().getLast().getText();
            var header=table.lookupAll(".column-header .label").stream().filter(n->n instanceof Label l&&last.equals(l.getText())).findFirst().orElseThrow();
            var h=header.localToScene(header.getBoundsInLocal());var t=table.localToScene(table.getBoundsInLocal());
            if(h.getMinX()<t.getMinX()-1||h.getMaxX()>t.getMaxX()+1)System.err.println("Scroll diagnosis "+context+" header="+h+" table="+t+" value="+bar.getValue()+" max="+bar.getMax());
            check(h.getMinX()>=t.getMinX()-1&&h.getMaxX()<=t.getMaxX()+1,"Horizontal scroll reaches last column on "+context);
            bar.setValue(0);pulse();
        }
    }
    private void snapshot(Parent view,String file)throws Exception{view.applyCss();view.layout();var img=view.snapshot(null,null);var output=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(output,"png",new java.io.File("target/"+file));}
    @Override public void start(Stage stage){this.stage=stage;Platform.runLater(()->{
        try{
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);
            int owner=reg.register(new RegistrationRequest("workspace.owner",PASSWORD,"Workspace Owner","workspace.owner@example.test","",null,"OTHER"));
            int member=reg.register(new RegistrationRequest("workspace.member",PASSWORD,"Workspace Member","workspace.member@example.test","",null,"OTHER"));
            int moderator=reg.register(new RegistrationRequest("workspace.admin",PASSWORD,"Workspace Admin","workspace.admin@example.test","",null,"OTHER"));
            try(var c=db.openConnection();var s=c.prepareStatement("UPDATE users SET role='ADMIN' WHERE user_id=?")){s.setInt(1,moderator);s.executeUpdate();}
            server=new ChatServer(TLSUtil.createSSLServerSocket(0),ServerMain.createDispatcher(db,new SessionRegistry(),(e,pw)->{throw new AssertionError("No SMTP");},prompt->{throw new AssertionError("No provider");}),ChatServer.Settings.fromConfig());server.start();
            AccountClient.Connector connector=callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,15000,60000,64,64);
            peer=new AccountClient(Platform::runLater,s->{},connector);admin=new AccountClient(Platform::runLater,s->{},connector);
            await(peer.request("AUTH.LOGIN",p("username","workspace.member","password",PASSWORD)));await(admin.request("AUTH.LOGIN",p("username","workspace.admin","password",PASSWORD)));
            var peerChat=new ChatClient(peer);long conversation=await(peerChat.openDirect(owner));await(peerChat.send(conversation,UUID.randomUUID(),"Received DIRECT message for spam acceptance"));
            app=new UserApp(connector);app.start(stage);login();chat().open(member,"Workspace Member");waitFor(()->chat().conversation()==conversation);draft().setText("DIRECT draft survives group view");
            waitFor(()->!CodeAUiCheck.<Object>list(root(),"#liveMessages").getItems().isEmpty());
            check(!root().lookup("#llmDetails").isVisible()&&!root().lookup("#llmDetails").isManaged(),"UserApp shows the AI icon instead of expanded tools by default");auditButtons(root(),"User chat");snapshot("chat-ai-collapsed.png");
            ((ToggleButton)root().lookup("#llmToggle")).fire();check(root().lookup("#llmDetails").isVisible()&&draft().getText().equals("DIRECT draft survives group view"),"AI icon expands tools without changing the chat draft");snapshot("chat-ai-expanded.png");
            ((ToggleButton)root().lookup("#llmToggle")).fire();
            try(var c=db.openConnection();var insert=c.prepareStatement("INSERT INTO friendships(user_id1,user_id2,status,requested_by) VALUES(?,?,'ACCEPTED',?)")){insert.setInt(1,Math.min(owner,member));insert.setInt(2,Math.max(owner,member));insert.setInt(3,owner);insert.executeUpdate();}
            button(root(),"Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null);
            ((CheckBox)root().lookupAll(".check-box").stream().findFirst().orElseThrow()).setSelected(true);
            waitFor(()->CodeAUiCheck.<SocialClient.Person>list(root(),"#socialPeople").getItems().stream().anyMatch(p->p.userId()==member));
            check(button((Parent)root().lookup("#socialDirectoryTabs"),"Bạn bè").getStyleClass().contains("social-tab-active"),"Friends tab is selected in V1 social navigation");auditButtons(root(),"User friends");snapshot("social-online-unified.png");
            var socialAction=root().lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&cell.getItem() instanceof SocialClient.Person p&&p.userId()==member).map(n->button((Parent)n,"Tạo nhóm")).findFirst().orElseThrow();
            var cancelError=new AtomicReference<Throwable>();var cancelled=new AtomicBoolean();var cancelTimer=new javafx.animation.Timeline();
            cancelTimer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{var form=dialog("createGroupDialog");if(form==null)return;var selected=CodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems();check(selected.size()==1&&selected.getFirst().userId()==member,"Online social action seeds the real selected user");cancelled.set(true);cancelTimer.stop();((Button)form.lookupButton(ButtonType.CANCEL)).fire();}catch(Throwable t){cancelError.set(t);cancelTimer.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));cancelTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);cancelTimer.play();socialAction.fire();waitFor(()->cancelled.get()||cancelError.get()!=null);cancelTimer.stop();if(cancelError.get()!=null)throw new AssertionError(cancelError.get());waitFor(()->dialog("createGroupDialog")==null);
            check(CodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().isEmpty(),"Cancelled social create leaves no group");socialAction.fire();pulse();check(dialog("createGroupDialog")==null,"Detached social action is ignored");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Social cancellation preserves DIRECT draft");System.out.println("PASS UI online selection/cancel/stale action/draft");
            button(root(),"Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null);
            ((CheckBox)root().lookupAll(".check-box").stream().findFirst().orElseThrow()).setSelected(true);
            waitFor(()->CodeAUiCheck.<SocialClient.Person>list(root(),"#socialPeople").getItems().stream().anyMatch(p->p.userId()==member));
            var onlineAction=root().lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&cell.getItem() instanceof SocialClient.Person person&&person.userId()==member).map(n->button((Parent)n,"Tạo nhóm")).findFirst().orElseThrow();
            var onlineError=new AtomicReference<Throwable>();var onlineChosen=new AtomicBoolean();var onlineTimer=new javafx.animation.Timeline();
            onlineTimer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{var form=dialog("createGroupDialog");if(form==null)return;var selected=CodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems();check(selected.size()==1&&selected.getFirst().userId()==member,"Online create keeps selected identity through confirmation");((TextField)form.lookup("#newGroupName")).setText("Online social group");onlineChosen.set(true);onlineTimer.stop();button(form,"Tạo nhóm").fire();}catch(Throwable t){onlineError.set(t);onlineTimer.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));onlineTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);onlineTimer.play();onlineAction.fire();waitFor(()->onlineChosen.get()||onlineError.get()!=null);onlineTimer.stop();if(onlineError.get()!=null)throw new AssertionError(onlineError.get());waitFor(()->dialog("createGroupDialog")==null);
            waitFor(()->CodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().stream().anyMatch(g->g.name().equals("Online social group")));
            check(await(new GroupClient(peer).groups(null)).items().stream().anyMatch(g->g.name().equals("Online social group")),"Online action commits a group visible to the real selected member");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Online create preserves DIRECT draft");
            button(root(),"Bạn bè").fire();waitFor(()->root().lookup("#liveSocial")!=null);
            button(root(),"Tìm người").fire();((TextField)root().lookup("#socialQuery")).setText("workspace.member");
            waitFor(()->CodeAUiCheck.<SocialClient.Person>list(root(),"#socialPeople").getItems().stream().anyMatch(p->p.userId()==member));
            check(button(root(),"Tìm người").getStyleClass().contains("social-tab-active"),"Search tab tracks actual directory state");auditButtons(root(),"User search");snapshot("social-search-unified.png");
            var searchAction=root().lookupAll(".list-cell").stream().filter(n->n instanceof ListCell<?> cell&&cell.getItem() instanceof SocialClient.Person p&&p.userId()==member).map(n->button((Parent)n,"Tạo nhóm")).findFirst().orElseThrow();
            var driverError=new AtomicReference<Throwable>();var chosen=new AtomicBoolean();var tick=new javafx.animation.Timeline();
            tick.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{try{
                var form=dialog("createGroupDialog");if(form==null)return;((TextField)form.lookup("#newGroupName")).setText("Workspace group");
                var selected=CodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems();check(selected.size()==1&&selected.getFirst().userId()==member,"Search action seeds actual result before server create");check(CodeAUiCheck.<SocialClient.Person>list(form,"#selectedMembers").getItems().size()==1,"Member picker selects a real named person");chosen.set(true);tick.stop();button(form,"Tạo nhóm").fire();
            }catch(Throwable error){driverError.set(error);tick.stop();var form=dialog("createGroupDialog");if(form!=null)((Button)form.lookupButton(ButtonType.CANCEL)).fire();}}));tick.setCycleCount(javafx.animation.Animation.INDEFINITE);tick.play();
            var watchdog=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(18));watchdog.setOnFinished(e->{tick.stop();var form=dialog("createGroupDialog");if(form!=null){for(var w:List.copyOf(Window.getWindows()))if(w.getScene()!=null&&w.getScene().getRoot()==form)w.hide();}});watchdog.play();searchAction.fire();waitFor(()->chosen.get()||driverError.get()!=null);watchdog.stop();tick.stop();if(driverError.get()!=null)throw new AssertionError("Picker driver",driverError.get());check(chosen.get(),"Create group dialog was driven by names, not raw IDs");
            waitFor(()->CodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().stream().anyMatch(g->g.name().equals("Workspace group")));
            waitFor(()->CodeAUiCheck.<GroupClient.Member>list(root(),"#liveGroupMembers").getItems().size()==2);check(await(new GroupClient(peer).groups(null)).items().stream().anyMatch(g->g.name().equals("Workspace group")),"Real member sees committed group");auditButtons(root(),"User groups");snapshot("m2-workspace-group.png");
            button(root(),"← Quay lại trò chuyện").fire();check(draft().getText().equals("DIRECT draft survives group view"),"Group navigation preserves DIRECT draft");
            button(root(),"Nhóm").fire();waitFor(()->!CodeAUiCheck.<GroupClient.Group>list(root(),"#liveGroups").getItems().isEmpty());list(root(),"#liveGroups").getSelectionModel().selectFirst();waitFor(()->!button(root(),"Thêm thành viên").isDisabled());
            var requested=new AtomicBoolean();var lock=new AtomicReference<CompletableFuture<JsonObject>>();var revokeTimer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{if(dialog("addMembersDialog")!=null&&requested.compareAndSet(false,true))lock.set(admin.request("ADMIN.USERS.SET_STATE",p("targetUserId",owner,"state","LOCKED")));}));revokeTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);revokeTimer.play();button(root(),"Thêm thành viên").fire();revokeTimer.stop();check(requested.get(),"Admin lock triggered while actual member picker was open");await(lock.get());waitFor(()->stage.getScene().getRoot() instanceof AuthWorkspace);check(dialog("addMembersDialog")==null,"Session revocation closes group dialog and detaches picker");
            await(admin.request("ADMIN.USERS.SET_STATE",p("targetUserId",owner,"state","ACTIVE")));login();chat().open(member,"Workspace Member");waitFor(()->chat().conversation()==conversation);check(draft().getText().equals("DIRECT draft survives group view"),"Relogin after group-view revocation restores correct DIRECT draft");
            waitFor(()->!button(root(),"Báo cáo spam").isDisabled());button(root(),"Báo cáo spam").fire();waitFor(()->dialog("spamReportDialog")!=null);button(dialog("spamReportDialog"),"Gửi báo cáo").fire();
            waitFor(()->root().lookupAll(".label").stream().anyMatch(n->n instanceof Label label&&label.getText().startsWith("Đã gửi báo cáo #")));check(count("SELECT count(*) FROM spam_reports WHERE reporter_id=?",owner)==1,"Actual chat submitted report for its real peer");
            try(var adminView=new com.group14.admin.LiveAdminWorkspace(connector)){
                var adminStage=new Stage();adminStage.setScene(new Scene(adminView,1120,760));adminStage.show();adminView.applyCss();adminView.layout();
                ((TextField)adminView.lookup("#adminLoginUsername")).setText("workspace.admin");((TextField)adminView.lookup("#adminLoginPassword")).setText(PASSWORD);button(adminView,"Đăng nhập").fire();
                waitFor(()->adminView.lookup("#adminUsersTable")!=null);
                waitFor(()->!((TableView<?>)adminView.lookup("#adminUsersTable")).getItems().isEmpty());
                adminView.applyCss();adminView.layout();pulse();
                var userTable=(TableView<?>)adminView.lookup("#adminUsersTable");
                var horizontal=userTable.lookupAll(".scroll-bar").stream().filter(n->n instanceof ScrollBar bar&&bar.getOrientation()==javafx.geometry.Orientation.HORIZONTAL&&bar.isVisible()).map(n->(ScrollBar)n).findFirst().orElseThrow(()->new AssertionError("Wide users table must have a horizontal scrollbar"));
                check(userTable.getColumns().getFirst().getWidth()<userTable.getColumns().get(3).getWidth(),"ID stays narrower than email instead of equal-width columns");
                horizontal.setValue(horizontal.getMax());pulse();adminView.applyCss();adminView.layout();
                var lastHeader=userTable.lookupAll(".column-header .label").stream().filter(n->n instanceof Label label&&label.getText().equals("Ngày tạo")).findFirst().orElseThrow();
                var headerBounds=lastHeader.localToScene(lastHeader.getBoundsInLocal());var tableBounds=userTable.localToScene(userTable.getBoundsInLocal());
                check(headerBounds.getMinX()>=tableBounds.getMinX()&&headerBounds.getMaxX()<=tableBounds.getMaxX(),"Dragging horizontal scrollbar exposes the final table column");
                snapshot(adminView,"admin-table-scroll-right.png");horizontal.setValue(0);pulse();snapshot(adminView,"admin-controls-and-columns.png");
                for(String page:List.of("Người dùng","Lịch sử đăng nhập","Thống kê bạn bè","Đăng ký mới","Nhóm chat","Báo cáo spam","Hoạt động")){
                    adminPage(adminView,page);pulse();adminView.applyCss();adminView.layout();
                    var dataTable=(TableView<?>)adminView.lookup(Set.of("Nhóm chat","Báo cáo spam","Hoạt động").contains(page)?"#adminM2Rows":"#adminUsersTable");
                    for(var header:dataTable.lookupAll(".column-header .label"))if(header instanceof Label label&&!label.getText().isBlank()){
                        var rendered=label.lookup(".text");
                        if(rendered instanceof javafx.scene.text.Text text)check(!text.getText().contains("…")&&!text.getText().contains("..."),"Readable rendered header on "+page+": "+label.getText());
                    }
                    snapshot(adminView,"table-"+switch(page){case "Người dùng"->"users";case "Lịch sử đăng nhập"->"logins";case "Thống kê bạn bè"->"friends";case "Đăng ký mới"->"registrations";case "Nhóm chat"->"groups";case "Báo cáo spam"->"spam";default->"activity";}+".png");
                }
                for(double width:new double[]{900,1280}){
                    adminStage.setWidth(width);adminStage.setHeight(760);pulse();
                    for(String page:List.of("Người dùng","Lịch sử đăng nhập","Thống kê bạn bè","Đăng ký mới","Nhóm chat","Báo cáo spam","Hoạt động")){
                        adminPage(adminView,page);pulse();adminView.applyCss();adminView.layout();
                        var dataTable=(TableView<?>)adminView.lookup(Set.of("Nhóm chat","Báo cáo spam","Hoạt động").contains(page)?"#adminM2Rows":"#adminUsersTable");
                        waitFor(()->!dataTable.getItems().isEmpty());pulse();
                        auditTable(dataTable,page+" width="+width);auditButtons(adminView,page+" width="+width);
                    }
                }
                adminStage.setWidth(1120);pulse();adminPage(adminView,"Người dùng");
                waitFor(()->!((TableView<?>)adminView.lookup("#adminUsersTable")).getItems().isEmpty());
                ((TableView<?>)adminView.lookup("#adminUsersTable")).getSelectionModel().selectFirst();adminPage(adminView,"Bạn bè");pulse();auditTable((TableView<?>)adminView.lookup("#adminUsersTable"),"User friends detail");
                adminPage(adminView,"Nhóm chat");waitFor(()->!((TableView<?>)adminView.lookup("#adminM2Rows")).getItems().isEmpty());
                ((TableView<?>)adminView.lookup("#adminM2Rows")).getSelectionModel().selectFirst();waitFor(()->!((TableView<?>)adminView.lookup("#adminGroupMembers")).getItems().isEmpty());
                auditTable((TableView<?>)adminView.lookup("#adminGroupMembers"),"Group members detail");snapshot(adminView,"admin-group-members-audit.png");
                adminStage.setHeight(460);pulse();adminView.applyCss();adminView.layout();
                var compactPage=(ScrollPane)adminView.lookup(".live-admin-page-scroll");
                check(compactPage.getContent().getBoundsInLocal().getHeight()>compactPage.getViewportBounds().getHeight(),"Compact group page scrolls vertically to preserve both tables");
                compactPage.setVvalue(1);pulse();snapshot(adminView,"admin-group-compact-audit.png");
                check(((TableView<?>)adminView.lookup("#adminM2Rows")).getHeight()>=180&&((TableView<?>)adminView.lookup("#adminGroupMembers")).getHeight()>=180,"Compact page keeps readable data rows in both tables");
                adminStage.setHeight(760);pulse();adminPage(adminView,"Người dùng");pulse();
                var secondary=button(adminView,"Sửa");var secondaryColor=(javafx.scene.paint.Color)secondary.getBackground().getFills().getFirst().getFill();
                check(secondaryColor.equals(javafx.scene.paint.Color.WHITE),"Secondary button uses a true white surface");
                waitFor(()->!((TableView<?>)adminView.lookup("#adminUsersTable")).getItems().isEmpty());
                ((TableView<?>)adminView.lookup("#adminUsersTable")).getSelectionModel().selectFirst();
                inspectAdminDialog(adminView,"Thêm","admin-create-dialog-audit.png");
                inspectAdminDialog(adminView,"Sửa","admin-edit-dialog-audit.png");
                inspectAdminDialog(adminView,"Đặt mật khẩu","admin-password-dialog-audit.png");
                submitAdminEditor(adminView,true);
                waitFor(()->((TableView<?>)adminView.lookup("#adminUsersTable")).getItems().stream().anyMatch(item->((JsonObject)item).get("username").getAsString().equals("audit.form.user")));
                @SuppressWarnings("unchecked") var editedUsers=(TableView<JsonObject>)adminView.lookup("#adminUsersTable");
                editedUsers.getSelectionModel().select(editedUsers.getItems().stream().filter(item->item.get("username").getAsString().equals("audit.form.user")).findFirst().orElseThrow());
                submitAdminEditor(adminView,false);
                waitFor(()->editedUsers.getItems().stream().anyMatch(item->item.get("username").getAsString().equals("audit.form.user")&&item.get("fullName").getAsString().equals("Updated through live Admin form")));
                try(var connection=db.openConnection();var statement=connection.prepareStatement("SELECT full_name,gender FROM users WHERE username='audit.form.user'" );var result=statement.executeQuery()){
                    check(result.next()&&result.getString(1).equals("Updated through live Admin form")&&result.getString(2).equals("MALE"),"Actual create/edit form persists name and raw gender in PostgreSQL");
                }
                adminPage(adminView,"Lịch sử đăng nhập");check(((TableView<?>)adminView.lookup("#adminUsersTable")).getColumns().stream().anyMatch(c->c.getText().equals("Họ tên")),"Login history has full name column");
                for(String nav:List.of("Thống kê bạn bè","Hoạt động")){adminPage(adminView,nav);adminView.applyCss();adminView.layout();check(adminView.lookupAll(".combo-box").stream().anyMatch(n->n instanceof ComboBox<?> cb&&cb.getItems().containsAll(List.of("LT","EQ","GT","GE","LE"))),"Live comparator choices include strict boundaries");}
                adminStage.setWidth(900);adminStage.setHeight(460);pulse();adminView.applyCss();adminView.layout();
                var navScroll=(ScrollPane)adminView.lookup(".admin-navigation-scroll");
                check(navScroll.getViewportBounds().getHeight()>0&&navScroll.getContent().getBoundsInLocal().getHeight()>navScroll.getViewportBounds().getHeight(),"Compact Admin menu scrolls instead of hiding navigation");
                var logout=button(adminView,"Đăng xuất");var bounds=logout.localToScene(logout.getBoundsInLocal());
                check(bounds.getMinY()>=0&&bounds.getMaxY()<=adminStage.getScene().getHeight(),"Admin logout remains reachable in a low window");
                check(((TableView<?>)adminView.lookup("#adminM2Rows")).getPlaceholder() instanceof Label empty&&empty.getText().equals("Không có dữ liệu phù hợp."),"Admin empty state uses the application language");
                navScroll.setVvalue(1);pulse();snapshot(adminView,"admin-navigation-compact.png");
                adminStage.setWidth(1120);adminStage.setHeight(760);pulse();
                adminPage(adminView,"Báo cáo spam");
                waitFor(()->adminView.lookup("#adminM2Rows") instanceof TableView<?> table&&!table.getItems().isEmpty());
                @SuppressWarnings("unchecked") var reports=(TableView<JsonObject>)adminView.lookup("#adminM2Rows");reports.getSelectionModel().select(reports.getItems().stream().filter(r->r.get("reporterUsername").getAsString().equals("workspace.owner")).findFirst().orElseThrow());
                var closedConfirmation=new AtomicBoolean();var closer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(50),e->{if(dialog("resolveSpamDialog")!=null){closedConfirmation.set(true);adminView.close();}}));closer.setCycleCount(javafx.animation.Animation.INDEFINITE);closer.play();button(adminView,"Khóa tài khoản").fire();closer.stop();
                check(closedConfirmation.get()&&dialog("resolveSpamDialog")==null,"Closing Admin view dismisses its pending report confirmation");
                check(count("SELECT count(*) FROM users WHERE user_id=? AND status='ACTIVE'",member)==1,"Closing confirmation does not lock the reported user");adminStage.close();
            }
            check(count("SELECT count(*) FROM app_open_events WHERE user_id=?",owner)==1,"One application launch across same-actor relogin");snapshot("m2-workspace-direct.png");
            System.out.println("PASS CodeAUiCheck: "+checks+" (UserApp group picker/navigation, real Admin revocation, DIRECT draft/spam/launch)");
        }catch(Throwable error){error.printStackTrace();System.exit(1);}
        finally{if(app!=null)app.stop();if(peer!=null)peer.close();if(admin!=null)admin.close();if(server!=null)server.close();stage.close();Platform.exit();}
    });}
    public static void main(String[]args){Thread.ofPlatform().daemon().start(()->{try{Thread.sleep(180000);System.err.println("FAIL CodeAUiCheck watchdog");System.exit(1);}catch(InterruptedException e){Thread.currentThread().interrupt();}});launch(args);}
}
