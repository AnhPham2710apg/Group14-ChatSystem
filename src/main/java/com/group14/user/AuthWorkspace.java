package com.group14.user;

import com.group14.preview.anh.AccountFormController;
import com.group14.preview.anh.PreviewPage;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Authentication screens for V1; viewing chat is an explicit demo action, not authentication. */
public final class AuthWorkspace extends BorderPane {
    private final Runnable previewChat;
    private PreviewPage page;
    public AuthWorkspace(Runnable previewChat) {
        this.previewChat = previewChat;
        getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
        getStyleClass().add("auth-workspace");
        Label brand = new Label("Chat System"); brand.getStyleClass().add("application-brand");
        StackPane brandBar = new StackPane(brand); brandBar.getStyleClass().add("auth-brand-bar"); setTop(brandBar);
        Button demo = new Button("Xem thử trò chuyện"); demo.setOnAction(e -> this.previewChat.run());
        Label note = new Label("Bản giao diện V1 · Dữ liệu minh họa"); note.getStyleClass().add("caption");
        VBox footer = new VBox(8,demo,note); footer.setAlignment(Pos.CENTER); footer.getStyleClass().add("auth-footer");setBottom(footer);
        showPage(PreviewPage.LOGIN);
    }
    public PreviewPage currentPage() { return page; }
    public void showPage(PreviewPage destination) {
        if (destination != PreviewPage.LOGIN && destination != PreviewPage.REGISTER && destination != PreviewPage.RESET_PASSWORD)
            throw new IllegalArgumentException("Not an authentication screen");
        page = destination;
        Label feedback = new Label(); feedback.setWrapText(true); feedback.getStyleClass().add("notice");
        feedback.setVisible(false); feedback.setManaged(false);
        java.util.function.Consumer<String> status = value -> { feedback.setText(value);feedback.setVisible(true);feedback.setManaged(true); };
        try {
            Parent form = AccountFormController.loadApplication(page,status,this::showPage,() -> status.accept(switch (page) {
                case LOGIN -> "Bản giao diện chưa thực hiện đăng nhập. Chọn Xem thử trò chuyện để trải nghiệm.";
                case REGISTER -> "Đã kiểm tra thông tin trong bản minh họa; chưa tạo tài khoản thật.";
                default -> "Đã xem trước yêu cầu đặt lại mật khẩu; chưa gửi email.";
            }),() -> showPage(PreviewPage.LOGIN),null);
            VBox card = new VBox(16,form,feedback);card.getStyleClass().add("auth-card");
            card.setMaxWidth(page == PreviewPage.REGISTER ? 760 : 480);
            VBox host = new VBox(card);host.setAlignment(Pos.TOP_CENTER);host.getStyleClass().add("auth-content");host.setFillWidth(true);
            ScrollPane scroll = new ScrollPane(host);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);setCenter(scroll);
        } catch(java.io.IOException ex) { throw new IllegalStateException("Cannot load authentication form",ex); }
    }
}
