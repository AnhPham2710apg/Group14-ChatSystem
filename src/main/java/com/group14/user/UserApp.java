package com.group14.user;

import atlantafx.base.theme.CupertinoLight;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khoi chay Ung dung Nguoi dung (User Client) bang JavaFX ket hop Theme AtlantaFX Cupertino
 * Nhom 14 - Lop 24KTPM2
 */
public class UserApp extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        // Ap dung Theme Cupertino (Apple macOS style) cua AtlantaFX - 100% JavaFX chuan
        Application.setUserAgentStylesheet(new CupertinoLight().getUserAgentStylesheet());

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/group14/user/views/main-chat.fxml"));
        Parent root = loader.load();

        primaryStage.setTitle("Chat Application - Nhóm 14 (JavaFX Cupertino Theme)");
        primaryStage.setScene(new Scene(root, 1020, 660));
        primaryStage.setMinWidth(880);
        primaryStage.setMinHeight(560);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
