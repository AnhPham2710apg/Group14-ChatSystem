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
    private final java.util.UUID launchId=java.util.UUID.randomUUID();
    private final java.util.Set<String> recordedLaunches=new java.util.HashSet<>();
    private javafx.animation.PauseTransition launchRetry;
    private void cancelLaunchRetry(){if(launchRetry!=null){launchRetry.stop();launchRetry=null;}}
    private final java.util.Map<String,String> drafts = new java.util.HashMap<>();
    private final java.util.Map<String,LiveDirectPane.Drafts> chatDrafts = new java.util.HashMap<>();
    @Override
    public void start(Stage stage) {
        window = stage;
        client = new com.group14.user.services.AccountClient(javafx.application.Platform::runLater, reason -> {
            cancelLaunchRetry();
            if (activeWorkspace != null && activeUser != null) {
                drafts.put(activeUser, activeWorkspace.draft());
                chatDrafts.put(activeUser,activeWorkspace.chatDrafts());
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
            workspace.connectDirect(new com.group14.user.services.ChatClient(client),user.get("userId").getAsInt(),chatDrafts.getOrDefault(activeUser,LiveDirectPane.Drafts.empty()));
            workspace.connectGroups(client,user.get("userId").getAsInt());
            workspace.connectSpam(new com.group14.user.services.SpamClient(client));
            workspace.connectSocial(new com.group14.user.services.SocialClient(client), workspace::openDirect);
            workspace.connectLlm(new com.group14.user.services.LlmClient(client));
            workspace.setAuthenticatedProfile(new com.group14.preview.anh.AccountFormController.FormData(
                    text(user,"username"), text(user,"fullName"), text(user,"email"), text(user,"address"),
                    user.get("dob").isJsonNull() ? null : java.time.LocalDate.parse(text(user,"dob")),
                    switch(text(user,"gender")){case "MALE" -> "Nam";case "FEMALE" -> "Nữ";default -> "Khác / không cung cấp";}));
            javafx.scene.control.Label identity = new javafx.scene.control.Label("Đã đăng nhập · " + user.get("fullName").getAsString()
                    + " · Trò chuyện trực tiếp");
            workspace.connectProfile(new com.group14.user.services.ProfileClient(client), profile -> {
                if(activeWorkspace==workspace && Integer.toString(profile.userId()).equals(activeUser)) {
                    identity.setText("Đã đăng nhập · "+profile.fullName()+" · Trò chuyện trực tiếp");
                    workspace.updateIdentity(profile.fullName());
                }
            });
            workspace.connectPassword(new com.group14.user.services.PasswordClient(client), () -> {
                if(activeWorkspace!=workspace)return;
                if(activeUser!=null){drafts.put(activeUser,workspace.draft());chatDrafts.put(activeUser,workspace.chatDrafts());}
                workspace.close();activeWorkspace=null;activeUser=null;client.reset();showAuthentication(stage);
                ((AuthWorkspace)stage.getScene().getRoot()).showNotice("Đã đổi mật khẩu. Vui lòng đăng nhập lại.");
            });
            javafx.scene.control.Button logout = new javafx.scene.control.Button("Đăng xuất");
            logout.setOnAction(e -> {
                logout.setDisable(true);
                client.logout().whenCompleteAsync((r, error) -> {
                    if (activeWorkspace != workspace) return;
                    cancelLaunchRetry();
                    if (activeUser != null) drafts.remove(activeUser);
                    if (activeUser != null) chatDrafts.remove(activeUser);
                    workspace.close();
                    activeWorkspace = null; activeUser = null;
                    client.reset(); showAuthentication(stage);
                }, javafx.application.Platform::runLater);
            });
            var groups=new javafx.scene.control.Button("Nhóm");groups.setId("openGroups");groups.setOnAction(e->workspace.showGroups());
            javafx.scene.layout.HBox bar = new javafx.scene.layout.HBox(16, identity,groups, logout);
            bar.setPadding(new javafx.geometry.Insets(12));
            // The separate gallery retains V1 previews; authenticated chat uses live adapters.
            javafx.scene.layout.BorderPane content = new javafx.scene.layout.BorderPane(workspace.root());
            content.getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
            content.setTop(bar);
            stage.setScene(new Scene(content,1120,809));
            stage.setTitle("Chat System · " + user.get("username").getAsString());
            recordLaunch(workspace,activeUser,1);
            com.group14.common.ui.WindowSizing.fit(stage,1120,Double.MAX_VALUE,960,600,.94);
        } catch (java.io.IOException ex) { throw new IllegalStateException("Cannot open chat",ex); }
    }

    private void recordLaunch(UserWorkspace workspace,String actor,int attempt){
        if(activeWorkspace!=workspace||!actor.equals(activeUser)||recordedLaunches.contains(actor))return;
        var p=new com.google.gson.JsonObject();p.addProperty("launchId",launchId.toString());
        client.request("APP.OPEN",p).whenCompleteAsync((r,error)->{
            if(activeWorkspace!=workspace||!actor.equals(activeUser))return;
            if(error==null){recordedLaunches.add(actor);return;}
            Throwable cause=error;while(cause instanceof java.util.concurrent.CompletionException&&cause.getCause()!=null)cause=cause.getCause();
            boolean retry=cause instanceof java.util.concurrent.TimeoutException||cause instanceof com.group14.user.transport.ClientTransport.RemoteError remote&&"DEPENDENCY_UNAVAILABLE".equals(remote.code());
            if(attempt<3&&retry){cancelLaunchRetry();launchRetry=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(2));launchRetry.setOnFinished(e->recordLaunch(workspace,actor,attempt+1));launchRetry.play();}
        },javafx.application.Platform::runLater);
    }

    @Override public void stop() {cancelLaunchRetry(); if (activeWorkspace != null) activeWorkspace.close(); if (client != null) client.close(); }
    private static String text(com.google.gson.JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    public static void main(String[] args) {
        launch(args);
    }
}
