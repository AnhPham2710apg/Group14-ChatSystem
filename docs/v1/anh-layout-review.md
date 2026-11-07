# Rà soát bố cục phần Anh — 07/11/2026

Phạm vi: 14 trang A01–A13 trong gallery Anh (thêm/sửa là hai trang). Theo phản hồi ảnh của người dùng, rà cách nhóm nội dung, kích thước trường, hàng/cột, khoảng cách và vị trí thao tác.

## Quy tắc đã áp dụng

- Thêm/đăng ký: nhóm đăng nhập gồm username và cặp mật khẩu/xác nhận; nhóm cá nhân gồm họ tên/email, địa chỉ, ngày sinh/giới tính.
- Sửa user/hồ sơ: username chỉ đọc; dữ liệu mẫu được điền rõ, thông tin cá nhân chia cùng lưới cột. Ngày sinh hiển thị dd/MM/yyyy.
- Đổi mật khẩu: mật khẩu hiện tại một hàng; mật khẩu mới/xác nhận cùng cặp. Admin chỉ có cặp mới/xác nhận. Reset đặt username/email trong cùng cụm nhận diện.
- Login dùng một cột; lưu/hủy là nhóm thao tác chính; đăng ký/quên mật khẩu/quay lại/đổi mật khẩu là nhóm chuyển trang riêng.
- Bộ lọc dùng lưới cùng độ rộng: danh sách user tối đa ba cột; lịch sử hai cột; thống kê ghép tên/sắp xếp và phép so sánh/số lượng. Xác nhận xóa, khóa/mở, danh sách bạn dùng cùng lề và khoảng cách.
- Lưới chuyển về một cột khi hẹp; DatePicker và ComboBox giãn hết cột; nút tự xuống hàng. Các field được căn trên cùng, kể cả khi một trường có lỗi nhiều dòng.
- Tiêu đề bảng dài được xuống dòng; cột co giãn theo bảng. Chuyển trang/trạng thái đưa vùng cuộn về đầu.
- Nhãn form liên kết với control; lỗi mẫu nằm tại trường liên quan.

## Kiểm chứng

- Runtime check: PASS 574 assertion, gồm 56 tổ hợp trang/trạng thái, 11 route, Hủy/reset và kiểm tra bố cục cả 14 trang tại rộng 1000/860/700 px. Có đo độ rộng/hàng của cặp mật khẩu và ngày sinh/giới tính, nhãn liên kết, giới hạn lưới và chồng lấn.
- Xuất ảnh rà soát cả 14 trang ở 1000×1050 để xem toàn nội dung và 860×540 để xem cửa sổ nhỏ; đã xem hai bảng tổng hợp và ảnh chi tiết form/thống kê. Đây là snapshot JavaFX tự động, không phải thao tác tay qua hệ điều hành.
- Cập nhật 22 ảnh báo cáo hiện có tại screenshots/anh/ theo phiên bản mới (1000×660; a22 ở 860×540).
- Maven clean verify thành công; Maven chưa có JUnit test nghiệp vụ. Kiểm tra runtime riêng bằng scripts/verify-anh-preview.ps1.

Các form dài cần cuộn ở cửa sổ nhỏ; vẫn cần Anh kiểm tra bàn phím Tab/focus/cuộn trực tiếp trước nghiệm thu. Không thay đổi phạm vi prototype V1 hoặc các view của thành viên khác.
