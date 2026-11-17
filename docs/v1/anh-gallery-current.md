# Gallery phần A đồng bộ luồng V1

Gallery nay là menu tra cứu A01–A13 bao quanh các view ứng dụng, không dựng bản sao bảng/form:
- Admin: AdminUsersView; form chung AccountFormController/account-form.fxml.
- Đăng nhập/đăng ký/reset: AuthWorkspace và form chung.
- Hồ sơ/đổi mật khẩu: UserWorkspace và form chung.

AnhPreviewController và preview.fxml vẫn là điểm vào gallery. Cột nguồn báo cáo nên ghi thêm các view chính ở trên: giữ riêng tên gallery không đủ mô tả nguồn triển khai. Menu gallery khác menu ứng dụng có chủ đích; ảnh chụp gallery phải ghi rõ là gallery. Ảnh ứng dụng trong screenshots/application vẫn là nguồn phù hợp cho báo cáo luồng tích hợp.

Mỗi lần chọn trang/tình huống gallery tạo phiên mẫu mới. Chỉ liệt kê trạng thái thực sự hỗ trợ: Rỗng trên danh sách qua bộ lọc; Lỗi trên form bằng submit dữ liệu không hợp lệ; Thành công của reset là thông báo “chưa gửi email”, không phải reset thật. Các thao tác điều hướng bên trong view giữ hành vi của ứng dụng; menu gallery dùng để mở lại trang trực tiếp.

Không có DB/socket/email/xác thực thật. Các ảnh screenshots/anh được xuất lại bằng AnhThemeCapture; kích thước mặc định 1200x1000 để giảm phải cuộn khi đọc ảnh, ảnh cửa sổ nhỏ giữ riêng 860x540.

Kiểm tra: AnhPreviewCheck kiểm view dùng chung, 14 route, 42 snapshot responsive, validation thật của form, trạng thái rỗng/reset và Hủy quay lại danh sách. Bộ kiểm tra cũ 574 assertion thuộc gallery bản cũ, không dùng như số đo bản cập nhật. Không thay kiểm tra bàn phím native hoặc nghiệm thu người dùng.

Kết quả chạy 17/11/2026: compile 29 source; gallery 79, SharedUiCheck 32, ComposerInputCheck 21, ApplicationFlowCheck 42, AdminAccountReviewCheck 16, SpamReasonCheck 7 và AdminStatsReviewCheck đều PASS. Xuất 22 ảnh; đã xem ảnh tổng hợp và ảnh đầy đủ thêm người dùng/reset. Chưa kiểm native Tab/DPI bằng tay.
