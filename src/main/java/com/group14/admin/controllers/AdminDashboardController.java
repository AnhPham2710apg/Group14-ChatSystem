package com.group14.admin.controllers;

import com.group14.common.models.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

/**
 * Controller màn hình Quản trị viên (Admin Dashboard)
 * Phân công chính: Thành viên 3 (Lê Văn Cường - Track 3)
 */
public class AdminDashboardController implements Initializable {

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, Integer> colId;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colFullName;
    @FXML private TableColumn<User, String> colEmail;
    @FXML private TableColumn<User, String> colGender;
    @FXML private TableColumn<User, String> colStatus;
    @FXML private TableColumn<User, String> colCreatedAt;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;

    // Danh sách mẫu khởi tạo để kiểm tra giao diện ban đầu
    private final ObservableList<User> userList = FXCollections.observableArrayList(
            new User(1, "admin", "Quản Trị Viên", "admin@group14.com", "OTHER", LocalDate.of(1995, 1, 1), "ACTIVE", "2026-01-10"),
            new User(2, "nguyenvana", "Nguyễn Văn An", "an.nguyen@gmail.com", "MALE", LocalDate.of(2004, 3, 15), "ACTIVE", "2026-01-15"),
            new User(3, "tranthib", "Trần Thị Bình", "binh.tran@gmail.com", "FEMALE", LocalDate.of(2004, 7, 22), "ACTIVE", "2026-02-01"),
            new User(4, "levanc", "Lê Văn Cường", "cuong.le@gmail.com", "MALE", LocalDate.of(2003, 11, 5), "ACTIVE", "2026-02-14")
    );

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Cấu hình các cột TableView
        colId.setCellValueFactory(new PropertyValueFactory<>("userId"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colGender.setCellValueFactory(new PropertyValueFactory<>("gender"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colCreatedAt.setCellValueFactory(new PropertyValueFactory<>("createdAt"));

        userTable.setItems(userList);

        // Khởi tạo ComboBox bộ lọc
        statusFilterCombo.setItems(FXCollections.observableArrayList("Tất cả", "ACTIVE", "LOCKED"));
        statusFilterCombo.getSelectionModel().selectFirst();

        // TODO: [Track 3 - Cường] Nạp dữ liệu thực tế từ CSDL PostgreSQL qua JDBC DAO
    }

    @FXML
    public void handleLockUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng trên bảng để khóa.");
            return;
        }
        selected.setStatus("LOCKED");
        userTable.refresh();
        // TODO: [Track 3 - Cường] Cập nhật trạng thái LOCKED vào CSDL PostgreSQL
        showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã khóa tài khoản: " + selected.getUsername());
    }

    @FXML
    public void handleUnlockUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng trên bảng để mở khóa.");
            return;
        }
        selected.setStatus("ACTIVE");
        userTable.refresh();
        // TODO: [Track 3 - Cường] Cập nhật trạng thái ACTIVE vào CSDL PostgreSQL
        showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã mở khóa tài khoản: " + selected.getUsername());
    }

    @FXML
    public void handleChangePassword() {
        // TODO: [Track 3 - Cường] Mở hộp thoại nhập mật khẩu mới và cập nhật CSDL
        showAlert(Alert.AlertType.INFORMATION, "Thông báo", "Chức năng đổi mật khẩu người dùng.");
    }

    @FXML
    public void handleViewFriends() {
        // TODO: [Track 3 - Cường] Hiển thị danh sách bạn bè trực tiếp và 'bạn của bạn' (Direct & 2nd-degree)
        showAlert(Alert.AlertType.INFORMATION, "Thông báo", "Chức năng xem danh sách bạn bè.");
    }

    @FXML
    public void handleDeleteUser() {
        // TODO: [Track 3 - Cường] Xóa người dùng khỏi CSDL
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            userList.remove(selected);
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
