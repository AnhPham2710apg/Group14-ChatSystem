package com.group14.preview.khoa;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import com.group14.user.controllers.SpamReportDialogController;

/** Khung mỏng để xem các view độc lập trước khi thống nhất điểm nối. */
public class SocialPreviewApp extends Application {
    @Override public void start(Stage stage) throws Exception {
        Parent social = FXMLLoader.load(getClass().getResource("/com/group14/user/views/social-view.fxml"));
        BorderPane root = new BorderPane(social);
        Label brand = new Label("14"); brand.getStyleClass().add("brand-mark");
        Button friends = new Button("Bạn bè"); friends.getStyleClass().add("preview-rail-button");
        friends.setOnAction(e -> root.setCenter(social));
        Button chat = new Button("Tin nhắn"); chat.getStyleClass().add("preview-rail-button");
        chat.setOnAction(e -> {
            Label explanation = new Label("Vị trí giao diện chat của nhóm · Chưa kết nối trong bản xem trước"); explanation.setWrapText(true);
            Button report = new Button("Báo cáo spam · Minh họa");
            report.setOnAction(event -> SpamReportDialogController.showPreview(stage, "Nguyễn Văn An (@an.nguyen)"));
            VBox chatPreview = new VBox(20, explanation, report); chatPreview.setStyle("-fx-padding: 30;");
            root.setCenter(chatPreview);
        });
        VBox nav = new VBox(12, brand, chat, friends); nav.getStyleClass().add("preview-rail");
        root.setLeft(nav);
        root.getStylesheets().add(getClass().getResource("/com/group14/preview/khoa/social-shell.css").toExternalForm());
        stage.setTitle("Xem trước V1 · Bạn bè và báo spam");
        stage.setScene(new Scene(root, 1120, 700)); stage.setMinWidth(960); stage.setMinHeight(600); com.group14.common.ui.WindowSizing.fit(stage,1120,700,960,600); stage.show();
    }
}
