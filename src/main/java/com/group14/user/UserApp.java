package com.group14.user;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Khởi chạy Ứng dụng Người dùng (User Client) bằng JavaFX thuần
 * Nhóm 14 - Lớp 24KTPM2
 */
public class UserApp extends Application {
    private com.group14.user.services.AccountClient client;
    private Stage window;
    private final com.group14.user.services.AccountClient.Connector connector;
    public UserApp() { this(com.group14.user.transport.ClientTransport::connect); }
    public UserApp(com.group14.user.services.AccountClient.Connector connector) { this.connector=connector; }
    private UserWorkspace activeWorkspace;
    private String activeUser;
    private final java.util.Map<String,String> drafts = new java.util.HashMap<>();
    @Override
    public void start(Stage stage) {
        window = stage;
        client = new com.group14.user.services.AccountClient(javafx.application.Platform::runLater, reason -> {
            if (activeWorkspace != null && activeUser != null) {
                drafts.put(activeUser, activeWorkspace.draft());
            }
            if (activeWorkspace != null) activeWorkspace.close();
            activeWorkspace = null; activeUser = null;
            showAuthentication(window);
            ((AuthWorkspace) window.getScene().getRoot()).showNotice(reason);
        }, connector);
        showAuthentication(stage);
        stage.show();
    }

    private void showAuthentication(Stage stage) {
        stage.setTitle("Chat System · Tài khoản");
        stage.setScene(new Scene(new AuthWorkspace(client, user -> showChat(stage, user)), 940, 878));
        com.group14.common.ui.WindowSizing.fit(stage,940,Double.MAX_VALUE,560,540,.94);
    }

    private void showChat(Stage stage, com.google.gson.JsonObject user) {
        try {
            UserWorkspace workspace = new UserWorkspace();
            activeWorkspace = workspace; activeUser = text(user,"userId");
            workspace.connectSocial(new com.group14.user.services.SocialClient(client), null);
            workspace.connectLlm(new com.group14.user.services.LlmClient(client));
            var composer = (javafx.scene.control.TextField)workspace.root().lookup("#messageInput");
            if (composer != null) composer.setText(drafts.getOrDefault(activeUser,""));
            workspace.setAuthenticatedProfile(new com.group14.preview.anh.AccountFormController.FormData(
                    text(user,"username"), text(user,"fullName"), text(user,"email"), text(user,"address"),
                    user.get("dob").isJsonNull() ? null : java.time.LocalDate.parse(text(user,"dob")),
                    switch(text(user,"gender")){case "MALE" -> "Nam";case "FEMALE" -> "Nữ";default -> "Khác / không cung cấp";}));
            javafx.scene.control.Label identity = new javafx.scene.control.Label("Đã đăng nhập · " + user.get("fullName").getAsString()
                    + " · Trò chuyện minh họa");
            workspace.connectProfile(new com.group14.user.services.ProfileClient(client), profile -> {
                if(activeWorkspace==workspace && Integer.toString(profile.userId()).equals(activeUser)) {
                    identity.setText("Đã đăng nhập · "+profile.fullName()+" · Trò chuyện minh họa");
                }
            });
            workspace.connectPassword(new com.group14.user.services.PasswordClient(client), () -> {
                if(activeWorkspace!=workspace)return;
                if(activeUser!=null)drafts.put(activeUser,workspace.draft());
                workspace.close();activeWorkspace=null;activeUser=null;client.reset();showAuthentication(stage);
                ((AuthWorkspace)stage.getScene().getRoot()).showNotice("Đã đổi mật khẩu. Vui lòng đăng nhập lại.");
            });
            javafx.scene.control.Button logout = new javafx.scene.control.Button("Đăng xuất");
            logout.setOnAction(e -> {
                logout.setDisable(true);
                client.logout().whenCompleteAsync((r, error) -> {
                    if (activeWorkspace != workspace) return;
                    if (activeUser != null) drafts.remove(activeUser);
                    workspace.close();
                    activeWorkspace = null; activeUser = null;
                    client.reset(); showAuthentication(stage);
                }, javafx.application.Platform::runLater);
            });
            javafx.scene.layout.HBox bar = new javafx.scene.layout.HBox(16, identity, logout);
            bar.setPadding(new javafx.geometry.Insets(12));
            // Other V1 account/social editors stay in the gallery until their real adapters land.
            javafx.scene.layout.BorderPane content = new javafx.scene.layout.BorderPane(workspace.root());
            content.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
            content.setTop(bar);
            stage.setScene(new Scene(content,1120,809));
            stage.setTitle("Chat System · " + user.get("username").getAsString());
            com.group14.common.ui.WindowSizing.fit(stage,1120,Double.MAX_VALUE,960,600,.94);
        } catch (java.io.IOException ex) { throw new IllegalStateException("Cannot open chat",ex); }
    }

    @Override public void stop() { if (activeWorkspace != null) activeWorkspace.close(); if (client != null) client.close(); }
    private static String text(com.google.gson.JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    public static void main(String[] args) {
        launch(args);
    }
}
