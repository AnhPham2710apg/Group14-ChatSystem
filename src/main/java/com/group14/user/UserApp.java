package com.group14.user;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khởi chạy Ứng dụng Người dùng (User Client) bằng JavaFX thuần
 * Phân công: Thành viên 2 (Trần Thị Bình - Track 2)
 */
public class UserApp extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/group14/user/views/main-chat.fxml"));
        Parent root = loader.load();

        primaryStage.setTitle("Chat Application - Nhóm 14 (User Client)");
        primaryStage.setScene(new Scene(root, 960, 620));
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(520);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
