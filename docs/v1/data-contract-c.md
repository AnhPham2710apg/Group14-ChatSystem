# Contract miền C — hội thoại, tin nhắn, lịch sử (#49)

> Cập nhật 15/11/2026: các quyết định cuối và schema tích hợp được ghi tại [quyết định nhóm](decisions-2026-11-15.md) và [thiết kế chung](database-v1.md). Nội dung nháp bên dưới giữ để truy nguồn, không dùng các mục “chờ nhóm chốt” cũ thay quyết định mới. Script nộp là script/01_create_database_postgres.sql, không phải schema miền có namespace/stub.


09/11/2026 · Nguyễn Tiến Minh · **Đề xuất của Minh, chờ #50; chưa phải quyết định chung.**

Phục vụ UI V1 #25/#26 và thiết kế nền V2 #7/#9/#15/#36. Không mở lại nghiệm thu UI, không sửa schema dùng chung, không phải migration hay hiện thực backend. Đọc cùng [miền A](data-contract-a.md), [miền B](khoa-data-contract-b.md), [DDL nháp](schema-c-draft.sql) và [kiểm tra](schema-c-check.sql). Mọi quy tắc và cấu trúc đề xuất dưới đây đều chờ nhóm chốt ở #50.

## Phạm vi và so sánh mô hình

| Nội dung | `receiver_id` / `group_id` hiện tại | `conversations` — đề xuất của Minh, chờ #50 |
|---|---|---|
| Đích nhận hợp lệ | Hai FK nullable, script hiện chưa CHECK đúng một đích | DIRECT có đủ hai user chuẩn hóa, không có group; GROUP chỉ có group. CHECK loại đích và UNIQUE cặp / group |
| Lịch sử 1-1 hai chiều | Phải OR hai hướng sender/receiver, tránh lẫn nhóm | Một `conversation_id`, hai chiều chung một luồng; `UNIQUE(user_low_id,user_high_id)` |
| Xóa riêng trong nhóm | Hai cờ xóa sender/receiver không biểu diễn N thành viên | Mốc clear trên participant và `message_hidden(user_id,message_id)`; không xóa row gốc |
| Chi phí | Ít join; đang dùng trong script chung | Thêm hội thoại và trạng thái theo user; cần kế hoạch chuyển đổi ID/FK sau khi nhóm chốt |

DIRECT lưu `LEAST(userA,userB)`, `GREATEST(userA,userB)`, bắt buộc low < high. Cặp đảo chiều thô bị CHECK chặn; đảo chiều đã chuẩn hóa đụng UNIQUE. UNIQUE bảo đảm **tối đa** một hội thoại/cặp; service tạo hoặc lấy lại hội thoại đó khi bắt đầu chat, không tự tạo hội thoại cho mọi cặp user. GROUP có `group_id` duy nhất nối B, không dùng tên nhóm làm khóa. Tất cả user/group/conversation/message đều dùng ID ổn định; đổi tên không đổi ID.

## ERD — đề xuất của Minh, chờ #50

`USERS` và `CHAT_GROUPS` là đích FK của A/B khi tích hợp; trong SQL độc lập chúng là hai bảng stub chỉ có ID. Các mốc đọc/giao/clear tham chiếu cùng hội thoại, không thể trỏ tin của hội thoại khác.

```mermaid
erDiagram
    USERS ||--o{ CONVERSATIONS : direct_low
    USERS ||--o{ CONVERSATIONS : direct_high
    CHAT_GROUPS o|--o| CONVERSATIONS : group_target
    CONVERSATIONS ||--o{ CONVERSATION_PARTICIPANTS : holds
    USERS ||--o{ CONVERSATION_PARTICIPANTS : personal_state
    CONVERSATIONS ||--o{ MESSAGES : contains
    CONVERSATION_PARTICIPANTS ||--o{ MESSAGES : sends
    MESSAGES o|--o{ CONVERSATION_PARTICIPANTS : read_delivery_clear_cursors
    USERS ||--o{ MESSAGE_HIDDEN : hides
    MESSAGES ||--o{ MESSAGE_HIDDEN : hidden_for
    CONVERSATIONS {
        bigint conversation_id PK
        string type
        integer user_low_id FK
        integer user_high_id FK
        integer group_id FK,UK
    }
    CONVERSATION_PARTICIPANTS {
        bigint conversation_id PK,FK
        integer user_id PK,FK
        bigint last_read_message_id FK
        bigint last_delivered_message_id FK
        bigint cleared_before_message_id FK
        bigint history_visible_from_message_id
        bigint history_visible_through_message_id
    }
    MESSAGES {
        bigint message_id PK
        bigint conversation_id FK
        integer sender_id FK
        timestamptz created_at
        boolean is_encrypted
        text content
        bytea ciphertext
        integer key_version
    }
    MESSAGE_HIDDEN {
        integer user_id PK,FK
        bigint message_id PK,FK
    }
```

Quan hệ GROUP là 0..1 hội thoại cho mỗi nhóm và 0..1 group cho mỗi hội thoại; CHECK buộc GROUP có group, DIRECT không có group. Một sender phải có participant row, nhưng sơ đồ/FK không thay kiểm tra quyền thành viên đang hoạt động. Ba quan hệ cursor được gộp thành một đường cho dễ đọc.

## Dictionary — đề xuất của Minh, chờ #50

| Bảng / trường | Kiểu, NULL, khóa và ý nghĩa |
|---|---|
| `conversations.conversation_id` | BIGINT GENERATED ALWAYS AS IDENTITY, PK; server không nhận ID tự chọn từ client |
| `type` | VARCHAR(6) NOT NULL, CHECK DIRECT/GROUP |
| `user_low_id`, `user_high_id` | INTEGER nullable FK A.users; DIRECT bắt buộc đủ, low < high, UNIQUE cặp; GROUP phải NULL |
| `group_id` | INTEGER nullable UNIQUE FK B.chat_groups; GROUP bắt buộc có, DIRECT phải NULL |
| `conversation_participants.(conversation_id,user_id)` | PK ghép; BIGINT FK hội thoại, INTEGER FK A.users, đều NOT NULL. Trạng thái của một tài khoản trong một hội thoại, không phải bản sao role nhóm |
| `last_read_message_id` | BIGINT nullable; NULL = chưa đọc. FK ghép (conversation_id, ID) đến messages; mốc đã đọc liên tục, không phải chỉ tin mới nhất nhìn thấy ngẫu nhiên |
| `last_delivered_message_id` | BIGINT nullable; NULL = chưa giao. FK cùng hội thoại; mốc ACK liên tục từ client; CHECK đọc không vượt mốc giao, đọc phải đồng thời nâng mốc giao nếu cần |
| `cleared_before_message_id` | BIGINT nullable; NULL = chưa clear. FK cùng hội thoại. Tên giữ ý nghĩa mốc xóa, quy ước **ẩn cả ID bằng mốc**: chỉ thấy ID > mốc |
| `history_visible_from_message_id` | BIGINT NOT NULL DEFAULT 1, > 0; cận dưới **bao gồm**. Khi vào nhóm, service ghi max(message_id) của hội thoại + 1, hoặc 1 nếu chưa có tin; không là FK vì ID đó có thể chưa tồn tại |
| `history_visible_through_message_id` | BIGINT nullable, >= 0; cận trên **bao gồm**. NULL = chưa đóng quyền nhận tin mới; rời nhóm ghi max ID hiện có, hoặc 0 nếu rỗng. Cận trên < cận dưới biểu diễn khoảng rỗng |
| `messages.message_id` | BIGINT GENERATED ALWAYS AS IDENTITY, PK; ID có thể có khoảng trống, không dùng phép trừ ID để đếm tin |
| `conversation_id`, `sender_id` | BIGINT NOT NULL FK hội thoại; INTEGER NOT NULL, FK ghép tới participant. UNIQUE(conversation_id,message_id) phục vụ FK cursor cùng hội thoại |
| `created_at` | TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(); giờ server để hiển thị/thống kê, không nhận giờ client làm thứ tự tin |
| `is_encrypted` | BOOLEAN NOT NULL DEFAULT FALSE; cờ biểu diễn dạng lưu của **từng tin**, không chứng minh mật mã hoạt động |
| `content` | TEXT nullable; tin thường bắt buộc có content và btrim(content) không rỗng; ciphertext/key_version phải NULL, validate input khác thuộc service |
| `ciphertext`, `key_version` | BYTEA / INTEGER nullable; tin mã hóa bắt buộc ciphertext không rỗng và key_version > 0, content phải NULL. Phiên bản thuộc namespace nhóm/hội thoại, không phải khóa rõ |
| `message_hidden.(user_id,message_id)` | PK ghép; INTEGER FK A.users và BIGINT FK messages, đều NOT NULL. Mỗi row chỉ ẩn một tin cho một user; không lưu bản sao nội dung |
| `users_stub`, `chat_groups_stub` | Chỉ PK INTEGER, dùng thử FK độc lập; khi tích hợp thay bằng A.users/B.chat_groups, không giữ bảng stub trong DDL chung |

Tất cả FK trong bản nháp dùng RESTRICT để không mất lịch sử khi xóa cứng user/nhóm/hội thoại. Chưa chốt xóa mềm/ẩn danh/lưu trữ; không áp dụng chính sách này thay A/B. Hai identity BIGINT là đề xuất cho luồng tin lâu dài; user/group giữ INTEGER khớp A/B.

## Quy tắc đọc, xóa, offline và tìm kiếm

**Đề xuất của Minh, chờ #50.** Mọi API phải lấy user từ phiên xác thực, không tin `user_id` client gửi. Chỉ server truy cập DB. `conversation_participants` không phải cơ chế RLS; biết ID không có nghĩa được đọc.

Một tin được thấy khi có participant row của user, ID >= from, ID <= through nếu through khác NULL, ID > cleared nếu đã clear, và không có row hidden cho user/tin. Dùng **cùng bộ lọc** cho lịch sử, tìm kiếm một/tất cả hội thoại, đếm chưa đọc, giao offline và định vị. Với nhóm đã rời, đề xuất giữ quyền đọc khoảng trước khi rời, không đọc tin mới và không gửi được tin; chính sách giữ lịch sử này cần Khoa/nhóm xác nhận.

```sql
-- :user_id lấy từ phiên; :conversation_id được kiểm tra quyền tại server.
SELECT m.*
FROM messages m JOIN conversation_participants p USING (conversation_id)
WHERE p.user_id = :user_id AND m.conversation_id = :conversation_id
  AND m.message_id >= p.history_visible_from_message_id
  AND (p.history_visible_through_message_id IS NULL
       OR m.message_id <= p.history_visible_through_message_id)
  AND m.message_id > COALESCE(p.cleared_before_message_id, 0)
  AND NOT EXISTS (SELECT 1 FROM message_hidden h
                  WHERE h.user_id = p.user_id AND h.message_id = m.message_id)
ORDER BY m.message_id DESC LIMIT :page_size;
```

- **Xóa một/nhiều:** server kiểm tra quyền với bộ lọc trên rồi INSERT các cặp `(session_user,message_id)`, `ON CONFLICT DO NOTHING` để gửi lại không lỗi. Không `DELETE messages`, không thay hidden của user khác. Chọn nhiều tin thực hiện cùng transaction.
- **Xóa toàn bộ:** khóa participant/hội thoại, nâng `cleared_before_message_id` tới max ID đang tồn tại trong hội thoại; rỗng thì giữ NULL. Mốc chỉ tăng; tin gửi sau clear vẫn xuất hiện nếu còn quyền. Không xóa participant vì cần giữ mốc và thống kê. Không cần dọn hidden trong bản nháp.
- **Chưa đọc:** COUNT(*) các tin **nhìn thấy**, sender khác user, ID > COALESCE(last_read,0). Không đếm tin tự gửi, ẩn hoặc đã clear. Mở đoạn kết quả cũ không tự đánh dấu mọi tin về sau là đã đọc.
- **Offline:** lấy các tin nhìn thấy, sender khác user, ID > COALESCE(last_delivered,0), ORDER BY ID ASC. Chỉ nâng mốc sau ACK của client cho toàn bộ đoạn đã xử lý; có thể bỏ qua ID tự gửi/ẩn/clear/ngoài quyền một cách có chủ đích. Lỗi truyền trước ACK cho phép gửi lại; client khử trùng bằng message_id. Đây là giao ít nhất một lần, chưa có trạng thái theo thiết bị.
- **Mốc đọc/giao:** cập nhật tăng đơn điệu trong transaction, không dùng số tin làm cursor. FK bảo đảm tin mốc thuộc hội thoại; service bảo đảm quyền và không lùi mốc. User có thể đọc tin qua tải lịch sử trước khi lô offline được ACK, nên đánh dấu đã đọc tới X thì cùng transaction đặt `last_read_message_id = GREATEST(COALESCE(last_read_message_id,0), X)` và `last_delivered_message_id = GREATEST(COALESCE(last_delivered_message_id,0), X)`. Nhờ đó CHECK đọc ≤ giao luôn giữ được; tin ≤ X không bị gửi lại như tin offline. Một tài khoản dùng chung mốc trên các thiết bị; nếu cần từng thiết bị phải thiết kế lại ở #50.
- **Phân trang:** index `(conversation_id,message_id DESC)`. Trang tiếp thêm `message_id < :oldest_id`, ORDER DESC LIMIT N; client đảo thứ tự để hiển thị tăng dần. Các tin trùng created_at không lặp/mất vì khóa ID duy nhất. Không dùng OFFSET cho dòng tin đang tăng; clear/hide mới có thể làm trang ngắn hoặc bỏ tin theo đúng trạng thái hiện tại.
- **Định vị:** nhận `(conversation_id,message_id)`, kiểm tra anchor vẫn nhìn thấy. Lấy N tin có ID < anchor ORDER DESC và N tin > anchor ORDER ASC bằng cùng bộ lọc; ghép anchor rồi hiển thị tăng dần. Nếu anchor ẩn/đã clear/ngoài quyền thì trả không còn kết quả, không tiết lộ đoạn lân cận. `schema-c-check.sql` thử N=1.
- **Tìm chuỗi:** nội dung thường dùng `NOT is_encrypted AND content ILIKE :escaped_substring` với `%` ở hai đầu, tham số bind. Escape ký tự `\`, `%`, `_` trong input để chúng là ký tự thường, không thành wildcard; có thể dùng `ESCAPE '\'`. Không nối SQL từ input. `pg_trgm` + GIN partial trên content hỗ trợ chuỗi con, không dùng FTS thay ý nghĩa chuỗi con. Chuỗi rất ngắn/không có trigram có thể quét nhiều dòng; cần giới hạn số kết quả, page size và độ dài input. Không bảo đảm bỏ dấu tiếng Việt; hoa/thường phụ thuộc collation DB.
- **Tin mã hóa:** server không tìm nội dung ciphertext. Không ghi plaintext/to_tsvector của plaintext vào server để giả là E2EE. Nếu #36 cần tìm tin E2EE, V2 client tìm trên dữ liệu đã giải mã và đã được phép tải; chỉ tìm được phần client có dữ liệu/khóa. Tìm mọi lịch sử E2EE khi chưa tải đủ là giới hạn cần thống nhất.

### Thứ tự ID và thao tác đồng thời

Identity tự nó **không bảo đảm thứ tự commit**. Transaction giữ ID nhỏ có thể commit sau cursor lớn, làm mất tin ở keyset/offline nếu dùng sai. Đề xuất service khóa row `conversations ... FOR UPDATE` **trước khi INSERT cấp message_id**, giữ khóa tới commit; tạo participant, vào/rời nhóm, clear và cập nhật cursor liên quan phải cùng quy ước khóa. Mọi đường ghi (kể cả tác vụ nền) phải tuân thủ; không cấp sẵn ID trước khóa. Các hội thoại khác vẫn ghi song song. Script kiểm tra là một phiên, chưa kiểm chứng concurrency hay hiện thực quy ước này trong Java.

## Nối A/B và quyền nhóm — đề xuất của Minh, chờ #50

- A cung cấp `users(user_id INTEGER)`, phiên đăng nhập và trạng thái khóa/chặn. Service kiểm tra tài khoản active, quan hệ/chặn theo quy tắc A trước khi mở/gửi chat. Không dùng tên hiển thị để tìm lại ID.
- B cung cấp `chat_groups(group_id INTEGER,is_encrypted)` và `group_members(group_id,user_id,role,joined_at)`. B là nguồn quyền OWNER/ADMIN/MEMBER; C không thêm role thứ hai. Tạo GROUP và owner/members/participant trong một transaction sau khi chốt schema; DIRECT tạo đúng hai participant thuộc cặp. CHECK/FK hiện **chưa** bảo đảm DIRECT có đúng hai participant, không tự chặn thêm user thứ ba vào participant; điều kiện đó thuộc service khi tích hợp, cần nhóm review vị trí thực thi.
- FK sender → participant ngăn sender chưa có state; **không** đủ để chặn người đã rời gửi tin. Server phải kiểm tra `group_members` hiện tại, khoảng quyền, cờ mã hóa nhóm và phiên bản khóa còn hiệu lực. SQL nháp không mô phỏng role, danh sách thành viên hay bảo mật E2EE của B.
- Participant trùng cặp user/group_members nhưng có mục đích khác: B giữ quyền thành viên hiện tại, C giữ state đọc/giao/clear và phạm vi nhìn thấy kể cả sau khi rời. Không xóa state C khi B xóa member. Hai phía phải cập nhật trong cùng transaction.
- **Vào lần đầu:** from=max ID+1, through=NULL; không xem trước khi vào. **Rời:** through=max ID lúc rời, giữ from; không nhận tin sau khi rời. **Vào lại:** bản nháp một khoảng đề xuất đặt from=max ID+1 mới và through=NULL, bỏ khả năng xem lại khoảng cũ để không lộ tin ở khoảng vắng mặt. **Minh chọn (09/11/2026): vào lại = thành viên mới, chỉ thấy tin từ lúc vào lại**; không thêm bảng nhiều khoảng tham gia. Khi vào lại, service đặt from=max ID+1, through=NULL trong cùng transaction thêm `group_members`. Không mở cận trên rồi giữ from cũ vì sẽ lộ khoảng vắng mặt. Chờ Khoa và nhóm xác nhận ở #50.
- **Thống kê B:** từ messages giữ nguyên, lọc `sender_id` và `created_at` trong `[start,end)` theo timezone nhóm chốt. Với DIRECT, đếm DISTINCT user đích lấy từ low/high khác sender; GROUP đếm DISTINCT group_id qua conversations. Đếm hội thoại đã gửi ít nhất một tin, không đếm người nhận trong nhóm thành chat cá nhân. Không lọc hidden/clear của user khi tính thống kê hoạt động quản trị; xóa phía mình không làm giảm số đã chat. Việc dùng/giữ số liệu sau xóa user/nhóm phải chốt cùng A/B, không thể suy ra từ UI mẫu.

## TLS và metadata khóa — đề xuất của Minh, chờ #50

TLS (#2) bảo vệ client–server trên đường truyền; server vẫn đọc được tin thường. Mã hóa đầu cuối nhóm (#15) yêu cầu chỉ client đủ quyền có khóa giải mã; server chỉ thấy ciphertext và metadata (sender, nhóm, thời gian, kích thước, key_version).

`messages.key_version` là số phiên bản tăng theo từng GROUP/conversation, không phải khóa và không là version toàn hệ thống. Đề xuất khi thêm/xóa thành viên cần thống nhất xoay phiên bản; client mã hóa bằng khóa của phiên bản đó, server kiểm tra version hiện hành của nhóm. Bản nháp chưa có kho khóa/version hiện hành: #50/#15 cần chốt bên sở hữu metadata `(group_id,key_version,created_at)` và envelope khóa đã bọc cho từng thiết bị/thành viên, thuật toán, nonce và xác thực ciphertext. Ciphertext phải chứa envelope mật mã phù hợp giao thức đã chọn; bytea không tự tạo mã hóa. Không lưu khóa rõ, không đặt khóa trong log/SQL; chưa thêm DDL khóa khi giao thức và chủ sở hữu chưa được nhóm chốt. Không coi CHECK version>0 là kiểm chứng khóa hợp lệ.

## Ví dụ hai user và nhóm ba người

Đề xuất của Minh, chờ #50; các ID sau là fixture, không phải dữ liệu người dùng thật.

1. User 10 và 20 có DIRECT #1, low=10/high=20. Gửi theo cả hai hướng vẫn cùng #1. Tin 101–106 có cùng thời gian để kiểm tra phân trang theo ID. User 10 đã đọc tới 102, giao tới 103, clear tới 101, ẩn 103: còn thấy `[102,104,105,106]`. Tin 105 do 10 gửi nên chưa đọc và offline đều chỉ tính `[104,106]`. User 20 vẫn thấy cả sáu tin.
2. GROUP #2 nối group #7 của B, gồm user 10/20/30. User 30 được xem từ 203, rời sau 205, clear tới 203 và ẩn 204: chỉ còn 205. Tin 201/202 trước khi vào và 206/207 sau khi rời đều không hiện. User 10 vẫn có quyền thấy 207 dạng ciphertext phiên bản 1; server không tìm nội dung của nó.
3. Trang DIRECT user 10, size=2: `[106,105]`, sau cursor 105 là `[104,102]`. Định vị 104 lấy trước/sau một tin được `[102,104,105]`, không kéo tin đã ẩn 103 trở lại. Chuỗi `ell` khớp `Hello`/`HELLO` tại 105/106, không khôi phục 101/103 đã clear/ẩn.

## Tùy chọn UI cần nhóm chốt

**Đề xuất của Minh, chờ #50:** ghim, trả lời, đính kèm và chuyển tiếp hiện là tiện ích prototype ngoài phần DDL bắt buộc. Không thêm pin/reply/file/forward tables hoặc cột vào bản nháp này. C04 “Sao chép để sửa” không phải sửa tin gốc hay gọi LLM; AI #16 cần contract riêng nếu lưu dữ liệu. Không dùng chuỗi nội dung làm khóa khi hiện thực V2.

## Câu hỏi mở cho #50 và giới hạn kiểm chứng

- [ ] Chọn conversations hay mô hình cũ; ai tích hợp DDL, kế hoạch chuyển dữ liệu sender/receiver/group và ID cũ, người review độc lập.
- [ ] A/B duyệt FK INTEGER/BIGINT, RESTRICT/xóa mềm/ẩn danh/retention; không tự xóa lịch sử người khác.
- [ ] B xác nhận lựa chọn của Minh "vào lại chỉ thấy tin từ lúc vào lại" (một khoảng); duyệt quyền trước khi vào/sau khi rời, transaction đồng bộ quyền và state C, kiểm tra DIRECT đúng hai người ở DB hay service.
- [ ] Chốt thống kê người/nhóm đã chat và chính sách giữ số liệu khi xóa tài khoản/nhóm.
- [ ] Chốt mốc ACK theo tài khoản/thiết bị, retry/dedup, serialize cấp ID và các kiểm thử cạnh tranh khi viết backend.
- [ ] Chốt namespace/version/envelope/rotation E2EE với B; tin mã hóa tìm ở client và phạm vi dữ liệu đã tải. Không lưu khóa rõ.
- [ ] Chốt `pg_trgm`, collation/escape ký tự tìm, giới hạn input/page và hiệu năng dữ liệu lớn; quyết định tiện ích UI ngoài đề riêng.

SQL chạy trong schema riêng `v1_c_draft` với stubs, không chứng minh schema tích hợp hoặc backend V2. Script không DROP; chạy lại draft trên schema đã có phải báo lỗi. Check dùng fixture transaction và ROLLBACK (sequence có thể tăng). Kết quả chạy thật và phạm vi chưa kiểm tra lưu ở [T3-result.md](../ai-evidence/member2_24127079/T3-result.md); không coi bản nháp là nhóm đã thông qua.
