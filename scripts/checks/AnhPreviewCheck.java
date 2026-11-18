import com.group14.preview.anh.*;
import com.group14.preview.anh.AdminUsersView;
import com.group14.user.AuthWorkspace;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/** Gallery must host application views and trigger actual UI validation. */
public final class AnhPreviewCheck extends Application {
 private int checks;
 private void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 public void start(Stage stage)throws Exception{
  try{
   FXMLLoader loader=new FXMLLoader(getClass().getResource("/com/group14/preview/anh/preview.fxml"));BorderPane root=loader.load();AnhPreviewController c=loader.getController();stage.setScene(new Scene(root,1200,800));stage.show();
   for(PreviewPage page:PreviewPage.values()){
    c.showPage(page,"Có dữ liệu");root.applyCss();root.layout();check(c.currentPage()==page,"Wrong route "+page);
    if(page.ordinal()<=PreviewPage.FRIEND_STATISTICS.ordinal())check(c.applicationContent() instanceof AdminUsersView,"Admin copy instead of application view");
    if(page==PreviewPage.LOGIN||page==PreviewPage.REGISTER||page==PreviewPage.RESET_PASSWORD)check(c.applicationContent() instanceof AuthWorkspace,"Auth copy");
    for(int width:new int[]{1200,860,700}){root.resize(width,660);root.applyCss();root.layout();check(root.snapshot(null,null)!=null,"Snapshot failed");}
   }
   for(PreviewPage page:new PreviewPage[]{PreviewPage.USER_CREATE,PreviewPage.USER_EDIT,PreviewPage.ADMIN_PASSWORD,PreviewPage.LOGIN,PreviewPage.REGISTER,PreviewPage.PROFILE,PreviewPage.CHANGE_PASSWORD,PreviewPage.RESET_PASSWORD}){
    c.showPage(page,"Lỗi");root.applyCss();root.layout();check(c.applicationContent().lookup("#validation").isVisible(),"Actual validation missing "+page);
   }
   c.showPage(PreviewPage.USERS,"Rỗng");check(((TableView<?>)root.lookup("#adminUsersTable")).getItems().isEmpty(),"Empty scenario not filtered");
   c.showPage(PreviewPage.RESET_PASSWORD,"Thành công");root.applyCss();root.layout();check(root.lookupAll(".label").stream().anyMatch(n->n instanceof Label l&&l.getText().contains("chưa gửi email")),"Reset invented email success");
   c.showPage(PreviewPage.USER_DELETE,"Có dữ liệu");root.applyCss();root.layout();root.lookupAll(".button").stream().filter(n->n instanceof Button b&&"Hủy".equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow().fire();check(c.currentPage()==PreviewPage.USERS,"Cancel did not return to users");
   PreviewPage[] targets={PreviewPage.USER_CREATE,PreviewPage.USER_EDIT,PreviewPage.USER_DELETE,PreviewPage.USER_LOCK,PreviewPage.ADMIN_PASSWORD,PreviewPage.LOGIN_HISTORY,PreviewPage.USER_FRIENDS};
   String[] actions={"Thêm người dùng","Sửa","Xóa","Khóa / mở","Đặt mật khẩu","Lịch sử đăng nhập","Danh sách bạn"};
   for(int i=0;i<targets.length;i++){
    c.showPage(PreviewPage.USERS,"Có dữ liệu");fire(c.applicationContent(),actions[i]);root.applyCss();root.layout();
    check(c.currentPage()==targets[i],"Application button route failed: "+actions[i]);
    check(((ListView<?>)root.lookup("#galleryNavigation")).getSelectionModel().getSelectedItem()==targets[i],"Gallery selection stale after "+actions[i]);
   }
   c.showPage(PreviewPage.LOGIN,"Có dữ liệu");fire(c.applicationContent(),"Tạo tài khoản");root.applyCss();root.layout();check(c.currentPage()==PreviewPage.REGISTER,"Register route failed");
   check(((ListView<?>)root.lookup("#galleryNavigation")).getSelectionModel().getSelectedItem()==PreviewPage.REGISTER,"Auth selection stale");
   fire(c.applicationContent(),"Hủy");root.applyCss();root.layout();check(c.currentPage()==PreviewPage.LOGIN,"Register cancel failed");
   c.showPage(PreviewPage.PROFILE,"Có dữ liệu");fire(c.applicationContent(),"Đổi mật khẩu");root.applyCss();root.layout();check(c.currentPage()==PreviewPage.CHANGE_PASSWORD,"Profile route failed");
   check(((ListView<?>)root.lookup("#galleryNavigation")).getSelectionModel().getSelectedItem()==PreviewPage.CHANGE_PASSWORD,"Profile selection stale");
   fire(c.applicationContent(),"Hủy");root.applyCss();root.layout();check(c.currentPage()==PreviewPage.PROFILE,"Password cancel failed");
   c.showPage(PreviewPage.LOGIN,"Có dữ liệu");fire(c.applicationContent(),"Xem thử trò chuyện");root.applyCss();root.layout();
   check(c.currentPage()==null,"Chat was mislabeled as account form");check(root.lookup("#galleryScenario").isDisabled(),"Account scenario remained active in chat");
   System.out.println("PASS AnhPreviewCheck: "+checks+" checks; shared views, 14 routes, 42 snapshots, real validation/empty/reset/cancel. No native keyboard/backend claim.");
  }catch(Throwable e){e.printStackTrace();System.exit(1);}finally{Platform.exit();}
 }
 private static void fire(javafx.scene.Parent root,String text){root.lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow(()->new AssertionError("Missing action "+text)).fire();}
 public static void main(String[] args){launch(args);}
}
