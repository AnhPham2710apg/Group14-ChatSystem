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
        Parent root = new AuthWorkspace(() -> {
            try {
                primaryStage.setScene(new Scene(new UserWorkspace().root(),1120,700));
                primaryStage.setTitle("Chat System · Trò chuyện minh họa");
                com.group14.common.ui.WindowSizing.fit(primaryStage,1120,700,960,600);
            } catch (java.io.IOException ex) { throw new IllegalStateException("Cannot open chat",ex); }
        });

        primaryStage.setTitle("Chat System · Tài khoản");
        primaryStage.setScene(new Scene(root, 940, 760));
        com.group14.common.ui.WindowSizing.fit(primaryStage,940,760,560,540);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
