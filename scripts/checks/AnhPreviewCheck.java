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
   System.out.println("PASS AnhPreviewCheck: "+checks+" checks; shared views, 14 routes, 42 snapshots, real validation/empty/reset/cancel. No native keyboard/backend claim.");
  }catch(Throwable e){e.printStackTrace();System.exit(1);}finally{Platform.exit();}
 }
 public static void main(String[] args){launch(args);}
}
