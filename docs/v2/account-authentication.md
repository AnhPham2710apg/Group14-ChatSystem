# Xác thực và lịch sử đăng nhập V2

Tích hợp TLS/session/UI và migration `auth_version` được mô tả tại [account-session-integration.md](account-session-integration.md). Tài liệu dưới đây mô tả ranh giới service/DAO ban đầu; bộ kiểm tích hợp hiện hành gồm network và UI thật trong tài liệu liên kết.

Phần service/DAO của [#94](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/94), kế thừa [đăng ký](account-registration.md) và [contract V2](architecture-and-protocol.md).

## Điểm gọi cho handler

```java
var authentication = new AuthenticationService(JdbcDatabase.fromConfig());
AccountIdentity user = authentication.authenticate(
    new LoginRequest(username, password), acceptedSocket.getInetAddress()
);
```

AuthenticationService có thể dùng chung giữa handler. Mỗi thao tác mở connection riêng. Handler lấy IP trực tiếp từ socket, map AuthenticationException thành lỗi giao thức và SQLException thành lỗi hệ thống an toàn. AccountIdentity chứa thông tin profile/role từ DB, không có password_hash. LoginRequest và dữ liệu Credentials nội bộ có toString che nội dung.

Handler/session registry của Minh trong #90 chịu trách nhiệm gắn kết nối với identity, logout, thu hồi phiên và event SESSION.REVOKED. AccountIdentity từ service là kết quả xác thực tại thời điểm transaction commit, không phải session/token có thể dùng lại độc lập. Kiểm chứng socket/logout và UI theo #90/#94/#95 khi ghép các phần này.

## Quy trình xác thực

1. Chuẩn hóa username bằng strip, giữ kiểu chữ của lần nhập sau chuẩn hóa để ghi attempted_username. Kiểm username tối đa 50 code point, password tối đa 72 byte UTF-8, giữ khoảng trắng password và từ chối NUL/surrogate không hợp lệ.
2. Đọc credentials qua truy vấn lower(username), đóng connection đọc rồi chạy BCrypt. Hỗ trợ BCrypt cost10 của seed V1 và cost12 của đăng ký V2. User không tồn tại hoặc hash lưu sai định dạng vẫn có bước BCrypt giả để giảm khác biệt thời gian. Cách này không cam kết thời gian xác thực hoàn toàn bằng nhau giữa các cost/hash.
3. Mở transaction, đọc lại tài khoản theo ID với FOR SHARE, so sánh hash với snapshot đã kiểm, kiểm ACTIVE và deleted_at. Khóa đọc giữ tới cuối transaction để cập nhật khóa/xóa/password theo cùng hàng không chen vào giữa kiểm cuối và commit audit.
4. Ghi logins với user_id, attempted_username, địa chỉ IP số và SUCCESS/FAILED. User không tồn tại có user_id NULL, user khóa/xóa vẫn giữ ID lịch sử.
5. Trả identity sau commit thành công. Sai credentials/trạng thái trả INVALID_CREDENTIALS cùng thông báo chung sau khi log FAILED đã commit. Lỗi ghi/commit audit giữ SQLException và không trả identity thành công.

Payload sai cấu trúc hoặc ngoài giới hạn trả VALIDATION_ERROR trước luồng xác thực, không tạo dòng logins. Logging/rate-limit cho các payload bị từ chối sớm thuộc handler #90. Mỗi lần gọi authenticate hợp lệ tạo một lần thử, retry login là một lần thử mới. Chặn lạm dụng ở dispatcher trước BCrypt và DB.

IPv6 scope ID được bỏ khi lưu ip_address, giữ địa chỉ số phù hợp VARCHAR(45). Remote address null được lưu NULL khi không có nguồn socket, dùng cho kiểm service độc lập. Client JSON không có quyền chọn IP audit.

## Điểm phối hợp session và thay đổi tài khoản

- Minh nối handler AUTH.LOGIN với service, tạo session theo socket và trả sessionId/profile theo contract.
- AUTH.LOGOUT thu hồi kết nối hiện tại. Mọi request sau logout phải bị từ chối tại dispatcher.
- Khoa/Minh thống nhất tuần tự hóa bind/revoke theo user giữa registry và các thao tác khóa/xóa/đổi mật khẩu. Trước khi nhận session mới vào registry, kiểm lại account state/revision theo cơ chế tích hợp đã chọn. Không dùng identity snapshot làm cách bỏ qua kiểm trạng thái ở request tiếp theo.
- Mỗi request đã xác thực tiếp tục kiểm account state/role; event mất trên đường truyền không cho phép tài khoản đã bị khóa thực hiện lệnh.
- Các ca login so với khóa/đổi mật khẩu trước lần recheck cuối đã có kiểm DB ở đây. Ca thay đổi xảy ra giữa commit service và gắn socket, logout thực tế, thu hồi nhiều phiên cần được kiểm end-to-end cùng #90/#99. Task #94 chỉ đóng khi phần session đó có bằng chứng.

## Kiểm chứng trên PostgreSQL16

```powershell
powershell -NoProfile -File scripts/verify-jdbc.ps1 -PostgresBin 'C:\path\to\PostgreSQL\16\bin' -Check Authentication
```

Runner tạo cụm riêng, nạp schema/seed và chạy lần lượt JdbcFoundationCheck, RegistrationCheck, AuthenticationCheck. Truyền BCryptJar khi dùng Maven cache khác mặc định. Sau lượt kiểm, server được dừng và file mật khẩu thử được xóa, log bằng chứng giữ trong target/jdbc-check-*.

Các ca auth gồm tài khoản vừa đăng ký, seed V1/cost10, ADMIN thật, password có khoảng trắng, sai password, tên không tồn tại, LOCKED/deleted, hash hỏng, input sai và IP IPv4/IPv6. Một deferred trigger thử nghiệm gây lỗi lúc commit audit để kiểm identity không được trả trước commit. Hai ca hai kết nối khóa hàng user và thay password/status khi BCrypt đang hoàn tất, xác nhận snapshot cũ bị từ chối và audit FAILED được lưu.

Kiểm service/DAO này là đầu vào cho tích hợp server. Build Maven hiện biên dịch source chính, các integration check trên chạy riêng bằng runner, có log kết quả tại PR bàn giao.
