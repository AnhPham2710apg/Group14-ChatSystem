# T10: API thiết bị và khóa nhóm ở server (#196 CODE-09)

> Spec tự đủ. Code sprint 08/12/2026 (UTC+7), hạn 17:00. Làm nhanh, diff nhỏ nhất, nhưng không cắt validate/quyền/bảo mật.

## Bối cảnh
- Repo AnhPham2710apg/Group14-ChatSystem: Java 21, JavaFX 21, Maven, socket TLS + JSON envelope, PostgreSQL 16.
- Worktree `C:/Users/Minh/Desktop/chatServer-t10`, nhánh `feature/v2-e2ee-device-api`, head `e12a71e`. Kiểm `git log -1`.
  - Base = draft #213 của Khoa (`1f654e1`/`4565fc2`: migration `006_group_epoch_lifecycle`, `GroupEpochService`, `GroupEpochDao`, `E03EpochCheck`, `G06NetworkCheck`) + merge #211 (`9f276b8`: client crypto `com.group14.user.crypto.*`, Tink 1.24.0, `E02CipherCheck`, `E02EnvelopeCheck`).
- **Contract bắt buộc: `docs/v2/e2ee-server-contract.md` (đã commit, Minh đã chốt).** Đọc hết trước khi code. T10 làm mục 1, 2, 3 và phần migration 007 của mục 4 (CHỐT 5 và CHỐT 7). Phần gửi tin mã hóa (mục 4 còn lại) là T11, **không làm ở đây**.
- Commit trong worktree. **Không push, không mở PR, không merge.**

## Việc cần làm
1. Migration `script/v2-migrations/007_message_sender_device.sql` theo mẫu 003/006:
   - advisory lock 140092;
   - yêu cầu 006 đã có, chặn số 7 trùng tên khác;
   - `messages.sender_device_id uuid` FK `key_devices(device_id)`; CHECK chỉ ràng buộc tin mới bằng `NOT VALID`, để seed V1 mã hóa không có thiết bị vẫn giữ nguyên;
   - `group_key_epochs.messages_sent bigint NOT NULL DEFAULT 0 CHECK (messages_sent BETWEEN 0 AND 4294967296)`;
   - ghi `v2_schema_migrations(7,'message_sender_device')`.
   - Nối 007 vào mọi chỗ đang liệt kê 001–006: `scripts/verify-jdbc.ps1`, `.github/workflows/ci.yml`, `scripts/checks/release-migration-check.sql`, `scripts/verify-release-preflight.ps1` và script đóng gói nếu có (`git grep -n "006_group_epoch_lifecycle"`).
2. `KeyDeviceDao` mới:
   - register: server tự tính fingerprint `SHA-256("group14-device-fingerprint" ‖ 0x01 ‖ identityPublicKey ‖ signingPublicKey)`, không nhận fingerprint từ client;
   - revoke;
   - list theo user.
   - Quy tắc lấy từ contract mục 2: đăng ký lại cùng `deviceId` và cùng key thì trả bản cũ; còn thiết bị hiệu lực khác thì `CONFLICT`, phải `REVOKE` trước; `DEVICES.LIST` chỉ trả user là actor hoặc chung nhóm với actor.
3. Handler cho các action theo đúng tên, payload và DTO của contract:
   - `DEVICES.REGISTER`, `DEVICES.REVOKE`, `DEVICES.LIST`;
   - `GROUPS.SET_ENCRYPTION`, `GROUP_KEYS.PREPARE`, `GROUP_KEYS.PUBLISH`, `GROUP_KEYS.MINE`;
   - event `GROUP_KEYS.CHANGED` sau khi `PUBLISH` commit.
   - Cách làm handler:
     - Bọc `GroupEpochService` có sẵn, không viết lại.
     - Đăng ký handler theo pattern `GroupHandlers`/dispatcher hiện có.
     - Actor chỉ lấy từ session.
     - Base64 chuẩn; sai Base64 hoặc sai độ dài thì `VALIDATION_ERROR` có `fieldErrors`.
     - Chỉ dùng mã lỗi có sẵn.
   - `GROUP_KEYS.MINE`:
     - Chỉ thành viên hiện tại gọi được.
     - Chỉ trả gói của thiết bị còn hiệu lực của actor, ở các epoch actor có trong `group_epoch_members`. Thành viên mới không lấy được khóa cũ (CHỐT 3).
4. Client mỏng `com.group14.user.services.KeyClient` gọi các action trên, đủ dùng cho check và cho Khoa nối UI #198. Không sửa `LiveDirectPane`/`LiveGroupPane`.
5. Cập nhật `docs/v2/architecture-and-protocol.md` (bảng action + event) cho khớp contract.

## Được sửa
`script/v2-migrations/007_*.sql`, `src/main/java/com/group14/server/**` (dao, network handler, service), `src/main/java/com/group14/common/protocol/**` nếu cần DTO, `src/main/java/com/group14/user/services/KeyClient.java`, `scripts/checks/**`, `scripts/verify-jdbc.ps1`, `.github/workflows/ci.yml`, `scripts/verify-release-preflight.ps1`, `docs/v2/architecture-and-protocol.md`.

## Không được đụng
- `LiveDirectPane.java`, `LiveGroupPane.java`, `UserWorkspace.java`, `LlmComposer.java`.
- `SendMessageService.java`, `MessageDao.java`, `MessageHandlers.java` (T11 làm).
- `user/crypto/**` (của Khoa).
- `docs/ai-logs/`, `docs/ai-evidence/`, secret, `.env`.

## Tiêu chí xong
- [ ] Check mới `scripts/checks/E2eeDeviceCheck.java`, đăng ký trong `verify-jdbc.ps1` (`-Check E2eeDevice`) và CI. Chạy qua dispatcher production + TLS thật + PostgreSQL 16, client là `KeyClient` và crypto thật của Khoa (không double). Ca tối thiểu:
  - A, B, C đăng ký thiết bị bằng `DeviceKeys.generate`. Fingerprint server trả về đúng `identity.fingerprint()`. Gửi lại REGISTER cùng key thì không lỗi; khác key khi chưa REVOKE thì `CONFLICT`. REVOKE rồi đăng ký mới thì được.
  - Fingerprint giả trong payload bị bỏ qua hoặc từ chối; key sai độ dài hoặc sai Base64 thì `VALIDATION_ERROR`.
  - OWNER A `SET_ENCRYPTION` → `PREPARE` → tự `GroupKeyEnvelope.wrap` cho từng recipient → `PUBLISH`. B nhận event `GROUP_KEYS.CHANGED`, `MINE` rồi `unwrap` ra đúng khóa A tạo.
  - Không phải OWNER thì không `PREPARE`/`PUBLISH` được. Người ngoài nhóm (C) không `MINE` được (`NOT_FOUND`) và `DEVICES.LIST` không thấy thiết bị của A/B.
  - C được thêm vào nhóm thì epoch cũ bị thu hồi (trigger 006). Sau epoch mới, C `MINE` chỉ thấy epoch mới, không thấy epoch cũ.
  - Thành viên chưa có thiết bị thì `PREPARE` trả `CONFLICT`. PUBLISH sai snapshot thì `CONFLICT`. PUBLISH lại cùng gói khi đã ACTIVE thì thành công, không nhân bản.
- [ ] Migration chạy được khi cài mới, nâng cấp và chạy lại (không lỗi, không ghi đè): check SQL hoặc ca trong runner hiện có.
- [ ] `mvn --batch-mode --no-transfer-progress clean verify` thành công. `E02CipherCheck`, `E02EnvelopeCheck`, `-Check E03Epoch` (nếu có tên đó), `-Check G06`, `-Check E2eeDevice`, `-Check DirectChat` PASS.

## Cách kiểm tra
- Build: máy không có `mvn` thì dùng Docker `maven:3.9-eclipse-temurin-21`; với Git Bash đặt `MSYS_NO_PATHCONV=1`. Sau đó chạy `dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency`.
- Môi trường:
  - PostgreSQL 16: `C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin`.
  - JDK 21: `C:\Users\Minh\AppData\Local\Temp\chatserver-test-jdk21\jdk-21.0.13+9`.
  - JavaFX: `C:\Users\Minh\AppData\Local\Temp\claude\s\303546429817\scratchpad\fx`.
- Lệnh: `scripts/verify-jdbc.ps1 -PostgresBin <pg> -Check <tên>`. Đọc script để biết tên check đúng.
- Exit code khác 0 nghĩa là task thất bại.

## Bàn giao
- Commit tiếng Việt, kiểu `feat(e2ee): ...` (Refs #196 #125). **Không thêm Co-Authored-By hay "Generated with"**.
- `results/T10.md` (không commit) gồm:
  - head SHA, file đổi;
  - lệnh đã chạy và output PASS/FAIL thật;
  - giới hạn;
  - mục **"Giải thích cho vấn đáp"** bằng lời đơn giản (vì sao server tự tính fingerprint, vì sao thành viên mới không lấy được khóa cũ, thứ tự khóa).
- Không bịa kết quả. Lệnh nào không chạy được thì ghi lý do.
- Quy tắc: caveman (chat ngắn), ponytail (diff nhỏ, tái dùng code sẵn có, không abstraction thừa). Không in key.
