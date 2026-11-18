import com.group14.preview.anh.*;
import javafx.application.*;
import javafx.fxml.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.robot.Robot;
import javafx.stage.*;
import javafx.embed.swing.SwingFXUtils;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** Temporary external test: real OS input via JavaFX Robot, no application edits. */
public class NativeRobotCheck extends Application {
 private Robot robot; private int checks; private final List<Throwable> errors=new ArrayList<>();
 private void require(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);System.out.println("PASS "+text);}
 private void pulse(){Object k=new Object();var p=new javafx.animation.PauseTransition(javafx.util.Duration.millis(200));p.setOnFinished(e->Platform.exitNestedEventLoop(k,null));p.play();Platform.enterNestedEventLoop(k);}
 private void click(Node n){var b=n.localToScreen(n.getBoundsInLocal());if(b==null)throw new AssertionError("No screen geometry: "+n);robot.mouseMove((b.getMinX()+b.getMaxX())/2,(b.getMinY()+b.getMaxY())/2);robot.mouseClick(MouseButton.PRIMARY);pulse();}
 private void type(String s){for(char c:s.toCharArray()){KeyCode code=c=='/'?KeyCode.SLASH:Character.isDigit(c)?KeyCode.valueOf("DIGIT"+c):KeyCode.valueOf(String.valueOf(Character.toUpperCase(c)));robot.keyType(code);}pulse();}
 private void selectAll(){robot.keyPress(KeyCode.CONTROL);robot.keyType(KeyCode.A);robot.keyRelease(KeyCode.CONTROL);pulse();}
 private Button button(Parent p,String text){return p.lookupAll(".button").stream().filter(n->n instanceof Button b&&text.equals(b.getText())).map(Button.class::cast).findFirst().orElseThrow();}
 private void bottom(Parent p){p.lookupAll(".scroll-pane").forEach(n->{if(n instanceof ScrollPane sp)sp.setVvalue(1);});pulse();}
 private void screenshot(Parent root,String name)throws Exception {Path dir=Path.of(getParameters().getRaw().get(0));Files.createDirectories(dir);ImageIO.write(SwingFXUtils.fromFXImage(root.snapshot(null,null),null),"png",dir.resolve(name+".png").toFile());}
 public void start(Stage stage){Platform.runLater(()->{Thread thread=Thread.currentThread();var previous=thread.getUncaughtExceptionHandler();thread.setUncaughtExceptionHandler((t,e)->{errors.add(e);e.printStackTrace();});try{
  robot=new Robot();FXMLLoader f=new FXMLLoader(getClass().getResource("/com/group14/preview/anh/preview.fxml"));BorderPane root=f.load();AnhPreviewController c=f.getController();var bounds=Screen.getPrimary().getVisualBounds();stage.setScene(new Scene(root,Math.min(1200,bounds.getWidth()*.94),bounds.getHeight()*.90));stage.show();stage.toFront();stage.requestFocus();pulse();
  System.out.println("RUNTIME java="+System.getProperty("java.version")+" forcedScale="+System.getProperty("glass.win.uiScale")+" actualScale="+stage.getOutputScaleX()+","+stage.getOutputScaleY());
  c.showPage(PreviewPage.USER_CREATE,"Có dữ liệu");pulse();Parent form=c.applicationContent();bottom(form);DatePicker dob=(DatePicker)form.lookup("#dateOfBirth");TextField email=(TextField)form.lookup("#email");dob.setValue(LocalDate.of(2005,6,15));pulse();click(dob.getEditor());selectAll();type("31/02/2005");click(email);
  require(errors.isEmpty(),"invalid DOB blur has no uncaught exception");require("31/02/2005".equals(dob.getEditor().getText()),"invalid DOB editor retained");require(LocalDate.of(2005,6,15).equals(dob.getValue()),"invalid DOB model retained");require(form.lookup("#validation").isVisible(),"invalid DOB validation shown");screenshot(root,"invalid-dob");
  ((TextField)form.lookup("#username")).setText("native21");((TextField)form.lookup("#password")).setText("test-only");((TextField)form.lookup("#confirmPassword")).setText("test-only");((TextField)form.lookup("#fullName")).setText("Native test");email.setText("native21@example.test");bottom(form);click(button(form,"Tạo người dùng"));require(c.currentPage()==PreviewPage.USER_CREATE,"invalid DOB blocked by native submit");bottom(form);click(dob.getEditor());selectAll();type("16/06/2005");click(email);require(LocalDate.of(2005,6,16).equals(dob.getValue()),"corrected DOB commits on native blur");bottom(form);click(button(form,"Tạo người dùng"));require(c.currentPage()==PreviewPage.USERS,"corrected DOB native save succeeds");
  c.showPage(PreviewPage.LOGIN,"Có dữ liệu");pulse();Parent auth=c.applicationContent();TextField user=(TextField)auth.lookup("#username");PasswordField password=(PasswordField)auth.lookup("#password");click(user);type("qz21");robot.keyType(KeyCode.TAB);pulse();require(password.isFocused(),"native Tab focuses password");robot.keyPress(KeyCode.SHIFT);robot.keyType(KeyCode.TAB);robot.keyRelease(KeyCode.SHIFT);pulse();require(user.isFocused(),"native ShiftTab returns username");click(button(auth,"Xem thử trò chuyện"));require(c.currentPage()==null,"native demo click opens chat");
  Parent chat=c.applicationContent();Button plus=chat.lookupAll(".button").stream().filter(n->n instanceof Button b&&"Tạo nhóm".equals(b.getAccessibleText())).map(Button.class::cast).findFirst().orElseThrow();boolean[] modalTested={false}; var modalRunner=new javafx.animation.PauseTransition(javafx.util.Duration.millis(400)); modalRunner.setOnFinished(event->Platform.runLater(()->{try{Window modal=Window.getWindows().stream().filter(w->w.isShowing()&&w.getScene()!=null&&w.getScene().getRoot() instanceof DialogPane).findFirst().orElseThrow();if(modal instanceof Stage m)m.toFront();modal.requestFocus();pulse();DialogPane pane=(DialogPane)modal.getScene().getRoot();TextField name=(TextField)pane.lookup(".text-field");click(name);type("qz21");require("qz21".equals(name.getText()),"real typed keys reached group dialog");screenshot(pane,"dialog-before-escape");robot.keyType(KeyCode.ESCAPE);pulse();require(!modal.isShowing(),"native Escape closes group dialog");modalTested[0]=true;}catch(Throwable e){e.printStackTrace();System.exit(1);}}));modalRunner.play();click(plus);require(modalTested[0],"modal native handler completed");require(c.currentPage()==null,"Escape stays in chat");require(((ComboBox<?>)root.lookup("#galleryScenario")).isDisabled(),"chat scenario stays disabled");require(errors.isEmpty(),"no uncaught FX errors in native flow");
  screenshot(root,"after-escape");System.out.println("PASS NativeRobotCheck: "+checks+" checks; actual Robot mouse/key input, DOB focus/submit, Tab/ShiftTab, typed modal and Escape.");
 }catch(Throwable e){e.printStackTrace();System.exit(1);}finally{thread.setUncaughtExceptionHandler(previous);Platform.exit();}});}
 public static void main(String[] args){launch(args);}
}