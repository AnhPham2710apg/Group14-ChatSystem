package com.group14.common.ui;
import javafx.stage.Screen;
import javafx.stage.Stage;
public final class WindowSizing {
 private WindowSizing() {}
 public static void fit(Stage stage,double width,double height,double minWidth,double minHeight) {
  fit(stage,width,height,minWidth,minHeight,.88);
 }
 public static void fit(Stage stage,double width,double height,double minWidth,double minHeight,double heightFraction) {
  var bounds=Screen.getPrimary().getVisualBounds();
  stage.setWidth(Math.min(width,bounds.getWidth()*.9));
  stage.setHeight(Math.min(height,bounds.getHeight()*heightFraction));
  stage.setMinWidth(Math.min(minWidth,stage.getWidth()));
  stage.setMinHeight(Math.min(minHeight,stage.getHeight()));
  stage.centerOnScreen();
 }
}
