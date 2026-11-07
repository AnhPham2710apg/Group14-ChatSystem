package com.group14.preview.anh;

/** Stable destinations: inserting a menu item cannot change existing button routes. */
public enum PreviewPage {
    USERS("A01", "Danh sách người dùng", true),
    USER_CREATE("A02", "Thêm người dùng", true),
    USER_EDIT("A02", "Sửa người dùng", true),
    USER_DELETE("A03", "Xác nhận xóa", true),
    USER_LOCK("A04", "Khóa / mở tài khoản", true),
    ADMIN_PASSWORD("A05", "Admin đổi mật khẩu", true),
    LOGIN_HISTORY("A06", "Lịch sử đăng nhập", true),
    USER_FRIENDS("A07", "Bạn của người dùng", true),
    FRIEND_STATISTICS("A08", "Thống kê bạn bè", true),
    LOGIN("A09", "Đăng nhập", false),
    REGISTER("A10", "Đăng ký", false),
    PROFILE("A11", "Hồ sơ cá nhân", false),
    CHANGE_PASSWORD("A12", "Đổi mật khẩu", false),
    RESET_PASSWORD("A13", "Đặt lại mật khẩu", false);

    private final String code;
    private final String title;
    private final boolean admin;

    PreviewPage(String code, String title, boolean admin) {
        this.code = code;
        this.title = title;
        this.admin = admin;
    }
    public String title() { return title; }
    public String section() { return admin ? "QUẢN TRỊ / #21" : "TÀI KHOẢN / #23"; }
    @Override public String toString() { return code + " · " + title; }
}
