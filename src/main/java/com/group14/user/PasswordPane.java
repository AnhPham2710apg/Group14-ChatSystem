package com.group14.user;

import com.group14.preview.anh.AccountFormController;
import com.group14.preview.anh.PreviewPage;
import com.group14.user.services.PasswordClient;
import com.group14.user.transport.ClientTransport;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Live password form. A committed change ends every session, including this window. */
public final class PasswordPane extends VBox {
    public PasswordPane(PasswordClient client, Runnable back, Runnable changed) {
        super(16); getStyleClass().add("account-workspace");
        getStylesheets().add(getClass().getResource("/com/group14/preview/anh/preview.css").toExternalForm());
        var feedback = new Label("Đổi mật khẩu thành công sẽ kết thúc các phiên đăng nhập. Bạn cần đăng nhập lại.");
        feedback.setId("passwordFeedback"); feedback.setWrapText(true);
        AccountFormController.LoadedForm[] holder = new AccountFormController.LoadedForm[1];
        try {
            holder[0] = AccountFormController.loadConnected(PreviewPage.CHANGE_PASSWORD, feedback::setText, ignored -> {}, input -> {
                var form = holder[0];
                form.root().setDisable(true); feedback.setText("Đang đổi mật khẩu…");
                var pending = client.change(input.currentPassword(), input.password());
                form.controller().clearPasswords();
                pending.whenCompleteAsync((result, error) -> {
                    if (getScene() == null) return;
                    if (error == null) { changed.run(); return; }
                    form.root().setDisable(false);
                    Throwable cause = error;
                    while (cause instanceof CompletionException && cause.getCause() != null) cause = cause.getCause();
                    if (cause instanceof ClientTransport.RemoteError remote) {
                        feedback.setText(remote.getMessage()); form.controller().showFieldErrors(remote.fieldErrors());
                    } else feedback.setText("Chưa xác nhận được kết quả đổi mật khẩu. Nếu phiên đã kết thúc, hãy đăng nhập lại bằng mật khẩu mới.");
                }, Platform::runLater);
            }, back);
            holder[0].root().getStyleClass().add("panel");
            getChildren().addAll(holder[0].root(), feedback);
        } catch (java.io.IOException e) { throw new IllegalStateException("Cannot load password form", e); }
    }
}
