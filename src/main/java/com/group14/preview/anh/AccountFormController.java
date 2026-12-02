package com.group14.preview.anh;

import java.io.IOException;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Controller for the Scene Builder editable account and user forms. */
public final class AccountFormController {
    public record FormData(String username, String fullName, String email, String address,
                           java.time.LocalDate dateOfBirth, String gender) {}
    public record Submission(FormData profile, String password, String currentPassword) {
        public Submission(FormData profile, String password) { this(profile, password, null); }
        @Override public String toString() { return "Submission[redacted]"; }
    }
    public record LoadedForm(Parent root, AccountFormController controller) {}

    /** Application adapter receives validated form values without looking up FXML nodes. */
    public static LoadedForm loadConnected(PreviewPage page, Consumer<String> feedback,
            Consumer<PreviewPage> navigate, Consumer<Submission> submit, Runnable cancel) throws IOException {
        return loadConnected(page,feedback,navigate,submit,cancel,null);
    }

    public static LoadedForm loadConnected(PreviewPage page, Consumer<String> feedback,
            Consumer<PreviewPage> navigate, Consumer<Submission> submit, Runnable cancel, FormData data) throws IOException {
        AccountFormController[] holder = new AccountFormController[1];
        var controller = new AccountFormController(page, "Có dữ liệu", feedback, navigate,
                () -> submit.accept(holder[0].submission()));
        holder[0] = controller;
        controller.applicationMode = true;
        controller.cancelAction = cancel;
        controller.data = data;
        FXMLLoader loader = new FXMLLoader(AccountFormController.class.getResource("/com/group14/preview/anh/account-form.fxml"));
        loader.setControllerFactory(type -> controller);
        return new LoadedForm(loader.load(), controller);
    }

    private Submission submission() {
        String selected = gender.getValue();
        return new Submission(new FormData(username.getText(), fullName.getText(), email.getText(), address.getText(),
                dateOfBirth.getValue(), "Nam".equals(selected) ? "MALE" : "Nữ".equals(selected) ? "FEMALE" : "OTHER"), password.getText(), currentPassword.getText());
    }

    public void clearPasswords() { password.clear(); confirmPassword.clear(); currentPassword.clear(); }

    public void showFieldErrors(java.util.Map<String, String> errors) {
        for (var e : errors.entrySet()) {
            Control field = switch (e.getKey()) {
                case "username" -> username; case "password", "newPassword" -> password; case "currentPassword" -> currentPassword; case "fullName" -> fullName;
                case "email" -> email; case "address" -> address; case "dob" -> dateOfBirth;
                case "gender" -> gender; default -> null;
            };
            if (field != null) { showValidation(field, e.getValue()); field.requestFocus(); break; }
        }
    }
    private static final java.time.format.DateTimeFormatter BIRTH_DATE_FORMAT = java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
    @FXML private Label heading, helper, validation, result, passwordLabel, currentPasswordLabel, identityHeading, profileHeading;
    @FXML private VBox identityFields, usernameField, passwordFields, currentPasswordFields, contactFields, fullNameField, emailField, confirmPasswordRow, profileSection;
    @FXML private GridPane passwordPair, nameEmailRow, demographics;
    @FXML private FlowPane actions, navigationActions;
    @FXML private TextField username, fullName, email, address;
    @FXML private PasswordField password, confirmPassword, currentPassword;
    @FXML private DatePicker dateOfBirth;
    @FXML private ComboBox<String> gender;
    @FXML private Button primaryAction, secondaryAction, tertiaryAction;

    private final PreviewPage page;
    private final String state;
    private final Consumer<String> feedback;
    private final Consumer<PreviewPage> navigate;
    private final Runnable success;
    private boolean applicationMode;
    private Runnable cancelAction;
    private FormData data;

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

    public static Parent load(PreviewPage page, String state, Consumer<String> feedback,
                       Consumer<PreviewPage> navigate, Runnable success) throws IOException {
        FXMLLoader loader = new FXMLLoader(AccountFormController.class.getResource("/com/group14/preview/anh/account-form.fxml"));
        loader.setControllerFactory(type -> new AccountFormController(page, state, feedback, navigate, success));
        return loader.load();
    }

    /** Reuse the form in an application flow, without gallery scenarios or a fake login. */
    public static Parent loadApplication(PreviewPage page, Consumer<String> feedback,
            Consumer<PreviewPage> navigate, Runnable submit, Runnable cancel, FormData data) throws IOException {
        FXMLLoader loader = new FXMLLoader(AccountFormController.class.getResource("/com/group14/preview/anh/account-form.fxml"));
        loader.setControllerFactory(type -> {
            AccountFormController controller = new AccountFormController(page, "Có dữ liệu", feedback, navigate, submit);
            controller.applicationMode = true;
            controller.cancelAction = cancel;
            controller.data = data;
            return controller;
        });
        return loader.load();
    }

    @FXML private void initialize() {
        hide(secondaryAction);
        hide(tertiaryAction);
        var strict = new javafx.util.converter.LocalDateStringConverter(BIRTH_DATE_FORMAT, BIRTH_DATE_FORMAT);
        dateOfBirth.setConverter(new javafx.util.StringConverter<java.time.LocalDate>() {
            public String toString(java.time.LocalDate value) { return strict.toString(value); }
            public java.time.LocalDate fromString(String text) {
                try { return text == null || text.isBlank() ? null : java.time.LocalDate.parse(text.trim(), BIRTH_DATE_FORMAT); }
                catch (java.time.format.DateTimeParseException ex) {
                    showValidation(dateOfBirth,"Ngày sinh cần có dạng ngày/tháng/năm hợp lệ.");
                    return dateOfBirth.getValue(); // Preserve invalid editor text and the last valid model value on focus commit.
                }
            }
        });
        gender.getItems().setAll("Khác / không cung cấp", "Nam", "Nữ");
        gender.getSelectionModel().selectFirst();
        switch (page) {
            case LOGIN -> {
                heading.setText("Chào mừng bạn trở lại");
                hide(profileSection, identityHeading, currentPasswordFields, confirmPasswordRow);
                hide(secondaryAction); secondaryAction.setText("Quên mật khẩu");
                tertiaryAction.setVisible(true); tertiaryAction.setManaged(true);
                primaryAction.setText("Đăng nhập");
                helper.setText("Nhập thông tin để tiếp tục.");
                passwordLabel.setText("Mật khẩu");
            }
            case REGISTER -> {
                heading.setText("Tạo tài khoản");
                hide(currentPasswordFields); secondaryAction.setText("Về đăng nhập");
                primaryAction.setText("Đăng ký"); helper.setText("Thông tin dưới đây là dữ liệu minh họa.");
            }
            case PROFILE -> {
                heading.setText("Thông tin cá nhân");
                username.setText("minhhoa01"); username.setEditable(false);
                hide(passwordPair, currentPasswordFields); secondaryAction.setText("Đổi mật khẩu");
                identityHeading.setText("Tài khoản");
                helper.setText("Tên đăng nhập được giữ cố định; bạn có thể cập nhật thông tin cá nhân bên dưới.");
                sampleProfile();
                primaryAction.setText("Lưu thông tin");
            }
            case USER_CREATE, USER_EDIT -> {
                boolean edit = page == PreviewPage.USER_EDIT;
                heading.setText(edit ? "Cập nhật người dùng minh họa" : "Thông tin tài khoản mới");
                hide(currentPasswordFields);
                if (edit) {
                    username.setText("minhhoa01"); username.setEditable(false);
                    hide(passwordPair, currentPasswordFields);
                    identityHeading.setText("Tài khoản");
                    sampleProfile();
                }
                secondaryAction.setText("Hủy"); hide(secondaryAction);
                primaryAction.setText(edit ? "Lưu thông tin" : "Tạo người dùng");
            }
            case ADMIN_PASSWORD, CHANGE_PASSWORD -> {
                boolean personal = page == PreviewPage.CHANGE_PASSWORD;
                heading.setText(personal ? "Đổi mật khẩu của bạn" : "Tài khoản đích: minhhoa01");
                hide(usernameField, profileSection, identityHeading);
                passwordLabel.setText("Mật khẩu mới");
                password.setPromptText("Nhập mật khẩu mới");
                if (personal) {
                    currentPasswordFields.setVisible(true); currentPasswordFields.setManaged(true);
                    currentPasswordLabel.setText("Mật khẩu hiện tại");
                    helper.setText("Nhập mật khẩu hiện tại và mật khẩu mới.");
                } else {
                    passwordLabel.setText("Mật khẩu mới");
                    hide(currentPasswordFields);
                    helper.setText("Đổi mật khẩu cho tài khoản minh họa.");
                }
                primaryAction.setText("Cập nhật mật khẩu"); hide(secondaryAction);
            }
            case RESET_PASSWORD -> {
                heading.setText("Yêu cầu đặt lại mật khẩu");
                hide(fullNameField, contactFields, passwordPair, currentPasswordFields, identityHeading, profileHeading);
                nameEmailRow.getChildren().remove(emailField);
                identityFields.getChildren().add(emailField);
                hide(profileSection);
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
            ((VBox) validation.getParent()).getChildren().remove(validation);
            VBox target = page == PreviewPage.LOGIN ? passwordFields
                : page == PreviewPage.CHANGE_PASSWORD || page == PreviewPage.ADMIN_PASSWORD ? confirmPasswordRow
                : (VBox) email.getParent();
            target.getChildren().add(validation);
        } else {
            hide(validation);
        }
        if (state.equals("Thành công") && page == PreviewPage.RESET_PASSWORD) {
            result.setText("MẪU THÔNG BÁO: Mật khẩu ngẫu nhiên đã được gửi tới email của bạn.\nBản preview này không gửi email và không tạo mật khẩu thật.");
        } else {
            hide(result);
        }
        if (page == PreviewPage.LOGIN || page == PreviewPage.REGISTER || page == PreviewPage.RESET_PASSWORD
                || page == PreviewPage.PROFILE) {
            secondaryAction.setVisible(true); secondaryAction.setManaged(true);
        }
        if (!secondaryAction.isManaged() && !tertiaryAction.isManaged()) hide(navigationActions);
        if (helper.getText() == null || helper.getText().isBlank()) hide(helper);
        PreviewLayout.configure(passwordPair, 2);
        PreviewLayout.configure(nameEmailRow, 2);
        PreviewLayout.configure(demographics, 2);
        if (applicationMode) {
            if (page == PreviewPage.USER_EDIT) heading.setText("Cập nhật thông tin người dùng");
            if (page == PreviewPage.REGISTER) helper.setText("Nhập thông tin tài khoản và hồ sơ của bạn.");
            if (page == PreviewPage.RESET_PASSWORD) helper.setText("Nhập tên đăng nhập và email đã đăng ký.");
            if (page == PreviewPage.ADMIN_PASSWORD) helper.setText("Nhập mật khẩu mới và xác nhận cho tài khoản được chọn.");
            if (data != null) {
                username.setText(data.username()); fullName.setText(data.fullName()); email.setText(data.email());
                address.setText(data.address()); dateOfBirth.setValue(data.dateOfBirth());
                gender.setValue(data.gender() == null ? "Khác / không cung cấp" : data.gender());
                if (page == PreviewPage.ADMIN_PASSWORD) heading.setText("Đặt mật khẩu · " + data.username());
            }
        }
    }

    private void sampleProfile() {
        fullName.setText("Người dùng minh họa");
        email.setText("user01@example.test");
        address.setText("TP. Hồ Chí Minh");
        dateOfBirth.setValue(java.time.LocalDate.of(2005, 6, 15));
    }

    @FXML private void submit() {
        if (applicationMode && !validInput()) return;
        success.run();
    }

    @FXML private void cancel() {
        if (applicationMode) { cancelAction.run(); return; }
        feedback.accept("Đã hủy thao tác mẫu. Không có dữ liệu được thay đổi.");
    }

    private boolean shown(javafx.scene.Node field) {
        javafx.scene.Node formRoot = heading.getParent();
        for (javafx.scene.Node n = field; n != null; n = n.getParent()) {
            if (!n.isManaged() || !n.isVisible()) return false;
            if (n == formRoot) break; // Skin viewport nodes can be unmanaged while the form is visible.
        }
        return true;
    }

    private void showValidation(Control field, String message) {
        if (validation.getParent() instanceof Pane previous) previous.getChildren().remove(validation);
        if (field.getParent() instanceof VBox container) container.getChildren().add(validation);
        validation.setLabelFor(field);
        validation.setText(message); validation.setManaged(true); validation.setVisible(true);
    }

    private boolean invalid(Control field, String message) {
        showValidation(field,message);
        field.requestFocus(); return false;
    }

    private boolean validInput() {
        if (shown(username) && username.getText().isBlank()) return invalid(username,"Vui lòng nhập tên đăng nhập.");
        if (shown(password) && password.getText().isBlank()) return invalid(password,"Vui lòng nhập mật khẩu.");
        if (shown(confirmPassword) && !password.getText().equals(confirmPassword.getText()))
            return invalid(confirmPassword,"Xác nhận mật khẩu chưa trùng khớp.");
        if (shown(currentPasswordFields)) {
            PasswordField current = (PasswordField) currentPasswordFields.lookup(".password-field");
            if (current.getText().isBlank()) return invalid(current,"Vui lòng nhập mật khẩu hiện tại.");
        }
        if (shown(fullName) && fullName.getText().isBlank()) return invalid(fullName,"Vui lòng nhập họ tên.");
        if (shown(email) && !email.getText().trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            return invalid(email,"Vui lòng nhập email hợp lệ.");
        if (shown(dateOfBirth)) {
            try {
                String typed = dateOfBirth.getEditor().getText().trim();
                java.time.LocalDate date = typed.isEmpty() ? null : java.time.LocalDate.parse(typed,BIRTH_DATE_FORMAT);
                if (date != null && date.isAfter(java.time.LocalDate.now()))
                    return invalid(dateOfBirth,"Ngày sinh không được ở tương lai.");
                dateOfBirth.setValue(date);
            } catch (RuntimeException ex) { return invalid(dateOfBirth,"Ngày sinh cần có dạng ngày/tháng/năm hợp lệ."); }
        }
        hide(validation); return true;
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
