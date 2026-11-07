package com.group14.preview.anh;

import java.util.List;
import java.io.IOException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Self-contained, session-only wireframes for #21/#23. Never writes shared data. */
public final class AnhPreviewController {
    @FXML private BorderPane root;
    private final VBox workspace = new VBox(16);
    private final ListView<PreviewPage> navigation = new ListView<>();
    private final ComboBox<String> state = new ComboBox<>();
    private final Label feedback = new Label();
    private final ScrollPane contentScroll = new ScrollPane(workspace);
    private PreviewPage page = PreviewPage.USERS;

    @FXML public void initialize() {
        attach(root);
    }

    public void attach(BorderPane host) {
        root = host;
        navigation.setItems(FXCollections.observableArrayList(PreviewPage.values()));
        navigation.setPrefWidth(210);
        VBox rail = new VBox(18, label("NHÓM 14", "brand"), label("TÀI KHOẢN & NGƯỜI DÙNG", "caption"), navigation);
        rail.getStyleClass().add("rail");
        rail.setPrefWidth(230); VBox.setVgrow(navigation, Priority.ALWAYS);
        root.setLeft(rail);
        contentScroll.setFitToWidth(true);
        workspace.getStyleClass().add("workspace"); root.setCenter(contentScroll);
        state.getItems().addAll("Có dữ liệu", "Rỗng", "Lỗi", "Thành công"); state.setValue("Có dữ liệu");
        state.setAccessibleText("Trạng thái minh họa"); state.setOnAction(e -> render());
        navigation.getSelectionModel().selectedItemProperty().addListener((o,a,b) -> {
            if (b != null) { page = b; render(); }
        });
        navigation.getSelectionModel().selectFirst();
    }

    public void showPage(PreviewPage destination, String scenario) {
        navigation.getSelectionModel().select(destination); state.setValue(scenario); render();
    }

    public PreviewPage currentPage() { return page; }

    private void render() {
        workspace.getChildren().clear();
        contentScroll.setVvalue(0);
        boolean error = state.getValue().equals("Lỗi");
        feedback.setText(error ? "Trạng thái lỗi minh họa: kiểm tra các trường được đánh dấu bên dưới."
            : state.getValue().equals("Thành công") ? "Trạng thái thành công minh họa. Chưa ghi dữ liệu hoặc gửi email."
            : "Chọn thao tác để xem bố cục và phản hồi mẫu.");
        feedback.getStyleClass().setAll("label", error ? "error" : state.getValue().equals("Thành công") ? "success" : "caption");
        feedback.setWrapText(true);
        HBox stateBar = new HBox(10, label("Trạng thái preview", "caption"), state);
        stateBar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        stateBar.getStyleClass().add("state-bar");
        workspace.getChildren().addAll(label(page.section(), "caption"),
            label(page.title(), "title"),
            label("Prototype V1 · Dữ liệu giả lập trong phiên · Không kết nối DB, socket hoặc email", "notice"), stateBar);
        VBox panel = new VBox(16); panel.getStyleClass().add("panel");
        workspace.getChildren().addAll(panel, feedback);
        switch (page) {
            case USERS -> users(panel);
            case USER_CREATE, USER_EDIT -> accountForm(panel);
            case USER_DELETE -> confirm(panel, "Xóa tài khoản minhhoa01?", "Kiểm tra đúng tài khoản trước khi xác nhận.", "Xác nhận xóa");
            case USER_LOCK -> {
                panel.getChildren().addAll(label("Tài khoản: minhhoa01 · Người dùng minh họa", "section-title"),
                    field("Trạng thái hiện tại", combo("ACTIVE", "LOCKED")),
                    label("Chọn khóa hoặc mở khóa để xem trạng thái xác nhận mẫu.", "caption"),
                    actions(button("Khóa tài khoản", "danger", () -> state.setValue("Thành công")),
                            button("Mở khóa", "primary", () -> state.setValue("Thành công")), cancel()));
            }
            case ADMIN_PASSWORD -> accountForm(panel);
            case LOGIN_HISTORY -> logins(panel);
            case USER_FRIENDS -> friends(panel);
            case FRIEND_STATISTICS -> stats(panel);
            case LOGIN, REGISTER, PROFILE, CHANGE_PASSWORD, RESET_PASSWORD -> accountForm(panel);
        }
    }

    private void accountForm(VBox panel) {
        try {
            panel.getChildren().add(AccountFormController.load(page, state.getValue(), message -> {
                    feedback.setText(message);
                    feedback.getStyleClass().setAll("label", "caption");
                },
                destination -> navigation.getSelectionModel().select(destination),
                () -> state.setValue("Thành công")));
        } catch (IOException e) {
            throw new IllegalStateException("Could not load the Scene Builder account form", e);
        }
    }

    private void users(VBox panel) {
        panel.getChildren().addAll(PreviewLayout.fields(3, field("Tên hoặc username", text("Tìm người dùng")),
            field("Trạng thái", combo("Tất cả", "ACTIVE", "LOCKED")),
            field("Sắp xếp", combo("Tên A–Z", "Tên Z–A", "Ngày tạo mới nhất", "Ngày tạo cũ nhất"))),
            label("Bộ lọc chỉ thể hiện bố cục V1; chưa truy vấn dữ liệu.", "caption"),
            table(new String[]{"Username", "Họ tên", "Email", "Trạng thái", "Ngày tạo"}, new String[][]{
                {"minhhoa01", "Người dùng minh họa", "user01@example.test", "ACTIVE", "05/11/2026"},
                {"minhhoa02", "Tài khoản kiểm tra", "user02@example.test", "LOCKED", "04/11/2026"}}),
            label("Quản lý tài khoản", "form-section-title"),
            actions(go("Thêm",PreviewPage.USER_CREATE), go("Sửa",PreviewPage.USER_EDIT), go("Xóa",PreviewPage.USER_DELETE), go("Khóa / mở",PreviewPage.USER_LOCK)),
            label("Tra cứu và bảo mật", "form-section-title"),
            actions(go("Đổi mật khẩu",PreviewPage.ADMIN_PASSWORD), go("Lịch sử login",PreviewPage.LOGIN_HISTORY), go("Danh sách bạn",PreviewPage.USER_FRIENDS)));
    }
    private void logins(VBox panel) {
        panel.getChildren().addAll(PreviewLayout.fields(2, field("Phạm vi", combo("Tất cả tài khoản", "minhhoa01")),
            field("Thứ tự thời gian", combo("Mới nhất trước", "Cũ nhất trước"))),
            table(new String[]{"Thời gian", "Username", "Họ tên", "Kết quả"}, new String[][]{
                {"05/11/2026 09:30", "minhhoa01", "Người dùng minh họa", "SUCCESS"},
                {"05/11/2026 09:15", "minhhoa02", "Tài khoản kiểm tra", "FAILED"}}));
    }
    private void friends(VBox panel) {
        panel.getChildren().addAll(label("Bạn bè của minhhoa01", "section-title"),
            table(new String[]{"Username", "Họ tên", "Trạng thái"}, new String[][]{
                {"minhhoa02", "Bạn minh họa A", "Trực tuyến"}, {"minhhoa03", "Bạn minh họa B", "Ngoại tuyến"}}));
    }
    private void stats(VBox panel) {
        panel.getChildren().addAll(PreviewLayout.fields(2, field("Tên", text("Lọc theo họ tên")),
            field("Sắp xếp", combo("Tên A–Z", "Tên Z–A", "Ngày tạo mới nhất", "Ngày tạo cũ nhất")),
            field("Số bạn trực tiếp", combo("Bằng (=)", "Nhỏ hơn (<)", "Lớn hơn (>)")), field("Số lượng", text("0"))),
            table(new String[]{"Username", "Họ tên", "Bạn trực tiếp", "Tính cả bạn của bạn", "Ngày tạo"}, new String[][]{
                {"minhhoa01", "Người dùng minh họa", "2", "3", "05/11/2026"},
                {"minhhoa02", "Tài khoản kiểm tra", "1", "2", "04/11/2026"}}),
            label("Số liệu giả lập; định nghĩa cách đếm sẽ được nhóm chốt trong contract dữ liệu.", "caption"));
    }
    private void confirm(VBox panel, String title, String description, String action) {
        panel.getChildren().addAll(label(title,"section-title"), label(description,"caption"),
            actions(button(action,"danger", () -> state.setValue("Thành công")),cancel()));
    }
    private TableView<List<String>> table(String[] headers, String[][] rows) {
        TableView<List<String>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        for (int i=0; i<headers.length; i++) {
            final int column=i;
            TableColumn<List<String>,String> c=new TableColumn<>(headers[i]);
            Label header = label(headers[i], "table-heading");
            header.setMinWidth(0);
            header.setMinHeight(34);
            header.setPrefHeight(34);
            header.prefWidthProperty().bind(c.widthProperty().subtract(20));
            header.setTooltip(new Tooltip(headers[i]));
            c.setText(null); c.setGraphic(header);
            c.setCellValueFactory(v -> new SimpleStringProperty(v.getValue().get(column)));
            c.setMinWidth(90); c.setPrefWidth(headers.length > 4 ? 138 : 175); table.getColumns().add(c);
        }
        if (!state.getValue().equals("Rỗng")) for (String[] row:rows) table.getItems().add(List.of(row));
        table.setPlaceholder(label("Chưa có dữ liệu phù hợp. Thử thay đổi bộ lọc.","caption"));
        table.setPrefHeight(215); table.setMinHeight(170); table.setAccessibleText("Bảng dữ liệu minh họa");
        table.getSelectionModel().selectFirst();
        return table;
    }
    private VBox field(String title, Control control) {
        Label label=label(title,""); label.setLabelFor(control); control.setAccessibleText(title);
        control.setMaxWidth(Double.MAX_VALUE); VBox box=new VBox(6,label,control);
        box.setMinWidth(0); HBox.setHgrow(box,Priority.ALWAYS); return box;
    }
    private TextField text(String prompt) { TextField f=new TextField(); f.setPromptText(prompt); return f; }
    private PasswordField password() { PasswordField p=new PasswordField(); p.setPromptText("Nhập mật khẩu"); return p; }
    private ComboBox<String> combo(String... values) {
        ComboBox<String> c=new ComboBox<>(FXCollections.observableArrayList(values)); c.getSelectionModel().selectFirst(); return c;
    }
    private Label label(String text,String style) { Label l=new Label(text); l.setWrapText(true); if (!style.isEmpty()) l.getStyleClass().add(style); return l; }
    private Button button(String text,String style,Runnable action) {
        Button b=new Button(text); if (!style.isEmpty()) b.getStyleClass().add(style); b.setOnAction(e -> action.run()); return b;
    }
    private Button go(String text,PreviewPage destination) { return button(text,"",() -> navigation.getSelectionModel().select(destination)); }
    private Button cancel() { return button("Hủy","",() -> { feedback.setText("Đã hủy thao tác mẫu. Không có dữ liệu được thay đổi."); feedback.getStyleClass().setAll("label", "caption"); }); }
    private FlowPane actions(Node... nodes) { FlowPane p=new FlowPane(8,8,nodes); p.setPadding(new Insets(4,0,0,0)); return p; }
}
