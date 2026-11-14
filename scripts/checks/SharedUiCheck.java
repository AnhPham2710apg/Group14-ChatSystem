import com.group14.user.UserWorkspace;
import com.group14.admin.AdminWorkspace;
import com.group14.common.ui.AppDialogs;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.embed.swing.SwingFXUtils;
import javax.imageio.ImageIO;
import java.io.File;
/** Integration regression: existing chat nodes and draft survive navigation; shared dialog identity. */
public class SharedUiCheck extends Application {
 private int checks;
 private void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
 private void pulse(){
  Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(180));
  delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);
 }
 private void layout(Parent root){root.applyCss();root.layout();}
 private Button named(Parent root,String name){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&name.equals(b.getText())).map(n->(Button)n).findFirst().orElseThrow();}
 private void save(Parent root,String name)throws Exception{layout(root);new File("docs/v1/screenshots/shared").mkdirs();ImageIO.write(SwingFXUtils.fromFXImage(root.snapshot(null,null),null),"png",new File("docs/v1/screenshots/shared/"+name+".png"));}
 public void start(Stage stage)throws Exception{try{
  var workspace=new UserWorkspace();var root=(BorderPane)workspace.root();stage.setScene(new Scene(root,1120,700));stage.show();layout(root);
  var loader=new javafx.fxml.FXMLLoader(getClass().getResource("/com/group14/user/views/main-chat.fxml"));
  loader.load();var cc=(com.group14.user.controllers.MainChatController)loader.getController();
  var conversationField=cc.getClass().getDeclaredField("conversations");conversationField.setAccessible(true);
  var conversations=(javafx.collections.ObservableList<?>)conversationField.get(cc);int originalCount=conversations.size();
  cc.openPreviewPerson("anh.pham","Phạm Nhựt Anh");check(conversations.size()==originalCount,"existing conversation duplicated");
  cc.openPreviewPerson("new.person","Người mới");cc.openPreviewPerson("new.person","Người mới");check(conversations.size()==originalCount+1,"new conversation duplicated");
  check(conversations.contains("Người mới"),"username leaked into display name/initials");
  TextField input=(TextField)root.lookup("#messageInput");input.setText("Bản nháp cần giữ 😀");Node chat=root.getCenter();save(root,"user-chat");
  root.lookupAll(".rail-button").stream().filter(n->"Bạn bè".equals(n.getAccessibleText())).map(n->(Button)n).findFirst().orElseThrow().fire();layout(root);
  check(root.lookup("#queryField")!=null,"social missing");
  var people=(ListView<?>)root.lookup("#peopleList");
  check(people.getItems().stream().noneMatch(x->x.toString().contains("minh.nguyen")),"current user in friends");save(root,"user-social");named(root,"Lời mời").fire();layout(root);save(root,"social-requests");named(root,"Tìm người").fire();layout(root);save(root,"social-search");named(root,"← Quay lại trò chuyện").fire();
  check(root.getCenter()==chat,"chat recreated");check(input.getText().equals("Bản nháp cần giữ 😀"),"draft lost");
  ((Button)root.lookup(".rail-avatar")).fire();layout(root);check(root.lookup("#username")!=null,"profile missing");save(root,"user-profile");root.lookupAll(".rail-button").stream().filter(n->"Tin nhắn".equals(n.getAccessibleText())).map(n->(Button)n).findFirst().orElseThrow().fire();check(root.getCenter()==chat,"profile lost chat");
  root.lookupAll(".rail-button").stream().filter(n->"Bạn bè".equals(n.getAccessibleText())).map(n->(Button)n).findFirst().orElseThrow().fire();layout(root);
  var groupFailure=new java.util.concurrent.atomic.AtomicReference<Throwable>();
  Platform.runLater(()->{DialogPane pane=null;try{for(var w:Window.getWindows())if(w.isShowing()&&w.getScene().getRoot() instanceof DialogPane p){pane=p;break;}if(pane==null)throw new AssertionError("group dialog missing");layout(pane);var members=(ListView<?>)pane.lookup(".list-view");check(members!=null&&!members.getSelectionModel().isEmpty(),"social group selection lost");save(pane,"social-create-group");}catch(Throwable e){groupFailure.set(e);}finally{if(pane!=null){var cancel=pane.getButtonTypes().stream().filter(x->x.getButtonData().isCancelButton()).findFirst().orElseThrow();((Button)pane.lookupButton(cancel)).fire();}}});
  named(root,"Tạo nhóm").fire();if(groupFailure.get()!=null)throw new AssertionError(groupFailure.get());check(input.getText().equals("Bản nháp cần giữ 😀"),"group cancel lost draft");
  workspace.showChat();
  stage.setWidth(980);stage.setHeight(640);pulse();layout(root);
  check(stage.getScene().getWidth()<1040,"test did not enter compact Scene");
  check(!root.getRight().isManaged(),"compact details not collapsed");
  ((ToggleButton)root.lookup("#detailsToggle")).fire();pulse();layout(root);
  check(root.getRight().isManaged()&&root.getRight().isVisible(),"compact details cannot reopen after pulse");
  for(int width:new int[]{972,984,976}){stage.setWidth(width);pulse();layout(root);check(root.getRight().isManaged(),"resize within compact mode collapsed manual choice");}
  check(root.getRight().getBoundsInParent().getMaxX()<=root.getWidth()+1,"reopened panel outside Scene");
  stage.setWidth(1136);pulse();layout(root);
  Dialog<ButtonType> d=new Dialog<>();
d.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);AppDialogs.prepare(d,stage);
  check(d.getDialogPane().getButtonTypes().contains(ButtonType.OK),"OK identity changed");check(d.getDialogPane().getButtonTypes().contains(ButtonType.CANCEL),"Cancel identity changed");check(d.getOwner()==stage,"owner missing");check(((Button)d.getDialogPane().lookupButton(ButtonType.CANCEL)).getText().equals("Hủy"),"cancel translation");
  var admin=new AdminWorkspace();stage.setScene(new Scene(admin,1000,660));layout(admin);var menu=(ListView<?>)admin.lookup(".admin-navigation");check(menu.getItems().size()==15,"missing A/B routes");
  for(int i=0;i<15;i++){menu.getSelectionModel().select(i);layout(admin);check(admin.getCenter()!=null,"empty admin route");save(admin,"admin-"+i);}
  stage.getScene().setRoot(new BorderPane());stage.setScene(new Scene(admin,884,581));layout(admin);save(admin,"admin-compact");
  System.out.println("PASS SharedUiCheck: "+checks+" checks; 15 admin routes, social/profile draft preservation, dialog identity/owner");
 }finally{Platform.exit();}}
 public static void main(String[]args){launch(args);}
}
