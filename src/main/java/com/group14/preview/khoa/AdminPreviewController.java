package com.group14.preview.khoa;

import com.group14.common.ui.AppDialogs;
import com.group14.preview.anh.PreviewLayout;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Điều hướng, dữ liệu mẫu và sắp xếp cho bản xem trước. */
public class AdminPreviewController {
    private record MemberRow(String username, String fullName, String role) {
        boolean isAdmin() { return "OWNER".equals(role) || "ADMIN".equals(role); }
    }
    private record GroupRow(String name, LocalDate created, List<MemberRow> people) {
        int members() { return people.size(); }
        String admin() { return people.stream().filter(MemberRow::isAdmin)
                .map(MemberRow::username).collect(Collectors.joining(", ")); }
    }
    private record ReportRow(LocalDate date, String reporter, String reported, String reason, String status) {}
    private record RegistrationRow(String username, String name, String email, LocalDate created) {}
    private record ActivityRow(String username, String name, LocalDate created, int opens, int people, int groups) {}
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    @FXML private StackPane content;
    @FXML private Label pageTitle;
    @FXML private ScrollPane pageScroll;
    @FXML private void initialize() { showGroups(); }
    @FXML private void showGroups() { show(0); }
    @FXML private void showReports() { show(1); }
    @FXML private void showRegistrations() { show(2); }
    @FXML private void showActivity() { show(3); }
    @FXML private void showRegistrationsChart() { show(4); }
    @FXML private void showActivityChart() { show(5); }
    public void showPage(int page) {
        if(page<0 || page>5) throw new IllegalArgumentException("Unknown admin page");
        show(page);
    }
    private void show(int page) {
        VBox view = switch (page) {
            case 0 -> groups(); case 1 -> reports(); case 2 -> registrations(); case 3 -> activity();
            case 4 -> chart("Đăng ký mới theo tháng", "Số tài khoản", new int[]{8,12,10,16,13,20,17,22,19,24,18,21});
            default -> chart("Người mở ứng dụng theo tháng", "Số người", new int[]{12,17,15,23,26,21,29,32,27,35,31,38});
        };
        String[] names = {"Danh sách nhóm chat", "Báo cáo spam", "Người dùng đăng ký mới", "Người dùng hoạt động", "Biểu đồ đăng ký mới", "Biểu đồ người dùng hoạt động"};
        pageTitle.setText(names[page]);
        content.getChildren().setAll(view);
        pageScroll.setVvalue(pageScroll.getVmin());
    }
    private VBox groups() {
        TableView<GroupRow> table = new TableView<>();
        addColumn(table, "Tên nhóm", GroupRow::name).setMinWidth(180);
        addDateColumn(table, "Ngày tạo", GroupRow::created);
        addColumn(table, "Thành viên", GroupRow::members);
        addColumn(table, "Quản trị viên", GroupRow::admin).setMinWidth(180);
        table.getItems().addAll(
            new GroupRow("Nhóm học lập trình Java", LocalDate.of(2026, 11, 1), List.of(
                new MemberRow("minh.nguyen", "Nguyễn Tiến Minh", "OWNER"),
                new MemberRow("lan.tran", "Trần Ngọc Lan", "ADMIN"),
                new MemberRow("khoa.bui", "Bùi Nguyễn Đăng Khoa", "MEMBER"),
                new MemberRow("anh.pham", "Phạm Nhựt Anh", "MEMBER"))),
            new GroupRow("Bạn bè", LocalDate.of(2026, 10, 28), List.of(
                new MemberRow("lan.tran", "Trần Ngọc Lan", "OWNER"),
                new MemberRow("minh.nguyen", "Nguyễn Tiến Minh", "MEMBER"),
                new MemberRow("khoa.bui", "Bùi Nguyễn Đăng Khoa", "MEMBER"))),
            new GroupRow("Đồ án cuối kỳ", LocalDate.of(2026, 10, 20), List.of(
                new MemberRow("anh.pham", "Phạm Nhựt Anh", "OWNER"),
                new MemberRow("khoa.bui", "Bùi Nguyễn Đăng Khoa", "ADMIN"),
                new MemberRow("minh.nguyen", "Nguyễn Tiến Minh", "MEMBER"),
                new MemberRow("lan.tran", "Trần Ngọc Lan", "MEMBER"),
                new MemberRow("mai.nguyen", "Nguyễn Mai", "MEMBER"))));
        configureTable(table);
        Button members = new Button("Xem thành viên");
        members.getStyleClass().add("primary");
        members.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        members.setOnAction(e -> showGroupPeople(table, false));
        Button admins = new Button("Xem quản trị viên");
        admins.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        admins.setOnAction(e -> showGroupPeople(table, true));
        return loadPage("groups.fxml", 2, table, members, admins);
    }

    private void showGroupPeople(TableView<GroupRow> groups, boolean adminsOnly) {
        GroupRow selected = groups.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(adminsOnly ? "Quản trị viên nhóm" : "Thành viên nhóm");
        dialog.setHeaderText((adminsOnly ? "Quản trị viên · " : "Thành viên · ") + selected.name());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStyleClass().add("group-people-dialog");
        TableView<MemberRow> people = new TableView<>();
        people.setId("groupPeopleTable");
        addColumn(people, "Tên đăng nhập", MemberRow::username);
        addColumn(people, "Họ và tên", MemberRow::fullName);
        addColumn(people, "Vai trò", MemberRow::role);
        people.getItems().setAll(selected.people().stream().filter(p -> !adminsOnly || p.isAdmin()).toList());
        people.setPlaceholder(new Label("Không có thành viên để hiển thị"));
        people.setPrefHeight(220);
        people.getColumns().get(0).setPrefWidth(160);
        people.getColumns().get(1).setPrefWidth(250);
        configureTable(people);
        Label note = new Label("Dữ liệu minh họa · OWNER được tính trong danh sách quản trị viên.");
        note.setWrapText(true);
        VBox body = new VBox(10, note, people);
        dialog.getDialogPane().setContent(body);
        AppDialogs.prepare(dialog, groups.getScene().getWindow()).showAndWait();
    }

    private VBox reports() {
        TableView<ReportRow> table = new TableView<>();
        addDateColumn(table, "Thời gian", ReportRow::date);
        addColumn(table, "Người báo cáo", ReportRow::reporter);
        addColumn(table, "Tài khoản bị báo cáo", ReportRow::reported);
        addColumn(table, "Lý do", ReportRow::reason).setMinWidth(192);
        addColumn(table, "Trạng thái", ReportRow::status);
        table.getItems().addAll(new ReportRow(LocalDate.of(2026, 11, 5), "lan.tran", "user123", "Tin nhắn quảng cáo", "Chờ xử lý"),
            new ReportRow(LocalDate.of(2026, 11, 3), "minh.nguyen", "demo99", "Tin nhắn không mong muốn", "Chờ xử lý"));
        configureTable(table);
        Button lock = new Button("Khóa tài khoản");
        lock.getStyleClass().add("danger");
        lock.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        lock.setOnAction(e -> previewAccountLock(table));
        return loadPage("reports.fxml", 2, table, lock);
    }

    private VBox registrations() {
        TableView<RegistrationRow> table = new TableView<>();
        addColumn(table, "Tên đăng nhập", RegistrationRow::username);
        addColumn(table, "Họ và tên", RegistrationRow::name);
        addColumn(table, "Email", RegistrationRow::email).setMinWidth(175);
        addDateColumn(table, "Ngày tạo", RegistrationRow::created);
        table.getItems().addAll(new RegistrationRow("lan.tran", "Trần Ngọc Lan", "lan@example.com", LocalDate.of(2026, 11, 5)),
            new RegistrationRow("minh.nguyen", "Nguyễn Minh", "minh@example.com", LocalDate.of(2026, 11, 3)));
        configureTable(table);
        return loadPage("registrations.fxml", 2, table);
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
        return loadPage("activity.fxml", 3, table);
    }

    private VBox chart(String title, String axisTitle, int[] values) {
        try {
            FXMLLoader loader = pageLoader("chart.fxml");
            VBox view = loader.load();
            @SuppressWarnings("unchecked") BarChart<String, Number> chart = (BarChart<String, Number>) loader.getNamespace().get("chart");
            NumberAxis count = (NumberAxis) chart.getYAxis();
            chart.setTitle(title);
            count.setLabel(axisTitle);
            count.setAutoRanging(false);
            count.setUpperBound((Arrays.stream(values).max().orElseThrow() / 5 + 1) * 5);
            count.setTickUnit(5);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            for (int i = 0; i < values.length; i++) series.getData().add(new XYChart.Data<>(String.valueOf(i + 1), values[i]));
            chart.getData().add(series);
            configureFilters(loader, 1);
            return view;
        } catch (java.io.IOException e) { throw new IllegalStateException("Không thể tải giao diện biểu đồ", e); }
    }

    private FXMLLoader pageLoader(String file) {
        return new FXMLLoader(getClass().getResource("/com/group14/preview/khoa/" + file));
    }
    private VBox loadPage(String file, int filterColumns, TableView<?> table, Button... actions) {
        try {
            FXMLLoader loader = pageLoader(file);
            VBox view = loader.load();
            VBox tableSlot = (VBox) loader.getNamespace().get("tableSlot");
            table.setMinHeight(230);
            table.setPrefHeight(320);
            tableSlot.getChildren().add(table);
            FlowPane actionSlot = (FlowPane) loader.getNamespace().get("actionSlot");
            if (actionSlot != null) actionSlot.getChildren().addAll(actions);
            configureFilters(loader, filterColumns);
            return view;
        } catch (java.io.IOException e) { throw new IllegalStateException("Không thể tải giao diện " + file, e); }
    }
    private void configureFilters(FXMLLoader loader, int columns) {
        GridPane filters = (GridPane) loader.getNamespace().get("filters");
        for (var node : filters.getChildren()) {
            if (node instanceof VBox field
                    && field.getChildren().getFirst() instanceof Label label
                    && field.getChildren().getLast() instanceof Control control) {
                label.setLabelFor(control);
                control.setMaxWidth(Double.MAX_VALUE);
            }
        }
        PreviewLayout.configure(filters, columns);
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
        Text header = new Text(heading);
        header.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13px; -fx-font-weight: bold;");
        // 32px horizontal padding plus sorting indicator and skin insets.
        double width = Math.max(110, Math.ceil(header.getLayoutBounds().getWidth()) + 54);
        col.setMinWidth(width);
        col.setPrefWidth(Math.max(145, width));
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
        double minimumColumns = table.getColumns().stream().mapToDouble(TableColumn::getMinWidth).sum();
        table.widthProperty().addListener((obs, before, after) -> {
            // Reserve room for the skin insets and the vertical scrollbar.
            var policy = after.doubleValue() >= minimumColumns + 20
                    ? TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
                    : TableView.UNCONSTRAINED_RESIZE_POLICY;
            if (table.getColumnResizePolicy() != policy) table.setColumnResizePolicy(policy);
        });
    }
    private void previewAccountLock(TableView<ReportRow> table) {
        ReportRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Alert alert = new Alert(Alert.AlertType.INFORMATION,
                "Dữ liệu minh họa. Thao tác này không khóa tài khoản.", ButtonType.CLOSE);
        alert.setTitle("Khóa tài khoản");
        alert.setHeaderText("Khóa tài khoản · @" + selected.reported());
        AppDialogs.prepare(alert, table.getScene().getWindow()).showAndWait();
    }
}
