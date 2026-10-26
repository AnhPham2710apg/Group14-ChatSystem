package com.group14.admin.controllers;

import com.group14.common.models.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class AdminDashboardController implements Initializable {

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, Integer> colId;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colFullName;
    @FXML private TableColumn<User, String> colEmail;
    @FXML private TableColumn<User, String> colGender;
    @FXML private TableColumn<User, LocalDate> colDob;
    @FXML private TableColumn<User, String> colStatus;
    @FXML private TableColumn<User, String> colCreatedAt;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;

    private final ObservableList<User> masterUserList = FXCollections.observableArrayList(
            new User(1, "admin", "Quản Trị Viên Hệ Thống", "admin@group14.hcmus.edu.vn", "OTHER", LocalDate.of(1995, 1, 1), "ACTIVE", "2026-01-10"),
            new User(2, "nguyenvana", "Nguyễn Văn An", "an.nguyen@gmail.com", "MALE", LocalDate.of(2004, 3, 15), "ACTIVE", "2026-01-15"),
            new User(3, "tranthib", "Trần Thị Bình", "binh.tran@gmail.com", "FEMALE", LocalDate.of(2004, 7, 22), "ACTIVE", "2026-02-01"),
            new User(4, "levanc", "Lê Văn Cường", "cuong.le@gmail.com", "MALE", LocalDate.of(2003, 11, 5), "ACTIVE", "2026-02-14"),
            new User(5, "phamthid", "Phạm Thị Dung", "dung.pham@gmail.com", "FEMALE", LocalDate.of(2004, 9, 30), "ACTIVE", "2026-03-05"),
            new User(6, "hoangvane", "Hoàng Văn Em", "em.hoang@gmail.com", "MALE", LocalDate.of(2005, 2, 18), "ACTIVE", "2026-03-20"),
            new User(7, "spammer01", "Tài Khoản Spam Quảng Cáo", "spam01@badmail.com", "OTHER", LocalDate.of(2000, 1, 1), "LOCKED", "2026-04-01")
    );

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colId.setCellValueFactory(new PropertyValueFactory<>("userId"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colGender.setCellValueFactory(new PropertyValueFactory<>("gender"));
        colDob.setCellValueFactory(new PropertyValueFactory<>("dob"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colCreatedAt.setCellValueFactory(new PropertyValueFactory<>("createdAt"));

        statusFilterCombo.setItems(FXCollections.observableArrayList("Tất cả", "ACTIVE", "LOCKED"));
        statusFilterCombo.getSelectionModel().selectFirst();

        // Tim kiem va loc dong theo thoi gian thuc
        FilteredList<User> filteredData = new FilteredList<>(masterUserList, p -> true);

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(user -> matchesFilter(user, newValue, statusFilterCombo.getValue()));
        });

        statusFilterCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(user -> matchesFilter(user, searchField.getText(), newValue));
        });

        SortedList<User> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(userTable.comparatorProperty());
        userTable.setItems(sortedData);
    }

    private boolean matchesFilter(User user, String searchText, String statusChoice) {
        boolean matchStatus = true;
        if (statusChoice != null && !statusChoice.equals("Tất cả")) {
            matchStatus = user.getStatus().equalsIgnoreCase(statusChoice);
        }

        boolean matchSearch = true;
        if (searchText != null && !searchText.trim().isEmpty()) {
            String lower = searchText.toLowerCase().trim();
            matchSearch = user.getUsername().toLowerCase().contains(lower) || 
                          user.getFullName().toLowerCase().contains(lower) ||
                          user.getEmail().toLowerCase().contains(lower);
        }

        return matchStatus && matchSearch;
    }

    @FXML
    public void handleLockUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng trên bảng để khóa!");
            return;
        }
        if ("LOCKED".equalsIgnoreCase(selected.getStatus())) {
            showAlert(Alert.AlertType.INFORMATION, "Thông báo", "Tài khoản [" + selected.getUsername() + "] đã bị khóa trước đó rồi.");
            return;
        }
        selected.setStatus("LOCKED");
        userTable.refresh();
        showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã khóa tài khoản [" + selected.getUsername() + "] thành công.");
    }

    @FXML
    public void handleUnlockUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng trên bảng để mở khóa!");
            return;
        }
        selected.setStatus("ACTIVE");
        userTable.refresh();
        showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã mở khóa tài khoản [" + selected.getUsername() + "] thành công.");
    }

    @FXML
    public void handleChangePassword() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng để đổi mật khẩu!");
            return;
        }
        TextInputDialog dialog = new TextInputDialog("MatKhauMoi@2026");
        dialog.setTitle("Đổi mật khẩu người dùng");
        dialog.setHeaderText("Đặt mật khẩu mới cho tài khoản: " + selected.getUsername());
        dialog.setContentText("Nhập mật khẩu mới:");
        dialog.showAndWait().ifPresent(newPass -> {
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã cập nhật mật khẩu cho [" + selected.getUsername() + "] thành công!");
        });
    }

    @FXML
    public void handleViewFriends() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng để xem danh sách bạn bè!");
            return;
        }
        showAlert(Alert.AlertType.INFORMATION, "Danh sách bạn bè", 
                "Bạn bè trực tiếp của [" + selected.getFullName() + "]:\n- Trần Thị Bình (Bạn thân)\n- Lê Văn Cường\n\nSố lượng Bạn của bạn (Bậc 2): 4 người.");
    }

    @FXML
    public void handleDeleteUser() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng chọn 1 người dùng để xóa!");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Bạn có chắc chắn muốn xóa vĩnh viễn người dùng [" + selected.getUsername() + "]?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Xác nhận xóa");
        confirm.showAndWait().ifPresent(res -> {
            if (res == ButtonType.YES) {
                masterUserList.remove(selected);
                showAlert(Alert.AlertType.INFORMATION, "Đã xóa", "Đã xóa người dùng thành công.");
            }
        });
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
