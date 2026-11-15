import com.group14.admin.AdminWorkspace;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.time.*;
import java.time.format.*;
import java.util.*;
public class AdminAccountReviewCheck extends Application {
 int checks;
 void ok(boolean v,String m){checks++;if(!v)throw new AssertionError(m);}
 Button button(Parent r,String t){return r.lookupAll(".button").stream().filter(n->n instanceof Button b&&b.getText().equals(t)).map(n->(Button)n).findFirst().orElseThrow();}
 void layout(Parent r){r.applyCss();r.layout();}
 TableView<?> users(Parent r){return (TableView<?>)r.lookup("#adminUsersTable");}
 String selected(Parent r){return String.valueOf(users(r).getSelectionModel().getSelectedItem());}
 List<?> history(Parent r){return new ArrayList<>(((TableView<?>)r.lookup("#adminLoginHistory")).getItems());}
 public void start(Stage stage){try{
  var r=new AdminWorkspace();stage.setScene(new Scene(r,1120,800));stage.show();layout(r);
  ok(users(r).getColumns().stream().noneMatch(TableColumn::isSortable),"headers falsely advertise sorting");
  users(r).getSelectionModel().select(1);var staleTable=users(r);button(r,"Lịch sử đăng nhập").fire();layout(r);var before=history(r);staleTable.getSelectionModel().selectFirst();
  button(r,"← Danh sách người dùng").fire();layout(r);ok(selected(r).contains("username=minhhoa02,"),"back changed target");
  staleTable.getSelectionModel().select(1);staleTable.getSelectionModel().selectFirst();
  button(r,"Lịch sử đăng nhập").fire();layout(r);button(r,"← Danh sách người dùng").fire();layout(r);
  ok(selected(r).contains("username=minhhoa02,"),"obsolete table changed active-page target");
  button(r,"Khóa / mở").fire();layout(r);button(r,"Mở khóa").fire();layout(r);ok(selected(r).contains("username=minhhoa02,"),"unlock changed target");
  button(r,"Lịch sử đăng nhập").fire();layout(r);ok(history(r).equals(before),"unlock rewrote historical results");
  button(r,"← Danh sách người dùng").fire();layout(r);button(r,"Khóa / mở").fire();layout(r);button(r,"Khóa tài khoản").fire();layout(r);
  button(r,"Lịch sử đăng nhập").fire();layout(r);ok(history(r).equals(before),"lock rewrote historical results");
  button(r,"← Danh sách người dùng").fire();layout(r);button(r,"Sửa").fire();layout(r);
  ((TextField)r.lookup("#fullName")).setText("A changed name");button(r,"Lưu thông tin").fire();layout(r);
  ok(selected(r).contains("username=minhhoa02,"),"edit sort reposition changed target");
  ok(users(r).getColumns().get(3).getCellObservableValue(users(r).getSelectionModel().getSelectedIndex()).getValue().equals("Đã khóa"),"status not localized");
  button(r,"Xóa").fire();layout(r);ok(r.lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&l.getText().contains("@minhhoa02")),"next destructive action wrong account");button(r,"Hủy").fire();layout(r);
  ((ListView<?>)r.lookup(".admin-navigation")).getSelectionModel().select(1);layout(r);
  ComboBox<?> order=r.lookupAll(".combo-box").stream().filter(n->n instanceof ComboBox<?> c&&c.getItems().contains("Cũ nhất trước")).map(n->(ComboBox<?>)n).findFirst().orElseThrow();
  order.getSelectionModel().select(1);layout(r);var events=history(r);var format=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
  for(int i=1;i<events.size();i++)ok(!LocalDateTime.parse(((List<?>)events.get(i-1)).getFirst().toString(),format).isAfter(LocalDateTime.parse(((List<?>)events.get(i)).getFirst().toString(),format)),"date order crosses months incorrectly");
  button(r,"← Danh sách người dùng").fire();layout(r);
  button(r,"Xóa").fire();layout(r);button(r,"Xác nhận xóa").fire();layout(r);
  ok(users(r).getItems().size()==1,"delete did not remove selected user");
  button(r,"Thêm người dùng").fire();layout(r);
  ((TextField)r.lookup("#username")).setText("MINHHOA02");
  ((TextField)r.lookup("#password")).setText("demo");((TextField)r.lookup("#confirmPassword")).setText("demo");
  ((TextField)r.lookup("#fullName")).setText("New identity");((TextField)r.lookup("#email")).setText("new@example.test");
  button(r,"Tạo người dùng").fire();layout(r);ok(r.lookup("#username")!=null,"deleted username reused with different case");
  ((TextField)r.lookup("#username")).setText("fresh.user");((TextField)r.lookup("#email")).setText("USER02@EXAMPLE.TEST");
  button(r,"Tạo người dùng").fire();layout(r);ok(r.lookup("#username")!=null,"deleted email reused with different case");
  ((TextField)r.lookup("#email")).setText("new@example.test");button(r,"Tạo người dùng").fire();layout(r);
  button(r,"Lịch sử đăng nhập").fire();layout(r);ok(history(r).isEmpty(),"new identity inherited old login events");
  System.out.println("PASS AdminAccountReviewCheck: "+checks+" checks");
 }catch(Throwable t){t.printStackTrace();System.exit(1);}finally{Platform.exit();}}
 public static void main(String[]args){launch(args);}
}
