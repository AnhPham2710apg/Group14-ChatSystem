package com.group14.user;
import com.group14.preview.anh.*;
import com.group14.user.controllers.*;
import com.group14.user.services.ChatClient;
import java.util.prefs.Preferences;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
/** Shared navigation: standalone gallery keeps previews, authenticated UserApp installs live chat. */
public final class UserWorkspace {
 private final BorderPane root;
 private final Node chat, details, sidebar;
 private final Parent social;
 private final MainChatController controller;
 private final Runnable logout;
 private com.group14.user.services.SocialClient socialClient;
 private SocialPane liveSocial;
 private LlmComposer llmComposer;
 private ChatClient chatClient;
 private int chatActor;
 private Preferences aiSettings;
 private LiveDirectPane liveDirect;
 private LiveGroupPane liveGroups;
 private com.group14.user.services.AccountClient groupAccount;
 private int groupActor;
 private java.util.function.Consumer<com.group14.user.services.SocialClient.Person> openLiveChat;
 private boolean authenticatedProfile;
 private com.group14.user.services.ProfileClient profileClient;
 private com.group14.user.services.PasswordClient passwordClient;
 private Runnable passwordChanged=()->{};
 private java.util.function.Consumer<com.group14.user.services.ProfileClient.Profile> profileChanged=ignored -> {};
 private PreviewPage currentAccountPage;
 public PreviewPage currentAccountPage(){return currentAccountPage;}
 private AccountFormController.FormData account = new AccountFormController.FormData("minh.nguyen","Nguyễn Tiến Minh","minh@example.test","TP. Hồ Chí Minh",java.time.LocalDate.of(2005,6,15),"Khác / không cung cấp");
 public UserWorkspace() throws java.io.IOException { this(null); }
 public UserWorkspace(Runnable logout) throws java.io.IOException {
  this.logout=logout;
  FXMLLoader loader=new FXMLLoader(getClass().getResource("/com/group14/user/views/main-chat.fxml"));
  root=loader.load();controller=loader.getController();chat=root.getCenter();details=root.getRight();
  sidebar=root.lookup("#conversationSidebar");
  FXMLLoader friends=new FXMLLoader(getClass().getResource("/com/group14/user/views/social-view.fxml"));social=friends.load();
  SocialPreviewController sc=friends.getController();
  sc.setNavigation((id,name)->{showChat();controller.openPreviewPerson(id,name);},(id,name)->{showChat();controller.createPreviewGroup(id,name);});
  controller.setNavigation(this::showSocial,()->showAccount(PreviewPage.PROFILE),this::showChat);
  root.widthProperty().addListener((o,old,width)->{
   if(root.getCenter()==chat)controller.fitPreviewWidth(width.doubleValue());
  });
 }
 public void setAuthenticatedProfile(AccountFormController.FormData profile){account=profile;authenticatedProfile=true;updateIdentity(profile.fullName());}
 public void updateIdentity(String fullName){
  if(root.lookup(".rail-avatar") instanceof Button avatar){
   String name=fullName==null?"":fullName.strip();String[] words=name.isEmpty()?new String[0]:name.split("\\s+");
   String initials=words.length==0?"?":new String(Character.toChars(words[0].codePointAt(0)));
   if(words.length>1)initials+=new String(Character.toChars(words[words.length-1].codePointAt(0)));
   avatar.setText(initials.toUpperCase(java.util.Locale.ROOT));avatar.setAccessibleText(name+" · Đang trực tuyến");avatar.setTooltip(new Tooltip(name+" · Đang trực tuyến"));
  }
 }
 public void connectProfile(com.group14.user.services.ProfileClient client,java.util.function.Consumer<com.group14.user.services.ProfileClient.Profile> changed){profileClient=client;profileChanged=changed;}
 public void connectPassword(com.group14.user.services.PasswordClient client,Runnable changed){passwordClient=client;passwordChanged=changed;}
 public void connectSocial(com.group14.user.services.SocialClient client,java.util.function.Consumer<com.group14.user.services.SocialClient.Person> openChat){socialClient=client;openLiveChat=openChat;}
 public void connectDirect(ChatClient client,int actor,LiveDirectPane.Drafts drafts){
  if(llmComposer!=null){llmComposer.close();llmComposer=null;}
  if(liveDirect!=null)liveDirect.close();
  chatClient=client;chatActor=actor;
  aiSettings=Preferences.userNodeForPackage(SettingsPane.class).node("ai/"+actor);
  liveDirect=new LiveDirectPane(client,actor,this::setLiveConversation,drafts);showChat();
 }
 public void connectGroups(com.group14.user.services.AccountClient account,int actor){groupAccount=account;groupActor=actor;if(liveDirect!=null){liveDirect.connectGroups(new com.group14.user.services.GroupClient(account));liveDirect.setGroupNavigation(this::showGroups);}}
 public void connectSpam(com.group14.user.services.SpamClient spam){if(liveDirect!=null)liveDirect.connectSpam(spam);}
 public void showGroups(){if(groupAccount==null)return;closeGroups();currentAccountPage=null;liveGroups=new LiveGroupPane(groupAccount,groupActor);showContent(liveGroups,"Nhóm");}
 public void createGroup(com.group14.user.services.SocialClient.Person person){
  if(groupAccount==null||person==null||person.userId()<=0||person.userId()==groupActor)return;
  showGroups();var selected=liveGroups;
  javafx.application.Platform.runLater(()->{if(liveGroups==selected&&root.getScene()!=null)selected.openCreate(person);});
 }
 private void closeGroups(){if(liveGroups!=null){liveGroups.close();liveGroups=null;}}
 public void openDirect(com.group14.user.services.SocialClient.Person person){if(liveDirect!=null){showChat();liveDirect.open(person.userId(),person.fullName());}}
 public LiveDirectPane.Drafts chatDrafts(){return liveDirect==null?LiveDirectPane.Drafts.empty():liveDirect.snapshot();}
 public void showSocial(){
  currentAccountPage=null;
  if(socialClient==null){showContent(social,"Bạn bè");return;}
  closeSocial();
  liveSocial=new SocialPane(socialClient,openLiveChat,groupAccount==null?null:this::createGroup);
  showContent(liveSocial,"Bạn bè");
 }
 private void closeSocial(){if(liveSocial!=null){liveSocial.close();liveSocial=null;}}
 public void connectLlm(com.group14.user.services.LlmClient client){
  if(liveDirect==null)return;
  if(llmComposer!=null)llmComposer.close();
  llmComposer=new LlmComposer(client,chatClient,chatActor,liveDirect.input(),aiSettings);
  liveDirect.setAssistant(llmComposer);
  if(root.getCenter()==liveDirect)liveDirect.activate(true);
 }
 private void setLiveConversation(long conversationId,boolean encrypted){if(llmComposer!=null)llmComposer.conversation(conversationId,encrypted);}
 public void close(){closeSocial();closeGroups();if(liveDirect!=null)liveDirect.close();if(llmComposer!=null)llmComposer.close();}
 public void installSessionActions(Button groups,Button logout){
  if(root.lookup(".nav-rail") instanceof VBox rail){
   var settings=new Button("Cài đặt");settings.setId("openSettings");
   settings.setOnAction(e->{if(aiSettings!=null){currentAccountPage=null;showContent(new SettingsPane(aiSettings),"Cài đặt");}});
   String[] paths={"M4 5h16v14H4z M8 9h8 M8 13h8", "M9 3h6l.8 2.8 2.6-.6 2.4 4.2-1.9 2.1 1.9 2.1-2.4 4.2-2.6-.6L15 20H9l-.8-2.8-2.6.6-2.4-4.2 1.9-2.1-1.9-2.1 2.4-4.2 2.6.6z M14 11.5a2 2 0 1 1-4 0 2 2 0 1 1 4 0z", "M9 4H4v16h5 M13 8l4 4-4 4 M8 12h13"};
   Button[] actions={groups,settings,logout};
   for(int i=0;i<actions.length;i++){var button=actions[i];var icon=new javafx.scene.shape.SVGPath();icon.setContent(paths[i]);icon.getStyleClass().add("rail-icon");button.setGraphic(icon);button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);button.setAccessibleText(button.getText());button.setTooltip(new Tooltip(button.getText()));button.getStyleClass().add("rail-button");}
   groups.setOnAction(e->showGroups());rail.getChildren().add(4,groups);rail.getChildren().addAll(rail.getChildren().size()-1,java.util.List.of(settings,logout));
  }
 }
 public Parent root(){return root;}
 public String draft(){var input=liveDirect==null?(TextField)chat.lookup("#messageInput"):liveDirect.input();return input==null?"":input.getText();}
 private void showContent(Node page,String title){
  if(page!=liveGroups)closeGroups();
  if(liveDirect!=null)liveDirect.activate(false);
  if(page!=liveSocial)closeSocial();
  sidebar.setVisible(false);sidebar.setManaged(false);root.setRight(null);
  setRailActive(title);
  Button back=new Button("← Quay lại trò chuyện");back.setOnAction(e->showChat());
  back.setAccessibleText("Quay lại trò chuyện từ " + title);
  HBox bar=new HBox(16,back);bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);bar.getStyleClass().add("workspace-toolbar");
  if(logout!=null){
   Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
   Button signOut=new Button("Đăng xuất");signOut.setAccessibleText("Kết thúc phiên minh họa và về đăng nhập");
   signOut.setOnAction(e->logout.run());bar.getChildren().addAll(gap,signOut);
  }
  BorderPane wrapper=new BorderPane(page);wrapper.setTop(bar);root.setCenter(wrapper);
 }
 private void setRailActive(String destination){
  root.lookupAll(".rail-button").forEach(node->{node.getStyleClass().remove("rail-active");if(destination.equals(node.getAccessibleText()))node.getStyleClass().add("rail-active");});
 }
 public void showChat(){closeSocial();closeGroups();currentAccountPage=null;setRailActive("Tin nhắn");sidebar.setVisible(liveDirect==null);sidebar.setManaged(liveDirect==null);root.setCenter(liveDirect==null?chat:liveDirect);root.setRight(liveDirect==null?details:null);if(liveDirect!=null)liveDirect.activate(true);else controller.fitPreviewWidth(root.getWidth());}
 /** Opens the shared account view from navigation or the design gallery. */
 public void showAccount(PreviewPage page){
  if(page!=PreviewPage.PROFILE && page!=PreviewPage.CHANGE_PASSWORD) throw new IllegalArgumentException("Not a user account page");
  currentAccountPage=page;
  if(profileClient!=null && page==PreviewPage.PROFILE){
   var live=new ProfilePane(profileClient,this::showChat,profileChanged,passwordClient==null?null:()->showAccount(PreviewPage.CHANGE_PASSWORD));
   ScrollPane scroll=new ScrollPane(live);scroll.setFitToWidth(true);showContent(scroll,page.title());return;
  }
  if(passwordClient!=null && page==PreviewPage.CHANGE_PASSWORD){
   var live=new PasswordPane(passwordClient,()->showAccount(PreviewPage.PROFILE),passwordChanged);
   ScrollPane scroll=new ScrollPane(live);scroll.setFitToWidth(true);showContent(scroll,page.title());return;
  }
  try{
   Label feedback=new Label("Dữ liệu tài khoản minh họa");feedback.setWrapText(true);
   Parent[] holder=new Parent[1];
   Parent form=AccountFormController.loadApplication(page,feedback::setText,this::showAccount,()->{
    if(page==PreviewPage.PROFILE){
     account=new AccountFormController.FormData(account.username(),((TextField)holder[0].lookup("#fullName")).getText().trim(),((TextField)holder[0].lookup("#email")).getText().trim(),
         ((TextField)holder[0].lookup("#address")).getText().trim(),((DatePicker)holder[0].lookup("#dateOfBirth")).getValue(),String.valueOf(((ComboBox<?>)holder[0].lookup("#gender")).getValue()));
     feedback.setText("Đã lưu thông tin trong phiên minh họa.");
    }else feedback.setText("Đã xem trước thao tác đổi mật khẩu. Mật khẩu thật không thay đổi.");
   },()->{if(page==PreviewPage.CHANGE_PASSWORD)showAccount(PreviewPage.PROFILE);else showChat();},account);
   holder[0]=form;
   if(authenticatedProfile){form.setDisable(true);feedback.setText("Thông tin tài khoản đã đăng nhập. Chức năng cập nhật hồ sơ sẽ được bổ sung trong V2.");}
   form.getStyleClass().add("panel");
   VBox body=new VBox(16,form,feedback);body.getStyleClass().add("account-workspace");
   body.getStylesheets().add(getClass().getResource("/com/group14/preview/anh/preview.css").toExternalForm());
   ScrollPane scroll=new ScrollPane(body);scroll.setFitToWidth(true);showContent(scroll,page.title());
  }catch(java.io.IOException e){throw new IllegalStateException("Could not load account view",e);}
 }
}
