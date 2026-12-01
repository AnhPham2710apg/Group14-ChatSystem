# C01 (#111): Danh sách hội thoại và DIRECT duy nhất

Bổ sung DTO cho hai action trong contract #139 mục 6. Actor luôn lấy từ session. Client không gửi `actorId`.

## CONVERSATIONS.OPEN_DIRECT

- Request: `{ "targetUserId": 8 }`. Trường này phải là số nguyên dương, và payload không được có trường nào khác.
- Response: `{ "conversationId": "6" }`. Mở lại, hoặc phía kia mở, đều trả cùng ID.
- Lỗi:

  | Mã | Khi nào |
  |---|---|
  | `VALIDATION_ERROR` | Tự nhắn cho chính mình, hoặc `targetUserId` sai kiểu |
  | `NOT_FOUND` | Người nhận không tồn tại, bị khóa hoặc đã xóa. Ba trường hợp dùng chung một thông báo |
  | `FORBIDDEN` | Một trong hai phía đã chặn phía kia |
  | `SESSION_REVOKED` | Tài khoản người mở bị khóa hoặc xóa trong lúc chờ khóa (sau bước kiểm session của dispatcher) |

- Transaction:
  1. Khóa hai dòng `users` theo ID tăng dần (`FOR SHARE`), sau đó kiểm trạng thái của cả người mở lẫn người nhận, rồi kiểm block. `FOR SHARE` vẫn cho hai lần mở cùng cặp chạy song song, nhưng phải chờ `block_user` (khóa `FOR UPDATE`) commit xong.
  2. Chạy `INSERT ... ON CONFLICT (user_low_id, user_high_id) DO NOTHING`. Nếu bản ghi đã có thì đọc lại bản ghi phía kia đã commit.
  3. Chỉ thêm participant cho **người mở** (`ON CONFLICT DO NOTHING`), với `history_visible_from_message_id=1`, `history_visible_through_message_id=NULL`, nghĩa là thấy toàn bộ lịch sử DIRECT. Người nhận thành participant khi tin đầu tiên lưu thành công (`MESSAGES.SEND`, C02) hoặc khi tự gọi `OPEN_DIRECT`. Bị từ chối (block, khóa) thì rollback, không thêm participant.

## CONVERSATIONS.LIST

- Request: `{ "cursor"?: string, "pageSize"?: 1..100 }`. Nếu không gửi `pageSize` thì mặc định là 50.
- Response: `{ "items": [...], "hasMore": bool, "nextCursor": string|null }`. Mỗi item gồm:

```json
{"conversationId":"6","type":"DIRECT","title":"Other demo","groupId":null,
 "peer":{"userId":8,"username":"other.demo","fullName":"Other demo"},
 "lastReadMessageId":null,"lastDeliveredMessageId":null,"unreadCount":1,
 "lastMessage":{"messageId":"12","senderUserId":8,"encrypted":false,"preview":"Xin chao","createdAt":"2026-11-30T06:00:00Z"}}
```

- Phạm vi: chỉ các hội thoại mà actor là participant. GROUP lấy `title` là tên nhóm và không có `peer`.
- DIRECT (chốt theo review #149 của Anh):
  - A mở mà chưa gửi tin: A thấy, B chưa thấy.
  - B thấy sau khi tin đầu lưu thành công, hoặc khi B tự mở.
  - Ẩn hoặc xóa hết lịch sử không bỏ dòng participant. Hội thoại vẫn trong danh sách với `lastMessage` null.
- `lastMessage` và `unreadCount` dùng cùng predicate với lịch sử, tức hàm `visible_messages`. Hàm này loại tin đã ẩn, tin trước mốc xóa lịch sử và tin ngoài ranh giới participant.
- `preview` là 120 ký tự đầu của tin, null với tin mã hóa. `lastMessage` null nếu actor chưa thấy tin nào.
- `unreadCount` chỉ đếm tin của người khác.
- Thứ tự: tin cuối mà actor thấy, mới nhất trước. Hội thoại chưa có tin nằm cuối danh sách.
- Cursor là chuỗi `sortKey:conversationId`, dùng làm keyset giảm dần. Khi có tin mới, hội thoại nhảy lên đầu. Vì vậy client đang lật trang có thể gặp lại hoặc bỏ sót hội thoại đó; tải lại trang đầu sẽ thấy đúng.

## Kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Conversation
```

`ConversationCheck` chạy qua `ChatServer` TLS thật với dữ liệu seed V1. Phần đăng nhập trong check là bản giả, chỉ dùng để test. Check gồm:
- Kiểm quyền xem.
- Mở lại DIRECT ở cả hai chiều.
- Block, khóa, xóa, validation.
- 16 luồng mở cùng một cặp theo hai chiều, lặp 6 cặp.
- Người mở bị khóa hoặc xóa trong lúc chờ khóa hàng `users`: bị từ chối, không để lại hội thoại.
- Tin đã ẩn, số tin chưa đọc, thứ tự, phân trang.
