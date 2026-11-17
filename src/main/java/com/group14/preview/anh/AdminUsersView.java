package com.group14.preview.anh;

import com.group14.preview.anh.AccountFormController;
import com.group14.preview.anh.PreviewLayout;
import com.group14.preview.anh.PreviewPage;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

/** Contextual Admin screens. All changes are confined to this preview's in-memory rows. */
public final class AdminUsersView extends BorderPane {
    private record UserRow(String username,String name,String email,String address,LocalDate birth,String gender,String status,LocalDate created) {
        AccountFormController.FormData formData() { return new AccountFormController.FormData(username,name,email,address,birth,gender); }
    }
    private final ObservableList<UserRow> users = FXCollections.observableArrayList(
        new UserRow("minhhoa01","Người dùng minh họa","user01@example.test","TP. Hồ Chí Minh",LocalDate.of(2005,6,15),"Khác / không cung cấp","ACTIVE",LocalDate.of(2026,11,5)),
        new UserRow("minhhoa02","Tài khoản kiểm tra","user02@example.test","",null,"Khác / không cung cấp","LOCKED",LocalDate.of(2026,11,4)));
    private record LoginEvent(LocalDateTime time,String username,String name,String result) {}
    private static final DateTimeFormatter LOGIN_TIME=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final List<LoginEvent> loginEvents=List.of(
        new LoginEvent(LocalDateTime.of(2026,11,5,9,30),"minhhoa01","Người dùng minh họa","SUCCESS"),
        new LoginEvent(LocalDateTime.of(2026,10,31,10,0),"minhhoa01","Người dùng minh họa","SUCCESS"),
        new LoginEvent(LocalDateTime.of(2026,11,1,8,0),"minhhoa01","Người dùng minh họa","FAILED"),
        new LoginEvent(LocalDateTime.of(2026,11,5,9,15),"minhhoa02","Tài khoản kiểm tra","FAILED"));
    private final Set<String> deletedUsernames=new HashSet<>();
    private final Set<String> deletedEmails=new HashSet<>();
    private String selectedUsername;
    private TableView<UserRow> activeUsersTable;
    private static String statusLabel(String status){return status.equals("ACTIVE") ? "Hoạt động" : "Đã khóa";}
    private final Label feedback = new Label();
    private PreviewPage page;
    private Runnable usersNavigation = () -> {};
    public void setOnUsersNavigation(Runnable action) { usersNavigation=action; }
    public AdminUsersView() {
        getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
        feedback.setWrapText(true);feedback.getStyleClass().add("caption");setBottom(feedback);
        showUsers();
    }
    public PreviewPage currentPage() { return page; }
    public void showUsers() {
        usersNavigation.run();
        page=PreviewPage.USERS;
        TableView<UserRow> table=new TableView<>();activeUsersTable=table;table.setId("adminUsersTable");
        column(table,"Tên đăng nhập",UserRow::username);column(table,"Họ tên",UserRow::name);
        column(table,"Email",UserRow::email);column(table,"Trạng thái",u->statusLabel(u.status()));
        column(table,"Ngày tạo",r->date(r.created()));
        TextField query=new TextField();query.setPromptText("Tên hoặc tên đăng nhập");query.getStyleClass().add("search-input");
        ComboBox<String> status=combo("Tất cả","Hoạt động","Đã khóa");
        ComboBox<String> order=combo("Tên A–Z","Tên Z–A","Ngày tạo mới nhất","Ngày tạo cũ nhất");
        FilteredList<UserRow> filtered=new FilteredList<>(users);
        SortedList<UserRow> sorted=new SortedList<>(filtered);table.setItems(sorted);
        // Sorting is controlled by the labeled combo, never by a misleading header.
        table.getColumns().forEach(c->c.setSortable(false));
        table.getSelectionModel().selectedItemProperty().addListener((o,old,row)->{if(row!=null&&page==PreviewPage.USERS&&activeUsersTable==table)selectedUsername=row.username();});
        Runnable refresh=()->{
            String term=query.getText().trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(u->(u.name().toLowerCase(Locale.ROOT).contains(term)||u.username().toLowerCase(Locale.ROOT).contains(term))
                && (status.getValue().equals("Tất cả")||status.getValue().equals(statusLabel(u.status()))));
            Comparator<UserRow> comparator=order.getValue().startsWith("Tên") ? Comparator.comparing(UserRow::name) : Comparator.comparing(UserRow::created);
            if(order.getValue().equals("Tên Z–A")||order.getValue().equals("Ngày tạo mới nhất"))comparator=comparator.reversed();
            String wanted=selectedUsername;
            sorted.setComparator(comparator);table.getSelectionModel().clearSelection();
            if(wanted==null&&!table.getItems().isEmpty())table.getSelectionModel().selectFirst();
            else table.getItems().stream().filter(u->u.username().equals(wanted)).findFirst().ifPresent(u->table.getSelectionModel().select(u));
        };
        query.textProperty().addListener((o,a,b)->refresh.run());status.setOnAction(e->refresh.run());order.setOnAction(e->refresh.run());
        Button add=button("Thêm người dùng","primary",()->showForm(PreviewPage.USER_CREATE,null));
        FlowPane actions=new FlowPane(8,8,add);
        for(PreviewPage action:List.of(PreviewPage.USER_EDIT,PreviewPage.USER_DELETE,PreviewPage.USER_LOCK,PreviewPage.ADMIN_PASSWORD,PreviewPage.LOGIN_HISTORY,PreviewPage.USER_FRIENDS)) {
            String label=switch(action){case USER_EDIT->"Sửa";case USER_DELETE->"Xóa";case USER_LOCK->"Khóa / mở";case ADMIN_PASSWORD->"Đặt mật khẩu";case LOGIN_HISTORY->"Lịch sử đăng nhập";default->"Danh sách bạn";};
            Button b=button(label,action==PreviewPage.USER_DELETE ? "danger" : "",()->open(action,table.getSelectionModel().getSelectedItem()));
            b.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());actions.getChildren().add(b);
        }
        GridPane filters=PreviewLayout.fields(3,field("Tìm người dùng",query),field("Trạng thái",status),field("Sắp xếp",order));
        setPage("Người dùng",null,filters,actions,table);refresh.run();
    }
    private void open(PreviewPage destination,UserRow user) {
        if(user==null)return;
        switch(destination){
            case USER_EDIT,ADMIN_PASSWORD -> showForm(destination,user);
            case USER_DELETE -> confirmDelete(user);
            case USER_LOCK -> confirmLock(user);
            case LOGIN_HISTORY -> showLogins(user);
            case USER_FRIENDS -> showFriends(user);
            default -> throw new IllegalArgumentException("Not a contextual user action");
        }
    }
    private void showForm(PreviewPage destination,UserRow user) {
        page=destination;
        Parent[] form=new Parent[1];
        try {
            form[0]=AccountFormController.loadApplication(destination,feedback::setText,p->{},()->{
                if(destination==PreviewPage.ADMIN_PASSWORD) {
                    showUsers();feedback.setText("Đã xem trước thao tác đặt mật khẩu. Mật khẩu thật không thay đổi.");return;
                }
                String username=value(form[0],"username").trim();String email=value(form[0],"email").trim();
                boolean duplicate=deletedUsernames.contains(username.toLowerCase(Locale.ROOT))||deletedEmails.contains(email.toLowerCase(Locale.ROOT))||users.stream().anyMatch(u->u!=user&&(u.username().equalsIgnoreCase(username)||u.email().equalsIgnoreCase(email)));
                if(duplicate){feedback.setText("Tên đăng nhập hoặc email đã được sử dụng, kể cả tài khoản đã xóa trong phiên minh họa.");return;}
                UserRow updated=new UserRow(username,value(form[0],"fullName").trim(),email,value(form[0],"address").trim(),
                    ((DatePicker)form[0].lookup("#dateOfBirth")).getValue(),String.valueOf(((ComboBox<?>)form[0].lookup("#gender")).getValue()),
                    user==null ? "ACTIVE" : user.status(),user==null ? LocalDate.now() : user.created());
                if(user==null)users.add(updated);else users.set(users.indexOf(user),updated);
                selectedUsername=updated.username();
                showUsers();feedback.setText("Đã lưu thay đổi trong phiên minh họa.");
            },this::showUsers,user==null ? null : user.formData());
            setPage(destination.title(),user,form[0]);
        }catch(java.io.IOException ex){throw new IllegalStateException("Cannot load Admin form",ex);}
    }
    private void confirmDelete(UserRow user) {
        page=PreviewPage.USER_DELETE;
        Label warning=new Label("Bạn muốn xóa tài khoản này khỏi danh sách minh họa? Dữ liệu trong hệ thống thật không thay đổi.");warning.setWrapText(true);
        setPage("Xóa người dùng",user,warning,new HBox(8,button("Xác nhận xóa","danger",()->{deletedUsernames.add(user.username().toLowerCase(Locale.ROOT));deletedEmails.add(user.email().toLowerCase(Locale.ROOT));users.remove(user);showUsers();feedback.setText("Đã xóa khỏi danh sách trong phiên minh họa.");}),button("Hủy","",this::showUsers)));
    }
    private void confirmLock(UserRow user) {
        page=PreviewPage.USER_LOCK;boolean locked=user.status().equals("LOCKED");
        setPage(locked ? "Mở khóa tài khoản" : "Khóa tài khoản",user,new Label("Trạng thái hiện tại: "+statusLabel(user.status())),
            new HBox(8,button(locked ? "Mở khóa" : "Khóa tài khoản",locked ? "primary" : "danger",()->{
                users.set(users.indexOf(user),new UserRow(user.username(),user.name(),user.email(),user.address(),user.birth(),user.gender(),locked ? "ACTIVE" : "LOCKED",user.created()));
                showUsers();feedback.setText("Đã cập nhật trạng thái trong phiên minh họa.");
            }),button("Hủy","",this::showUsers)));
    }
    public void showLogins() { showLogins(null); }
    private void showLogins(UserRow target) {
        page=PreviewPage.LOGIN_HISTORY;
        List<List<String>> history=loginEvents.stream().filter(e->target==null||e.username().equals(target.username()))
            .map(e->List.of(e.time().format(LOGIN_TIME),e.username(),e.name(),e.result())).toList();
        TableView<List<String>> table=rows(new String[]{"Thời gian","Tên đăng nhập","Họ tên","Kết quả"},history);
        table.getColumns().getFirst().setComparator(Comparator.comparing(t->LocalDateTime.parse(t.toString(),LOGIN_TIME)));
        table.setId("adminLoginHistory");
        ComboBox<String> scope=combo("Tất cả tài khoản");users.forEach(u->scope.getItems().add(u.username()));
        ComboBox<String> order=combo("Mới nhất trước","Cũ nhất trước");
        Runnable refresh=()->{
            java.util.stream.Stream<List<String>> stream=history.stream().filter(r->target!=null||scope.getValue().equals("Tất cả tài khoản")||r.get(1).equals(scope.getValue()));
            Comparator<List<String>> comparator=Comparator.comparing(r->LocalDateTime.parse(r.get(0),LOGIN_TIME));
            table.getItems().setAll(stream.sorted(order.getValue().equals("Mới nhất trước") ? comparator.reversed() : comparator).toList());
        };
        scope.setOnAction(e->refresh.run());order.setOnAction(e->refresh.run());
        GridPane filters=target==null ? PreviewLayout.fields(2,field("Phạm vi",scope),field("Thứ tự thời gian",order)) : PreviewLayout.fields(1,field("Thứ tự thời gian",order));
        setPage("Lịch sử đăng nhập",target,filters,table);refresh.run();
    }
    private void showFriends(UserRow user) {
        page=PreviewPage.USER_FRIENDS;
        TableView<List<String>> table=rows(new String[]{"Tên đăng nhập","Họ tên","Trạng thái"},users.stream().filter(u->u!=user)
            .map(u->List.of(u.username(),u.name(),u.status().equals("ACTIVE") ? "Trực tuyến" : "Ngoại tuyến")).toList());
        setPage("Danh sách bạn",user,table);
    }
    public void showStatistics() {
        page=PreviewPage.FRIEND_STATISTICS;
        TableView<List<String>> table=rows(new String[]{"Tên đăng nhập","Họ tên","Bạn trực tiếp","Tính cả bạn của bạn","Ngày tạo"},
            users.stream().map(u->List.of(u.username(),u.name(),u.username().equals("minhhoa01") ? "2" : "1",u.username().equals("minhhoa01") ? "3" : "2",date(u.created()))).toList());
        ObservableList<List<String>> data=FXCollections.observableArrayList(table.getItems());
        TextField query=new TextField();query.setPromptText("Lọc theo họ tên");query.getStyleClass().add("search-input");
        TextField count=new TextField();count.setPromptText("Nhập số bạn");
        ComboBox<String> comparison=combo("Bằng (=)","Nhỏ hơn (<)","Lớn hơn (>)");
        ComboBox<String> order=combo("Tên A–Z","Tên Z–A","Ngày tạo mới nhất","Ngày tạo cũ nhất");
        Runnable refresh=()->{
            Integer threshold=null;
            if(!count.getText().isBlank())try{threshold=Integer.valueOf(count.getText().trim());if(threshold<0)throw new NumberFormatException();}
            catch(NumberFormatException ex){feedback.setText("Số bạn cần là số nguyên không âm.");return;}
            final Integer wanted=threshold;String term=query.getText().trim().toLowerCase(Locale.ROOT);
            Comparator<List<String>> comparator=order.getValue().startsWith("Tên") ? Comparator.comparing(r->r.get(1))
                : Comparator.comparing(r->LocalDate.parse(r.get(4),java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            if(order.getValue().equals("Tên Z–A")||order.getValue().equals("Ngày tạo mới nhất"))comparator=comparator.reversed();
            table.getItems().setAll(data.stream().filter(r->r.get(1).toLowerCase(Locale.ROOT).contains(term))
                .filter(r->{int direct=Integer.parseInt(r.get(2));return wanted==null||(comparison.getValue().startsWith("Bằng") ? direct==wanted : comparison.getValue().startsWith("Nhỏ") ? direct<wanted : direct>wanted);})
                .sorted(comparator).toList());feedback.setText("");
        };
        query.textProperty().addListener((o,a,b)->refresh.run());count.textProperty().addListener((o,a,b)->refresh.run());comparison.setOnAction(e->refresh.run());order.setOnAction(e->refresh.run());
        Label note=new Label("Số liệu minh họa để đối chiếu giao diện.");note.getStyleClass().add("caption");
        setPage("Thống kê bạn bè",null,PreviewLayout.fields(2,field("Tên",query),field("Sắp xếp",order),field("Số bạn trực tiếp",comparison),field("Số lượng",count)),note,table);refresh.run();
    }
    private void setPage(String title,UserRow context,Node... content) {
        if(page!=PreviewPage.USERS)activeUsersTable=null;
        Label heading=new Label(title);heading.getStyleClass().add("application-page-title");
        VBox body=new VBox(16);body.getStyleClass().add("application-page");
        if(page!=PreviewPage.USERS)body.getChildren().add(button("← Danh sách người dùng","",this::showUsers));
        body.getChildren().add(heading);
        if(context!=null){Label who=new Label(context.name()+" · @"+context.username());who.getStyleClass().add("application-context");body.getChildren().add(who);}
        body.getChildren().addAll(content);
        ScrollPane scroll=new ScrollPane(body);scroll.setFitToWidth(true);setCenter(scroll);feedback.setText("");
    }
    private static String value(Parent root,String id){return ((TextField)root.lookup("#"+id)).getText();}
    private static String date(LocalDate date){return date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));}
    private static <T> void column(TableView<T> table,String name,Function<T,String> value) {
        javafx.scene.text.Text heading=new javafx.scene.text.Text(name);
        heading.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13px; -fx-font-weight: bold;");
        double minimum=Math.max(100,Math.ceil(heading.getLayoutBounds().getWidth())+54);
        TableColumn<T,String> column=new TableColumn<>(name);column.setCellValueFactory(v->new SimpleStringProperty(value.apply(v.getValue())));column.setMinWidth(minimum);column.setPrefWidth(Math.max(160,minimum));table.getColumns().add(column);
        if(table.getColumns().size()==1)table.widthProperty().addListener((o,before,after)->{
            double needed=table.getColumns().stream().mapToDouble(TableColumn::getMinWidth).sum()+20;
            table.setColumnResizePolicy(after.doubleValue()>=needed ? TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN : TableView.UNCONSTRAINED_RESIZE_POLICY);
        });
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);table.setPrefHeight(320);table.setPlaceholder(new Label("Chưa có dữ liệu phù hợp."));
    }
    private static TableView<List<String>> rows(String[] labels,List<List<String>> data) {
        TableView<List<String>> table=new TableView<>();for(int i=0;i<labels.length;i++){int col=i;column(table,labels[i],r->r.get(col));}table.getItems().setAll(data);return table;
    }
    private static Button button(String label,String style,Runnable action){Button b=new Button(label);if(!style.isEmpty())b.getStyleClass().add(style);b.setOnAction(e->action.run());return b;}
    private static ComboBox<String> combo(String... values){ComboBox<String> box=new ComboBox<>(FXCollections.observableArrayList(values));box.getSelectionModel().selectFirst();return box;}
    private static VBox field(String title,Control control){Label label=new Label(title);label.setLabelFor(control);control.setAccessibleText(title);control.setMaxWidth(Double.MAX_VALUE);VBox box=new VBox(6,label,control);box.setMinWidth(0);return box;}
}
