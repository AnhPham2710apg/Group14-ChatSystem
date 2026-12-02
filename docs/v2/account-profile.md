# Hồ sơ cá nhân thật — A04 / #96

Nền là PR #147 (auth/session/TLS) và migration canonical `script/v2-migrations/001_auth_version.sql`. Tính năng thêm GET/UPDATE vào ServerMain, client service và form tài khoản hiện có. Không thêm migration cho hồ sơ, không sửa schema/seed V1.

## API và quyền

| Action | Payload | Kết quả |
|---|---|---|
| ACCOUNT.GET | object rỗng | `{ user: publicProfile }` |
| ACCOUNT.UPDATE | fullName, email, address?, dob?, gender | `{ user: publicProfile }` sau commit |

UserId và authVersion lấy từ socket đã xác thực. Payload có actorId/targetUserId/username/role/status/password/auth_version hoặc trường lạ bị từ chối. Public profile theo F01, không chứa hash/password/auth_version. Cùng API dùng cho hồ sơ của chính tài khoản đang đăng nhập, không phải API Admin sửa người khác.

Service chuẩn hóa tên/email/địa chỉ, kiểm độ dài bằng Unicode code point theo schema, loại NUL/surrogate không hợp lệ. Email không rỗng và đúng dạng, unique không phân biệt hoa thường. DOB tùy chọn, không sau ngày hiện tại ở Asia/Ho_Chi_Minh; gender MALE/FEMALE/OTHER, mặc định OTHER khi không cung cấp.

## Transaction

- GET giữ FOR SHARE, UPDATE giữ FOR UPDATE trên hàng actor, kiểm ACTIVE/chưa xóa/auth_version trong chính transaction. Guard của dispatcher không thay bước kiểm này vì tài khoản có thể bị khóa trong lúc chờ hàng.
- DAO profile chỉ SELECT các cột public, trạng thái và version; không đọc password_hash. UPDATE dùng PreparedStatement và whitelist năm cột editable. Username/role/status/password/version không nằm trong SET.
- UPDATE RETURNING được trả khỏi service sau commit. Lỗi commit hoặc email trùng rollback toàn bộ thay đổi, không báo lưu thành công sớm.
- Sửa hồ sơ không tăng auth_version hoặc thu hồi các phiên đang sống. Đổi password/role/state làm proof cũ bị từ chối dù tài khoản vẫn ACTIVE. Service phát hiện mất quyền thì handler thu hồi socket và trả SESSION_REVOKED.
- Hai phiên sửa cùng hồ sơ được tuần tự hóa bằng row lock; request hợp lệ commit sau ghi bộ trường cuối cùng. Auth version là phiên bản xác thực, không phải optimistic revision của form.

## Phân tầng và UI

`UserDao` → `ProfileService` → `ProfileHandlers` ở server. `ProfileClient` là adapter Java thuần, không import JavaFX/JDBC/server. `ProfilePane` quản lý loading/save/error trên JavaFX thread, dùng `AccountFormController.loadConnected` với dữ liệu thật. UserWorkspace giữ route và cây chat; UserApp cập nhật tên hiển thị sau kết quả đã commit của đúng workspace/user hiện hành.

Mỗi lần mở hồ sơ tải ACCOUNT.GET. Username chỉ đọc; save khóa form trong lúc chờ, lỗi giữ dữ liệu nhập và gắn fieldErrors. Thành công hiển thị dữ liệu chuẩn hóa từ server. Hủy trước khi lưu không ghi DB; rời view khi request đã gửi không được diễn giải là rollback server. Phản hồi của view cũ không thay form mới, và callback không thay identity của workspace khác sau logout/login. Bản nháp chat giữ khi đi/đến trang hồ sơ.

Đổi mật khẩu là task #97; nút preview cũ được vô hiệu trong profile thật để không đi vào nhánh báo thành công giả. API/Admin/social/chat khác tiếp tục theo task riêng, không được tính là phần #96 đã hoàn thành.

## Kiểm chứng ngày 01/12/2026

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Profile
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Profile -WithUi -JavaFxModules 'C:/path/to/javafx-sdk-21.0.2/lib' -JavaFxNative 'C:/path/to/javafx-sdk-21.0.2/bin'
```

Runner tạo cụm PG16 riêng, nạp V1 schema/seed và migration 001 hai lần, rồi dừng cụm trong finally. Không chạy Maven clean trong khi cụm ở target còn chạy.

| Bộ kiểm | Kết quả local |
|---|---|
| JdbcFoundation / Registration / Authentication | 23 / 97 / 86 |
| AccountClientLifecycle / AccountNetwork | 8 / 171 |
| ProfileCheck | 68 |
| AccountUiCheck (auth + profile) | 40, không CSS warning/error |
| Maven verify / SDK compile | đạt, 57 Java source |
| ApplicationFlow / SharedUi | 40 / 32 |

ProfileCheck kiểm validation, code point, nullable DOB/address, email trùng không phân biệt hoa thường, hai user tranh email, rollback ở deferred commit trigger, protected fields/ID giả, stale version khi password đổi nhưng ACTIVE giữ nguyên, và actor bị khóa trong lúc chờ UPDATE. Ca race dùng pg_locks/pg_blocking_pids để chốt đúng điểm chờ trước khi đổi state, không dựa sleep cố định.

UI check chạy UserApp với server TLS và DB thật, kiểm tải/sửa/lưu/hủy, conflict giữ form, DOB, refresh tên, reload và logout/login giữ dữ liệu. Đây là kiểm tự động do trợ lý chạy; kiểm tay resize/focus/Tab/Enter do Anh xác nhận riêng. CI kiểm backend, UI native chạy riêng trên Windows.

## Review và phối hợp

Cập nhật review 02/12: nhánh đã nhận sửa username/login timeout của #142/#147. ProfileClient tuần tự hóa GET/UPDATE trong cùng workspace để mở lại trang không đọc trước một lần lưu đang chờ phản hồi. Request xếp hàng giữ generation và socket từ lúc tạo, không chuyển sang actor mới sau logout. Khi save lỗi ngoài RemoteError, form tải lại DB và thông báo kết quả trước chưa xác nhận; không báo chắc chắn đã rollback hoặc đã lưu. Nếu server hoàn tất sau timeout, lần tải lại chỉ là snapshot tại thời điểm đọc, không phải xác nhận thay cho ACK bị mất; dữ liệu cùng tài khoản vẫn theo last-valid-commit-wins đã ghi.

Kiểm ngày 02/12 trên PostgreSQL16/JavaFX Windows thật: JDBC23, Registration97, Authentication100, Lifecycle13, Network171, Profile75, UI40 PASS. Profile75 thêm ca TLS giữ update, mở lại trang chờ kết quả lưu và logout khi GET còn xếp hàng. Bộ kiểm tự động do trợ lý chạy; không thay xác nhận test tay của Anh.

PR này chỉ thêm #96 trên nhánh con của #147. Khoa review DAO/transaction/validation và tác động với Admin #154; Minh review async/lifecycle UI/client. Các method DAO mới là additive, API authenticate/registration cũ được giữ. Không gộp #97 hoặc tự merge các PR nền vào dev/main.
