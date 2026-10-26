package com.group14.admin;

import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khoi chay Ung dung Quan tri vien (Admin) bang JavaFX ket hop Theme AtlantaFX Primer
 * Nhom 14 - Lop 24KTPM2
 */
public class AdminApp extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        // Ap dung Theme Primer (GitHub modern style chuyen nghiep cho Dashboard) cua AtlantaFX
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/group14/admin/views/admin-dashboard.fxml"));
        Parent root = loader.load();

        primaryStage.setTitle("Hệ Thống Quản Trị Hệ Thống Chat - Nhóm 14 (JavaFX Primer Theme)");
        primaryStage.setScene(new Scene(root, 1120, 720));
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
