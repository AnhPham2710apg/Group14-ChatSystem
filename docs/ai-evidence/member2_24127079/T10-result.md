# T10 — API thiết bị và khóa nhóm (#196)

- Worktree `C:/Users/Minh/Desktop/chatServer-t10`, nhánh `feature/v2-e2ee-device-api`.
- Base `e12a71e`. HEAD `353a87aba48566b3505f09538aac15ee1abde54e`.
- Commit triển khai `413696a` và commit sửa P2 `353a87a`, Refs #196 #125. Cả hai chỉ có ở local.

## File thay đổi

- Migration và kiểm tra release: `script/v2-migrations/007_message_sender_device.sql`, `scripts/checks/release-migration-check.sql`, `scripts/verify-release-preflight.ps1`, `scripts/verify-v2-release-db.ps1`. Bổ sung so sánh theo các cột V1 trong runner R03 vì runner này được preflight gọi trực tiếp. Một assertion riêng xác minh các dòng V1 vẫn có `sender_device_id NULL`.
- Server: `ServerMain.java`, DAO `KeyDeviceDao.java`, `GroupEpochDao.java`, `GroupMembershipDao.java`, handler `DeviceHandlers.java`, `GroupKeyHandlers.java`, `GroupHandlers.java`, `KeyFields.java`, `GroupEvents.java`, service `GroupEpochService.java`.
- Protocol và client: `src/main/java/com/group14/common/protocol/KeyProtocol.java`, `src/main/java/com/group14/user/services/KeyClient.java`, `docs/v2/architecture-and-protocol.md`.
- Check và CI: `scripts/checks/E2eeDeviceCheck.java`, `scripts/verify-jdbc.ps1`, `.github/workflows/ci.yml`.

## Kiểm chứng

Maven chạy trong image có sẵn `maven:3.9-eclipse-temurin-21`. Các check Java dùng JDK 21.0.13+9. Check JDBC dùng PostgreSQL 16.16, mỗi lượt có cluster tạm riêng.

| Lệnh | Kết quả |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean verify dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency` | Exit 0, `BUILD SUCCESS`, biên dịch 139 source files |
| `javac --release 21 -encoding UTF-8 -cp 'target/classes;target/dependency/*' -d <e02> scripts/checks/E02CipherCheck.java scripts/checks/E02EnvelopeCheck.java` rồi `java -cp '<e02>;target/classes;target/dependency/*' E02CipherCheck` | Exit 0, `PASS E02CipherCheck: 17 checks` |
| `java -cp '<e02>;target/classes;target/dependency/*' E02EnvelopeCheck` | Exit 0, `PASS E02 envelopes and local device keystore: 26 checks` |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E03Epoch` | Exit 0, `PASS E03 group epoch lifecycle: 33 checks` |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check G06` | Exit 0, `PASS G06NetworkCheck: 30 regular-group checks via TLS` |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeDevice` | Exit 0, `PASS E2eeDevice (56 checks, TLS + PostgreSQL 16)`. Lượt này cũng chạy lại 007 và kiểm tra cấu trúc release. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check DirectChat` | Exit 0, `PASS DirectChatCheck: 32 (production AUTH/TLS/PG16; no stale-session probes, live mail or provider)` |
| `scripts/verify-v2-release-db.ps1 -DatabasePrefix t10 -EvidenceDir <evidence> -Psql <psql> -PgDump <pg_dump> -PgRestore <pg_restore>` | Exit 0, PASS cài mới trống, cài demo và rerun, backup/restore V1, rollback fixture 003, nâng cấp và bảo toàn dữ liệu V1. |
| `psql -X -v ON_ERROR_STOP=1 -d <db> -f scripts/checks/release-migration-check.sql` với `t10_empty`, `t10_fresh`, `t10_upgrade` | Exit 0 ở cả ba, `PASS release migration001-007, sender device, group epoch lifecycle and reset invalidation structure` |
| `java scripts/checks/ArchitectureCheck.java target/classes --self-test` | Exit 0, PASS 5.667 cạnh phụ thuộc và các fixture của gate |
| `git diff --cached --check` và `python scripts/checks/check-secret-boundaries.py` | Exit 0 ở cả hai, `PASS tracked secret boundary: 866 files; no matched values printed` |

Lượt đầu Maven tách tham số `-D` do cú pháp Windows PowerShell. Lượt đầu JDBC chuyển PostgreSQL `NOTICE` thành lỗi khi gộp stderr bằng `*>`. Chạy lại với tham số Maven đặt trong dấu nháy và stdout/stderr chuyển hướng riêng ở tiến trình con. R03 lần đầu sau khi sửa cách ghi log báo sai khác checksum do cột V2 mới được tính vào dữ liệu V1. Kết quả trong bảng là sau khi đã sửa phép chiếu và xác minh lại.

Log lệnh và kế hoạch nằm trong thư mục Git metadata của worktree, dưới `(git rev-parse --absolute-git-dir)/t10-planning`. Kết quả backup/restore V1 dùng `target/t10-migration-c2d84786a5c24306814a55706df815f3/v1-t10.dump`.

## Kiểm chứng sau review P2

`KeyDeviceDao.java` chỉ trả thành công cho lượt `DEVICES.REGISTER` lặp lại nếu thiết bị còn hiệu lực. `E2eeDeviceCheck.java` gửi lại đúng ID và hai khóa công khai sau khi thu hồi, kiểm tra lỗi `CONFLICT` và xác nhận `DEVICES.LIST` trả danh sách rỗng cho tài khoản đó.

| Lệnh | Kết quả |
|---|---|
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeDevice` với ca hồi quy trên DAO của `413696a` | Exit 1, `AssertionError: Expected CONFLICT` |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeDevice` sau khi sửa | Exit 0, `PASS E2eeDevice (56 checks, TLS + PostgreSQL 16)` |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E03Epoch` sau khi sửa | Exit 0, `PASS E03 group epoch lifecycle: 33 checks` |

Log tách stdout/stderr nằm trong thư mục Git metadata `t10-planning`, với tiền tố `review-`.

## Giải thích cho vấn đáp

1. **Vì sao server tự tính fingerprint?** Server băm nhãn cố định, byte phiên bản, khóa công khai X25519 và khóa công khai Ed25519 bằng SHA-256. Client gửi hai khóa, server tính dấu vân tay từ đúng hai khóa nhận được. Client kiểm thêm dấu vân tay qua một kênh tin cậy độc lập trước khi dùng khóa.
2. **Vì sao thành viên mới không lấy được khóa cũ?** Khi chuẩn bị một epoch, server lưu danh sách user và thiết bị được nhận khóa vào `group_epoch_members`. `MINE` yêu cầu user còn trong nhóm, thiết bị nhận còn hiệu lực, gói nằm trong snapshot và epoch được tạo trong lần gia nhập hiện tại. Vì vậy người mới hoặc người vừa vào lại chỉ thấy gói thuộc lần gia nhập hiện tại.
3. **Thứ tự khóa để làm gì?** Nhóm khóa hàng `users` trước, rồi `chat_groups`, rồi đọc hoặc cập nhật epoch. Khi đổi thiết bị, giao dịch khóa tài khoản trước. Trigger 006 lấy khóa các nhóm theo thứ tự ID rồi thu hồi epoch. Bước gửi tin T11 sẽ giữ thứ tự `users → chat_groups → conversations/participants → group_key_epochs → messages`. Truy vấn kiểm epoch phải dùng khóa nhóm đã có để tránh nâng từ khóa chia sẻ lên khóa độc quyền.

## Giới hạn

- T10 triển khai phân phối khóa. UI #198 và gửi/lịch sử tin mã hóa #197 thuộc các task kế tiếp.
- `PREPARE` trả `CONFLICT` khi cần gói cho hơn 100 thiết bị. `MINE` chưa có cursor trong contract, nên lịch sử epoch có thể chạm giới hạn frame 1 MiB ở nhóm có nhiều lần đổi khóa.
- Kiểm chứng phần migration của release preflight qua R03 và SQL. Full release preflight đóng gói và GitHub Actions chưa được chạy end-to-end.
