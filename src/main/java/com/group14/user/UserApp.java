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
    private javafx.scene.control.Dialog<Void> liveDialog;
    private final java.util.UUID launchId = java.util.UUID.randomUUID();
    private final java.util.Set<String> recordedLaunches = new java.util.HashSet<>();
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
            closeLiveView();
            if (activeWorkspace != null && activeUser != null) {
                drafts.put(activeUser, activeWorkspace.draft());
            }
            activeWorkspace = null; activeUser = null;
            showAuthentication(window);
            ((AuthWorkspace) window.getScene().getRoot()).showNotice(reason);
        }, connector);
        showAuthentication(stage);
        stage.show();
        // Establish the launch connection before credentials are entered, when the server is available.
        client.request("SYSTEM.PING", new com.google.gson.JsonObject()).exceptionally(error -> null);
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
            var composer = (javafx.scene.control.TextField)workspace.root().lookup("#messageInput");
            if (composer != null) composer.setText(drafts.getOrDefault(activeUser,""));
            workspace.setAuthenticatedProfile(new com.group14.preview.anh.AccountFormController.FormData(
                    text(user,"username"), text(user,"fullName"), text(user,"email"), text(user,"address"),
                    user.get("dob").isJsonNull() ? null : java.time.LocalDate.parse(text(user,"dob")),
                    switch(text(user,"gender")){case "MALE" -> "Nam";case "FEMALE" -> "Nữ";default -> "Khác / không cung cấp";}));
            javafx.scene.control.Label identity = new javafx.scene.control.Label("Đã đăng nhập · " + user.get("fullName").getAsString()
                    + " · Trò chuyện minh họa");
            javafx.scene.control.Button logout = new javafx.scene.control.Button("Đăng xuất");
            logout.setOnAction(e -> {
                logout.setDisable(true);
                client.logout().whenCompleteAsync((r, error) -> {
                    closeLiveView();
                    if (activeUser != null) drafts.remove(activeUser);
                    activeWorkspace = null; activeUser = null;
                    client.reset(); showAuthentication(stage);
                }, javafx.application.Platform::runLater);
            });
            int actorId = user.get("userId").getAsInt();
            var groups = new javafx.scene.control.Button("Nhóm chat");
            groups.setOnAction(event -> {
                try (var pane = new LiveGroupPane(client, actorId)) {
                    showLiveView("Nhóm chat", pane);
                }
            });
            var conversations = new javafx.scene.control.Button("Hội thoại thật");
            conversations.setOnAction(event -> {
                try (var pane = new LiveConversationPane(client, actorId)) {
                    showLiveView("Hội thoại và báo cáo spam", pane);
                }
            });
            javafx.scene.layout.HBox bar = new javafx.scene.layout.HBox(16, identity, groups, conversations, logout);
            bar.setPadding(new javafx.geometry.Insets(12));
            // Other V1 account/social editors stay in the gallery until their real adapters land.
            javafx.scene.layout.BorderPane content = new javafx.scene.layout.BorderPane(workspace.root());
            content.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
            content.setTop(bar);
            stage.setScene(new Scene(content,1120,809));
            stage.setTitle("Chat System · " + user.get("username").getAsString());
            com.group14.common.ui.WindowSizing.fit(stage,1120,Double.MAX_VALUE,960,600,.94);
            recordLaunch(workspace, activeUser, 1);
        } catch (java.io.IOException ex) { throw new IllegalStateException("Cannot open chat",ex); }
    }

    private void showLiveView(String title, javafx.scene.layout.Region pane) {
        var dialog = new javafx.scene.control.Dialog<Void>();
        dialog.setTitle(title);
        dialog.setResizable(true);
        pane.setPrefSize(850, 520);
        dialog.getDialogPane().setContent(pane);
        dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
        dialog.setResultConverter(button -> null);
        liveDialog = dialog;
        try {
            com.group14.common.ui.AppDialogs.prepare(dialog, window).showAndWait();
        } finally {
            if (liveDialog == dialog) liveDialog = null;
        }
    }

    private void closeLiveView() {
        if (liveDialog != null) {
            liveDialog.close();
            liveDialog = null;
        }
    }

    private void recordLaunch(UserWorkspace workspace, String userId, int attempt) {
        if (activeWorkspace != workspace || recordedLaunches.contains(userId)) {
            return;
        }
        var payload = new com.google.gson.JsonObject();
        payload.addProperty("launchId", launchId.toString());
        client.request("APP.OPEN", payload).whenCompleteAsync((response, error) -> {
            if (activeWorkspace != workspace) {
                return;
            }
            if (error == null) {
                recordedLaunches.add(userId);
                return;
            }
            Throwable cause = error;
            while (cause instanceof java.util.concurrent.CompletionException && cause.getCause() != null) {
                cause = cause.getCause();
            }
            boolean retry = cause instanceof java.util.concurrent.TimeoutException
                    || cause instanceof com.group14.user.transport.ClientTransport.RemoteError remote
                    && "DEPENDENCY_UNAVAILABLE".equals(remote.code());
            if (attempt < 3 && retry) {
                var delay = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(attempt));
                delay.setOnFinished(event -> recordLaunch(workspace, userId, attempt + 1));
                delay.play();
            }
        }, javafx.application.Platform::runLater);
    }

    @Override public void stop() {
        closeLiveView();
        if (client != null) client.close();
    }
    private static String text(com.google.gson.JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    public static void main(String[] args) {
        launch(args);
    }
}
