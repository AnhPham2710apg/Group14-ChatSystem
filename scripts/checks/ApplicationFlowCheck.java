import com.group14.admin.AdminWorkspace;
import com.group14.user.AuthWorkspace;
import com.group14.user.UserWorkspace;
import com.group14.user.UserApp;
import com.group14.preview.anh.PreviewPage;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.embed.swing.SwingFXUtils;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Real navigation and contextual identity checks; no server/DB or native keyboard claims. */
public class ApplicationFlowCheck extends Application {
 private int checks;
 private Stage stage;
 private void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 private void layout(Parent root){root.applyCss();root.layout();}
 private void pulse(){Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(120));delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);}
 private Button button(Parent root,String text){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow(()->new AssertionError("Missing button: "+text));}
 private void input(Parent root,String id,String text){((TextField)root.lookup("#"+id)).setText(text);}
 private void save(Parent root,String name)throws Exception{layout(root);Path folder=Path.of("docs/v1/screenshots/application");Files.createDirectories(folder);ImageIO.write(SwingFXUtils.fromFXImage(root.snapshot(null,null),null),"png",folder.resolve(name+".png").toFile());}
 private void display(Parent root,double width,double height){stage.setScene(new Scene(root,width,height));stage.show();pulse();layout(root);}
 private TableView<?> users(Parent root){return (TableView<?>)root.lookup("#adminUsersTable");}
 @Override public void start(Stage stage){this.stage=stage;Platform.runLater(()->{try{
  AtomicInteger chatOpens=new AtomicInteger();AuthWorkspace auth=new AuthWorkspace(chatOpens::incrementAndGet);display(auth,900,860);
  check(auth.currentPage()==PreviewPage.LOGIN,"auth must start on login");check(auth.lookup(".rail")==null,"auth contains gallery rail");save(auth,"a12-login");
  button(auth,"Đăng nhập").fire();check(auth.lookup("#validation").isVisible(),"empty login not validated");check(chatOpens.get()==0,"empty login opened chat");
  input(auth,"username","demo");input(auth,"password","password");button(auth,"Đăng nhập").fire();check(chatOpens.get()==0,"login preview impersonated authentication");
  button(auth,"Tạo tài khoản").fire();layout(auth);check(auth.currentPage()==PreviewPage.REGISTER,"register link failed");save(auth,"a14-register");
  input(auth,"username","demo");input(auth,"password","one");input(auth,"confirmPassword","two");button(auth,"Đăng ký").fire();check(auth.lookup("#validation").isVisible(),"password mismatch accepted");
  button(auth,"Hủy").fire();layout(auth);check(auth.currentPage()==PreviewPage.LOGIN,"register cancel did not return to login");
  button(auth,"Quên mật khẩu").fire();layout(auth);check(auth.currentPage()==PreviewPage.RESET_PASSWORD,"reset link failed");save(auth,"a17-reset-request");
  input(auth,"username","demo");input(auth,"email","demo@example.test");button(auth,"Yêu cầu đặt lại").fire();layout(auth);save(auth,"a18-reset-result");check(chatOpens.get()==0,"reset opened chat");
  button(auth,"Về đăng nhập").fire();button(auth,"Xem thử trò chuyện").fire();check(chatOpens.get()==1,"explicit demo action failed");
  AdminWorkspace admin=new AdminWorkspace();display(admin,1120,800);ListView<?> menu=(ListView<?>)admin.lookup(".admin-navigation");
  check(menu.getItems().size()==9,"Admin must expose 9 functional destinations");check(menu.getItems().stream().noneMatch(x->x.toString().matches(".*A[0-9]{2}.*")),"gallery IDs in menu");
  check(admin.lookup(".state-bar")==null,"gallery scenario switch visible");check(users(admin).getItems().size()==2,"initial users missing");save(admin,"a01-users");
  button(admin,"Thêm người dùng").fire();layout(admin);check(admin.lookup("#username")!=null,"create not reached from list");save(admin,"a02-create-user");
  input(admin,"username","review.user");input(admin,"password","one");input(admin,"confirmPassword","two");button(admin,"Tạo người dùng").fire();check(admin.lookup("#validation").isVisible(),"create mismatch not rejected");
  input(admin,"confirmPassword","one");input(admin,"fullName","Người dùng kiểm tra");input(admin,"email","review@example.test");button(admin,"Tạo người dùng").fire();layout(admin);check(users(admin).getItems().size()==3,"session create did not update list");
  users(admin).getSelectionModel().select(1);String picked=users(admin).getSelectionModel().getSelectedItem().toString();button(admin,"Sửa").fire();layout(admin);
  String edited=((TextField)admin.lookup("#username")).getText();check(picked.contains("username="+edited+","),"editor targets wrong selected row");check(!((TextField)admin.lookup("#username")).isEditable(),"edit username mutable");save(admin,"a03-edit-user");
  button(admin,"Hủy").fire();layout(admin);check(users(admin).getItems().size()==3,"cancel changed rows");
  int addedIndex=-1;for(int i=0;i<users(admin).getItems().size();i++)if(users(admin).getItems().get(i).toString().contains("username=review.user,"))addedIndex=i;
  users(admin).getSelectionModel().select(addedIndex);button(admin,"Xóa").fire();layout(admin);check(admin.lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&l.getText().contains("@review.user")),"delete context wrong");save(admin,"a04-delete-user");
  button(admin,"Xác nhận xóa").fire();layout(admin);check(users(admin).getItems().size()==2,"delete session row failed");
  users(admin).getSelectionModel().selectFirst();button(admin,"Khóa / mở").fire();layout(admin);save(admin,"a05-lock-user");button(admin,"Khóa tài khoản").fire();layout(admin);
  users(admin).getSelectionModel().selectFirst();button(admin,"Khóa / mở").fire();layout(admin);check(button(admin,"Mở khóa")!=null,"locked user has no unlock action");save(admin,"a06-unlock-user");button(admin,"Mở khóa").fire();layout(admin);
  button(admin,"Đặt mật khẩu").fire();layout(admin);save(admin,"a07-admin-password");check(admin.lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&l.getText().contains("Đặt mật khẩu · minhhoa01")),"password context missing");button(admin,"Hủy").fire();layout(admin);
  menu.getSelectionModel().select(1);layout(admin);save(admin,"a08-login-history");button(admin,"← Danh sách người dùng").fire();layout(admin);check(menu.getSelectionModel().getSelectedIndex()==0,"back left menu out of sync");
  users(admin).getSelectionModel().select(1);button(admin,"Lịch sử đăng nhập").fire();layout(admin);save(admin,"a09-user-logins");button(admin,"← Danh sách người dùng").fire();layout(admin);
  button(admin,"Danh sách bạn").fire();layout(admin);save(admin,"a10-user-friends");menu.getSelectionModel().select(2);layout(admin);save(admin,"a11-friend-statistics");
  for(int i=3;i<9;i++){menu.getSelectionModel().select(i);layout(admin);check(admin.getCenter()!=null,"B destination missing "+i);save(admin,"admin-b-"+(i-3));}
  UserWorkspace user=new UserWorkspace();Parent userRoot=user.root();display(userRoot,1120,760);
  TextField composer=(TextField)userRoot.lookup("#messageInput");composer.setText("Bản nháp cần giữ");((Button)userRoot.lookup(".rail-avatar")).fire();layout(userRoot);check(userRoot.lookup(".rail")==null,"profile contains gallery rail");save(userRoot,"a15-profile");
  input(userRoot,"fullName","Tên lưu trong phiên");input(userRoot,"address","  Địa chỉ cần trim  ");button(userRoot,"Lưu thông tin").fire();
  button(userRoot,"Đổi mật khẩu").fire();layout(userRoot);save(userRoot,"a16-change-password");button(userRoot,"Hủy").fire();layout(userRoot);check(userRoot.lookup("#fullName")!=null,"password cancel did not return to profile");check(((TextField)userRoot.lookup("#fullName")).getText().equals("Tên lưu trong phiên"),"saved profile lost on navigation");
  check(((TextField)userRoot.lookup("#address")).getText().equals("Địa chỉ cần trim"),"profile address not trimmed");
  button(userRoot,"← Quay lại trò chuyện").fire();layout(userRoot);check(composer.getText().equals("Bản nháp cần giữ"),"account navigation lost draft");
  new UserApp().start(stage);pulse();Parent authRoot=stage.getScene().getRoot();
  check(authRoot instanceof AuthWorkspace,"UserApp did not start at auth");
  button(authRoot,"Xem thử trò chuyện").fire();pulse();Parent firstChat=stage.getScene().getRoot();
  ((TextField)firstChat.lookup("#messageInput")).setText("Phiên cần kết thúc");
  ((Button)firstChat.lookup(".rail-avatar")).fire();pulse();save(firstChat,"user-logout");button(firstChat,"Đăng xuất").fire();pulse();
  Parent returned=stage.getScene().getRoot();check(returned instanceof AuthWorkspace,"logout did not return to authentication");
  check(((AuthWorkspace)returned).currentPage()==PreviewPage.LOGIN,"logout did not reset login page");
  button(returned,"Xem thử trò chuyện").fire();pulse();Parent nextChat=stage.getScene().getRoot();
  check(nextChat!=firstChat,"logout reused old workspace");check(((TextField)nextChat.lookup("#messageInput")).getText().isEmpty(),"logout retained old draft");
  System.out.println("PASS ApplicationFlowCheck: "+checks+" checks; contextual Admin, auth links, cancel, session rows and user account return");
 }catch(Throwable failure){failure.printStackTrace();System.exit(1);}finally{Platform.exit();}});}
 public static void main(String[] args){launch(args);}
}
