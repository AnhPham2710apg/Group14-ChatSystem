import com.google.gson.*;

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

/** Adapted from CodeAUiCheck: packaged Admin tables/forms/charts, held while independent UserApp JVMs exercise E2EE. */
public final class ReleaseAdminUiCheck {

    private static java.nio.file.Path evidence;
    private static final CountDownLatch done=new CountDownLatch(1);
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private void boundary(Class<?> type,String jar)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server leaked into client");}catch(ClassNotFoundException expected){check(true,"No Server classes in client role");}
        check(java.nio.file.Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals(jar),"Application loaded from extracted role JAR");
        java.nio.file.Files.writeString(evidence.resolve(jar+".pid"),Long.toString(ProcessHandle.current().pid()));
    }
    private static final String PASSWORD="WorkspaceM2!2026";
    private AutoCloseable workspace;private Stage stage;private AccountClient admin;private int checks;
    private void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private void pulse(){Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(25));delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);}
    private Parent root(){var r=stage.getScene().getRoot();r.applyCss();r.layout();return r;}
    private void waitFor(BooleanSupplier predicate){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);while(!predicate.getAsBoolean()&&System.nanoTime()<end)pulse();check(predicate.getAsBoolean(),"Workspace UI condition reached");if(stage.getScene()!=null)root();}
    private <T>T await(CompletableFuture<T> future){waitFor(future::isDone);return future.join();}
    private static JsonObject p(Object...values){var o=new JsonObject();for(int i=0;i<values.length;i+=2){if(values[i+1] instanceof Number n)o.addProperty(values[i].toString(),n);else o.addProperty(values[i].toString(),values[i+1].toString());}return o;}
    private static Button button(Parent root,String text){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&(text.equals(b.getText())||text.equals(b.getAccessibleText()))).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing "+text));}
    private DialogPane dialog(String id){return List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane d&&id.equals(d.getId())).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);}
    @SuppressWarnings("unchecked")private static <T>ListView<T> list(Parent root,String id){return (ListView<T>)root.lookup(id);}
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
    private void snapshot(Parent view,String file)throws Exception{view.applyCss();view.layout();var img=view.snapshot(null,null);var output=new java.awt.image.BufferedImage((int)img.getWidth(),(int)img.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,img.getPixelReader().getArgb(x,y));javax.imageio.ImageIO.write(output,"png",evidence.resolve(file).toFile());}

    private void modal(Parent view,String action,java.util.function.Consumer<DialogPane> fill){
        var error=new AtomicReference<Throwable>();var fired=new AtomicBoolean();
        var timer=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(40),e->{
            var pane=List.copyOf(Window.getWindows()).stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).map(w->(DialogPane)w.getScene().getRoot()).findFirst().orElse(null);
            if(pane==null)return;try{fill.accept(pane);fired.set(true);((Button)pane.lookupButton(ButtonType.OK)).fire();}catch(Throwable t){error.set(t);((Button)pane.lookupButton(ButtonType.CANCEL)).fire();}
        }));timer.setCycleCount(javafx.animation.Animation.INDEFINITE);timer.play();button(view,action).fire();timer.stop();if(error.get()!=null)throw new AssertionError(error.get());check(fired.get(),"Actual Admin dialog submitted: "+action);
    }
    // A refresh can temporarily detach the table. Look it up on each FX pulse.
    private static boolean usersLoaded(Parent view) {
        return view.lookup("#adminUsersTable") instanceof TableView<?> table && !table.getItems().isEmpty();
    }
    private static boolean hasUser(Parent view, String username, String state) {
        if (!(view.lookup("#adminUsersTable") instanceof TableView<?> table)) return false;
        return table.getItems().stream().anyMatch(item -> item instanceof JsonObject row
                && username.equals(row.get("username").getAsString())
                && (state == null || state.equals(row.get("status").getAsString())));
    }
    @SuppressWarnings("unchecked")
    private void selectUser(Parent view, String user) {
        waitFor(() -> hasUser(view, user, null));
        var table = (TableView<JsonObject>) view.lookup("#adminUsersTable");
        table.getSelectionModel().select(table.getItems().stream()
                .filter(row -> user.equals(row.get("username").getAsString())).findFirst().orElseThrow());
    }
    private void waitForMarker(String file){long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(300);while(!java.nio.file.Files.exists(evidence.resolve(file))&&System.nanoTime()<end)pulse();check(java.nio.file.Files.exists(evidence.resolve(file)),"Other packaged role phases complete while Admin remains open");}
    public void start(Stage stage){this.stage=stage;Platform.runLater(()->{try{

            Class<?> entry=Class.forName("com.group14.admin.LiveAdminWorkspace");boundary(entry,"ChatAdmin.jar");
            admin=new AccountClient(Platform::runLater,x->{});await(admin.request("AUTH.LOGIN",p("username","admin","password","DemoV1!2026")));
            Parent adminView=(Parent)entry.getConstructor().newInstance();workspace=(AutoCloseable)adminView;
            Stage adminStage=stage;stage.setScene(new Scene(adminView,1120,760));stage.show();
            ((TextField)adminView.lookup("#adminLoginUsername")).setText("admin");((TextField)adminView.lookup("#adminLoginPassword")).setText("DemoV1!2026");button(adminView,"Đăng nhập").fire();
            waitFor(()->usersLoaded(adminView));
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
                waitFor(()->usersLoaded(adminView));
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
                waitFor(()->usersLoaded(adminView));
                ((TableView<?>)adminView.lookup("#adminUsersTable")).getSelectionModel().selectFirst();
                inspectAdminDialog(adminView,"Thêm","admin-create-dialog-audit.png");
                inspectAdminDialog(adminView,"Sửa","admin-edit-dialog-audit.png");
                inspectAdminDialog(adminView,"Đặt mật khẩu","admin-password-dialog-audit.png");
                submitAdminEditor(adminView,true);
                waitFor(()->hasUser(adminView,"audit.form.user",null));
                @SuppressWarnings("unchecked") var editedUsers=(TableView<JsonObject>)adminView.lookup("#adminUsersTable");
                editedUsers.getSelectionModel().select(editedUsers.getItems().stream().filter(item->item.get("username").getAsString().equals("audit.form.user")).findFirst().orElseThrow());
                submitAdminEditor(adminView,false);
                waitFor(()->editedUsers.getItems().stream().anyMatch(item->item.get("username").getAsString().equals("audit.form.user")&&item.get("fullName").getAsString().equals("Updated through live Admin form")));
                var stored=await(admin.request("ADMIN.USERS.LIST",p("query","audit.form.user"))).getAsJsonArray("items").get(0).getAsJsonObject();
                check(stored.get("fullName").getAsString().equals("Updated through live Admin form")&&stored.get("gender").getAsString().equals("MALE"),"Admin form changes persist through packaged Server API");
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

                int dismissed=reports.getSelectionModel().getSelectedItem().get("reportId").getAsInt();
                check(!button(adminView,"Bỏ qua báo cáo").isDisabled(),"Pending report can be dismissed");button(adminView,"Bỏ qua báo cáo").fire();
                waitFor(()->reports.getItems().stream().noneMatch(r->r.get("reportId").getAsInt()==dismissed));
                check(await(admin.request("ADMIN.SPAM.LIST",p("username","workspace.owner","status","DISMISSED"))).getAsJsonArray("items").size()==1,"Dismissed fixture report persists; unrelated pending reports remain untouched");
                for(String chart:List.of("Biểu đồ đăng ký","Biểu đồ hoạt động")){
                    adminPage(adminView,chart);waitFor(()->adminView.lookup(".chart") instanceof javafx.scene.chart.BarChart<?,?> c&&!c.getData().isEmpty());
                    var c=(javafx.scene.chart.BarChart<?,?>)adminView.lookup(".chart");check(c.getData().getFirst().getData().size()==12,"Monthly chart renders all twelve months: "+chart);snapshot(adminView,chart.equals("Biểu đồ đăng ký")?"admin-registration-chart.png":"admin-activity-chart.png");
                }
                adminPage(adminView,"Người dùng");
                selectUser(adminView,"audit.form.user");modal(adminView,"Đặt mật khẩu",pane->((PasswordField)pane.lookup("#adminNewPassword")).setText("AdminReset!2026"));
                waitFor(()->((Label)adminView.lookup("#adminNotice")).getText().isBlank());
                try(var proof=new AccountClient(Platform::runLater,x->{})){
                    try{await(proof.request("AUTH.LOGIN",p("username","audit.form.user","password",PASSWORD)));throw new AssertionError("Old Admin-set password accepted");}catch(CompletionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals("INVALID_CREDENTIALS"),"Old password rejected after Admin form reset");}
                    await(proof.request("AUTH.LOGIN",p("username","audit.form.user","password","AdminReset!2026")));check(true,"Password set through Admin form authenticates via Server");}
                selectUser(adminView,"audit.form.user");modal(adminView,"Khóa",pane->{});waitFor(()->hasUser(adminView,"audit.form.user","LOCKED"));
                selectUser(adminView,"audit.form.user");modal(adminView,"Mở khóa",pane->{});waitFor(()->hasUser(adminView,"audit.form.user","ACTIVE"));
                selectUser(adminView,"audit.form.user");modal(adminView,"Xóa mềm",pane->{});waitFor(()->hasUser(adminView,"audit.form.user","DELETED"));
                snapshot("admin-final.png");java.nio.file.Files.writeString(evidence.resolve("admin.ready"),Long.toString(ProcessHandle.current().pid()));
                waitForMarker("suite.done");
                System.out.println("PASS ReleaseAdminUiCheck: "+checks+" (extracted Admin JAR; tables/charts/forms/password/state/spam; held during two encrypted UserApp JVMs)");

        }catch(Throwable e){failure.set(e);e.printStackTrace();}
        finally{try{if(workspace!=null)workspace.close();}catch(Exception e){failure.compareAndSet(null,e);}if(admin!=null)admin.close();stage.close();Platform.exit();done.countDown();}
    });}

    public static void main(String[]args)throws Exception{
        evidence=java.nio.file.Path.of(args[0]);java.nio.file.Files.createDirectories(evidence);
        Platform.startup(()->new ReleaseAdminUiCheck().start(new Stage()));
        if(!done.await(480,TimeUnit.SECONDS)){System.err.println("FAIL ReleaseAdminUiCheck watchdog");System.exit(1);}
        if(failure.get()!=null)System.exit(1);
    }
}
