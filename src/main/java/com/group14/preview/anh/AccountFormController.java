package com.group14.preview.anh;

import java.io.IOException;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Controller for the Scene Builder editable account and user forms. */
public final class AccountFormController {
    @FXML private Label heading, helper, validation, result, passwordLabel, newPasswordLabel;
    @FXML private VBox identityFields, usernameField, passwordFields, newPasswordFields, contactFields, fullNameField;
    @FXML private HBox confirmPasswordRow, nameEmailRow, actions;
    @FXML private TextField username, fullName, email, address;
    @FXML private PasswordField password, confirmPassword;
    @FXML private DatePicker dateOfBirth;
    @FXML private ComboBox<String> gender;
    @FXML private Button primaryAction, secondaryAction, tertiaryAction;

    private final PreviewPage page;
    private final String state;
    private final Consumer<String> feedback;
    private final Consumer<PreviewPage> navigate;
    private final Runnable success;

    /** Allows Scene Builder to instantiate the document while editing its layout. */
    public AccountFormController() {
        this(PreviewPage.LOGIN, "Có dữ liệu", ignored -> {}, ignored -> {}, () -> {});
    }

    AccountFormController(PreviewPage page, String state, Consumer<String> feedback,
                          Consumer<PreviewPage> navigate, Runnable success) {
        this.page = page;
        this.state = state;
        this.feedback = feedback;
        this.navigate = navigate;
        this.success = success;
    }

    static Parent load(PreviewPage page, String state, Consumer<String> feedback,
                       Consumer<PreviewPage> navigate, Runnable success) throws IOException {
        FXMLLoader loader = new FXMLLoader(AccountFormController.class.getResource("/com/group14/preview/anh/account-form.fxml"));
        loader.setControllerFactory(type -> new AccountFormController(page, state, feedback, navigate, success));
        return loader.load();
    }

    @FXML private void initialize() {
        hide(secondaryAction);
        hide(tertiaryAction);
        gender.getItems().setAll("Khác / không cung cấp", "Nam", "Nữ");
        gender.getSelectionModel().selectFirst();
        switch (page) {
            case LOGIN -> {
                heading.setText("Chào mừng bạn trở lại");
                hide(nameEmailRow, contactFields, newPasswordFields, confirmPasswordRow);
                hide(secondaryAction); secondaryAction.setText("Quên mật khẩu");
                tertiaryAction.setVisible(true); tertiaryAction.setManaged(true);
                primaryAction.setText("Đăng nhập");
                helper.setText("Nhập thông tin để tiếp tục.");
                passwordLabel.setText("Mật khẩu");
            }
            case REGISTER -> {
                heading.setText("Tạo tài khoản");
                hide(newPasswordFields); secondaryAction.setText("Về đăng nhập");
                primaryAction.setText("Đăng ký"); helper.setText("Thông tin dưới đây là dữ liệu minh họa.");
            }
            case PROFILE -> {
                heading.setText("Thông tin cá nhân");
                username.setText("minhhoa01"); username.setEditable(false);
                hide(passwordFields, newPasswordFields, confirmPasswordRow); secondaryAction.setText("Đổi mật khẩu");
                primaryAction.setText("Lưu thông tin");
            }
            case USER_CREATE, USER_EDIT -> {
                boolean edit = page == PreviewPage.USER_EDIT;
                heading.setText(edit ? "Cập nhật người dùng minh họa" : "Thông tin tài khoản mới");
                hide(newPasswordFields);
                if (edit) {
                    username.setText("minhhoa01"); username.setEditable(false);
                    hide(passwordFields, newPasswordFields, confirmPasswordRow);
                }
                secondaryAction.setText("Hủy"); hide(secondaryAction);
                primaryAction.setText(edit ? "Lưu thông tin" : "Tạo người dùng");
            }
            case ADMIN_PASSWORD, CHANGE_PASSWORD -> {
                boolean personal = page == PreviewPage.CHANGE_PASSWORD;
                heading.setText(personal ? "Đổi mật khẩu của bạn" : "Tài khoản đích: minhhoa01");
                hide(usernameField, nameEmailRow, contactFields);
                if (personal) {
                    passwordLabel.setText("Mật khẩu hiện tại");
                    newPasswordFields.setVisible(true); newPasswordFields.setManaged(true);
                    newPasswordLabel.setText("Mật khẩu mới");
                    helper.setText("Nhập mật khẩu hiện tại và mật khẩu mới.");
                } else {
                    passwordLabel.setText("Mật khẩu mới");
                    hide(newPasswordFields);
                    helper.setText("Đổi mật khẩu cho tài khoản minh họa.");
                }
                primaryAction.setText("Cập nhật mật khẩu"); hide(secondaryAction);
            }
            case RESET_PASSWORD -> {
                heading.setText("Yêu cầu đặt lại mật khẩu");
                hide(fullNameField, contactFields, passwordFields, newPasswordFields, confirmPasswordRow);
                helper.setText("Nhập tên đăng nhập và email của tài khoản. Contract nhận diện này cần nhóm xác nhận.");
                primaryAction.setText("Yêu cầu đặt lại"); secondaryAction.setText("Về đăng nhập");
            }
            default -> throw new IllegalArgumentException("Unsupported account form page: " + page);
        }
        if (state.equals("Lỗi")) {
            validation.setText(page == PreviewPage.CHANGE_PASSWORD || page == PreviewPage.ADMIN_PASSWORD
                ? "Xác nhận mật khẩu: nội dung chưa trùng khớp (minh họa)."
                : page == PreviewPage.LOGIN ? "Thông tin đăng nhập: tên hoặc mật khẩu không đúng (minh họa)."
                : "Email: kiểm tra lại thông tin (lỗi minh họa).");
        } else {
            hide(validation);
        }
        if (state.equals("Thành công") && page == PreviewPage.RESET_PASSWORD) {
            result.setText("MẪU THÔNG BÁO: Mật khẩu ngẫu nhiên đã được gửi tới email của bạn.\nBản preview này không gửi email và không tạo mật khẩu thật.");
        } else {
            hide(result);
        }
        if (page == PreviewPage.LOGIN || page == PreviewPage.REGISTER || page == PreviewPage.RESET_PASSWORD
                || page == PreviewPage.PROFILE || page == PreviewPage.CHANGE_PASSWORD) {
            secondaryAction.setVisible(true); secondaryAction.setManaged(true);
        }
    }

    @FXML private void submit() {
        success.run();
    }

    @FXML private void cancel() {
        feedback.accept("Đã hủy thao tác mẫu. Không có dữ liệu được thay đổi.");
    }

    @FXML private void secondary() {
        PreviewPage destination = switch (page) {
            case LOGIN -> PreviewPage.RESET_PASSWORD;
            case REGISTER, RESET_PASSWORD -> PreviewPage.LOGIN;
            case PROFILE -> PreviewPage.CHANGE_PASSWORD;
            default -> null;
        };
        if (destination != null) navigate.accept(destination);
    }

    @FXML private void tertiary() {
        if (page == PreviewPage.LOGIN) navigate.accept(PreviewPage.REGISTER);
    }

    private static void hide(javafx.scene.Node... nodes) {
        for (var node : nodes) { node.setVisible(false); node.setManaged(false); }
    }
}
