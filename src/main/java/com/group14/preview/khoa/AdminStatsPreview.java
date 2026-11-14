package com.group14.preview.khoa;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class AdminStatsPreview extends Application {
    @Override public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/group14/preview/khoa/admin-preview.fxml"));
        stage.setTitle("Xem trước V1 · Quản trị nhóm và thống kê");
        stage.setScene(new Scene(loader.load(), 1200, 760));
        stage.setMinWidth(900); stage.setMinHeight(620); com.group14.common.ui.WindowSizing.fit(stage,1120,700,900,620); stage.show();
    }
}
