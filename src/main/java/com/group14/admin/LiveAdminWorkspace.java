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
    private final TextField query=new TextField(), threshold=new TextField(), year=new TextField("2026");
    private final ComboBox<String> status=new ComboBox<>(),sort=new ComboBox<>(),compare=new ComboBox<>();
    private final DatePicker from=new DatePicker(LocalDate.of(2026,1,1)), until=new DatePicker(LocalDate.of(2027,1,1));
    private String action,cursor;private Integer target;private int generation;private String nextCursor;private final Button next=new Button("Trang tiếp"), back=new Button("Trang đầu");
    private int selectedId=-1;
    private AdminM2Pane m2Pane;
    public LiveAdminWorkspace() {
        this(com.group14.user.transport.ClientTransport::connect);
    }

    public LiveAdminWorkspace(AccountClient.Connector connector) {
        client = new AccountClient(Platform::runLater, this::login, connector);
        setPadding(new Insets(14));
        getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
        login("");
    }
    private static String value(JsonObject o,String k){var v=o.get(k);return v==null||v.isJsonNull()?"":v.getAsString();}
    private static JsonObject payload(Object... pairs){JsonObject p=new JsonObject();for(int i=0;i<pairs.length;i+=2){String k=(String)pairs[i];Object v=pairs[i+1];if(v==null)continue;if(v instanceof Number n)p.addProperty(k,n);else p.addProperty(k,v.toString());}return p;}
    private void run(String act,JsonObject p,Consumer<JsonObject> done){int g=generation;notice.setText("Đang tải…");client.request(act,p).whenCompleteAsync((result,error)->{if(g!=generation)return;if(error!=null){Throwable e=error;while(e instanceof CompletionException&&e.getCause()!=null)e=e.getCause();notice.setText(e.getMessage());}else{notice.setText("");done.accept(result);}},Platform::runLater);}
    private void login(String reason){closeM2();generation++;client.reset();setLeft(null);setTop(null);TextField name=new TextField();name.setPromptText("Tên đăng nhập quản trị");PasswordField pass=new PasswordField();pass.setPromptText("Mật khẩu");Button go=new Button("Đăng nhập");notice.setText(reason);VBox box=new VBox(12,new Label("QUẢN TRỊ – V2"),name,pass,go,notice);box.setMaxWidth(420);setCenter(new StackPane(box));go.setOnAction(e->{String password=pass.getText();pass.clear();run("AUTH.LOGIN",payload("username",name.getText(),"password",password),r->{if(!"ADMIN".equals(value(r.getAsJsonObject("user"),"role"))){login("Tài khoản không có quyền quản trị.");return;}dashboard();});});}
    private void dashboard() {
        generation++;
        Button logout = new Button("Đăng xuất");
        logout.setOnAction(event -> run("AUTH.LOGOUT", new JsonObject(), result -> login("Đã đăng xuất.")));
        setTop(new HBox(12, new Label("NHÓM 14 • Quản trị dữ liệu thật"), logout));

        VBox rail = new VBox(8);
        rail.setPrefWidth(190);
        for (String[] item : new String[][]{
                {"Người dùng", "ADMIN.USERS.LIST"}, {"Lịch sử đăng nhập", "ADMIN.LOGINS.LIST"},
                {"Thống kê bạn bè", "ADMIN.FRIEND_STATS.LIST"}, {"Đăng ký mới", "ADMIN.REGISTRATIONS.LIST"},
                {"Biểu đồ đăng ký", "ADMIN.STATS.MONTHLY"}}) {
            Button button = new Button(item[0]);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> {
                closeM2();
                setCenter(body);
                show(item[1], null);
            });
            rail.getChildren().add(button);
        }
        addM2Link(rail, "Hoạt động người dùng", AdminM2Pane.View.ACTIVITY);
        addM2Link(rail, "Biểu đồ hoạt động", AdminM2Pane.View.MONTHLY_ACTIVITY);
        addM2Link(rail, "Báo cáo spam", AdminM2Pane.View.SPAM);
        addM2Link(rail, "Nhóm chat", AdminM2Pane.View.GROUPS);
        setLeft(rail);
        setCenter(body);
        body.setPadding(new Insets(10));
        show("ADMIN.USERS.LIST", null);
    }

    private void addM2Link(VBox rail, String label, AdminM2Pane.View view) {
        Button button = new Button(label);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            generation++;
            closeM2();
            m2Pane = new AdminM2Pane(client, view);
            setCenter(m2Pane);
        });
        rail.getChildren().add(button);
    }

    private void closeM2() {
        if (m2Pane != null) {
            m2Pane.close();
            m2Pane = null;
        }
    }
    private void col(String label,String key){TableColumn<JsonObject,String> c=new TableColumn<>(label);c.setCellValueFactory(r->new ReadOnlyStringWrapper(value(r.getValue(),key)));c.setSortable(false);table.getColumns().add(c);}
    private void userColumns(){col("ID","userId");col("Username","username");col("Họ tên","fullName");col("Email","email");col("Trạng thái","status");col("Quyền","role");col("Ngày tạo","createdAt");}
    private void show(String a,Integer user){generation++;action=a;target=user;cursor=null;nextCursor=null;selectedId=-1;body.getChildren().clear();table.getItems().clear();table.getColumns().clear();query.clear();status.getItems().setAll("ALL","ACTIVE","LOCKED","DELETED");status.setValue("ALL");sort.getItems().setAll("NAME_ASC","NAME_DESC","USERNAME_ASC","USERNAME_DESC","CREATED_ASC","CREATED_DESC");sort.setValue("NAME_ASC");compare.getItems().setAll("ALL","GE","EQ","LE");compare.setValue("ALL");threshold.clear();
        HBox filters=new HBox(8);Button refresh=new Button("Tải / lọc");refresh.setOnAction(e->{cursor=null;load();});filters.getChildren().add(refresh);
        if(a.equals("ADMIN.STATS.MONTHLY")){filters.getChildren().addAll(new Label("Năm"),year);body.getChildren().addAll(filters,notice);load();return;}
        if(a.equals("ADMIN.USERS.LIST")){userColumns();filters.getChildren().addAll(query,status,sort);HBox actions=new HBox(8);Button add=new Button("Thêm"),edit=new Button("Sửa"),lock=new Button("Khóa"),unlock=new Button("Mở khóa"),delete=new Button("Xóa mềm"),reset=new Button("Đặt mật khẩu"),log=new Button("Lịch sử user"),friends=new Button("Bạn bè");add.setOnAction(e->editor(null));edit.setOnAction(e->withSelected(this::editor));lock.setOnAction(e->state("LOCKED"));unlock.setOnAction(e->state("ACTIVE"));delete.setOnAction(e->state("DELETED"));reset.setOnAction(e->withSelected(this::password));log.setOnAction(e->withSelected(r->show("ADMIN.LOGINS.LIST",r.get("userId").getAsInt())));friends.setOnAction(e->withSelected(r->show("ADMIN.FRIENDS.LIST",r.get("userId").getAsInt())));actions.getChildren().addAll(add,edit,lock,unlock,delete,reset,log,friends);body.getChildren().add(actions);}
        else if(a.equals("ADMIN.LOGINS.LIST")){col("ID","loginId");col("User ID","userId");col("Username lúc đăng nhập","attemptedUsername");col("Kết quả","status");col("Thời gian","loginTime");sort.getItems().setAll("DESC","ASC");sort.setValue("DESC");filters.getChildren().addAll(new Label(target==null?"Toàn hệ thống":"User #"+target),sort);}
        else if(a.equals("ADMIN.FRIENDS.LIST")){col("ID","userId");col("Username","username");col("Họ tên","fullName");col("Trạng thái","status");filters.getChildren().add(new Label("Bạn của user #"+target));}
        else if(a.equals("ADMIN.FRIEND_STATS.LIST")){col("ID","userId");col("Username","username");col("Họ tên","fullName");col("Bạn trực tiếp","directFriends");col("Bạn trong hai bước","friendsWithTwoHops");sort.getItems().addAll("DIRECT_ASC","DIRECT_DESC","TWO_HOPS_ASC","TWO_HOPS_DESC");filters.getChildren().addAll(query,compare,threshold,sort);}
        else {userColumns();filters.getChildren().addAll(new Label("Từ"),from,new Label("Đến (loại trừ)"),until,query,sort);}
        body.getChildren().addAll(filters,table,new HBox(8,back,next),notice);VBox.setVgrow(table,Priority.ALWAYS);next.setOnAction(e->{cursor=nextCursor;load();});back.setOnAction(e->{cursor=null;load();});load();}
    private void load(){int request=++generation;JsonObject p;try{p=switch(action){case "ADMIN.USERS.LIST"->payload("query",query.getText(),"status",status.getValue(),"sort",sort.getValue(),"cursor",cursor);case "ADMIN.LOGINS.LIST"->payload("targetUserId",target,"order",sort.getValue(),"cursor",cursor);case "ADMIN.FRIENDS.LIST"->payload("targetUserId",target,"cursor",cursor);case "ADMIN.FRIEND_STATS.LIST"->payload("query",query.getText(),"sort",sort.getValue(),"cursor",cursor,"comparator","ALL".equals(compare.getValue())?null:compare.getValue(),"threshold","ALL".equals(compare.getValue())?null:Integer.valueOf(threshold.getText()));case "ADMIN.REGISTRATIONS.LIST"->payload("from",from.getValue(),"until",until.getValue(),"query",query.getText(),"sort",sort.getValue(),"cursor",cursor);default->payload("year",Integer.valueOf(year.getText()),"type","REGISTRATIONS");};}catch(RuntimeException ex){notice.setText("Bộ lọc không hợp lệ.");return;}var selected=table.getSelectionModel().getSelectedItem();if(selected!=null&&selected.has("userId")&&!selected.get("userId").isJsonNull())selectedId=selected.get("userId").getAsInt();run(action,p,r->{if(request!=generation)return;if(action.equals("ADMIN.STATS.MONTHLY")){body.getChildren().removeIf(n->n instanceof BarChart);CategoryAxis x=new CategoryAxis();NumberAxis y=new NumberAxis();BarChart<String,Number> chart=new BarChart<>(x,y);XYChart.Series<String,Number> series=new XYChart.Series<>();series.setName("Đăng ký mới");for(var item:r.getAsJsonArray("items")){var row=item.getAsJsonObject();series.getData().add(new XYChart.Data<>(value(row,"month"),row.get("count").getAsLong()));}chart.getData().add(series);body.getChildren().add(chart);return;}table.getItems().clear();for(var item:r.getAsJsonArray("items")){JsonObject row=item.getAsJsonObject();table.getItems().add(row);if(row.has("userId")&&!row.get("userId").isJsonNull()&&row.get("userId").getAsInt()==selectedId)table.getSelectionModel().select(row);}nextCursor=value(r,"nextCursor");next.setDisable(nextCursor.isBlank());});}
    private void withSelected(Consumer<JsonObject> work){JsonObject row=table.getSelectionModel().getSelectedItem();if(row==null){notice.setText("Chọn một dòng.");return;}work.accept(row);}
    private void state(String state){withSelected(row->{if(new Alert(Alert.AlertType.CONFIRMATION,"Đổi trạng thái user #"+value(row,"userId")+" thành "+state+"?",ButtonType.OK,ButtonType.CANCEL).showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK)run("ADMIN.USERS.SET_STATE",payload("targetUserId",row.get("userId").getAsInt(),"state",state),r->load());});}
    private void password(JsonObject row){Dialog<String> d=new Dialog<>();d.setTitle("Đặt mật khẩu mới");PasswordField p=new PasswordField();d.getDialogPane().setContent(p);d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);d.setResultConverter(b->b==ButtonType.OK?p.getText():null);d.showAndWait().ifPresent(s->run("ADMIN.USERS.SET_PASSWORD",payload("targetUserId",row.get("userId").getAsInt(),"newPassword",s),r->load()));p.clear();}
    private void editor(JsonObject row){Dialog<JsonObject> d=new Dialog<>();d.setTitle(row==null?"Thêm tài khoản":"Sửa tài khoản #"+value(row,"userId"));VBox form=new VBox(6);String[] keys={"username","fullName","email","address","dob","gender"};TextField[] fields=new TextField[keys.length];for(int i=0;i<keys.length;i++){fields[i]=new TextField(row==null?(keys[i].equals("gender")?"OTHER":""):value(row,keys[i]));form.getChildren().addAll(new Label(keys[i]),fields[i]);}PasswordField p=new PasswordField();if(row==null)form.getChildren().addAll(new Label("Mật khẩu"),p);d.getDialogPane().setContent(form);d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);d.setResultConverter(b->{if(b!=ButtonType.OK)return null;JsonObject data=new JsonObject();for(int i=0;i<keys.length;i++)data.addProperty(keys[i],fields[i].getText());if(row==null)data.addProperty("password",p.getText());else data.addProperty("targetUserId",row.get("userId").getAsInt());return data;});d.showAndWait().ifPresent(data->run(row==null?"ADMIN.USERS.CREATE":"ADMIN.USERS.UPDATE",data,r->load()));p.clear();}
    @Override public void close(){closeM2();generation++;client.close();}
}
