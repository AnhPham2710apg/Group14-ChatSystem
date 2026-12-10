# Release preflight — 05/12/2026

## Phạm vi và nguồn

Nhánh riêng từ integration acceptance `c6f8f0c`; ghép R01 #163 tại `1ceae99b955cb30f597cd3a8eff9ee2aa015ac1b`. Chỉ lấy các script/check SQL, migration002/003 và tài liệu DB từ R03 #168 tại `7fcda178a51e8e049becbfd4ac3eac4a6de2f10e`; không coi đây là merge/review toàn bộ R03. Migration004 pending reset của nhánh acceptance được giữ lại. Không merge vào dev/main.

## Thay đổi

- Server JAR loại thêm common/ui và common/styles; inventory ban đầu còn ba lớp UI trong Server.
- Helper đóng gói hỗ trợ Maven portable, kiểm đường dẫn output trước thay lib, lấy config mẫu release thay config cá nhân và chép launcher.
- `verify-release-preflight.ps1` tạo PostgreSQL16 riêng trên loopback, dựng ba ZIP theo role, kiểm JAR/dependency, chạy TLS/API và UI từ ZIP đã giải nén. Client không có server classes, khóa riêng server hoặc cấu hình DB/mail/provider.
- Kiểm fresh/demo/upgrade từ V1, rollback/retry và migration001–004; backup/restore V2 rồi so fingerprint dữ liệu/ledger, đổi DB và port ngoài JAR và kiểm hash JAR giữ nguyên.
- CI thêm kiểm role JAR/jdeps và áp dụng đầy đủ migration001–004 trước backend checks.

## Cách tái lập trên Windows

```powershell
./scripts/verify-release-preflight.ps1 -PostgresBin 'C:/path/to/postgresql16/bin' -MavenCommand 'C:/path/to/mvn.cmd'
```

Cần JDK21 và PostgreSQL16. Mặc định clean/package với JavaFX classifier win. `-SkipBuild` chỉ dùng khi đã build cùng source/profile; `-SkipUi` không chứng nhận UI. Evidence được giữ trong dist/preflight-GUID (ignored), gồm ZIP, SHA256SUMS, log, ảnh và DB thử nghiệm. Không chia sẻ toàn bộ evidence DB/log như gói phát hành. ZIP chỉ có config mẫu và chứng chỉ phát triển đang dùng trong repo; đây là preflight, chưa phải RC để triển khai.

## Các lần kiểm và giới hạn

Build Maven release thành công. Hai lần runner ban đầu dừng và không được tính PASS toàn bộ: lần một ghép sai mảng tên DB trong PowerShell; lần hai lookup ô login Admin bằng ID của User. Đã sửa runner theo source và chạy lại.

Lần cuối kết thúc exit0, evidence `dist/preflight-3ed5e2083f7d443ea64da3f00eb39082`. Dùng JAR từ lần clean/package đã thành công, chạy lại với `-SkipBuild` sau hai sửa runner; không đổi main source/profile giữa build và lần này. [Log](../ai-evidence/member1_24127014/release-preflight-2026-12-05/preflight.log), [SHA256](../ai-evidence/member1_24127014/release-preflight-2026-12-05/SHA256SUMS.txt).

| Kiểm thực tế | Kết quả |
|---|---|
| Ba role JAR, manifest, jdeps, giải nén ZIP | PASS |
| R03 fresh/demo/V1 upgrade/backup/restore/rollback/retry | PASS |
| Ledger001–004 và cấu trúc pending reset ở fresh/empty/upgrade | PASS cả3 DB |
| Client-only TLS ping | PASS2 trước và sau đổi cấu hình |
| API register/profile/friend/password/revocation/Admin lock/block | PASS12 |
| User UI login, workspace và social thật | PASS5 |
| Admin UI login và users table từ DB | PASS3 |
| V2 restore, fingerprint, rerun migration, đổi DB/port không build lại | PASS; API restored3, hash3 JAR giữ nguyên |

Ảnh đã mở kiểm trực quan: [User](../ai-evidence/member1_24127014/release-preflight-2026-12-05/User.png), [Admin](../ai-evidence/member1_24127014/release-preflight-2026-12-05/Admin.png). User hiển thị một bạn thật và thông báo trò chuyện minh họa; Admin hiển thị10 user. PostgreSQL thử nghiệm đã dừng, runtime config tạm được thay lại bằng mẫu. ZIP không chứa password DB tạm.

Kiểm UI gồm hai loại bằng chứng riêng: entrypoint `java -jar` User/Admin sống qua smoke 5 giây; runner component JavaFX đăng nhập thật và chụp ảnh, chạy bằng client JAR/lib trong ZIP, không dùng source resources/SDK/module path. Không suy diễn smoke thành kiểm toàn bộ thao tác bằng entrypoint. JavaFX có cảnh báo unnamed module trong classpath mode.

Chưa chứng nhận C07/live chat, multi-client chat #118, group/E2EE, live SMTP/Gemini, toàn bộ RC hoặc review độc lập. User UI vẫn có chat preview V1. Runner xóa cấu hình môi trường mail/provider trong child test rồi khôi phục; không gửi email hay gọi provider thật. Không chạy probe phiên cũ của dependency C01. #135 chỉ In progress; không Done.

## Review

Đã request review #176 cho buikhoa130406 và NguyenTienMinh2510, đọc lại xác nhận request tồn tại; chưa có approve mới. #177/#178 và nhánh preflight vẫn cần review trên đúng head. [Bàn giao và dependency](review-handoff-2026-12-05.md).
