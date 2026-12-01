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

## C04 (#114): MESSAGES.LIST

- Request: `{ "conversationId": "1", "beforeMessageId"?: "40", "afterMessageId"?: "12", "pageSize"?: 1..100 }`. Chỉ dùng một trong hai cursor. Không gửi cursor nào thì lấy trang mới nhất.
- `afterMessageId` là trường bổ sung so với contract mục 6, dùng để đồng bộ sau khi offline: client gửi ID tin cuối đã có, nhận các tin mới hơn.
- Response: `{ "items": [message...], "hasMore": bool, "nextCursor": string|null }`.
  - `items` luôn tăng dần theo `messageId`, tức thứ tự hiển thị.
  - Lùi trang (`beforeMessageId` hoặc không cursor): `nextCursor` là ID cũ nhất trong trang, gửi làm `beforeMessageId` lần sau.
  - Tiến trang (`afterMessageId`): `nextCursor` là ID mới nhất trong trang, gửi làm `afterMessageId` lần sau.
- Chỉ đọc qua `visible_messages`: tin đã ẩn, tin trước mốc xóa lịch sử và tin ngoài ranh giới rời nhóm không xuất hiện.
- Không phải participant hoặc hội thoại không tồn tại thì `NOT_FOUND`.
- LIST không tự ghi `delivered`. Chỉ ACK của client mới đổi con trỏ.

## C04: MESSAGES.ACK_DELIVERED / ACK_READ

- Request: `{ "conversationId": "1", "messageId": "40" }`.
- Response: `ACK_DELIVERED` trả `{ "lastDeliveredMessageId" }`. `ACK_READ` trả `{ "lastReadMessageId", "lastDeliveredMessageId" }`.
- Con trỏ chỉ tăng (`GREATEST` với giá trị cũ trên dòng participant đã khóa `FOR UPDATE`). ACK lặp lại hoặc ACK tin cũ hơn trả con trỏ hiện tại, không lỗi.
- `ACK_READ` đẩy cả `delivered` lên, vì DB có CHECK `read <= delivered`.
- Tin phải nằm trong phần actor thấy (`visible_messages`), nếu không thì `NOT_FOUND`. Gồm cả tin của hội thoại khác, tin đã ẩn, tin ngoài ranh giới.
- Event `MESSAGE.DELIVERY_CHANGED` `{ conversationId, userId, lastReadMessageId, lastDeliveredMessageId }` phát sau commit tới participant còn trong hội thoại (gồm socket khác của actor), chỉ khi con trỏ thật sự đổi.

## C05 (#115): MESSAGES.HIDE / CLEAR

Cả hai chỉ đổi phía actor. Người kia vẫn thấy đủ tin. Kết quả nằm trong DB nên đăng nhập lại vẫn giữ.

- `HIDE` request: `{ "conversationId": "1", "messageIds": ["40", "41"] }`, 1 đến 100 ID, không trùng. Response: `{ "hiddenMessageIds": [...] }`.
  - Mỗi ID phải là tin actor đang thấy trong hội thoại này, hoặc tin actor đã ẩn trước đó (ẩn lại là retry hợp lệ).
  - Một ID sai (hội thoại khác, ngoài quyền, không tồn tại) thì từ chối cả yêu cầu với `NOT_FOUND`, không ẩn một phần.
- `CLEAR` request: `{ "conversationId": "1", "throughMessageId": "45" }`. Response: `{ "clearedBeforeMessageId": "45" }`.
  - Ghi `cleared_before_message_id`. Tin có ID ≤ mốc biến mất khỏi LIST, SEARCH, `lastMessage` và `unreadCount` của actor.
  - Mốc chỉ tăng (`GREATEST` trong một câu `UPDATE`). Xóa lại hoặc gửi mốc cũ trả mốc hiện tại.
  - Tin mốc phải thuộc hội thoại và nằm trong ranh giới lịch sử của actor (`history_visible_from/through`), nếu không thì `NOT_FOUND`.
- Không phát event. Socket khác của actor thấy kết quả ở lần tải kế tiếp.

## C06 (#116): MESSAGES.SEARCH / AROUND

- `SEARCH` request: `{ "query": "cafe", "conversationId"?: "1", "cursor"?: "40", "pageSize"?: 1..100 }`.
  - `query` được cắt khoảng trắng hai đầu, phải có 1 đến 200 ký tự.
  - Tìm qua hàm DB `search_messages`: cùng predicate `visible_messages`, bỏ tin mã hóa, không phân biệt hoa thường (`ILIKE`). `%`, `_`, `\` được escape nên là ký tự thường.
  - Có `conversationId` thì chỉ tìm trong hội thoại đó, actor không tham gia thì `NOT_FOUND`. Không có thì tìm mọi hội thoại actor thấy.
  - Response: `{ "items": [{ conversationId, messageId, senderUserId, snippet, createdAt }], "hasMore", "nextCursor" }`. Mới nhất trước. `snippet` tối đa 120 ký tự, bắt đầu khoảng 40 ký tự trước chỗ khớp đầu tiên.
- `AROUND` request: `{ "conversationId": "1", "messageId": "40", "pageSize"?: 1..100 }`.
  - Response: `{ "items": [message...], "olderCursor": string|null, "newerCursor": string|null }`. `items` tăng dần, chứa tin đích, khoảng `(pageSize-1)/2` tin cũ hơn và phần còn lại mới hơn.
  - `olderCursor` dùng làm `beforeMessageId`, `newerCursor` dùng làm `afterMessageId` cho `MESSAGES.LIST`. null khi đã hết phía đó.
  - Tin đích phải là tin actor đang thấy, nếu không thì `NOT_FOUND`.
  - Gần đầu hoặc cuối hội thoại thì đoạn ngắn hơn `pageSize`, server không bù phía còn lại.

## Kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Message
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check MessageHistory
```

`MessageHistoryCheck` (C04):
- Lùi hết trang bằng `beforeMessageId`, tiến bằng `afterMessageId`, khớp danh sách đầy đủ. Validation cursor, `pageSize`, người ngoài.
- Tin ẩn, đã xóa lịch sử, ngoài ranh giới rời nhóm không hiện, và không ACK được.
- Người nhận offline nhận đủ tin sau login. LIST không ghi delivered. ACK lùi hoặc lặp không đổi con trỏ, không phát event. ACK_READ đẩy delivered.
- 65 ACK_READ đồng thời với ID ngẫu nhiên: con trỏ cuối bằng ID lớn nhất.

`MessageHistoryCheck` (C05):
- Ẩn chỉ phía actor, ẩn lại thành công, ID hội thoại khác làm hỏng cả yêu cầu mà không ẩn một phần, validation mảng.
- Xóa lịch sử chỉ phía actor, mốc không lùi, mốc hội thoại khác hoặc ngoài ranh giới bị từ chối, danh sách hội thoại cập nhật `lastMessage`/`unreadCount`.
- 32 CLEAR đồng thời: mốc cuối bằng ID lớn nhất.

`MessageHistoryCheck` (C06):
- Tin ẩn và tin của hội thoại không tham gia không xuất hiện. Không phân biệt hoa thường. `%`, `_`, `\` là ký tự thường.
- Lọc theo hội thoại, phân trang khớp danh sách một lần, kết quả rỗng, `query` không hợp lệ, snippet quanh chỗ khớp.
- AROUND ở giữa, đầu, cuối hội thoại; cursor nối tiếp được với LIST hai chiều; tin đã ẩn, tin hội thoại khác, người ngoài đều `NOT_FOUND`.

`MessageCheck` chạy qua `ChatServer` TLS thật với dữ liệu seed V1 và migration 002. Phần đăng nhập trong check là bản giả, chỉ dùng để test. Check gồm:
- Người nhận có hai socket đều nhận event, socket của người gửi cũng nhận, người ngoài không nhận.
- Gửi lại tuần tự và 16 luồng song song cùng `clientMessageId`: một dòng, một event.
- Không phải participant, nhóm, block hai chiều, người nhận bị khóa hoặc đã xóa.
- Validation: rỗng, NUL, 4001 ký tự, 4000 emoji hợp lệ, `actorId`, `encryptedContent`, sai kiểu.
- Commit lỗi (trigger deferred chỉ tạo trong check): không trả thành công, không có dòng, không có event; gửi lại thì thành công.
- `block_user` đang giữ khóa: SEND phải chờ rồi bị `FORBIDDEN`. Gửi lại tin đã lưu trước block vẫn trả tin cũ.
