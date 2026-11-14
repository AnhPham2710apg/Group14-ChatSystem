package com.group14.user;
import com.group14.preview.anh.*;
import com.group14.user.controllers.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
/** V1 navigation preserves the loaded chat tree, composer and social mock state. */
public final class UserWorkspace {
 private final BorderPane root;
 private final Node chat, details, sidebar;
 private final Parent social;
 private final MainChatController controller;
 public UserWorkspace() throws java.io.IOException {
  FXMLLoader loader=new FXMLLoader(getClass().getResource("/com/group14/user/views/main-chat.fxml"));
  root=loader.load();controller=loader.getController();chat=root.getCenter();details=root.getRight();
  sidebar=root.lookup("#conversationSidebar");
  FXMLLoader friends=new FXMLLoader(getClass().getResource("/com/group14/user/views/social-view.fxml"));social=friends.load();
  SocialPreviewController sc=friends.getController();
  sc.setNavigation((id,name)->{showChat();controller.openPreviewPerson(id,name);},(id,name)->{showChat();controller.createPreviewGroup(id,name);});
  controller.setNavigation(()->showContent(social,"Bạn bè"),()->showAccount(PreviewPage.PROFILE),this::showChat);
  javafx.beans.value.ChangeListener<Number> viewportResize=(o,old,width)->{
   if(root.getCenter()==chat)controller.fitPreviewWidth(width.doubleValue());
  };
  root.sceneProperty().addListener((o,old,scene)->{
   if(old!=null)old.widthProperty().removeListener(viewportResize);
   if(scene!=null){scene.widthProperty().addListener(viewportResize);controller.fitPreviewWidth(scene.getWidth());}
  });
 }
 public Parent root(){return root;}
 private void showContent(Node page,String title){
  sidebar.setVisible(false);sidebar.setManaged(false);root.setRight(null);
  setRailActive(page==social ? "Bạn bè" : "");
  Button back=new Button("← Quay lại trò chuyện");back.setOnAction(e->showChat());
  back.setAccessibleText("Quay lại trò chuyện từ " + title);
  HBox bar=new HBox(16,back);bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);bar.getStyleClass().add("workspace-toolbar");
  BorderPane wrapper=new BorderPane(page);wrapper.setTop(bar);root.setCenter(wrapper);
 }
 private void setRailActive(String destination){
  root.lookupAll(".rail-button").forEach(node->{node.getStyleClass().remove("rail-active");if(destination.equals(node.getAccessibleText()))node.getStyleClass().add("rail-active");});
 }
 public void showChat(){setRailActive("Tin nhắn");sidebar.setVisible(true);sidebar.setManaged(true);root.setCenter(chat);root.setRight(details);controller.fitPreviewWidth(root.getScene()==null ? 0 : root.getScene().getWidth());}
 private void showAccount(PreviewPage page){
  try{
   Label feedback=new Label("Thông tin tài khoản mẫu · Chưa kết nối máy chủ");feedback.setWrapText(true);
   Parent form=AccountFormController.load(page,"Có dữ liệu",feedback::setText,this::showAccount,()->feedback.setText("Đã ghi nhận thao tác minh họa. Chưa lưu dữ liệu."));
   form.getStyleClass().add("panel");
   if(page==PreviewPage.PROFILE) {
    ((TextField)form.lookup("#username")).setText("nguyentienminh");
    ((TextField)form.lookup("#fullName")).setText("Nguyễn Tiến Minh");
    ((TextField)form.lookup("#email")).setText("minh@example.test");
   }
   VBox body=new VBox(16,form,feedback);body.getStyleClass().add("account-workspace");
   body.getStylesheets().add(getClass().getResource("/com/group14/preview/anh/preview.css").toExternalForm());
   ScrollPane scroll=new ScrollPane(body);scroll.setFitToWidth(true);showContent(scroll,page.title());
  }catch(java.io.IOException e){throw new IllegalStateException("Could not load account view",e);}
 }
}
