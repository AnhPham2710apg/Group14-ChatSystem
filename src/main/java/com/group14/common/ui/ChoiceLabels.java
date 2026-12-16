package com.group14.common.ui;

import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

/** Presentation labels only; protocol values and selected values stay unchanged. */
public final class ChoiceLabels {
    private ChoiceLabels() {}

    public static String text(String value) {
        if (value == null) return "";
        return switch (value) {
            case "ALL" -> "Tất cả";
            case "ACTIVE" -> "Hoạt động";
            case "LOCKED" -> "Đã khóa";
            case "DELETED" -> "Đã xóa";
            case "ADMIN" -> "Quản trị viên";
            case "USER" -> "Người dùng";
            case "OWNER" -> "Chủ nhóm";
            case "MEMBER" -> "Thành viên";
            case "MALE" -> "Nam";
            case "FEMALE" -> "Nữ";
            case "OTHER" -> "Khác / không cung cấp";
            case "PENDING" -> "Chờ xử lý";
            case "PROCESSED" -> "Đã xử lý";
            case "DISMISSED" -> "Đã bỏ qua";
            case "NAME_ASC" -> "Tên A → Z";
            case "NAME_DESC" -> "Tên Z → A";
            case "USERNAME_ASC" -> "Tên đăng nhập A → Z";
            case "USERNAME_DESC" -> "Tên đăng nhập Z → A";
            case "EMAIL_ASC" -> "Email A → Z";
            case "EMAIL_DESC" -> "Email Z → A";
            case "CREATED_ASC" -> "Cũ nhất trước";
            case "CREATED_DESC" -> "Mới nhất trước";
            case "DIRECT_ASC" -> "Số bạn tăng dần";
            case "DIRECT_DESC" -> "Số bạn giảm dần";
            case "TWO_HOPS_ASC" -> "Bạn trong hai bước tăng dần";
            case "TWO_HOPS_DESC" -> "Bạn trong hai bước giảm dần";
            case "ASC" -> "Tăng dần";
            case "DESC" -> "Giảm dần";
            case "GE" -> "Lớn hơn hoặc bằng";
            case "GT" -> "Lớn hơn";
            case "EQ" -> "Bằng";
            case "LE" -> "Nhỏ hơn hoặc bằng";
            case "LT" -> "Nhỏ hơn";
            case "NEUTRAL" -> "Trung tính";
            case "FRIENDLY" -> "Thân thiện";
            case "FORMAL" -> "Trang trọng";
            default -> value;
        };
    }

    public static void apply(ComboBox<String> box) {
        box.setConverter(new StringConverter<>() {
            @Override public String toString(String value) { return text(value); }
            @Override public String fromString(String value) {
                return box.getItems().stream().filter(item -> text(item).equals(value))
                        .findFirst().orElse(value);
            }
        });
    }
}
