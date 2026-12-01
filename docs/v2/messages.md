# C02 (#112): Gửi tin thật và chống gửi trùng

Bổ sung DTO cho `MESSAGES.SEND` (contract #139 mục 6) và event `MESSAGE.CREATED` (mục 7). Actor luôn lấy từ session.

## Migration 002

`script/v2-migrations/002_message_client_id.sql` theo format runner F06 (#152):

- Thêm cột `messages.client_message_id uuid`. Tin V1 giữ NULL.
- Thêm unique index partial `(sender_id, client_message_id) WHERE client_message_id IS NOT NULL`. Khóa chống trùng gắn actor và `clientMessageId` theo contract mục 5.
- Ghi ledger `v2_schema_migrations` version 2. Chạy lại thì bỏ qua.

## MESSAGES.SEND

- Request: `{ "conversationId": "1", "clientMessageId": "<UUID>", "content": "..." }`. `conversationId` là chuỗi số. `clientMessageId` là UUID dạng chuẩn 36 ký tự, client giữ nguyên khi gửi lại. Payload không được có trường lạ hoặc `actorId`.
- Response: `{ "message": {...}, "duplicate": false }`. `duplicate=true` nghĩa là tin đã lưu từ lần gửi trước.

```json
{"messageId":"12","conversationId":"1","senderUserId":3,"clientMessageId":"2f0c…","encrypted":false,
 "content":"Chào Anh","createdAt":"2026-12-01T04:05:50.079646Z"}
```

- Lỗi:

  | Mã | Khi nào |
  |---|---|
  | `VALIDATION_ERROR` | Nội dung rỗng, chỉ có khoảng trắng, chứa ký tự NUL hoặc dài quá 4000 ký tự (đếm code point). Sai kiểu trường. Có `encryptedContent` (DIRECT không mã hóa). Hội thoại nhóm (làm ở G05 #123) |
  | `NOT_FOUND` | Hội thoại không tồn tại, hoặc actor không phải participant |
  | `FORBIDDEN` | Một trong hai phía bị khóa hoặc đã xóa, hoặc có block theo một trong hai chiều |
  | `CONFLICT` | `clientMessageId` đã dùng cho hội thoại khác |
  | `DEPENDENCY_UNAVAILABLE` | Lỗi DB, kể cả lỗi lúc commit. Không có tin nào được lưu, client gửi lại cùng `clientMessageId` là an toàn |

- Transaction:
  1. Tìm tin theo `(actor, clientMessageId)`. Nếu đã có thì trả lại tin đó, kể cả khi sau đó đã bị chặn (không lặp side effect).
  2. Kiểm actor là participant còn quyền gửi, rồi khóa hai dòng `users` theo ID tăng dần bằng `FOR SHARE`. Kiểm trạng thái và block trong lúc giữ khóa. `block_user` (khóa `FOR UPDATE`) phải chờ, hoặc SEND chờ `block_user` commit rồi mới thấy block.
  3. `INSERT ... ON CONFLICT (sender_id, client_message_id) DO NOTHING`. Hai lần gửi lại chạy song song: lần sau chờ lần trước commit rồi đọc lại tin đó.
  4. Tin mới lưu được thì thêm người nhận làm participant (`ON CONFLICT DO NOTHING`) trong cùng transaction. Người nhận chưa mở DIRECT chỉ thấy hội thoại sau tin đầu này (review #149). Tin bị từ chối thì rollback nên không thêm.

## MESSAGE.CREATED

- Payload: `{ "conversationId": "1", "message": {...} }`, cùng dạng `message` của response.
- Phát sau commit, chỉ khi tin mới được tạo (gửi lại không phát lần hai).
- Người nhận: mọi socket của participant còn thấy tin (cùng predicate `visible_messages`), gồm cả các socket khác của người gửi. Với DIRECT, điều này tương đương cả hai participant. Predicate chỉ khác biệt với nhóm (G05).
- Nếu đọc danh sách người nhận lỗi thì vẫn trả thành công, vì tin đã lưu. Client tải lại sẽ thấy.
- Hai tin gửi song song có thể tới client khác thứ tự. Client sắp theo `messageId`.

## Kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Message
```

`MessageCheck` chạy qua `ChatServer` TLS thật với dữ liệu seed V1 và migration 002. Phần đăng nhập trong check là bản giả, chỉ dùng để test. Check gồm:
- Người nhận có hai socket đều nhận event, socket của người gửi cũng nhận, người ngoài không nhận.
- Gửi lại tuần tự và 16 luồng song song cùng `clientMessageId`: một dòng, một event.
- Không phải participant, nhóm, block hai chiều, người nhận bị khóa hoặc đã xóa.
- Validation: rỗng, NUL, 4001 ký tự, 4000 emoji hợp lệ, `actorId`, `encryptedContent`, sai kiểu.
- Commit lỗi (trigger deferred chỉ tạo trong check): không trả thành công, không có dòng, không có event; gửi lại thì thành công.
- `block_user` đang giữ khóa: SEND phải chờ rồi bị `FORBIDDEN`. Gửi lại tin đã lưu trước block vẫn trả tin cũ.
