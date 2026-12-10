# T11: Gửi tin và lịch sử mã hóa ở server (#197 CODE-10)

> Spec tự đủ. Hạn 18:30 ngày 08/12/2026 (UTC+7). Chỉ bắt đầu khi T10 đã commit và điều phối đã review.

## Bối cảnh
- Worktree `C:/Users/Minh/Desktop/chatServer-t10`. Tạo nhánh mới `feature/v2-e2ee-encrypted-send` từ head T10 `353a87a` (PR #217): `git switch -c feature/v2-e2ee-encrypted-send 353a87a`. Giữ nguyên `results/T10.md`, ghi kết quả vào `results/T11.md`.
- Merge thêm `origin/feature/v2-code04-05-search-clear` (PR #209, head `97b4238`: search/CLEAR, sửa `MessageDao`/`MessageHandlers`/`MessageHistoryService`) để không xung đột về sau. Có conflict thì giữ hành vi của cả hai bên và ghi lại.
- **Contract: `docs/v2/e2ee-server-contract.md` mục 4 (CHỐT 5, 6, 7).** Đọc hết trước khi code.
- **Không push, không mở PR, không merge.**

## Việc cần làm
1. `MESSAGES.SEND` nhận **đúng một** trong `content` hoặc `encryptedContent{ciphertext,keyVersion,senderDeviceId}`.
   - Kiểm `ciphertext`: Base64 chuẩn, byte đầu = 1, độ dài 29..16029 byte.
   - DIRECT nhận `encryptedContent`: `VALIDATION_ERROR`.
   - Nhóm thường nhận `encryptedContent`, hoặc nhóm mã hóa nhận `content`: `CONFLICT`.
   - Bỏ dòng chặn cứng `state.encrypted() -> FORBIDDEN` trong `groupSend`, thay bằng luồng mã hóa.
2. Luồng gửi nhóm mã hóa trong `SendMessageService.groupSend` (CHỐT 6, 7):
   - Giữ thứ tự khóa hiện có: `users` (sắp theo id) → `chat_groups FOR SHARE` → conversation.
   - **Không gọi `GroupEpochService.requireSendEpoch`**: nó lấy `chat_groups FOR UPDATE`, sẽ nâng khóa và deadlock giữa hai người gửi.
   - Sau bước kiểm gửi lại (`findByClientId`), gọi `GroupEpochDao.canSend(...)` với `keyVersion` và `senderDeviceId`. Không hợp lệ thì `CONFLICT` "Cần khóa nhóm hiện tại trước khi gửi tin."
   - Rồi chạy `UPDATE group_key_epochs SET messages_sent=messages_sent+1 WHERE group_id=? AND key_version=? AND state='ACTIVE' AND messages_sent<4294967296`. Không có dòng nào được cập nhật thì `CONFLICT` "Khóa nhóm đã dùng hết, chủ nhóm cần đổi khóa."
   - Rồi insert `is_encrypted=true, content=NULL, ciphertext, key_version, sender_device_id`.
   - Gửi lại cùng `clientMessageId` thì trả tin cũ, không tăng bộ đếm.
3. DTO `Message` trong SEND, LIST, AROUND và event `MESSAGE.CREATED`: tin mã hóa có `content=null`, `encrypted=true`, `encryptedContent{ciphertext,keyVersion,senderDeviceId}`. Tìm kiếm và `LLM.*` vẫn bỏ qua tin mã hóa. Không có đường nào đưa plaintext hay key lên server.
4. `ChatClient.sendEncrypted(conversationId, clientMessageId, ciphertext, keyVersion, senderDeviceId)`; parse `encryptedContent` khi nhận.
5. Cập nhật `docs/v2/architecture-and-protocol.md` phần `MESSAGES.SEND`/`Message`.

## Được sửa
`SendMessageService.java`, `MessageDao.java`, `MessageHandlers.java`, `MessageHistoryService.java` nếu cần, DTO message ở `common.protocol`/server, `GroupEpochDao.java` (thêm hàm tăng bộ đếm), `user/services/ChatClient.java`, `scripts/checks/**`, `scripts/verify-jdbc.ps1`, `.github/workflows/ci.yml`, `docs/v2/architecture-and-protocol.md`.

## Không được đụng
`LiveDirectPane.java`, `LiveGroupPane.java` (Khoa nối UI #198), `user/crypto/**`, migration đã có (cần thay đổi schema thì sửa 007 của T10), `docs/ai-logs/`, `docs/ai-evidence/`, secret.

## Tiêu chí xong
- [ ] Check mới `scripts/checks/E2eeSendCheck.java` (`-Check E2eeSend`, thêm vào CI). Chạy qua TLS thật + PostgreSQL 16 + crypto thật của Khoa (`GroupMessageCipher` với AAD đủ trường), không double. Ca tối thiểu:
  - A, B có thiết bị và epoch ACTIVE (dựng bằng `KeyClient` của T10). A `sendEncrypted`, B nhận `MESSAGE.CREATED` và giải mã đúng; LIST/AROUND trả cùng `encryptedContent`; DB có `content IS NULL`.
  - Sai epoch, thiết bị đã REVOKE, hoặc epoch bị thu hồi vì thêm thành viên: `CONFLICT`, không có dòng nào được lưu, không fallback plaintext.
  - Gửi `content` vào nhóm mã hóa: `CONFLICT`. Gửi `encryptedContent` vào nhóm thường: `CONFLICT`. Vào DIRECT: `VALIDATION_ERROR`. Base64 sai, byte đầu khác 1, hoặc độ dài ngoài khoảng: `VALIDATION_ERROR`.
  - Gửi lại cùng `clientMessageId` và cùng bản mã: một tin duy nhất, `messages_sent` chỉ tăng 1.
  - Bộ đếm: đặt `messages_sent=4294967296` bằng SQL trong check rồi gửi thì `CONFLICT`, không lưu tin.
  - Hai người gửi đồng thời nhiều tin vào cùng nhóm mã hóa (ví dụ 2 luồng × 20 tin): không deadlock, đủ số tin, `messages_sent` khớp.
  - Tìm kiếm không trả tin mã hóa; `LLM.CONTEXT` không chứa tin mã hóa.
- [ ] `mvn --batch-mode --no-transfer-progress clean verify` thành công. `-Check E2eeSend`, `-Check E2eeDevice`, `-Check G06`, `-Check GroupSend`, `-Check DirectChat -WithUi` PASS.

## Cách kiểm tra
Giống T10: Docker maven, rồi PostgreSQL 16, JDK 21, JavaFX ở cùng đường dẫn, rồi `scripts/verify-jdbc.ps1 -PostgresBin <pg> -Check <tên> [-WithUi -JavaFxModules <fx> -JavaFxNative <fx>]`.

## Bàn giao
- Commit `feat(e2ee): ...` (Refs #197 #128), không có Co-Authored-By hay "Generated with".
- `results/T11.md` gồm head SHA, file đổi, output thật, giới hạn, và mục **"Giải thích cho vấn đáp"**: vì sao không gọi `requireSendEpoch`, vì sao bộ đếm không tăng khi gửi lại, vì sao server không kiểm được AAD.
- Caveman, ponytail. Không bịa kết quả.
