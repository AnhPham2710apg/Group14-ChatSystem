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
    private com.group14.user.services.AccountClient client;
    private java.util.function.Consumer<com.google.gson.JsonObject> loggedIn;
    private long revision;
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

    /** V2 entry, registration/login use real TLS services; gallery constructor remains available. */
    public AuthWorkspace(com.group14.user.services.AccountClient client,
                         java.util.function.Consumer<com.google.gson.JsonObject> loggedIn) {
        this(() -> {});
        this.client = client; this.loggedIn = loggedIn;
        Label note = new Label("Kết nối bảo mật TLS · PostgreSQL 16");
        note.getStyleClass().add("caption");
        StackPane footer = new StackPane(note); footer.getStyleClass().add("auth-footer"); setBottom(footer);
        showPage(PreviewPage.LOGIN);
    }

    public void showNotice(String text) {
        if (getBottom() instanceof Pane footer) {
            footer.getChildren().setAll(new Label(text));
        }
    }
    public void showPage(PreviewPage destination) {
        if (destination != PreviewPage.LOGIN && destination != PreviewPage.REGISTER && destination != PreviewPage.RESET_PASSWORD)
            throw new IllegalArgumentException("Not an authentication screen");
        page = destination;
        long current = ++revision;
        Label feedback = new Label(); feedback.setWrapText(true); feedback.getStyleClass().add("notice");
        feedback.setVisible(false); feedback.setManaged(false);
        java.util.function.Consumer<String> status = value -> { feedback.setText(value);feedback.setVisible(true);feedback.setManaged(true); };
        try {
            Parent form;
            if (client != null) {
                AccountFormController.LoadedForm[] holder = new AccountFormController.LoadedForm[1];
                holder[0] = AccountFormController.loadConnected(page, status, this::showPage, submission -> {
                    var data = submission.profile();
                    com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
                    payload.addProperty("username", data.username());
                    payload.addProperty("password", submission.password());
                    boolean reset = page == PreviewPage.RESET_PASSWORD;
                    if(reset) { payload.remove("password"); payload.addProperty("email",data.email()); }
                    boolean register = page == PreviewPage.REGISTER;
                    if (register) {
                        payload.addProperty("fullName", data.fullName()); payload.addProperty("email", data.email());
                        payload.addProperty("address", data.address()); payload.addProperty("gender", data.gender());
                        payload.addProperty("dob", data.dateOfBirth() == null ? null : data.dateOfBirth().toString());
                    }
                    holder[0].root().setDisable(true);
                    status.accept(reset ? "Đang gửi yêu cầu…" : register ? "Đang tạo tài khoản…" : "Đang đăng nhập…");
                    client.request(reset ? "AUTH.RESET_PASSWORD" : register ? "AUTH.REGISTER" : "AUTH.LOGIN", payload).whenCompleteAsync((response, error) -> {
                        if (current != revision || getScene() == null) return;
                        holder[0].root().setDisable(false);
                        if (error == null) {
                            holder[0].controller().clearPasswords();
                            if (reset) { showPage(PreviewPage.LOGIN); showNotice("Nếu thông tin khớp, email sẽ được gửi. Mật khẩu hiện tại vẫn dùng được; mật khẩu email có 10 phút để kích hoạt."); }
                            else if (register) { showPage(PreviewPage.LOGIN); showNotice("Tạo tài khoản thành công. Bạn có thể đăng nhập."); }
                            else { revision++; loggedIn.accept(response.getAsJsonObject("user")); }
                        } else {
                            Throwable cause = error;
                            while (cause instanceof java.util.concurrent.CompletionException && cause.getCause() != null) cause = cause.getCause();
                            if (cause instanceof com.group14.user.transport.ClientTransport.RemoteError remote) {
                                status.accept(remote.getMessage()); holder[0].controller().showFieldErrors(remote.fieldErrors());
                            } else status.accept("Không thể hoàn tất yêu cầu. Kiểm tra kết nối và thử lại.");
                        }
                    }, javafx.application.Platform::runLater);
                }, () -> showPage(PreviewPage.LOGIN));
                form = holder[0].root();
            } else form = AccountFormController.loadApplication(page,status,this::showPage,() -> status.accept(switch (page) {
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
