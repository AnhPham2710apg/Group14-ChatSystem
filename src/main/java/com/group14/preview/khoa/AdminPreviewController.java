package com.group14.preview.khoa;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

/** Điều hướng, dữ liệu mẫu và sắp xếp cho bản xem trước. */
public class AdminPreviewController {
    private record GroupRow(String name, LocalDate created, int members, String admin) {}
    private record ReportRow(LocalDate date, String reporter, String reported, String reason, String status) {}
    private record RegistrationRow(String username, String name, String email, LocalDate created) {}
    private record ActivityRow(String username, String name, LocalDate created, int opens, int people, int groups) {}
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    @FXML private StackPane content;
    @FXML private Label pageTitle;
    @FXML private void initialize() { showGroups(); }
    @FXML private void showGroups() { show(0); }
    @FXML private void showReports() { show(1); }
    @FXML private void showRegistrations() { show(2); }
    @FXML private void showActivity() { show(3); }
    @FXML private void showRegistrationsChart() { show(4); }
    @FXML private void showActivityChart() { show(5); }
    private void show(int page) {
        VBox view = switch (page) {
            case 0 -> groups(); case 1 -> reports(); case 2 -> registrations(); case 3 -> activity();
            case 4 -> chart("Đăng ký mới theo tháng", "Số tài khoản", new int[]{8,12,10,16,13,20,17,22,19,24,18,21});
            default -> chart("Người mở ứng dụng theo tháng", "Số người", new int[]{12,17,15,23,26,21,29,32,27,35,31,38});
        };
        String[] names = {"Danh sách nhóm chat", "Báo cáo spam", "Người dùng đăng ký mới", "Người dùng hoạt động", "Biểu đồ đăng ký mới", "Biểu đồ người dùng hoạt động"};
        pageTitle.setText(names[page]); content.getChildren().setAll(view);
    }
    private VBox groups() {
        TableView<GroupRow> table = new TableView<>();
        addColumn(table, "Tên nhóm", GroupRow::name);
        addDateColumn(table, "Ngày tạo", GroupRow::created);
        addColumn(table, "Thành viên", GroupRow::members);
        addColumn(table, "Quản trị viên", GroupRow::admin);
        table.getItems().addAll(new GroupRow("Nhóm học lập trình Java", LocalDate.of(2026, 11, 1), 4, "minh.nguyen"),
            new GroupRow("Bạn bè", LocalDate.of(2026, 10, 28), 3, "lan.tran"),
            new GroupRow("Đồ án cuối kỳ", LocalDate.of(2026, 10, 20), 5, "anh.pham"));
        configureTable(table);
        Button members = new Button("Xem thành viên");
        members.setOnAction(e -> detail(table, "Thành viên nhóm", "Danh sách thành viên sẽ được kết nối với dữ liệu nhóm ở giai đoạn sau."));
        Button admins = new Button("Xem quản trị viên");
        admins.setOnAction(e -> detail(table, "Quản trị viên nhóm", "Thông tin quản trị viên có trong cột Quản trị viên của bảng mẫu."));
        return loadPage("groups.fxml", table, members, admins);
    }

    private VBox reports() {
        TableView<ReportRow> table = new TableView<>();
        addDateColumn(table, "Thời gian", ReportRow::date);
        addColumn(table, "Người báo cáo", ReportRow::reporter);
        addColumn(table, "Tài khoản bị báo cáo", ReportRow::reported);
        addColumn(table, "Lý do", ReportRow::reason);
        addColumn(table, "Trạng thái", ReportRow::status);
        table.getItems().addAll(new ReportRow(LocalDate.of(2026, 11, 5), "lan.tran", "user123", "Tin nhắn quảng cáo", "Chờ xử lý"),
            new ReportRow(LocalDate.of(2026, 11, 3), "minh.nguyen", "demo99", "Tin nhắn không mong muốn", "Chờ xử lý"));
        configureTable(table);
        Button lock = new Button("Khóa tài khoản");
        lock.getStyleClass().add("primary");
        lock.setOnAction(e -> detail(table, "Khóa tài khoản", "Đây là bản xem trước. Chưa có tài khoản nào bị khóa."));
        return loadPage("reports.fxml", table, lock);
    }

    private VBox registrations() {
        TableView<RegistrationRow> table = new TableView<>();
        addColumn(table, "Tên đăng nhập", RegistrationRow::username);
        addColumn(table, "Họ và tên", RegistrationRow::name);
        addColumn(table, "Email", RegistrationRow::email);
        addDateColumn(table, "Ngày tạo", RegistrationRow::created);
        table.getItems().addAll(new RegistrationRow("lan.tran", "Trần Ngọc Lan", "lan@example.com", LocalDate.of(2026, 11, 5)),
            new RegistrationRow("minh.nguyen", "Nguyễn Minh", "minh@example.com", LocalDate.of(2026, 11, 3)));
        configureTable(table);
        return loadPage("registrations.fxml", table);
    }

    private VBox activity() {
        TableView<ActivityRow> table = new TableView<>();
        addColumn(table, "Tên đăng nhập", ActivityRow::username);
        addColumn(table, "Họ và tên", ActivityRow::name);
        addDateColumn(table, "Ngày tạo", ActivityRow::created);
        addColumn(table, "Lần mở ứng dụng", ActivityRow::opens);
        addColumn(table, "Người đã chat", ActivityRow::people);
        addColumn(table, "Nhóm đã chat", ActivityRow::groups);
        table.getItems().addAll(new ActivityRow("lan.tran", "Trần Ngọc Lan", LocalDate.of(2026, 11, 5), 8, 5, 2),
            new ActivityRow("minh.nguyen", "Nguyễn Minh", LocalDate.of(2026, 11, 3), 12, 7, 3));
        configureTable(table);
        return loadPage("activity.fxml", table);
    }

    private VBox chart(String title, String axisTitle, int[] values) {
        try {
            FXMLLoader loader = pageLoader("chart.fxml");
            VBox view = loader.load();
            @SuppressWarnings("unchecked") BarChart<String, Number> chart = (BarChart<String, Number>) loader.getNamespace().get("chart");
            NumberAxis count = (NumberAxis) chart.getYAxis();
            chart.setTitle(title); count.setLabel(axisTitle);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (int i = 0; i < values.length; i++) series.getData().add(new XYChart.Data<>(String.valueOf(i + 1), values[i]));
            chart.getData().add(series);
            populateChoices(loader);
            return view;
        } catch (java.io.IOException e) { throw new IllegalStateException("Không thể tải giao diện biểu đồ", e); }
    }

    private FXMLLoader pageLoader(String file) {
        return new FXMLLoader(getClass().getResource("/com/group14/preview/khoa/" + file));
    }
    private VBox loadPage(String file, TableView<?> table, Button... actions) {
        try {
            FXMLLoader loader = pageLoader(file);
            VBox view = loader.load();
            VBox tableSlot = (VBox) loader.getNamespace().get("tableSlot");
            tableSlot.getChildren().add(table); VBox.setVgrow(table, Priority.ALWAYS);
            HBox actionSlot = (HBox) loader.getNamespace().get("actionSlot");
            if (actionSlot != null) actionSlot.getChildren().addAll(actions);
            populateChoices(loader);
            return view;
        } catch (java.io.IOException e) { throw new IllegalStateException("Không thể tải giao diện " + file, e); }
    }
    private void populateChoices(FXMLLoader loader) {
        select(loader, "sortChoice", "Tên nhóm", "Ngày tạo");
        select(loader, "reportSort", "Thời gian", "Tên đăng nhập");
        select(loader, "userSort", "Họ tên", "Ngày tạo");
        select(loader, "comparison", "Bằng", "Nhỏ hơn", "Lớn hơn");
        select(loader, "yearChoice", "2026", "2025", "2024");
    }
    @SuppressWarnings("unchecked")
    private void select(FXMLLoader loader, String id, String... options) {
        ComboBox<String> box = (ComboBox<String>) loader.getNamespace().get(id);
        if (box != null) { box.getItems().setAll(options); box.getSelectionModel().selectFirst(); }
    }
    private <R, T> TableColumn<R, T> addColumn(TableView<R> table, String heading, Function<R, T> value) {
        TableColumn<R, T> col = new TableColumn<>(heading);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        col.setPrefWidth(160);
        table.getColumns().add(col);
        return col;
    }
    private <R> void addDateColumn(TableView<R> table, String heading, Function<R, LocalDate> value) {
        TableColumn<R, LocalDate> col = addColumn(table, heading, value);
        col.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : DATE_FORMAT.format(date));
            }
        });
    }
    private <R> void configureTable(TableView<R> table) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }
    private void detail(TableView<?> table, String title, String message) {
        if (table.getSelectionModel().getSelectedItem() == null) {
            new Alert(Alert.AlertType.INFORMATION, "Vui lòng chọn một dòng dữ liệu mẫu.", ButtonType.OK).showAndWait();
            return;
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title); alert.setHeaderText(title + " · Minh họa"); alert.showAndWait();
    }
}
