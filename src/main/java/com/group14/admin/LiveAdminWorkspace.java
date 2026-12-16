package com.group14.admin;

import com.google.gson.*;
import com.group14.user.services.AccountClient;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

/** Live B01–B05 workspace. V1 preview remains separately available. No JDBC or hashes in client. */
public final class LiveAdminWorkspace extends BorderPane implements AutoCloseable {
    private final AccountClient client;
    private final Label notice=new Label();
    private final TableView<JsonObject> table=new TableView<>();
    private final VBox body=new VBox(10);
    private final ScrollPane pageScroll=new ScrollPane();
    private final TextField query=new TextField(), threshold=new TextField(), year=new TextField("2026");
    private final ComboBox<String> status=new ComboBox<>(),sort=new ComboBox<>(),compare=new ComboBox<>();
    private final DatePicker from=new DatePicker(LocalDate.of(2026,1,1)), until=new DatePicker(LocalDate.of(2027,1,1));
    private String action,cursor;private Integer target;private int generation;private String nextCursor;private final Button next=new Button("Trang tiếp"), back=new Button("Trang đầu");
    private int selectedId=-1;
    public LiveAdminWorkspace(){this(com.group14.user.transport.ClientTransport::connect);}
    public LiveAdminWorkspace(AccountClient.Connector connector){
        client=new AccountClient(Platform::runLater,this::login,connector);
        for(var box:java.util.List.of(status,sort,compare))com.group14.common.ui.ChoiceLabels.apply(box);
        com.group14.common.ui.TableSizing.install(table);
        pageScroll.setFitToWidth(true);pageScroll.setFitToHeight(true);pageScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);pageScroll.getStyleClass().add("live-admin-page-scroll");
        notice.setId("adminNotice");table.setId("adminUsersTable");table.setPlaceholder(new Label("Không có dữ liệu phù hợp."));query.setId("adminUserQuery");
        getStyleClass().add("live-admin");getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());getStylesheets().add(getClass().getResource("/com/group14/admin/styles/admin-style.css").toExternalForm());login("");
    }
    private static String value(JsonObject o,String k){var v=o.get(k);return v==null||v.isJsonNull()?"":v.getAsString();}
    private static JsonObject payload(Object... pairs){JsonObject p=new JsonObject();for(int i=0;i<pairs.length;i+=2){String k=(String)pairs[i];Object v=pairs[i+1];if(v==null)continue;if(v instanceof Number n)p.addProperty(k,n);else p.addProperty(k,v.toString());}return p;}
    private void run(String act,JsonObject p,Consumer<JsonObject> done){int g=generation;notice.setText("Đang tải…");client.request(act,p).whenCompleteAsync((result,error)->{if(g!=generation)return;if(error!=null){Throwable e=error;while(e instanceof CompletionException&&e.getCause()!=null)e=e.getCause();notice.setText(e.getMessage());}else{notice.setText("");done.accept(result);}},Platform::runLater);}
    private AdminM2Pane m2;
    private void closeM2(){if(m2!=null){m2.close();m2=null;}}
    private void showM2(AdminM2Pane.View view){selectNavigation(view.name());generation++;closeM2();m2=new AdminM2Pane(client,view);showPage(m2);}
    private void showPage(Region page){pageScroll.setContent(page);pageScroll.setVvalue(0);setCenter(pageScroll);}
    private final Label pageTitle=new Label(),pageHint=new Label();
    private final java.util.Map<String,Button> navigation=new java.util.LinkedHashMap<>();
    private void selectNavigation(String key){navigation.forEach((id,button)->{button.getStyleClass().remove("active");if(id.equals(key))button.getStyleClass().add("active");});}
    private static String title(String action){return switch(action){case "ADMIN.USERS.LIST"->"Người dùng";case "ADMIN.LOGINS.LIST"->"Lịch sử đăng nhập";case "ADMIN.FRIENDS.LIST"->"Bạn bè của người dùng";case "ADMIN.FRIEND_STATS.LIST"->"Thống kê bạn bè";case "ADMIN.REGISTRATIONS.LIST"->"Đăng ký mới";default->"Biểu đồ đăng ký";};}
    private void login(String reason){
        closeM2();generation++;client.reset();navigation.clear();setLeft(null);setTop(null);
        TextField name=new TextField();name.setId("adminLoginUsername");name.setPromptText("Tên đăng nhập quản trị");PasswordField pass=new PasswordField();pass.setId("adminLoginPassword");pass.setPromptText("Mật khẩu");
        Button go=new Button("Đăng nhập");go.setId("adminLoginButton");go.getStyleClass().add("primary");go.setMaxWidth(Double.MAX_VALUE);notice.setText(reason);notice.setWrapText(true);
        var brand=new Label("Chat System");brand.getStyleClass().add("application-brand");var heading=new Label("Đăng nhập quản trị");heading.getStyleClass().add("application-page-title");var hint=new Label("Quản lý người dùng và hoạt động của hệ thống.");hint.getStyleClass().add("muted");hint.setWrapText(true);
        VBox box=new VBox(12,brand,heading,hint,new Label("Tên đăng nhập"),name,new Label("Mật khẩu"),pass,go,notice);box.setMaxWidth(420);box.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);box.getStyleClass().add("auth-card");var holder=new StackPane(box);holder.getStyleClass().add("auth-workspace");holder.setPadding(new Insets(24));setCenter(holder);
        go.setOnAction(e->{String password=pass.getText();pass.clear();go.setDisable(true);int attempt=generation;client.request("AUTH.LOGIN",payload("username",name.getText(),"password",password)).whenCompleteAsync((r,error)->{if(attempt!=generation)return;go.setDisable(false);if(error!=null){Throwable cause=error;while(cause instanceof CompletionException&&cause.getCause()!=null)cause=cause.getCause();notice.setText(cause.getMessage());return;}if(!"ADMIN".equals(value(r.getAsJsonObject("user"),"role"))){login("Tài khoản không có quyền quản trị.");return;}dashboard();},Platform::runLater);});pass.setOnAction(e->go.fire());name.setOnAction(e->pass.requestFocus());
    }
    private void dashboard(){
        generation++;Button logout=new Button("Đăng xuất");logout.setOnAction(e->run("AUTH.LOGOUT",new JsonObject(),r->login("Đã đăng xuất.")));logout.getStyleClass().add("admin-rail-action");logout.setMaxWidth(Double.MAX_VALUE);
        var brand=new Label("NHÓM 14");brand.getStyleClass().add("admin-brand");var subtitle=new Label("Quản trị hệ thống");subtitle.getStyleClass().add("admin-rail-subtitle");
        VBox rail=new VBox(8,brand,subtitle,new Separator());rail.getStyleClass().add("admin-shell-rail");rail.setPrefWidth(220);rail.setMinWidth(200);var links=new VBox(5);
        for(String[] item:new String[][]{{"Người dùng","ADMIN.USERS.LIST"},{"Lịch sử đăng nhập","ADMIN.LOGINS.LIST"},{"Thống kê bạn bè","ADMIN.FRIEND_STATS.LIST"},{"Đăng ký mới","ADMIN.REGISTRATIONS.LIST"},{"Biểu đồ đăng ký","ADMIN.STATS.MONTHLY"}}){Button button=new Button(item[0]);button.setMaxWidth(Double.MAX_VALUE);button.getStyleClass().add("admin-nav-button");button.setOnAction(e->show(item[1],null));navigation.put(item[1],button);links.getChildren().add(button);}
        for(var view:AdminM2Pane.View.values()){var button=new Button(switch(view){case ACTIVITY->"Hoạt động";case MONTHLY_ACTIVITY->"Biểu đồ hoạt động";case SPAM->"Báo cáo spam";case GROUPS->"Nhóm chat";});button.setMaxWidth(Double.MAX_VALUE);button.getStyleClass().add("admin-nav-button");button.setOnAction(e->showM2(view));navigation.put(view.name(),button);links.getChildren().add(button);}
        var scroll=new ScrollPane(links);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);scroll.setMinHeight(0);scroll.getStyleClass().add("admin-navigation-scroll");VBox.setVgrow(scroll,Priority.ALWAYS);rail.getChildren().addAll(scroll,new Separator(),logout);setLeft(rail);showPage(body);body.getStyleClass().add("live-admin-page");pageTitle.getStyleClass().add("application-page-title");pageHint.getStyleClass().add("muted");pageHint.setWrapText(true);show("ADMIN.USERS.LIST",null);
    }
    private void col(String label,String key){TableColumn<JsonObject,String> c=new TableColumn<>(label);c.setCellValueFactory(r->new ReadOnlyStringWrapper(("status".equals(key)||"role".equals(key))?com.group14.common.ui.ChoiceLabels.text(value(r.getValue(),key)):value(r.getValue(),key)));c.setSortable(false);com.group14.common.ui.TableSizing.column(c,key);c.setCellFactory(column->new TableCell<>(){@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);setText(empty?null:item);setTooltip(empty||item==null?null:new Tooltip(item));}});table.getColumns().add(c);}
    private void userColumns(){col("ID","userId");col("Tên đăng nhập","username");col("Họ tên","fullName");col("Email","email");col("Trạng thái","status");col("Quyền","role");col("Ngày tạo","createdAt");}
    private void show(String a,Integer user){selectNavigation(a.equals("ADMIN.FRIENDS.LIST")?"ADMIN.USERS.LIST":a);closeM2();showPage(body);generation++;action=a;target=user;cursor=null;nextCursor=null;selectedId=-1;body.getChildren().clear();pageTitle.setText(title(a));pageHint.setText(user==null?"Lọc, xem và quản lý dữ liệu hệ thống.":"Thông tin của người dùng #"+user);body.getChildren().addAll(pageTitle,pageHint);table.getItems().clear();table.getColumns().clear();query.clear();query.setPromptText(a.equals("ADMIN.FRIEND_STATS.LIST")?"Tìm theo tên hoặc tên đăng nhập":"Tìm theo tên, tên đăng nhập hoặc email");query.setPrefColumnCount(18);threshold.setPromptText("Số bạn");threshold.setPrefColumnCount(6);year.setPrefColumnCount(6);status.getItems().setAll("ALL","ACTIVE","LOCKED","DELETED");status.setValue("ALL");sort.getItems().setAll("NAME_ASC","NAME_DESC","USERNAME_ASC","USERNAME_DESC","EMAIL_ASC","EMAIL_DESC","CREATED_ASC","CREATED_DESC");sort.setValue("NAME_ASC");compare.getItems().setAll("ALL","LT","EQ","GT","GE","LE");compare.setValue("ALL");threshold.clear();
        FlowPane filters=new FlowPane(8,8);filters.getStyleClass().add("live-admin-filters");Button refresh=new Button("Tải / lọc");refresh.getStyleClass().add("primary");refresh.setOnAction(e->{cursor=null;load();});filters.getChildren().add(refresh);
        if(a.equals("ADMIN.STATS.MONTHLY")){filters.getChildren().addAll(new Label("Năm"),year);body.getChildren().addAll(filters,notice);load();return;}
        if(a.equals("ADMIN.USERS.LIST")){userColumns();filters.getChildren().addAll(query,status,sort);FlowPane actions=new FlowPane(8,8);actions.getStyleClass().add("live-admin-actions");Button add=new Button("Thêm"),edit=new Button("Sửa"),lock=new Button("Khóa"),unlock=new Button("Mở khóa"),delete=new Button("Xóa mềm"),reset=new Button("Đặt mật khẩu"),log=new Button("Lịch sử user"),friends=new Button("Bạn bè");add.setOnAction(e->editor(null));edit.setOnAction(e->withSelected(this::editor));lock.setOnAction(e->state("LOCKED"));unlock.setOnAction(e->state("ACTIVE"));delete.setOnAction(e->state("DELETED"));reset.setOnAction(e->withSelected(this::password));log.setOnAction(e->withSelected(r->show("ADMIN.LOGINS.LIST",r.get("userId").getAsInt())));friends.setOnAction(e->withSelected(r->show("ADMIN.FRIENDS.LIST",r.get("userId").getAsInt())));add.getStyleClass().add("primary");delete.getStyleClass().add("danger-outline");lock.getStyleClass().add("danger-outline");
            Button sendReset = new Button("Gửi mật khẩu qua email");
            sendReset.setId("adminEmailPassword");
            sendReset.setOnAction(e -> withSelected(this::emailPassword));
            actions.getChildren().addAll(add,edit,lock,unlock,delete,reset,sendReset,log,friends);
            body.getChildren().add(actions);}
        else if(a.equals("ADMIN.LOGINS.LIST")){col("ID","loginId");col("User ID","userId");col("Username lúc đăng nhập","attemptedUsername");col("Họ tên","fullName");col("Kết quả","status");col("Thời gian","loginTime");sort.getItems().setAll("DESC","ASC");sort.setValue("DESC");filters.getChildren().addAll(new Label(target==null?"Toàn hệ thống":"User #"+target),sort);}
        else if(a.equals("ADMIN.FRIENDS.LIST")){col("ID","userId");col("Tên đăng nhập","username");col("Họ tên","fullName");col("Trạng thái","status");filters.getChildren().add(new Label("Bạn của user #"+target));}
        else if(a.equals("ADMIN.FRIEND_STATS.LIST")){col("ID","userId");col("Tên đăng nhập","username");col("Họ tên","fullName");col("Bạn trực tiếp","directFriends");col("Bạn trong hai bước","friendsWithTwoHops");sort.getItems().removeAll("EMAIL_ASC","EMAIL_DESC");sort.getItems().addAll("DIRECT_ASC","DIRECT_DESC","TWO_HOPS_ASC","TWO_HOPS_DESC");filters.getChildren().addAll(query,compare,threshold,sort);}
        else {userColumns();filters.getChildren().addAll(new Label("Từ"),from,new Label("Đến (loại trừ)"),until,query,sort);}
        body.getChildren().addAll(filters,table,new HBox(8,back,next),notice);VBox.setVgrow(table,Priority.ALWAYS);next.setOnAction(e->{cursor=nextCursor;load();});back.setOnAction(e->{cursor=null;load();});load();}
    private void load(){int request=++generation;JsonObject p;try{p=switch(action){case "ADMIN.USERS.LIST"->payload("query",query.getText(),"status",status.getValue(),"sort",sort.getValue(),"cursor",cursor);case "ADMIN.LOGINS.LIST"->payload("targetUserId",target,"order",sort.getValue(),"cursor",cursor);case "ADMIN.FRIENDS.LIST"->payload("targetUserId",target,"cursor",cursor);case "ADMIN.FRIEND_STATS.LIST"->payload("query",query.getText(),"sort",sort.getValue(),"cursor",cursor,"comparator","ALL".equals(compare.getValue())?null:compare.getValue(),"threshold","ALL".equals(compare.getValue())?null:Integer.valueOf(threshold.getText()));case "ADMIN.REGISTRATIONS.LIST"->payload("from",from.getValue(),"until",until.getValue(),"query",query.getText(),"sort",sort.getValue(),"cursor",cursor);default->payload("year",Integer.valueOf(year.getText()),"type","REGISTRATIONS");};}catch(RuntimeException ex){notice.setText("Bộ lọc không hợp lệ.");return;}var selected=table.getSelectionModel().getSelectedItem();if(selected!=null&&selected.has("userId")&&!selected.get("userId").isJsonNull())selectedId=selected.get("userId").getAsInt();run(action,p,r->{if(request!=generation)return;if(action.equals("ADMIN.STATS.MONTHLY")){body.getChildren().removeIf(n->n instanceof BarChart);CategoryAxis x=new CategoryAxis();x.setLabel("Tháng");x.setAnimated(false);NumberAxis y=new NumberAxis();y.setLabel("Số tài khoản");y.setAnimated(false);y.setMinorTickVisible(false);BarChart<String,Number> chart=new BarChart<>(x,y);chart.setAnimated(false);chart.setLegendVisible(false);chart.setTitle("Đăng ký mới theo tháng");VBox.setVgrow(chart,Priority.ALWAYS);XYChart.Series<String,Number> series=new XYChart.Series<>();series.setName("Đăng ký mới");for(var item:r.getAsJsonArray("items")){var row=item.getAsJsonObject();series.getData().add(new XYChart.Data<>(value(row,"month"),row.get("count").getAsLong()));}chart.getData().add(series);body.getChildren().add(chart);return;}table.getItems().clear();for(var item:r.getAsJsonArray("items")){JsonObject row=item.getAsJsonObject();table.getItems().add(row);if(row.has("userId")&&!row.get("userId").isJsonNull()&&row.get("userId").getAsInt()==selectedId)table.getSelectionModel().select(row);}nextCursor=value(r,"nextCursor");next.setDisable(nextCursor.isBlank());});}
    private void withSelected(Consumer<JsonObject> work){JsonObject row=table.getSelectionModel().getSelectedItem();if(row==null){notice.setText("Chọn một dòng.");return;}work.accept(row);}
    private void state(String state){withSelected(row->{
        var dialog=new Alert(Alert.AlertType.CONFIRMATION,"Đổi trạng thái user #"+value(row,"userId")+" thành "+state+"?",ButtonType.OK,ButtonType.CANCEL);
        com.group14.common.ui.AppDialogs.prepare(dialog,getScene()==null?null:getScene().getWindow());
        if(dialog.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)run("ADMIN.USERS.SET_STATE",payload("targetUserId",row.get("userId").getAsInt(),"state",state),r->load());
    });}
    private void emailPassword(JsonObject row) {
        if (!"USER".equals(value(row,"role")) || !"ACTIVE".equals(value(row,"status"))) {
            notice.setText("Chỉ gửi cho người dùng đang hoạt động.");
            return;
        }
        var dialog=new Alert(Alert.AlertType.CONFIRMATION);
        dialog.setTitle("Gửi mật khẩu qua email");
        dialog.setHeaderText("Gửi mật khẩu ngẫu nhiên cho @"+value(row,"username")+"?");
        dialog.setContentText("Hệ thống sẽ gửi đến email đã đăng ký. Mật khẩu mới chỉ có hiệu lực khi người dùng đăng nhập bằng mật khẩu đó trong 10 phút.");
        com.group14.common.ui.AppDialogs.prepare(dialog,getScene()==null?null:getScene().getWindow());
        if (dialog.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK) return;
        run("ADMIN.USERS.EMAIL_PASSWORD",payload("targetUserId",row.get("userId").getAsInt()),
            result -> notice.setText("Đã gửi mật khẩu đến email đã đăng ký. Vui lòng kiểm tra hộp thư."));
    }
    private void password(JsonObject row){
        Dialog<String> dialog=new Dialog<>();dialog.setTitle("Đặt mật khẩu mới");dialog.setHeaderText("Đặt mật khẩu mới cho @"+value(row,"username"));
        PasswordField password=new PasswordField();password.setId("adminNewPassword");password.setPromptText("Nhập mật khẩu mới");
        var label=new Label("Mật khẩu mới");label.setLabelFor(password);dialog.getDialogPane().setContent(new VBox(8,label,password));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        com.group14.common.ui.AppDialogs.prepare(dialog,getScene()==null?null:getScene().getWindow());
        dialog.setResultConverter(button->button==ButtonType.OK?password.getText():null);
        dialog.showAndWait().ifPresent(input->run("ADMIN.USERS.SET_PASSWORD",payload("targetUserId",row.get("userId").getAsInt(),"newPassword",input),result->load()));password.clear();
    }
    private void editor(JsonObject row){
        Dialog<JsonObject> dialog=new Dialog<>();dialog.setTitle(row==null?"Thêm tài khoản":"Sửa tài khoản #"+value(row,"userId"));
        dialog.setHeaderText(row==null?"Thêm tài khoản":"Sửa thông tin tài khoản");
        VBox form=new VBox(8);String[] keys={"username","fullName","email","address","dob"};TextField[] fields=new TextField[keys.length];
        for(int i=0;i<keys.length;i++){
            fields[i]=new TextField(row==null?"":value(row,keys[i]));
            fields[i].setId("adminEdit"+keys[i]);
            var label=new Label(switch(keys[i]){case "username"->"Tên đăng nhập";case "fullName"->"Họ và tên";case "email"->"Email";case "address"->"Địa chỉ";default->"Ngày sinh (yyyy-MM-dd)";});
            label.setLabelFor(fields[i]);form.getChildren().addAll(label,fields[i]);
        }
        var gender=new ComboBox<String>();gender.getItems().setAll("MALE","FEMALE","OTHER");com.group14.common.ui.ChoiceLabels.apply(gender);
        gender.setValue(row==null?"OTHER":value(row,"gender"));gender.setMaxWidth(Double.MAX_VALUE);gender.setId("adminGender");
        var genderLabel=new Label("Giới tính");genderLabel.setLabelFor(gender);form.getChildren().addAll(genderLabel,gender);
        PasswordField password=new PasswordField();password.setId("adminCreatePassword");if(row==null){var label=new Label("Mật khẩu");label.setLabelFor(password);form.getChildren().addAll(label,password);}
        var scroll=new ScrollPane(form);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(400);scroll.setPrefViewportWidth(440);
        dialog.getDialogPane().setContent(scroll);dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        dialog.setResultConverter(button->{if(button!=ButtonType.OK)return null;JsonObject data=new JsonObject();
            for(int i=0;i<keys.length;i++)data.addProperty(keys[i],fields[i].getText());data.addProperty("gender",gender.getValue());
            if(row==null)data.addProperty("password",password.getText());else data.addProperty("targetUserId",row.get("userId").getAsInt());return data;});
        com.group14.common.ui.AppDialogs.prepare(dialog,getScene()==null?null:getScene().getWindow());
        dialog.showAndWait().ifPresent(data->run(row==null?"ADMIN.USERS.CREATE":"ADMIN.USERS.UPDATE",data,result->load()));password.clear();
    }
    @Override public void close(){closeM2();generation++;client.close();}
}
