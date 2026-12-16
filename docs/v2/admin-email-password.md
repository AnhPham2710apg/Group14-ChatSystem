# Admin 1.5 · Gửi mật khẩu ngẫu nhiên qua email

Trong **Người dùng**, chọn tài khoản USER đang hoạt động và bấm **Gửi mật khẩu qua email**. Kiểm tra tên đăng nhập rồi xác nhận. **Đặt mật khẩu** vẫn dùng cho thao tác nhập tay (1.4).

Server nhận duy nhất `targetUserId` từ phiên Admin. Địa chỉ nhận lấy từ cơ sở dữ liệu, không cho nhập địa chỉ thay thế. Server xác minh lại vai trò, phiên và tài khoản đích trong giao dịch. Từ chối tự cấp, tài khoản quản trị, tài khoản khóa hoặc đã xóa.

Server dùng chung cơ chế `AUTH.RESET_PASSWORD` với UserApp. Mỗi tài khoản có thời gian chờ 60 giây giữa các yêu cầu. Mật khẩu được tạo từ 24 byte ngẫu nhiên và chỉ lưu dưới dạng BCrypt. SMTP chạy ngoài giao dịch. Chỉ đánh dấu đã gửi nếu bản ghi chờ vẫn hợp lệ. Người dùng có 10 phút để đăng nhập bằng mật khẩu vừa nhận. Trước khi kích hoạt, mật khẩu cũ vẫn dùng được. Admin không thấy mật khẩu.

## Kiểm trên cơ sở dữ liệu thử

Tạo riêng một DB PostgreSQL 16 bằng `scripts/v2-db.ps1 -Mode Fresh -Demo`. Dùng JDK 21 và đặt JDBC_CHECK_URL, JDBC_CHECK_USER, JDBC_CHECK_PASSWORD của DB thử trong môi trường. Bài kiểm thay đổi mật khẩu tài khoản mẫu. Không chạy trên DB đang sử dụng.

```powershell
mvn compile dependency:copy-dependencies
javac -encoding UTF-8 -cp "target/classes;target/dependency/*" -d target/test-classes scripts/checks/AdminEmailPasswordCheck.java
java -cp "target/classes;target/test-classes;target/dependency/*" AdminEmailPasswordCheck
```

Kết quả 17/12 tại máy Anh với thư viện phát hành và lớp đã biên dịch:

- 15 kiểm tra qua TLS và PostgreSQL đạt. Bao gồm quyền, trường dữ liệu ngoài danh sách, địa chỉ đích, giới hạn gửi, lỗi SMTP, kích hoạt và từ chối mật khẩu cũ sau khi đổi.
- JavaFX với server cục bộ và bộ gửi thư thử đạt các bước chọn, hủy, xác nhận, đúng một lần gửi tới địa chỉ đã đăng ký và hiển thị thành công.
- Chưa gửi thư thật từ Admin. Khi kiểm thủ công, dùng hộp thư thử đã cấu hình, kiểm tra nhận thư và đăng nhập trong thời hạn. Không đưa địa chỉ thật, mật khẩu hay khóa SMTP vào ảnh, log hoặc Git.

## Bổ sung demo

Đối chiếu bản dựng nội bộ trước #239. Các mốc 10:00 (người dùng), 11:15 (đặt mật khẩu thủ công), 12:17 (spam), 12:51 (đăng ký mới) đã có. Quay bổ sung lần lượt thao tác gửi mật khẩu qua email, lọc spam theo email và lọc/sắp xếp đăng ký theo email. Che dòng mật khẩu và phần xem trước thư.
