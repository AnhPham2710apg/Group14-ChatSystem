import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.stage.*;
/** Regression for #63: only plain Tab takes the suggestion; member rows toggle on primary click and take focus; arrows keep ticks, Space toggles; group dialog opens on name and shows all members. */
public class ComposerInputCheck extends Application {
 private int checks;
 private void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
 private void pulse(){
  Object key=new Object();var delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(180));
  delay.setOnFinished(e->Platform.exitNestedEventLoop(key,null));delay.play();Platform.enterNestedEventLoop(key);
 }
 private KeyEvent key(KeyCode code){return new KeyEvent(KeyEvent.KEY_PRESSED,"","",code,false,false,false,false);}
 private KeyEvent tab(boolean shift,boolean ctrl){return new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.TAB,shift,ctrl,false,false);}
 private MouseEvent press(MouseButton button){
  return new MouseEvent(MouseEvent.MOUSE_PRESSED,5,5,5,5,button,1,false,false,false,false,
   button==MouseButton.PRIMARY,false,button==MouseButton.SECONDARY,false,button==MouseButton.SECONDARY,true,null);
 }
 public void start(Stage stage)throws Exception{try{
  var loader=new javafx.fxml.FXMLLoader(getClass().getResource("/com/group14/user/views/main-chat.fxml"));
  Parent root=loader.load();var cc=loader.getController();stage.setScene(new Scene(root,1120,700));stage.show();pulse();
  var input=(TextField)root.lookup("#messageInput");input.requestFocus();input.setText("Chào");input.positionCaret(4);pulse();
  var field=cc.getClass().getDeclaredField("suggestion");field.setAccessible(true);
  check(!((String)field.get(cc)).isEmpty(),"no suggestion for 'Chào'");
  input.fireEvent(tab(true,false));pulse();check("Chào".equals(input.getText()),"Shift+Tab changed draft: "+input.getText());check(!input.isFocused(),"Shift+Tab kept focus");
  input.requestFocus();input.positionCaret(4);pulse();input.fireEvent(tab(false,true));pulse();check("Chào".equals(input.getText()),"Ctrl+Tab changed draft: "+input.getText());
  input.requestFocus();input.positionCaret(4);pulse();check(!((String)field.get(cc)).isEmpty(),"suggestion gone before Tab");input.fireEvent(tab(false,false));pulse();
  check(input.getText().length()>4,"plain Tab did not take suggestion");check(input.isFocused(),"plain Tab moved focus");

  var open=cc.getClass().getDeclaredMethod("handleCreateGroup");open.setAccessible(true);
  Platform.runLater(()->{try{
   DialogPane pane=null;for(var w:Window.getWindows())if(w.isShowing()&&w.getScene().getRoot() instanceof DialogPane p){pane=p;break;}
   if(pane==null)throw new AssertionError("group dialog missing");pane.applyCss();pane.layout();
   var name=(TextField)pane.lookup(".text-field");check(name.isFocused(),"group dialog did not open on name field: "+pane.getScene().getFocusOwner());name.setText("Đồ án");pulse();
   var members=(ListView<?>)pane.lookup(".list-view");
   check(members.getHeight()>=members.getItems().size()*members.getFixedCellSize(),"member list needs scrolling: "+members.getHeight());
   var cells=members.lookupAll(".list-cell").stream().map(n->(ListCell<?>)n).filter(c->!c.isEmpty()).sorted(java.util.Comparator.comparingInt(ListCell::getIndex)).toList();
   cells.get(1).fireEvent(press(MouseButton.SECONDARY));pulse();
   check(members.getSelectionModel().isEmpty(),"right-click changed ticks");check(name.isFocused(),"right-click moved focus");
   cells.get(0).fireEvent(press(MouseButton.PRIMARY));cells.get(1).fireEvent(press(MouseButton.PRIMARY));pulse();
   check(members.getSelectionModel().getSelectedIndices().size()==2,"click did not tick two members");
   check(members.isFocused(),"click left focus in name field");check(members.getFocusModel().getFocusedIndex()==1,"focus not on clicked row");
   cells.get(0).fireEvent(press(MouseButton.PRIMARY));pulse();
   check(members.getSelectionModel().getSelectedIndices().equals(java.util.List.of(1)),"second click did not untick");check(members.getFocusModel().getFocusedIndex()==0,"untick click moved focus off row");
   members.fireEvent(key(KeyCode.DOWN));pulse();
   check(members.getSelectionModel().getSelectedIndices().equals(java.util.List.of(1)),"arrow key dropped ticks");check(members.getFocusModel().getFocusedIndex()==1,"arrow did not move focus");
   var ring=cells.get(1).getBorder();check(ring!=null&&!ring.getStrokes().isEmpty()&&cells.get(0).getBorder()==null,"focused row has no visible ring");
   members.fireEvent(key(KeyCode.SPACE));pulse();check(members.getSelectionModel().isEmpty(),"Space did not untick focused row");
   members.fireEvent(key(KeyCode.SPACE));pulse();check(members.getSelectionModel().getSelectedIndices().equals(java.util.List.of(1)),"Space did not tick focused row");
   pane.getScene().getWindow().hide();
  }catch(Throwable t){t.printStackTrace();System.exit(1);}});
  open.invoke(cc);
  System.out.println("ComposerInputCheck PASS "+checks);Platform.exit();
 }catch(Throwable t){t.printStackTrace();System.exit(1);}}
 public static void main(String[] args){launch(args);}
}
