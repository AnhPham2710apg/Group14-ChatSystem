import com.group14.user.controllers.SpamReportDialogController;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
/** Dispatch-level check of fixed reason choices and required OTHER detail; no report is sent. */
public class SpamReasonCheck extends Application {
 private int checks;
 private void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 public void start(Stage owner){try{
  owner.setScene(new Scene(new javafx.scene.layout.StackPane(),600,400));owner.show();
  Platform.runLater(()->{try{
   DialogPane pane=Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot())
    .filter(r->r instanceof DialogPane).map(r->(DialogPane)r).findFirst().orElseThrow();
   @SuppressWarnings("unchecked") ComboBox<SpamReportDialogController.ReportReason> choice=(ComboBox<SpamReportDialogController.ReportReason>)pane.lookup("#reasonChoice");
   TextArea detail=(TextArea)pane.lookup("#reasonField");
   Button send=(Button)pane.lookupButton(pane.getButtonTypes().stream().filter(t->t.getText().equals("Gửi báo cáo")).findFirst().orElseThrow());
   check(choice.getItems().size()==4,"fixed reason list missing");check(!send.isDisabled(),"SPAM incorrectly requires detail");
   choice.setValue(SpamReportDialogController.ReportReason.OTHER);check(send.isDisabled(),"OTHER without detail enabled");
   detail.setText("   ");check(send.isDisabled(),"whitespace detail accepted");
   detail.setText("Lý do kiểm tra");check(!send.isDisabled(),"OTHER detail not accepted");
   choice.setValue(SpamReportDialogController.ReportReason.SCAM);detail.clear();check(!send.isDisabled(),"SCAM incorrectly requires detail");
   ((Button)pane.lookupButton(ButtonType.CANCEL)).fire();
  }catch(Throwable t){t.printStackTrace();System.exit(1);}});
  SpamReportDialogController.showPreview(owner,"Tài khoản minh họa");
  check(Window.getWindows().stream().noneMatch(w->w.isShowing()&&w.getScene().getRoot() instanceof DialogPane),"cancel left a dialog open");
  System.out.println("PASS SpamReasonCheck: "+checks+" checks");Platform.exit();
 }catch(Throwable t){t.printStackTrace();System.exit(1);}}
 public static void main(String[] args){launch(args);}
}
