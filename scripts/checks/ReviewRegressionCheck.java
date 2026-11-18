import com.group14.preview.anh.*;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.time.LocalDate;
import java.util.*;

/** Regression checks for Khoa/Minh review: embedded width, filtering draft, DatePicker focus commit. */
public class ReviewRegressionCheck extends Application {
 private int checks;
 private void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 private void pulse(){Object key=new Object();var wait=new javafx.animation.PauseTransition(javafx.util.Duration.millis(140));wait.setOnFinished(e->Platform.exitNestedEventLoop(key,null));wait.play();Platform.enterNestedEventLoop(key);}
 private Button button(Parent root,String text){return root.lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow();}
 @Override public void start(Stage stage){Platform.runLater(()->{var errors=new ArrayList<Throwable>();Thread thread=Thread.currentThread();var old=thread.getUncaughtExceptionHandler();thread.setUncaughtExceptionHandler((t,e)->errors.add(e));try{
  var loader=new javafx.fxml.FXMLLoader(getClass().getResource("/com/group14/preview/anh/preview.fxml"));BorderPane gallery=loader.load();AnhPreviewController c=loader.getController();stage.setScene(new Scene(gallery,1050,800));stage.show();pulse();
  c.showPage(PreviewPage.LOGIN,"Có dữ liệu");pulse();button(c.applicationContent(),"Xem thử trò chuyện").fire();pulse();
  BorderPane chat=(BorderPane)c.applicationContent();check(gallery.getScene().getWidth()>=1040 && chat.getWidth()<1040,"test must embed compact root in wide Scene");
  check(!chat.getRight().isManaged(),"gallery chat detail did not collapse at actual width");
  ((ToggleButton)chat.lookup("#detailsToggle")).fire();pulse();check(chat.getRight().isManaged(),"compact details cannot reopen");
  stage.setWidth(stage.getWidth()+10);pulse();check(chat.getRight().isManaged(),"small compact resize collapsed manual selection");
  ((ToggleButton)chat.lookup("#detailsToggle")).fire();pulse();
  var conversations=(ListView<String>)chat.lookup("#conversationListView");var search=(TextField)chat.lookup("#searchField");var input=(TextField)chat.lookup("#messageInput");
  String target=conversations.getItems().stream().filter(x->x.contains("14")).findFirst().orElseThrow();conversations.getSelectionModel().select(target);input.setText("Giữ bản nháp");input.positionCaret(3);
  for(String term:new String[]{"14","N",""}){search.setText(term);pulse();check(target.equals(conversations.getSelectionModel().getSelectedItem()),"filter changed target");check("Giữ bản nháp".equals(input.getText()),"filter lost same-conversation draft");check(input.getCaretPosition()==3,"filter changed draft caret");}
  String other=conversations.getItems().stream().filter(x->!x.equals(target)).findFirst().orElseThrow();conversations.getSelectionModel().select(other);check(input.getText().isEmpty(),"changing actual conversation should reset composer");
  c.showPage(PreviewPage.USER_CREATE,"Có dữ liệu");pulse();DatePicker dob=(DatePicker)c.applicationContent().lookup("#dateOfBirth");TextField email=(TextField)c.applicationContent().lookup("#email");
  dob.setValue(LocalDate.of(2005,6,15));dob.getEditor().requestFocus();pulse();dob.getEditor().setText("31/02/2005");email.requestFocus();pulse();
  check(errors.isEmpty(),"DatePicker focus commit threw: "+errors);check("31/02/2005".equals(dob.getEditor().getText()),"invalid date editor text was overwritten");check(LocalDate.of(2005,6,15).equals(dob.getValue()),"invalid date replaced last valid model");check(c.applicationContent().lookup("#validation").isVisible(),"invalid date did not show validation");
  ((TextField)c.applicationContent().lookup("#username")).setText("datecheck");((TextField)c.applicationContent().lookup("#password")).setText("pw");((TextField)c.applicationContent().lookup("#confirmPassword")).setText("pw");((TextField)c.applicationContent().lookup("#fullName")).setText("Kiểm ngày");email.setText("date@example.test");button(c.applicationContent(),"Tạo người dùng").fire();pulse();check(c.currentPage()==PreviewPage.USER_CREATE,"invalid date submitted after focus commit");
  dob.getEditor().requestFocus();pulse();dob.getEditor().setText("16/06/2005");email.requestFocus();pulse();check(LocalDate.of(2005,6,16).equals(dob.getValue()),"corrected date did not commit");button(c.applicationContent(),"Tạo người dùng").fire();pulse();check(c.currentPage()==PreviewPage.USERS,"corrected date cannot submit");check(errors.isEmpty(),"uncaught FX exception: "+errors);
  System.out.println("PASS ReviewRegressionCheck: "+checks+" checks; embedded width/manual detail toggle, draft filtering/caret, invalid DOB focus commit and recovery.");
 }catch(Throwable e){e.printStackTrace();System.exit(1);}finally{thread.setUncaughtExceptionHandler(old);Platform.exit();}});}
 public static void main(String[] args){launch(args);}
}
