# Đăng ký tài khoản V2

Task [#93](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/93), dựa trên [JDBC](jdbc-foundation.md) và [contract V2](architecture-and-protocol.md). Phần triển khai này cung cấp service/DAO cho action AUTH.REGISTER. Handler socket và UI được ghép trong #94/#95 theo transport của Minh.

## API service và phân tầng

```java
var service = new RegistrationService(JdbcDatabase.fromConfig());
int userId = service.register(new RegistrationRequest(
    username, password, fullName, email, address, dateOfBirth, gender
));
```

RegistrationRequest là đầu vào Java phía server, không nhận role/status. RegistrationService chuẩn hóa và kiểm dữ liệu, tính hash trước khi mở transaction, sau đó chuyển dữ liệu đã có hash sang UserDao. DAO dùng PreparedStatement và INSERT RETURNING user_id, đóng Statement/ResultSet, còn JdbcDatabase quản lý commit/rollback/Connection.

Trường ngày sinh dùng tên `dob` và field error `dob` theo contract. Handler chuyển ngày ISO từ JSON thành LocalDate có kiểm tra, rồi gọi service; service trả int userId để handler tạo payload AUTH.REGISTER.

## Dữ liệu và lỗi

- Username/email loại whitespace Unicode đầu cuối, giữ kiểu chữ để hiển thị. Chỉ mục lower-unique của schema tích hợp quyết định tính duy nhất, bao gồm tài khoản đã xóa mềm. Tạo user mới luôn có USER/ACTIVE.
- Username tối đa 50, họ tên/email 100 và địa chỉ 255 ký tự Unicode theo code point của PostgreSQL VARCHAR. Họ tên/email/username bắt buộc, email dùng quy tắc kiểm form hiện có. NUL và Unicode surrogate đơn lẻ bị từ chối để tránh dữ liệu bị biến đổi hoặc driver lỗi khi mã hóa.
- Địa chỉ/ngày sinh tùy chọn. Ngày sinh không được sau ngày hiện tại tại Asia/Ho_Chi_Minh, Clock có thể truyền vào service để kiểm thử. Trigger DB đã tự chuyển clock_timestamp sang Asia/Ho_Chi_Minh, nên cùng quy tắc với service khi máy chạy JDBC ở múi giờ khác. Gender mặc định OTHER, chuẩn hóa MALE/FEMALE/OTHER.
- Password phải có nội dung, giữ nguyên khoảng trắng ở đầu cuối nếu có. BCrypt work factor 12, salt ngẫu nhiên. Tối đa 72 byte UTF-8 để tránh hành vi cắt ngầm của BCrypt. UI/handler tích hợp cần phản hồi field error này cho người dùng. Request và dữ liệu DAO có toString được che nội dung.
- RegistrationException có code VALIDATION_ERROR kèm fieldErrors hoặc CONFLICT. CONFLICT chỉ ánh xạ SQLState 23505 tại hai index uq_a_username_ci/uq_a_email_ci, sau khi transaction đã rollback. Lỗi DB khác giữ SQLException để lớp handler map lỗi hệ thống và ghi nhận theo requestId an toàn.
- Không dùng SELECT kiểm trùng làm cơ chế đồng bộ. Ràng buộc DB xử lý hai đăng ký đồng thời, một user thành công và một conflict. Hash tính ngoài transaction để giảm thời gian giữ connection.

## Kiểm chứng

Runner Windows tái sử dụng công cụ JDBC của #88, tạo cụm PG16 riêng, nạp schema/seed và chạy cả JdbcFoundationCheck lẫn RegistrationCheck.

```powershell
powershell -NoProfile -File scripts/verify-jdbc.ps1 -PostgresBin 'C:\path\to\PostgreSQL\16\bin' -Check Registration
```

Dependency jbcrypt 0.4 đã khai báo trong pom.xml. Runner tìm JAR tại cache Maven mặc định. Nếu dùng local repository khác, thêm `-BCryptJar` trỏ tới JAR đã resolve. JDBC mode mặc định tiếp tục dùng cú pháp cũ của #88.

Các ca kiểm gồm lưu user thật/BCrypt, chuẩn hóa, nullable fields, role/state do server cấp, đầu vào sai, mật khẩu UTF-8 72/73 byte, định danh trùng cả sau xóa mềm, SQL injection qua giá trị, lỗi DB bất ngờ và hai đăng ký trùng username hoặc email đồng thời. Runner dừng server và xóa file mật khẩu tạm sau lượt kiểm, giữ thư mục bằng chứng trong target.

Việc nghiệm thu endpoint và luồng JavaFX được thực hiện khi #94/#95 có handler/transport thật. Service này là điểm tích hợp cho AUTH.REGISTER, không dùng kết quả service test để kết luận UI đã đăng ký thành công.
