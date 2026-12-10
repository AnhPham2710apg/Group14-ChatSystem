# T7: G05 gửi tin nhóm, broadcast, offline và kiểm membership (#123)

> Spec tự đủ cho worker. Worker trong worktree mới không thấy file chưa commit.
> Trạng thái: **chờ #165 (G03 Khoa) merge**. Chưa giao worker. Quyết định Minh 04/12/2026: chờ #165, khóa SHARE theo thứ tự G03.

## Bối cảnh
- Repo: Chat System Nhóm 14, Java 21, Maven, TCP/TLS, PostgreSQL 16.
- Issue #123 (G05), phụ thuộc #121 (G03, PR #165 Khoa) và #114 (C04, PR #157 Minh).
- Nhánh: `feature/v2-group-messages-g05`, tạo từ nhánh đích sau khi #165 merge (nhánh có đủ C01, C02, C04, C05, C06, G02, G03). Nếu C05/C06 chưa có trong nhánh đích thì merge `feature/v2-messages-search-c06` vào trước.
- Code hiện có (đọc trước khi sửa):
  - `src/main/java/com/group14/server/services/chat/SendMessageService.java`: gửi DIRECT. Hiện có nhánh `if (!"DIRECT".equals(target.type())) throw VALIDATION_ERROR "Chưa hỗ trợ gửi tin nhóm."` Đây là chỗ G05 mở rộng.
  - `src/main/java/com/group14/server/dao/MessageDao.java`: `findTarget` (chỉ participant còn `history_visible_through_message_id IS NULL`), `insert` (chống trùng `clientMessageId`), `viewers` (người nhận MESSAGE.CREATED, đọc qua `visible_messages`), `currentParticipants` (Khoa đã thêm điều kiện membership nhóm, nhóm chưa đóng).
  - `src/main/java/com/group14/server/dao/GroupMembershipDao.java` + `GroupMembershipService.java` (G03): khóa `users` FOR UPDATE (user_id tăng dần) → `chat_groups` FOR UPDATE → `conversations` FOR UPDATE; khi rời/loại thì xóa `group_members`, chốt `history_visible_through_message_id` = tin cuối; vào lại thì upsert participant với `history_visible_from_message_id` mới.
  - Hàm DB `public.visible_messages(user, conversation)`: lọc theo user ACTIVE, ranh giới from/through, `cleared_before_message_id`, `message_hidden`. LIST/SEARCH/AROUND/ACK của C04–C06 đã đọc qua hàm này nên dùng chung cho nhóm.
- Tài liệu: `docs/v2/messages.md`, `docs/v2/group-permissions-and-encryption.md` (nhóm đóng không gửi tin, người rời không nhận event sau khi mất quyền).

## Mục tiêu
`MESSAGES.SEND` chạy cho hội thoại `GROUP` dùng chung đường lưu, chống trùng, lịch sử và ACK với DIRECT. Chỉ thành viên hiện tại của nhóm chưa đóng được gửi. Tin mới phát `MESSAGE.CREATED` tới phiên đang mở của thành viên thấy được tin; thành viên offline đọc lại qua `MESSAGES.LIST` khi đăng nhập. Người rời/bị loại không nhận tin sau ranh giới; vào lại không thấy tin trong thời gian vắng mặt.

## Cốt lõi (Minh đã chọn): khóa SHARE theo thứ tự G03
Trong một transaction gửi tin GROUP:
1. `findByClientId` trước (gửi lại trả tin cũ, như DIRECT).
2. Khóa `users` của actor `FOR SHARE`, kiểm ACTIVE và chưa xóa mềm.
3. Khóa `chat_groups` của nhóm `FOR SHARE`; `closed_at IS NOT NULL` → `CONFLICT`.
4. Khóa `conversations` của nhóm `FOR SHARE`.
5. Kiểm actor còn trong `group_members` và participant có `history_visible_through_message_id IS NULL`.
6. `messages.insert` rồi commit.

Lý do: G03 lấy FOR UPDATE cùng thứ tự nên không deadlock; lệnh loại/rời phải chờ tin đang gửi commit, nên `history_visible_through_message_id` luôn tính sau tin đó. Nhiều người gửi cùng nhóm vẫn chạy song song (SHARE không chặn SHARE).

Không khóa `users` của người nhận: người nhận bị khóa/xóa đã bị `visible_messages` loại khỏi người nhận.

## Mã lỗi (đề xuất, Minh xác nhận khi giao)
- Không phải participant của hội thoại, hoặc hội thoại không tồn tại: `NOT_FOUND` (giữ như DIRECT).
- Đã rời/bị loại (participant có `through` khác NULL hoặc không còn trong `group_members`): `FORBIDDEN` "Bạn không còn là thành viên nhóm này."
- Nhóm đã đóng: `CONFLICT` "Nhóm đã đóng."
- Gửi lại `clientMessageId` sau khi đã bị loại: trả tin đã lưu (không lặp side effect), như DIRECT.

## Skill nên dùng
- Luôn bật: `caveman` (chat ngắn; code, commit, `results/` viết đầy đủ) và `ponytail` (ít code nhất mà vẫn đúng; không cắt validate, xử lý lỗi, bảo mật).
- `superpowers:test-driven-development`: viết ca kiểm trước, chạy thấy FAIL, rồi sửa.

## Được sửa
- `src/main/java/com/group14/server/services/chat/SendMessageService.java`
- `src/main/java/com/group14/server/dao/MessageDao.java` (thêm query khóa/kiểm membership nếu cần)
- `scripts/checks/GroupMessageCheck.java` (mới) và dòng chạy nó trong `scripts/verify-jdbc.ps1` / CI nếu các check khác chạy ở đó
- `docs/v2/messages.md` (thêm mục GROUP)
- `results/T7.md`

## Không được đụng
- `docs/ai-logs/`, `docs/ai-evidence/`, `src/main/java/com/group14/common/`
- Schema `script/*.sql` (không cần đổi schema)
- `GroupMembershipService`/`GroupMembershipDao` của Khoa (cần đổi thì ghi vào `results/T7.md`, không tự sửa)
- UI JavaFX (C07 làm sau)
- Mã hóa nhóm E01/E02: ngoài phạm vi; G05 gửi plaintext như DIRECT.

## Tiêu chí xong (ca kiểm đề xuất, Minh chốt trước khi giao)
- [ ] 3 client TLS thật (A OWNER, B, C MEMBER): A gửi, B và C nhận `MESSAGE.CREATED`; B gửi, A và C nhận.
- [ ] C offline lúc A gửi; C đăng nhập lại, `MESSAGES.LIST` có tin đó; ACK delivered/read của C phát `MESSAGE.DELIVERY_CHANGED` tới thành viên hiện tại.
- [ ] A loại C; tin tiếp theo của A không tới C (không event, không có trong LIST của C); C vẫn LIST được tin trước ranh giới; C gửi bị `FORBIDDEN`; C ACK tin sau ranh giới không đổi cursor.
- [ ] C vào lại; không thấy tin trong khoảng vắng mặt; thấy tin gửi sau khi vào lại.
- [ ] Nhóm đóng: gửi bị `CONFLICT`, không lưu tin.
- [ ] Chống trùng: gửi lại cùng `clientMessageId` trả cùng `messageId`, `created=false`, không phát event lần hai.
- [ ] Đồng thời: 20 vòng, A gửi song song với lệnh loại C. Mỗi vòng tin của A hoặc nằm trong ranh giới của C và C nhận được, hoặc nằm sau ranh giới và C không thấy. Không deadlock, không lỗi 40P01.
- [ ] Hồi quy DIRECT: `MessageCheck`, `MessageHistoryCheck`, `ConversationCheck` vẫn PASS.
- [ ] Ca đột biến: bỏ bước kiểm `group_members` → ít nhất một ca FAIL; bỏ khóa `conversations FOR SHARE` → ca đồng thời FAIL (ghi kết quả vào `results/T7.md`).
- [ ] `mvn --batch-mode --no-transfer-progress clean verify` exit 0.

## Cách kiểm tra
Thêm `'GroupMessage'` vào `ValidateSet` của `-Check` và vào `$chatChecks` trong `scripts/verify-jdbc.ps1` (script tự dựng cluster PG16 tạm từ `-PostgresBin`, cần JDK 21).
```
mvn --batch-mode --no-transfer-progress clean verify
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\verify-jdbc.ps1 -PostgresBin <thư mục bin PG16> -Check GroupMessage
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\verify-jdbc.ps1 -PostgresBin <thư mục bin PG16> -Check Message
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\verify-jdbc.ps1 -PostgresBin <thư mục bin PG16> -Check MessageHistory
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\verify-jdbc.ps1 -PostgresBin <thư mục bin PG16> -Check M2
```
Máy Minh không có PG16 cài sẵn: chạy trong Docker `postgres:16` hoặc dựa vào CI job "PostgreSQL 16 and V2 account/network checks".
Exit code khác 0 = task thất bại. Ghi số ca PASS của `GroupMessageCheck` và các check hồi quy.

## Bàn giao
Ghi `results/T7.md` theo `results/_TEMPLATE.md` (có mục "Giải thích cho vấn đáp": vì sao SHARE không deadlock với G03, vì sao ranh giới đúng), commit, gửi `worker_done`.
