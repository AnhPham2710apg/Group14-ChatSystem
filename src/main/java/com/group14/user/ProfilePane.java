package com.group14.user;

import com.group14.preview.anh.AccountFormController;
import com.group14.preview.anh.PreviewPage;
import com.group14.user.services.ProfileClient;
import com.group14.user.transport.ClientTransport;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Live profile view. Each opening loads DB state, stale views cannot replace the active form. */
public final class ProfilePane extends VBox {
    private final ProfileClient client;
    private final Runnable back;
    private final Consumer<ProfileClient.Profile> committed;
    private final Label feedback=new Label();
    private final StackPane formHost=new StackPane();
    private final Button retry=new Button("Thử tải lại");
    private AccountFormController.LoadedForm form;
    private long revision;
    private final Runnable changePassword;

    public ProfilePane(ProfileClient client,Runnable back,Consumer<ProfileClient.Profile> committed) {
        this(client,back,committed,null);
    }
    public ProfilePane(ProfileClient client,Runnable back,Consumer<ProfileClient.Profile> committed,Runnable changePassword) {
        super(16);this.client=client;this.back=back;this.committed=committed;this.changePassword=changePassword;
        getStyleClass().add("account-workspace");
        getStylesheets().add(getClass().getResource("/com/group14/preview/anh/preview.css").toExternalForm());
        feedback.setWrapText(true); feedback.setId("profileFeedback");
        retry.setVisible(false); retry.setManaged(false);retry.setOnAction(e -> load());
        getChildren().addAll(formHost,feedback,retry);
        Platform.runLater(this::load);
    }
    private void load() { load(null); }
    private void load(String notice) {
        long current=++revision;
        formHost.getChildren().setAll(new Label("Đang tải hồ sơ…"));
        retry.setVisible(false);retry.setManaged(false);feedback.setText("");
        client.get().whenCompleteAsync((profile,error) -> {
            if(current!=revision || getScene()==null) return;
            if(error==null) { render(profile); committed.accept(profile); if(notice!=null)feedback.setText(notice); }
            else { formHost.getChildren().clear(); failure(error); retry.setVisible(true);retry.setManaged(true); }
        },Platform::runLater);
    }
    private void render(ProfileClient.Profile value) {
        try {
            var data=new AccountFormController.FormData(value.username(),value.fullName(),value.email(),value.address(),value.dob(),
                    switch(value.gender()){case "MALE" -> "Nam";case "FEMALE" -> "Nữ";default -> "Khác / không cung cấp";});
            form=AccountFormController.loadConnected(PreviewPage.PROFILE,feedback::setText,destination -> {
                if(changePassword!=null)changePassword.run();
            },submission -> save(submission.profile()),back,data);
            form.root().getStyleClass().add("panel");
            // Password changes are a separate service task, never run the old preview success path.
            form.root().lookupAll(".button").stream().filter(n -> n instanceof Button b && "Đổi mật khẩu".equals(b.getText()))
                    .forEach(n -> n.setDisable(changePassword==null));
            formHost.getChildren().setAll(form.root());
        } catch(java.io.IOException e) { throw new IllegalStateException("Cannot load profile form",e); }
    }
    private void save(AccountFormController.FormData input) {
        long current=++revision;
        form.root().setDisable(true);feedback.setText("Đang lưu hồ sơ…");
        client.update(new ProfileClient.Update(input.fullName(),input.email(),input.address(),input.dateOfBirth(),input.gender()))
                .whenCompleteAsync((profile,error) -> {
                    if(error==null) committed.accept(profile);
                    if(current!=revision || getScene()==null) return;
                    if(error==null) { render(profile);feedback.setText("Đã lưu thông tin cá nhân."); }
                    else if(!(cause(error) instanceof ClientTransport.RemoteError)) {
                        load("Chưa xác nhận được lần lưu trước. Đã tải lại hồ sơ từ máy chủ; vui lòng kiểm tra dữ liệu trước khi sửa tiếp.");
                    } else { form.root().setDisable(false);failure(error); }
                },Platform::runLater);
    }
    private void failure(Throwable error) {
        Throwable cause=cause(error);
        if(cause instanceof ClientTransport.RemoteError remote) {
            feedback.setText(remote.getMessage());if(form!=null)form.controller().showFieldErrors(remote.fieldErrors());
        } else feedback.setText("Không thể hoàn tất yêu cầu. Kiểm tra kết nối và thử lại.");
    }
    private static Throwable cause(Throwable error) {
        while(error instanceof CompletionException && error.getCause()!=null)error=error.getCause();
        return error;
    }
}
