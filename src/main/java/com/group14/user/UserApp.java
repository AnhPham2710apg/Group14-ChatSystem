package com.group14.user;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khởi chạy Ứng dụng Người dùng (User Client) bằng JavaFX thuần
 * Nhóm 14 - Lớp 24KTPM2
 */
public class UserApp extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        Parent root = new UserWorkspace().root();

        primaryStage.setTitle("Chat Application - Nhóm 14 (User Client)");
        primaryStage.setScene(new Scene(root, 1120, 700));
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(600);
        com.group14.common.ui.WindowSizing.fit(primaryStage,1120,700,960,600);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
