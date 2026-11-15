package com.group14.user;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khởi chạy Ứng dụng Người dùng (User Client) bằng JavaFX thuần
 * Nhóm 14 - Lớp 24KTPM2
 */
public class UserApp extends Application {
    @Override
    public void start(Stage stage) {
        showAuthentication(stage);
        stage.show();
    }

    private void showAuthentication(Stage stage) {
        stage.setTitle("Chat System · Tài khoản");
        stage.setScene(new Scene(new AuthWorkspace(() -> showChat(stage)), 940, 878));
        com.group14.common.ui.WindowSizing.fit(stage,940,Double.MAX_VALUE,560,540,.94);
    }

    private void showChat(Stage stage) {
        try {
            UserWorkspace workspace = new UserWorkspace(() -> showAuthentication(stage));
            stage.setScene(new Scene(workspace.root(),1120,809));
            stage.setTitle("Chat System · Trò chuyện minh họa");
            com.group14.common.ui.WindowSizing.fit(stage,1120,Double.MAX_VALUE,960,600,.94);
        } catch (java.io.IOException ex) { throw new IllegalStateException("Cannot open chat",ex); }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
