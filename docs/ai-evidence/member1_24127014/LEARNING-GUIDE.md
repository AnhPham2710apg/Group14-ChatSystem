# Tài liệu tự ôn phần A của Anh

Codex soạn để hỗ trợ chuẩn bị giải thích bài; không ghi nhận Anh đã đọc hết hoặc đã trả lời đạt. Phạm vi V1 là giao diện và thiết kế DB, dữ liệu phiên minh họa.

## JavaFX và cách tổ chức
- preview/anh/AdminUsersView dựng danh sách/thao tác Admin A bằng JavaFX. AdminWorkspace ghép A/B và điều hướng; không có FXML riêng cho từng bảng A.
- AccountFormController và account-form.fxml là form dùng lại; PreviewPage quyết định nhóm trường cần hiển thị. AuthWorkspace/UserWorkspace chứa ngữ cảnh đăng nhập/hồ sơ.
- AnhPreviewController chọn trang rồi nạp view chung. Gallery khác menu ứng dụng; không được dựng lại một bản xử lý khác để rồi lệch hành vi.
- FXML mô tả cây node, controller xử lý sự kiện, CSS định dạng. Ví dụ validation gọi submit khi form thiếu username để xem lỗi thật; không coi thông báo demo là đăng nhập/gửi email thành công.

Tự giải thích: Vì sao đổi CSS không thay quy tắc nhập liệu? Khi Hủy ở form tạo user và đổi mật khẩu cá nhân thì quay lại đâu? Vì sao cửa sổ hẹp cần scroll và grid thích ứng?

## Dữ liệu phiên và lựa chọn dòng
FilteredList lọc, SortedList sắp xếp quanh danh sách mẫu. Sau sửa/khóa phải giữ đúng tài khoản được chọn. Listener bảng cũ không được ghi đè lựa chọn của bảng đang hiển thị; xem guard page/activeUsersTable trong AdminUsersView. Khi nối DB V2, dùng user_id ổn định cho dữ liệu liên quan, không lấy username thay PK.

Tự giải thích: Sắp ngày theo chuỗi dd/MM/yyyy có lỗi gì qua tháng 10/11? Tại sao đổi trạng thái user không được sửa kết quả đăng nhập cũ?

## Thiết kế DB miền A
Nguồn cuối: docs/v1/database-v1.md và script/01_create_database_postgres.sql. users có user_id ổn định, uniqueness username/email theo chữ thường, xóa mềm giữ lịch sử; dob tùy chọn. logins giữ attempted_username ngay khi user_id NULL. friendships chuẩn hóa cặp, requested_by lưu chiều mời; user_blocks có hướng. block_user xóa friendship và ghi chiều chặn; thống kê dùng DISTINCT một/hai bước và loại bản thân/trùng/chặn/xóa, LOCKED vẫn tính.

Tự giải thích: Vì sao không dùng một trạng thái BLOCKED chung cho cặp? Vì sao phải giữ attempted_username? Khóa ngoại bảo đảm liên kết nhưng có tự xác thực người đang thao tác không?

## Môi trường và kiểm chứng
JDK biên dịch/chạy Java; JavaFX cung cấp module giao diện và native DLL theo hệ điều hành. JAR không thay DLL Windows. Maven quản lý dependency/build; mvn verify xanh không tự chứng minh toàn bộ chức năng nếu chưa có test phù hợp. Khi đổi package, compile vào output trống hoặc dùng import tường minh, tránh class cũ trong bin che lỗi.

## Review và evidence
So sánh head PR, CI và kết quả kiểm tra trước approve; request changes nếu có lỗi. Ghi rõ ai quyết định, ai chạy test và giới hạn native/backend. Các số 574 của gallery cũ khác 79 của gallery dùng view chung, không cộng hoặc coi là cùng bộ kiểm tra.

Sau khi tự ôn, Anh tự ghi câu trả lời/điểm còn chưa hiểu theo thực tế; tài liệu này không tự ký xác nhận thay sinh viên.
