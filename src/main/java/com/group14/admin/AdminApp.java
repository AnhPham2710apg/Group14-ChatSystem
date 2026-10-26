package com.group14.admin;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khởi chạy Ứng dụng Quản trị viên (Admin Management) bằng JavaFX thuần
 * Phân công: Thành viên 3 (Lê Văn Cường - Track 3)
 */
public class AdminApp extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/group14/admin/views/admin-dashboard.fxml"));
        Parent root = loader.load();

        primaryStage.setTitle("Hệ Thống Quản Trị Hệ Thống Chat - Nhóm 14 (Admin Dashboard)");
        primaryStage.setScene(new Scene(root, 1050, 680));
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(580);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
