# A05 — Đổi mật khẩu và kết thúc phiên (#97)

## Luồng và ranh giới

Người dùng mở hồ sơ → Đổi mật khẩu → nhập mật khẩu hiện tại, mật khẩu mới và xác nhận → Cập nhật mật khẩu. Form dùng chung FXML/CSS hiện có, hỗ trợ Hủy về hồ sơ. Sau thành công, tất cả phiên của tài khoản kết thúc và người dùng đăng nhập lại bằng mật khẩu mới. Bản nháp chat được giữ theo userId khi phiên bị thu hồi, theo contract kiến trúc.

JavaFX `PasswordPane`/`AccountFormController` gọi `PasswordClient`, rồi `AccountClient` qua TLS. ServerMain đăng ký `PasswordHandlers`; nghiệp vụ ở `PasswordChangeService`, truy vấn ở `UserDao`, transaction do `JdbcDatabase` quản lý. UI không truy cập DB. Gallery V1 giữ đường minh họa riêng; ứng dụng đăng nhập thật dùng luồng A05 này.

## API và quy tắc

`ACCOUNT.CHANGE_PASSWORD` nhận `{currentPassword, newPassword}`, trả `{changed:true}` sau commit. Actor và authVersion lấy từ socket. JSON không nhận userId/targetId/role/authVersion; trường dư hoặc sai kiểu bị từ chối. Xác nhận mật khẩu là kiểm UI, không phải trường API.

- Mật khẩu không trim, không rỗng/toàn khoảng trắng, tối đa 72 byte UTF-8, không chứa NUL hoặc surrogate lẻ; cùng giới hạn BCrypt với đăng ký. Mật khẩu mới phải khác mật khẩu hiện tại.
- Kiểm BCrypt trên snapshot sau khi đóng connection đọc. Sinh BCrypt cost12 trước khi giữ khóa hàng. Trong transaction cuối: FOR UPDATE tài khoản, kiểm ACTIVE/chưa xóa/authVersion và hash vẫn khớp snapshot, rồi UPDATE.
- Migration 001 hiện có tăng auth_version khi hash thay đổi. Không cần migration mới; không sửa schema/seed V1.
- Chỉ gọi revokeOlderThan `PASSWORD_CHANGED` sau khi transaction commit, với authVersion do UPDATE trả về. Các bằng chứng cũ hết hiệu lực; phiên mới đăng nhập sau commit được giữ. Guard DB/version từ chối cả phiên bỏ lỡ sự kiện. Đổi mật khẩu song song từ cùng version chỉ có một lần thành công.
- Sai mật khẩu hiện tại trả INVALID_CREDENTIALS và fieldErrors.currentPassword; validation trả lỗi trường, phiên hết hạn trả SESSION_REVOKED. Lỗi DB trả DEPENDENCY_UNAVAILABLE, không lộ câu SQL hoặc hash.
- Có rate limiter theo IP trước BCrypt. Không log/persist mật khẩu ở client; record Submission/PasswordChangeRequest có toString che nội dung. Form xóa cả ba ô mật khẩu sau submit.

Sự kiện SESSION.REVOKED có thể tới trước response thành công. AccountClient sẽ hủy yêu cầu thuộc generation cũ và UserApp về login; UI không phụ thuộc việc nhận ACK trước event. Nếu mạng lỗi đúng lúc server commit, UI không khẳng định rollback: người dùng kiểm kết quả bằng đăng nhập lại. Không tự gửi lại yêu cầu đổi mật khẩu.

## Ma trận nghiệm thu A05

| Tình huống | Kiểm chứng |
|---|---|
| Mật khẩu hiện tại sai; dữ liệu mới sai; NUL/surrogate; vượt 72 byte | PasswordChangeCheck, không đổi hash/version |
| Khoảng trắng đầu/cuối được giữ; Unicode đúng 72 byte | PasswordChangeCheck, BCrypt round-trip |
| Đổi thành công: hash cost12, version +1, cũ sai/mới đúng | PasswordChangeCheck, AuthenticationService thật |
| Hai yêu cầu cùng version; khóa tài khoản khi đang chờ DB | PasswordChangeCheck, hai kết nối và pg_locks barrier |
| JSON giả actor/role/version; sai kiểu; chưa login | PasswordChangeCheck, TLS thật |
| Commit lỗi | Deferred constraint trigger; rollback hash/version, không revoke, phiên vẫn dùng được |
| Hai socket đang login | Cả hai nhận PASSWORD_CHANGED sau khi hash mới đã thấy từ kết nối DB khác |
| UI mở/hủy, xác nhận sai, current sai, submit pending, về login, cũ sai/mới đúng | AccountUiCheck |

## Chạy kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Password
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Password -WithUi -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

Runner tạo cụm PG16 tạm riêng, nạp schema/seed V1 + migration001 hai lần, chạy kiểm rồi dừng DB trong finally. Không dùng DB cá nhân. CI bổ sung PasswordChangeCheck vào backend job, UI native kiểm riêng trên Windows.

Kết quả 02/12/2026: JDBC23, Registration97, Authentication100, Lifecycle13, AccountNetwork171, Profile75, PasswordChange50, AccountUi52 PASS trên JDK21/PostgreSQL16/JavaFX Windows. Dòng SQLState42501 trong kiểm commit failure là lỗi fixture cố ý, assertion xác nhận rollback. Kiểm tự động do Codex chạy, không thay test tay của Anh.

Maven verify và SDK compile63 source đạt; hồi quy ApplicationFlow40 và SharedUi32 đạt. Ảnh kiểm UI sinh trong target, không ghi đè ảnh báo cáo V1.

## Kiểm tay Anh cần xác nhận

Trên bản có DB/TLS cấu hình hợp lệ: mở hồ sơ → Đổi mật khẩu; dùng Tab/Shift+Tab và resize; thử xác nhận sai/Hủy; mở hai cửa sổ cùng tài khoản rồi đổi mật khẩu ở một cửa sổ; cả hai về login, mật khẩu cũ sai và mật khẩu mới vào được. Không dùng mật khẩu dùng thật ở dịch vụ khác cho dữ liệu thử.

#99 còn đường Admin khóa/xóa/đặt mật khẩu và các tác động liên phân hệ; không tính toàn bộ #99 hoàn thành chỉ từ A05. PR này dựa #161 và chỉ triển khai #97; hỏi Anh trước merge dev/main.
