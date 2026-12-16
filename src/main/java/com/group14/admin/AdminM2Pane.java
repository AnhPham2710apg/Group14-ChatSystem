package com.group14.admin;

import com.google.gson.JsonObject;
import com.group14.user.services.AccountClient;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Live screens for B06, B07 and the administrator side of G04. */
final class AdminM2Pane extends VBox implements AutoCloseable {
    enum View {
        ACTIVITY, MONTHLY_ACTIVITY, SPAM, GROUPS
    }

    private final AccountClient client;
    private final View view;
    private final TableView<JsonObject> rows = new TableView<>();
    private final TableView<JsonObject> members = new TableView<>();
    private final Label status = new Label();
    private final Label groupName = new Label("Chọn một nhóm để xem thành viên");
    private final TextField query = new TextField();
    private final TextField threshold = new TextField();
    private final TextField year;
    private final ComboBox<String> sort = new ComboBox<>();
    private final ComboBox<String> comparator = new ComboBox<>();
    private final ComboBox<String> reportStatus = new ComboBox<>();
    private final DatePicker from = new DatePicker();
    private final DatePicker through = new DatePicker();
    private final Button next = new Button("Trang tiếp");
    private final Button lock = new Button("Khóa tài khoản");
    private final Button dismiss = new Button("Bỏ qua báo cáo");
    private final AutoCloseable groupUpdates;
    private String nextCursor;
    private int requestId;
    private int detailRequestId;
    private Alert activeConfirmation;
    private boolean closed;
    private boolean resolving;

    AdminM2Pane(AccountClient client, View view) {
        super(14);getStyleClass().add("live-admin-page");
        var heading=new Label(switch(view){case ACTIVITY->"Hoạt động";case MONTHLY_ACTIVITY->"Biểu đồ hoạt động";case SPAM->"Báo cáo spam";case GROUPS->"Nhóm chat";});heading.getStyleClass().add("application-page-title");getChildren().add(heading);
        this.client = client;
        this.view = view;
        for(var box:java.util.List.of(sort,comparator,reportStatus))com.group14.common.ui.ChoiceLabels.apply(box);
        com.group14.common.ui.TableSizing.install(rows);com.group14.common.ui.TableSizing.install(members);
        rows.setId("adminM2Rows");rows.setPlaceholder(new Label("Không có dữ liệu phù hợp."));
        members.setId("adminGroupMembers");members.setPlaceholder(new Label("Chọn một nhóm để xem thành viên."));
        var now = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        year = new TextField(Integer.toString(now.getYear()));
        query.setPromptText(switch (view) {
            case GROUPS -> "Tên nhóm";
            case SPAM -> "Tên đăng nhập hoặc email người báo, bị báo";
            default -> "Họ tên hoặc tên đăng nhập";
        });
        threshold.setPromptText("Số lượt mở");
        threshold.setPrefColumnCount(8);
        year.setPrefColumnCount(6);
        if (view == View.ACTIVITY) {
            from.setValue(now.minusDays(30));
            through.setValue(now);
        }

        var controls = new FlowPane(8, 8);controls.getStyleClass().add("live-admin-filters");
        Button refresh = new Button("Áp dụng");
        refresh.getStyleClass().add("primary");
        lock.getStyleClass().add("danger-outline");
        refresh.setOnAction(event -> load(null));
        next.setOnAction(event -> load(nextCursor));
        next.setDisable(true);
        status.setWrapText(true);
        getChildren().add(controls);

        switch (view) {
            case ACTIVITY -> {
                sort.getItems().setAll("NAME_ASC", "NAME_DESC", "CREATED_ASC", "CREATED_DESC",
                        "OPENS_ASC", "OPENS_DESC");
                sort.setValue("NAME_ASC");
                comparator.getItems().setAll("ALL", "LT", "EQ", "GT", "GE", "LE");
                comparator.setValue("ALL");
                controls.getChildren().addAll(new Label("Từ"), from, new Label("Đến"), through, query,
                        new Label("Số lượt mở"), comparator, threshold, new Label("Sắp xếp"), sort);
                column(rows, "Tên đăng nhập", "username");
                column(rows, "Họ tên", "fullName");
                column(rows, "Ngày tạo", "createdAt");
                column(rows, "Lượt mở", "openCount");
                column(rows, "Người đã nhắn", "directChatCount");
                column(rows, "Nhóm đã nhắn", "groupChatCount");
            }
            case MONTHLY_ACTIVITY -> controls.getChildren().addAll(new Label("Năm"), year);
            case SPAM -> {
                sort.getItems().setAll("CREATED_DESC", "CREATED_ASC", "USERNAME_ASC", "USERNAME_DESC");
                sort.setValue("CREATED_DESC");
                reportStatus.getItems().setAll("PENDING", "PROCESSED", "DISMISSED", "ALL");
                reportStatus.setValue("PENDING");
                controls.getChildren().addAll(new Label("Từ"), from, new Label("Đến"), through, query,
                        new Label("Trạng thái"), reportStatus, new Label("Sắp xếp"), sort);
                column(rows, "Mã", "reportId");
                column(rows, "Người báo cáo", "reporterUsername");
                column(rows, "Người bị báo", "reportedUsername");
                column(rows, "Lý do", "reasonCode");
                column(rows, "Mô tả", "reasonDetail");
                column(rows, "Trạng thái", "status");
                column(rows, "Ngày gửi", "createdAt");
                column(rows, "Ngày xử lý", "processedAt");
            }
            case GROUPS -> {
                sort.getItems().setAll("NAME_ASC", "NAME_DESC", "CREATED_ASC", "CREATED_DESC");
                sort.setValue("NAME_ASC");
                controls.getChildren().addAll(query, new Label("Sắp xếp"), sort);
                column(rows, "ID", "groupId");
                column(rows, "Tên nhóm", "name");
                column(rows, "Ngày tạo", "createdAt");
                column(rows, "Ngày đóng", "closedAt");
                var encryption = new TableColumn<JsonObject, String>("Mã hóa");
                encryption.setCellValueFactory(row -> new ReadOnlyStringWrapper(
                        row.getValue().get("encrypted").getAsBoolean() ? "Đã bật" : "Chưa bật"));
                encryption.setSortable(false);
                com.group14.common.ui.TableSizing.column(encryption,"encrypted");rows.getColumns().add(encryption);
                column(members, "ID", "userId");
                column(members, "Tên đăng nhập", "username");
                column(members, "Họ tên", "fullName");
                column(members, "Vai trò", "role");
                column(members, "Tài khoản", "status");
                members.setPrefHeight(180);
            }
        }
        controls.getChildren().add(refresh);
        if (view != View.MONTHLY_ACTIVITY) {
            getChildren().addAll(rows, next);
            setVgrow(rows, Priority.ALWAYS);
        }
        if (view == View.GROUPS) {
            getChildren().addAll(groupName, members);
            rows.getSelectionModel().selectedItemProperty().addListener((observable, oldGroup, newGroup) ->
                    loadMembers(newGroup));
        }
        if (view == View.SPAM) {
            lock.setOnAction(event -> resolve("PROCESSED"));
            dismiss.setOnAction(event -> resolve("DISMISSED"));
            rows.getSelectionModel().selectedItemProperty().addListener((observable, oldReport, newReport) ->
                    updateReportButtons());
            getChildren().add(new FlowPane(8, 8, lock, dismiss));
            updateReportButtons();
        }
        getChildren().add(status);
        groupUpdates = view == View.GROUPS
                ? client.subscribe("GROUP.CHANGED", event -> load(null))
                : () -> {};
        load(null);
    }

    private void load(String cursor) {
        int request = ++requestId;
        next.setDisable(true);
        String selectedGroup = value(rows.getSelectionModel().getSelectedItem(), "groupId");
        try {
            JsonObject requestBody = new JsonObject();
            if (cursor != null) {
                requestBody.addProperty("cursor", cursor);
            }
            switch (view) {
                case ACTIVITY -> {
                    dateRange(requestBody);
                    requestBody.addProperty("query", query.getText());
                    requestBody.addProperty("sort", sort.getValue());
                    if (!"ALL".equals(comparator.getValue())) {
                        requestBody.addProperty("comparator", comparator.getValue());
                        requestBody.addProperty("threshold", Integer.parseInt(threshold.getText()));
                    }
                }
                case MONTHLY_ACTIVITY -> {
                    requestBody.addProperty("year", Integer.parseInt(year.getText()));
                    requestBody.addProperty("type", "ACTIVITY");
                }
                case SPAM -> {
                    dateRange(requestBody);
                    requestBody.addProperty("username", query.getText());
                    requestBody.addProperty("sort", sort.getValue());
                    requestBody.addProperty("status", reportStatus.getValue());
                }
                case GROUPS -> {
                    requestBody.addProperty("query", query.getText());
                    requestBody.addProperty("sort", sort.getValue());
                }
            }
            String action = switch (view) {
                case ACTIVITY -> "ADMIN.ACTIVITY.LIST";
                case MONTHLY_ACTIVITY -> "ADMIN.STATS.MONTHLY";
                case SPAM -> "ADMIN.SPAM.LIST";
                case GROUPS -> "ADMIN.GROUPS.LIST";
            };
            request(action, requestBody, error -> {
                if (request == requestId) {
                    status.setText(message(error));
                    next.setDisable(nextCursor == null);
                }
            }, response -> {
                if (request != requestId) {
                    return;
                }
                status.setText("");
                if (view == View.MONTHLY_ACTIVITY) {
                    showChart(response);
                } else {
                    rows.getItems().clear();
                    response.getAsJsonArray("items").forEach(item -> rows.getItems().add(item.getAsJsonObject()));
                    if (view == View.GROUPS) {
                        rows.getItems().stream().filter(row -> selectedGroup.equals(value(row, "groupId")))
                                .findFirst().ifPresent(rows.getSelectionModel()::select);
                    }
                    nextCursor = value(response, "nextCursor");
                    if (nextCursor.isEmpty()) {
                        nextCursor = null;
                    }
                    next.setDisable(nextCursor == null);
                }
            });
        } catch (IllegalArgumentException invalid) {
            status.setText("Kiểm tra lại năm hoặc ngưỡng lọc.");
            next.setDisable(nextCursor == null);
        }
    }

    private void dateRange(JsonObject payload) {
        if (from.getValue() != null) {
            payload.addProperty("from", from.getValue().toString());
        }
        if (through.getValue() != null) {
            payload.addProperty("until", through.getValue().plusDays(1).toString());
        }
    }

    private void showChart(JsonObject response) {
        getChildren().removeIf(node -> node instanceof BarChart);
        var category = new CategoryAxis();
        category.setLabel("Tháng");category.setAnimated(false);
        var number = new NumberAxis();
        number.setLabel("Tài khoản có mở ứng dụng");number.setAnimated(false);number.setMinorTickVisible(false);
        var chart = new BarChart<String, Number>(category, number);
        chart.setLegendVisible(false);chart.setAnimated(false);chart.setTitle("Hoạt động theo tháng");
        var series = new XYChart.Series<String, Number>();
        response.getAsJsonArray("items").forEach(item -> {
            var month = item.getAsJsonObject();
            series.getData().add(new XYChart.Data<>(value(month, "month"), month.get("count").getAsLong()));
        });
        chart.getData().add(series);
        setVgrow(chart, Priority.ALWAYS);
        getChildren().add(2, chart);
    }

    private void loadMembers(JsonObject group) {
        int request = ++detailRequestId;
        members.getItems().clear();
        if (group == null) {
            groupName.setText("Chọn một nhóm để xem thành viên");
            return;
        }
        groupName.setText(value(group, "name") + " · Thành viên và vai trò");
        var payload = new JsonObject();
        payload.addProperty("groupId", group.get("groupId").getAsInt());
        request("ADMIN.GROUPS.GET", payload, error -> {
            if (request == detailRequestId) {
                status.setText(message(error));
            }
        }, response -> {
            if (request == detailRequestId) {
                groupName.setText(value(response.getAsJsonObject("group"), "name") + " · Thành viên và vai trò");
                response.getAsJsonArray("members").forEach(item -> members.getItems().add(item.getAsJsonObject()));
            }
        });
    }

    private void resolve(String resolution) {
        JsonObject report = rows.getSelectionModel().getSelectedItem();
        if (closed || resolving || report == null || !"PENDING".equals(value(report, "status"))) {
            return;
        }
        if ("PROCESSED".equals(resolution)) {
            var confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                    "Khóa tài khoản @" + value(report, "reportedUsername") + " và xử lý các báo cáo đang chờ?",
                    ButtonType.OK, ButtonType.CANCEL);
            confirmation.getDialogPane().setId("resolveSpamDialog");activeConfirmation=confirmation;
            try {
                if(com.group14.common.ui.AppDialogs.prepare(confirmation,getScene().getWindow()).showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            } finally {if(activeConfirmation==confirmation)activeConfirmation=null;}
            if(closed)return;
        }
        resolving = true;
        updateReportButtons();
        var payload = new JsonObject();
        payload.addProperty("reportId", report.get("reportId").getAsInt());
        payload.addProperty("resolution", resolution);
        request("ADMIN.SPAM.RESOLVE", payload, error -> {
            resolving = false;
            status.setText(message(error));
            updateReportButtons();
        }, response -> {
            resolving = false;
            load(null);
            updateReportButtons();
        });
    }

    private void updateReportButtons() {
        boolean enabled = !resolving && "PENDING".equals(value(rows.getSelectionModel().getSelectedItem(), "status"));
        lock.setDisable(!enabled);
        dismiss.setDisable(!enabled);
    }

    private void request(String action, JsonObject payload, Consumer<Throwable> failure, Consumer<JsonObject> done) {
        client.request(action, payload).whenCompleteAsync((result, error) -> {
            if (!closed) {
                if (error == null) {
                    done.accept(result);
                } else {
                    failure.accept(error);
                }
            }
        }, Platform::runLater);
    }

    private static void column(TableView<JsonObject> view, String label, String key) {
        var column = new TableColumn<JsonObject, String>(label);
        column.setCellValueFactory(row -> new ReadOnlyStringWrapper(
                java.util.Set.of("role", "status").contains(key)
                        ? com.group14.common.ui.ChoiceLabels.text(value(row.getValue(), key))
                        : value(row.getValue(), key)));
        column.setSortable(false);
        com.group14.common.ui.TableSizing.column(column,key);
        column.setCellFactory(c->new javafx.scene.control.TableCell<>(){
            @Override protected void updateItem(String text,boolean empty){super.updateItem(text,empty);setText(empty?null:text);setTooltip(empty||text==null||text.isBlank()?null:new javafx.scene.control.Tooltip(text));}
        });
        view.getColumns().add(column);
    }

    private static String value(JsonObject row, String key) {
        var field = row == null ? null : row.get(key);
        return field == null || field.isJsonNull() ? "" : field.getAsString();
    }

    private static String message(Throwable error) {
        while (error instanceof CompletionException && error.getCause() != null) {
            error = error.getCause();
        }
        return error.getMessage() != null ? error.getMessage() : "Không thể hoàn tất yêu cầu.";
    }

    @Override
    public void close() {
        closed = true;
        if(activeConfirmation!=null){var previous=activeConfirmation;activeConfirmation=null;previous.close();}
        try {
            groupUpdates.close();
        } catch (Exception unexpected) {
            System.err.println("Admin group subscription could not be closed.");
        }
    }
}
