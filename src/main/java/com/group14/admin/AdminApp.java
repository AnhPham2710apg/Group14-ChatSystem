package com.group14.admin;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khởi chạy Ứng dụng Quản trị viên (Admin Management) bằng JavaFX thuần
 * Nhóm 14 - Lớp 24KTPM2
 */
public class AdminApp extends Application {
    private LiveAdminWorkspace live;
    @Override
    public void start(Stage primaryStage) throws Exception {
        Parent root;
        if (getParameters().getRaw().contains("--preview")) root = new AdminWorkspace();
        else { live = new LiveAdminWorkspace(); root = live; }

        primaryStage.setTitle("Hệ Thống Quản Trị Hệ Thống Chat - Nhóm 14 (Admin Dashboard)");
        primaryStage.setScene(new Scene(root, 1050, 680));
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(580);
        com.group14.common.ui.WindowSizing.fit(primaryStage,1050,680,900,580);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
    @Override public void stop() { if (live != null) live.close(); }
}
