# Contract server E2EE cho #196/#197

Nguồn: `docs/v2/e02-client-crypto.md` của Khoa (#211 `9f276b8`), schema `003_group_key_epochs`, draft #213 `1f654e1` (`006_group_epoch_lifecycle`, `GroupEpochService`, `GroupEpochDao`), base #207 `1f0b14f`. Các mục **[CHỐT]** là phần cốt lõi, Minh đã chốt ngày 08/12/2026.

## 1. Quy ước chung

- Actor luôn lấy từ session. Payload không có `userId` của người gọi.
- UUID dạng `UUID.toString()`. Dữ liệu nhị phân là Base64 chuẩn (RFC 4648, có padding). Sai Base64 hoặc sai độ dài thì trả `VALIDATION_ERROR` kèm `fieldErrors`.
- Độ dài cố định: public key X25519 32 byte, public key Ed25519 32 byte, fingerprint 32 byte, encapsulated key 32 byte, wrapped key 48 byte, chữ ký 64 byte, `suiteVersion` = 1.
- Mảng tối đa 100 phần tử, như quy tắc protocol hiện có.
- Mã lỗi chỉ dùng mã đã có trong `architecture-and-protocol.md` mục 8: `VALIDATION_ERROR`, `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`, `SESSION_REVOKED`. Không thêm mã mới (Anh dặn ở #188 không tự đặt enum chưa có code).

## 2. Thiết bị (#196)

| Action | Payload | Kết quả | Quyền, lỗi |
|---|---|---|---|
| `DEVICES.REGISTER` | `deviceId`, `identityPublicKey`, `signingPublicKey` | `device` | Đăng ký cho chính actor. Gửi lại cùng `deviceId` và cùng key thì trả bản đã có. Actor đã có thiết bị khác còn hiệu lực thì `CONFLICT`. |
| `DEVICES.REVOKE` | `deviceId` | `device` (có `revokedAt`) | Chỉ thu hồi thiết bị của chính mình. Đã thu hồi rồi thì trả lại trạng thái cuối. Thiết bị không phải của mình thì `NOT_FOUND`. |
| `DEVICES.LIST` | `userIds` (1–100) | `devices`: thiết bị còn hiệu lực | Chỉ trả user là actor hoặc đang chung ít nhất một nhóm với actor. User khác bị bỏ qua, không báo lỗi (che sự tồn tại). |

DTO `device`: `userId`, `deviceId`, `identityPublicKey`, `signingPublicKey`, `fingerprint`, `createdAt`, `revokedAt` (null nếu còn hiệu lực).

- **[CHỐT 1] Fingerprint do ai tính?** Server tự tính lại `SHA-256("group14-device-fingerprint" ‖ 0x01 ‖ identityPublicKey ‖ signingPublicKey)` đúng như `DeviceKeys.Identity.fingerprint()`, không nhận fingerprint từ client. Cột `fingerprint` đang `UNIQUE` nên cặp key trùng sẽ bị `CONFLICT`. Client vẫn tự tính lại và so với kênh tin cậy ngoài server (UI của Khoa #198); server chỉ lưu, không làm bằng chứng tin cậy.
- **[CHỐT 2] Đổi thiết bị.** Muốn đăng ký thiết bị mới thì phải `DEVICES.REVOKE` thiết bị cũ trước, không tự thu hồi khi `REGISTER`. Trigger của 006 sẽ thu hồi epoch của mọi nhóm actor đang tham gia, nên chủ nhóm phải cấp khóa lại.

## 3. Khóa nhóm (#196)

Bọc `GroupEpochService` của Khoa (#213), không viết lại logic.

| Action | Payload | Kết quả | Quyền, lỗi |
|---|---|---|---|
| `GROUPS.SET_ENCRYPTION` | `groupId`, `encrypted` | `group` | Chỉ OWNER, gọi `setEncryption`. Đặt lại đúng giá trị đang có thì trả trạng thái hiện tại. |
| `GROUP_KEYS.PREPARE` | `groupId`, `creatorDeviceId` | `keyVersion`, `recipients`: danh sách `device` | Chỉ OWNER, gọi `prepare`. Còn thành viên chưa đăng ký thiết bị hoặc đã có epoch ACTIVE thì `CONFLICT`. |
| `GROUP_KEYS.PUBLISH` | `groupId`, `keyVersion`, `creatorDeviceId`, `envelopes`: `{deviceId, encapsulatedKey, wrappedKey, signature}` | `keyVersion`, `state` = `ACTIVE` | Chỉ OWNER, gọi `publish`. Snapshot đổi hoặc phiên bản khác thì `CONFLICT`. Gửi lại cùng gói khi đã ACTIVE thì trả thành công. |
| `GROUP_KEYS.MINE` | `groupId` | `envelopes`: `{keyVersion, state, sender: device, suiteVersion, encapsulatedKey, wrappedKey, signature}` | Chỉ thành viên hiện tại. Chỉ trả gói gửi cho thiết bị còn hiệu lực của actor, ở các epoch actor có trong snapshot. Không phải thành viên thì `NOT_FOUND`. |

Event `GROUP_KEYS.CHANGED` (`groupId`, `keyVersion`, `state`) gửi tới thành viên sau khi `PUBLISH` commit, để client gọi `GROUP_KEYS.MINE`. Không có event khi trigger 006 thu hồi epoch: client biết qua `CONFLICT` lúc gửi.

- **[CHỐT 3] Thành viên mới có lấy được khóa cũ không?** Không. `GROUP_KEYS.MINE` chỉ trả epoch có actor (đúng thiết bị còn hiệu lực) trong `group_epoch_members` và actor phải đang là thành viên. Người bị loại rồi vào lại lấy lại được epoch mình từng có trong snapshot (khớp quyết định rejoin: giữ tin từng có quyền thấy), không lấy được epoch tạo lúc vắng mặt vì snapshot của epoch đó không có họ.
- **[CHỐT 4] Chủ nhóm offline.** Fail-closed: tin mã hóa chỉ gửi được sau khi chủ nhóm online và cấp khóa. Đến khi OWNER online và `PREPARE`/`PUBLISH`, nhóm không gửi được tin mã hóa. UI hiện trạng thái "chờ chủ nhóm cấp khóa" (#198 của Khoa đã giữ bản nháp). Không cho thành viên khác tạo epoch vì service của Khoa chỉ cho OWNER.

## 4. Gửi tin và lịch sử mã hóa (#197)

`MESSAGES.SEND`: `conversationId`, `clientMessageId`, và **đúng một** trong `content` hoặc `encryptedContent`.

`encryptedContent`: `ciphertext` (Base64 khung `GroupMessageCipher`: 1 byte phiên bản + nonce 12 byte + bản mã + tag 16 byte), `keyVersion`, `senderDeviceId`.

- Server kiểm: Base64 hợp lệ; byte đầu = 1; độ dài từ 29 đến 16 029 byte (tối đa 4000 ký tự × 4 byte UTF-8, cộng 29 byte khung). Server không giải mã và không kiểm AAD.
- Nhóm thường nhận `encryptedContent`, hoặc nhóm mã hóa nhận `content`: `CONFLICT`. DIRECT nhận `encryptedContent`: `VALIDATION_ERROR` (V2 chỉ mã hóa nhóm).
- `Message` trả về trong SEND, LIST, AROUND và event `MESSAGE.CREATED` dùng chung cấu trúc. Tin mã hóa có `content` = null, `encrypted` = true và `encryptedContent` như trên. Tìm kiếm và `LLM.*` bỏ qua tin mã hóa như hiện tại.
- Gửi lại: cùng `clientMessageId` thì trả tin đã lưu, như luồng thường. Client gửi lại đúng bản mã cũ, không mã hóa lại. Kiểm actor/session/membership/nhóm hoạt động trước lookup; người đã bị kick/leave vẫn bị chặn. Khóa OWNER có thể chuyển OWNER cho thành viên còn hoạt động: người kế nhiệm còn quyền nhận lại kết quả đã commit (`duplicate=true`), kể cả epoch đã retired; request chưa commit hoặc mã gửi mới dùng epoch cũ phải bị chặn. Không tăng row/quota khi trả duplicate. Đây là mô tả hành vi đã có trong SQL và SendMessageService, không đổi policy hoặc runtime.

- **[CHỐT 5] Lưu `senderDeviceId` ở đâu?** Bảng `messages` chỉ có `ciphertext` và `key_version`, nhưng AAD cần `senderDeviceId` để giải mã. Migration `007_message_sender_device` thêm cột `sender_device_id uuid` (FK `key_devices`) và CHECK: tin mã hóa mới phải có cột này. Seed V1 cũ để null và giữ nguyên, không bịa khóa. Số 007 vì Khoa đã dùng 006.
- **[CHỐT 6] Thứ tự khóa khi gửi tin nhóm mã hóa.** `groupSend` hiện giữ `users` (sắp theo id) → `chat_groups FOR SHARE` → conversation. `requireSendEpoch` của Khoa lại khóa `users` → `chat_groups FOR UPDATE`. Gọi nó sau khi đã giữ `FOR SHARE` sẽ nâng khóa, và hai người gửi cùng lúc sẽ deadlock. Chốt: không gọi `requireSendEpoch` trong `groupSend`. Sau các khóa đã có và sau bước kiểm gửi lại, gọi thẳng `GroupEpochDao.canSend(groupId, keyVersion, actor, senderDeviceId)`. Như vậy vẫn an toàn vì `retire_group_epochs` và `prepare`/`publish` đều lấy `chat_groups FOR UPDATE`, nên epoch không đổi khi người gửi còn giữ `FOR SHARE`. Thứ tự chung: `users → chat_groups → conversations/participants → group_key_epochs (kiểm và tăng bộ đếm) → messages`.
- **[CHỐT 7] Giới hạn số tin mỗi khóa (nonce).** Nonce ngẫu nhiên 96 bit an toàn tới khoảng 2^32 (~4,29 tỷ) tin mỗi khóa. Demo không chạm tới, nhưng nghiệp vụ vẫn chặn cứng. Migration 007 thêm `group_key_epochs.messages_sent bigint NOT NULL DEFAULT 0 CHECK(messages_sent BETWEEN 0 AND 4294967296)`. Khi gửi tin mã hóa, sau bước kiểm gửi lại và trong cùng giao dịch với insert, chạy `UPDATE group_key_epochs SET messages_sent=messages_sent+1 WHERE group_id=? AND key_version=? AND state='ACTIVE' AND messages_sent<4294967296`. Không có dòng nào được cập nhật thì trả `CONFLICT` ("Khóa nhóm đã dùng hết, chủ nhóm cần đổi khóa"). Gửi lại trả tin cũ nên không tăng bộ đếm; giao dịch rollback thì bộ đếm cũng rollback. Lệnh UPDATE khóa dòng epoch nên người gửi cùng nhóm xếp hàng ở bước này; demo chấp nhận được.

## 5. Phạm vi file

- #196: `common.protocol` (DTO device/envelope), `server/network` (`DeviceHandlers`, `GroupKeyHandlers`, đăng ký trong dispatcher), `server/dao/KeyDeviceDao` mới, ghép `GroupEpochService`/`GroupEpochDao` từ #213, client `services/KeyClient` mỏng cho check. Không sửa `LiveDirectPane`/`LiveGroupPane` (Khoa nối UI ở #198).
- #197: `SendMessageService.groupSend`, `MessageDao` (insert/select bản mã), DTO `Message`, `MessageHandlers` (`encryptedContent`), migration 007, `ChatClient.sendEncrypted`.
- Kiểm: hai `UserApp`/client thật qua TLS + PostgreSQL 16. A đăng ký, B đăng ký, OWNER `PREPARE`/`PUBLISH`, B `MINE` rồi mở gói bằng `GroupKeyEnvelope.unwrap`. A gửi bản mã, B giải mã đúng. Người ngoài nhóm không lấy được gói. Gửi khi epoch bị thu hồi thì `CONFLICT`, không lưu plaintext. Gửi lại không nhân bản tin. Cài mới, nâng cấp và chạy lại migration đều nhất quán.
