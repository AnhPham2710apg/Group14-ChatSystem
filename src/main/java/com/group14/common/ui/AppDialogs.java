package com.group14.common.ui;
import javafx.scene.control.*;
import javafx.scene.layout.Region;
import javafx.stage.Window;
public final class AppDialogs {
 private AppDialogs() {}
 public static <D extends Dialog<?>> D prepare(D dialog, Window owner) {
  DialogPane pane=dialog.getDialogPane();
  String css=AppDialogs.class.getResource("/com/group14/common/styles/components.css").toExternalForm();
  if(!pane.getStylesheets().contains(css)) pane.getStylesheets().add(css);
  if(!pane.getStyleClass().contains("app-dialog")) pane.getStyleClass().add("app-dialog");
  pane.setMinHeight(Region.USE_PREF_SIZE);
  if(dialog.getOwner()==null && owner!=null) dialog.initOwner(owner);
  dialog.setGraphic(null);
  for(ButtonType type:pane.getButtonTypes()) {
   var node=pane.lookupButton(type);
   if(node instanceof Button button) {
    if(type==ButtonType.OK) button.setText("Đồng ý");
    else if(type==ButtonType.CANCEL) button.setText("Hủy");
    else if(type==ButtonType.CLOSE) button.setText("Đóng");
   }
  }
  return dialog;
 }
}
