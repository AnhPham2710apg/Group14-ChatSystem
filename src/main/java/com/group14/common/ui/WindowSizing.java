package com.group14.common.ui;
import javafx.stage.Screen;
import javafx.stage.Stage;
public final class WindowSizing {
 private WindowSizing() {}
 public static void fit(Stage stage,double width,double height,double minWidth,double minHeight) {
  var bounds=Screen.getPrimary().getVisualBounds();
  stage.setWidth(Math.min(width,bounds.getWidth()*.9));
  stage.setHeight(Math.min(height,bounds.getHeight()*.88));
  stage.setMinWidth(Math.min(minWidth,stage.getWidth()));
  stage.setMinHeight(Math.min(minHeight,stage.getHeight()));
  stage.centerOnScreen();
 }
}
