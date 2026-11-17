package com.group14.preview.anh;
import com.group14.user.AuthWorkspace;
import com.group14.user.UserWorkspace;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Gallery navigation around the actual V1 application views. */
public final class AnhPreviewController {
 @FXML private BorderPane root;
 private final ListView<PreviewPage> navigation=new ListView<>();
 private AdminUsersView admin;
 private AuthWorkspace auth;
 private UserWorkspace user;
 private final ComboBox<String> scenarioPicker=new ComboBox<>();
 private PreviewPage page=PreviewPage.USERS;
 private Parent content;
 private boolean selecting;
 @FXML public void initialize(){attach(root);}
 public void attach(BorderPane host){
  root=host;
  root.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
  navigation.setId("galleryNavigation");scenarioPicker.setId("galleryScenario");navigation.getItems().setAll(PreviewPage.values());navigation.setPrefWidth(210);
  VBox rail=new VBox(16,new Label("GALLERY PHẦN A"),navigation);rail.getStyleClass().add("rail");VBox.setVgrow(navigation,Priority.ALWAYS);root.setLeft(rail);
  Label note=new Label("View ứng dụng V1 · Dữ liệu phiên minh họa · Không kết nối DB/email");note.setWrapText(true);root.setTop(new VBox(8,note,scenarioPicker));
  scenarioPicker.setAccessibleText("Trạng thái gallery");
  scenarioPicker.setOnAction(e->{if(!selecting && scenarioPicker.getValue()!=null)showPage(page,scenarioPicker.getValue());});
  navigation.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(!selecting&&b!=null)showPage(b,"Có dữ liệu");});
  root.addEventHandler(javafx.event.ActionEvent.ACTION,e->{if(e.getTarget() instanceof Button && !selecting)syncDestination();});
  showPage(PreviewPage.USERS,"Có dữ liệu");
 }
 public PreviewPage currentPage(){return admin!=null?admin.currentPage():auth!=null?auth.currentPage():user!=null?user.currentAccountPage():page;}
 public Parent applicationContent(){return content;}
 public void showPage(PreviewPage destination,String scenario){
  boolean form=switch(destination){case USER_CREATE,USER_EDIT,ADMIN_PASSWORD,LOGIN,REGISTER,PROFILE,CHANGE_PASSWORD,RESET_PASSWORD->true;default->false;};
  if(!scenario.equals("Có dữ liệu") && !(scenario.equals("Rỗng")&&destination==PreviewPage.USERS) && !(scenario.equals("Lỗi")&&form) && !(scenario.equals("Thành công")&&destination==PreviewPage.RESET_PASSWORD))throw new IllegalArgumentException("Unsupported gallery state: "+destination+"/"+scenario);
    selecting=true;
  try{
   scenarioPicker.setDisable(false);page=destination;navigation.getSelectionModel().select(page);
   scenarioPicker.getItems().setAll("Có dữ liệu");
   if(page==PreviewPage.USERS)scenarioPicker.getItems().add("Rỗng");
   if(form)scenarioPicker.getItems().add("Lỗi");
   if(page==PreviewPage.RESET_PASSWORD)scenarioPicker.getItems().add("Thành công");
   scenarioPicker.setValue(scenario);
  }finally{selecting=false;}
  admin=null;auth=null;user=null;
  try{
   switch(page){
    case USERS,USER_CREATE,USER_EDIT,USER_DELETE,USER_LOCK,ADMIN_PASSWORD,LOGIN_HISTORY,USER_FRIENDS,FRIEND_STATISTICS->{
     admin=new AdminUsersView();content=admin;root.setCenter(content);layout();
     switch(page){
      case USER_CREATE->click("Thêm người dùng");case USER_EDIT->click("Sửa");case USER_DELETE->click("Xóa");case USER_LOCK->click("Khóa / mở");case ADMIN_PASSWORD->click("Đặt mật khẩu");case LOGIN_HISTORY->admin.showLogins();case USER_FRIENDS->click("Danh sách bạn");case FRIEND_STATISTICS->admin.showStatistics();default->{}
     }
    }
    case LOGIN,REGISTER,RESET_PASSWORD->{auth=new AuthWorkspace(this::showChat);auth.showPage(page);content=auth;root.setCenter(content);}
    case PROFILE,CHANGE_PASSWORD->{user=new UserWorkspace();user.showAccount(page);content=user.root();root.setCenter(content);}
   }
   layout();
   if(scenario.equals("Rỗng"))((TextField)content.lookup(".search-input")).setText("__no_matching_fixture__");
   if(scenario.equals("Lỗi")){
    if(page==PreviewPage.USER_EDIT||page==PreviewPage.PROFILE)((TextField)content.lookup("#email")).clear();
    ((Button)content.lookup("#primaryAction")).fire();
   }
   if(scenario.equals("Thành công")){
    ((TextField)content.lookup("#username")).setText("minhhoa01");((TextField)content.lookup("#email")).setText("user01@example.test");((Button)content.lookup("#primaryAction")).fire();
   }
  }catch(java.io.IOException e){throw new IllegalStateException("Cannot load application gallery",e);}
 }
 private void syncDestination(){
  PreviewPage live=currentPage();
  if(live==page && !scenarioPicker.isDisabled())return;
  selecting=true;
  try{
   page=live;navigation.getSelectionModel().select(live);
   scenarioPicker.getItems().clear();
   if(live==null){navigation.getSelectionModel().clearSelection();scenarioPicker.setDisable(true);return;}
   scenarioPicker.setDisable(false);scenarioPicker.getItems().add("Có dữ liệu");
   if(live==PreviewPage.USERS)scenarioPicker.getItems().add("Rỗng");
   if(switch(live){case USER_CREATE,USER_EDIT,ADMIN_PASSWORD,LOGIN,REGISTER,PROFILE,CHANGE_PASSWORD,RESET_PASSWORD->true;default->false;})scenarioPicker.getItems().add("Lỗi");
   if(live==PreviewPage.RESET_PASSWORD)scenarioPicker.getItems().add("Thành công");
   scenarioPicker.setValue("Có dữ liệu");
  }finally{selecting=false;}
 }
 private void showChat(){
  try{user=new UserWorkspace();auth=null;admin=null;content=user.root();root.setCenter(content);layout();}
  catch(java.io.IOException e){throw new IllegalStateException("Cannot open demo chat",e);}
 }
 private void layout(){root.applyCss();root.layout();}
 private void click(String text){
  Button button=content.lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow(()->new IllegalStateException("Missing action: "+text));button.fire();layout();
 }
}
