package com.group14.preview.anh;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

/** Local prototype only: no DB, socket, authentication or email integration. */
public final class AnhPreviewApp extends Application {
    @Override public void start(Stage stage) throws Exception {
        var loader = new FXMLLoader(getClass().getResource("/com/group14/preview/anh/preview.fxml"));
        var bounds = Screen.getPrimary().getVisualBounds();
        double width = Math.min(1200, bounds.getWidth() * 0.94);
        double height = bounds.getHeight() * 0.94;
        stage.setScene(new Scene(loader.load(), width, height));
        stage.setTitle("Nhóm 14 · Gallery giao diện V1 của Anh");
        stage.setMinWidth(Math.min(860, width));
        stage.setMinHeight(Math.min(540, height));
        stage.show();
        stage.centerOnScreen();
    }
    public static void main(String[] args) { launch(args); }
}
