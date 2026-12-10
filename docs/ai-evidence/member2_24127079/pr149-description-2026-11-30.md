# Mô tả PR #149 (C01) lúc mở, 2026-11-30 13:06

> Bản sao nội dung Claude Code soạn và đăng làm mô tả PR #149. Xem bản trên GitHub: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/149

## 1. Mục tiêu

PR này làm phần server của C01 (#111): danh sách hội thoại và mở DIRECT duy nhất theo cặp. Phần client/UI (thay dữ liệu mẫu trong `MainChatController` bằng dữ liệu thật) cần đăng nhập thật của #147, nên sẽ làm ở PR sau khi #147 merge.

Refs #111.

Base là `feature/v2-account-authentication` (#142). Nhánh đã ghép F05 `df9dbd6` (#143–#145), vì handler cần dispatcher/session của F04 và check cần transport của F05. Do đó diff của PR có cả các commit F03–F05. Commit riêng của C01 là `89e459c`.

## 2. Thay đổi

- `ConversationDao` và `ConversationService` (`server/services/chat`):
  - `openDirect`:
    - Khóa hai dòng `users` theo ID tăng dần bằng `FOR SHARE`, theo đúng thứ tự khóa liên miền trong contract.
    - Kiểm trạng thái người nhận: khóa, xóa hoặc không tồn tại đều trả `NOT_FOUND`. Kiểm block theo cả hai chiều, có block thì trả `FORBIDDEN`.
    - `INSERT ... ON CONFLICT (user_low_id, user_high_id) DO NOTHING`. Nếu cặp đã có thì đọc lại bản ghi phía kia đã commit.
    - Thêm 2 participant trong cùng transaction với `history_visible_from_message_id=1`.
  - `list`:
    - Chỉ lấy hội thoại actor là participant.
    - `lastMessage` và `unreadCount` dùng `visible_messages`, nên tin đã ẩn, tin trước mốc xóa lịch sử và tin ngoài ranh giới bị loại.
    - Keyset theo `(sortKey, conversationId)`. `pageSize` mặc định 50, tối đa 100.
- `ConversationHandlers`: validate payload (không nhận trường lạ hoặc `actorId`, ID phải là số nguyên dương). `conversationId` trả dạng chuỗi số theo contract.
- `docs/v2/conversations.md`: DTO, mã lỗi, transaction và giới hạn của cursor.
- `scripts/checks/ConversationCheck.java` và `scripts/verify-jdbc.ps1 -Check Conversation`.

Chưa nối `ServerMain`. Sau khi #147 merge chỉ cần thêm một dòng `ConversationHandlers.install(dispatcher, database)` cạnh `AccountHandlers.install`. Để lại tới lúc đó để tránh xung đột với #147.

## 3. Kiểm chứng

| Kiểm tra | Kết quả |
|---|---|
| `ConversationCheck`, PostgreSQL 16 (Docker `postgres:16`), nạp `01` + `02` seed, TLS thật | PASS 47 |
| Mutation: bỏ `ON CONFLICT`, bỏ kiểm block, bỏ kiểm trạng thái, dùng bảng `messages` thay `visible_messages`, cursor `<=`, bỏ lọc user | 6/6 làm check FAIL |
| `TlsCheck` / `ServerNetworkCheck` / `ClientTransportCheck` trên nhánh này | 11 / 53 / 442 PASS |
| `mvn --batch-mode --no-transfer-progress clean verify` (Docker `maven:3.9-eclipse-temurin-21`) | exit 0 |

Các ca chính trong check:
- Chưa đăng nhập thì bị từ chối.
- Minh chỉ thấy DIRECT seed và 2 nhóm mình tham gia.
- Mở lại, hoặc phía kia mở, ra cùng ID.
- Block theo cả hai chiều. Người nhận bị khóa, xóa hoặc không tồn tại. Tự nhắn cho mình. Sai kiểu dữ liệu, có `actorId`.
- 16 luồng mở cùng một cặp theo hai chiều, lặp với 6 cặp: mỗi cặp chỉ ra một conversation và đúng 2 participant.
- Tài khoản thứ ba không thấy hội thoại của người khác. Tin đã ẩn không còn là `lastMessage`.
- Thứ tự theo tin mới nhất. Lật hết các trang với `pageSize=1` thì khớp danh sách lấy một lần. Cursor hỏng và `pageSize` 101 bị từ chối.

Lệnh tái hiện (chưa chạy được trên máy Minh vì không có PostgreSQL 16 bản Windows, mới kiểm cú pháp script):

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Conversation
```

Ghi chú: trên nhánh #142, `scripts/javafx.ps1 -CompileOnly` lỗi vì chưa có `lib/jbcrypt`. #147 đã thêm file này.

## 4. Cần reviewer xác nhận

@AnhPham2710apg nhờ Anh review thêm 3 quy tắc sau, ý kiến của Khoa về phần block cũng được:
1. Bị chặn thì không mở DIRECT được, kể cả hội thoại đã có từ trước. Lịch sử cũ vẫn xem qua LIST.
2. Hội thoại DIRECT trống (A mở nhưng chưa gửi tin) vẫn hiện trong danh sách của B.
3. Bên bị chặn nhận `FORBIDDEN`, tức là biết mình bị chặn. Có thể đổi sang `NOT_FOUND` nếu nhóm muốn giấu.

## 5. Khai báo AI

Có dùng Claude Code (Opus 5.5) hỗ trợ code, check, mutation và mô tả PR. Log AI sẽ ghi ở phiên kế tiếp của Minh.
