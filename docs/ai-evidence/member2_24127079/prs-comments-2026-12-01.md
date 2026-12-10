# Mô tả PR và comment do Claude Code soạn, đăng dưới tên Minh (2026-12-01)

> Bản sao nội dung đã đăng lên GitHub trong phiên #018. Xem bản gốc ở link từng mục.

---

## Mô tả PR #153 (C02)

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/153

#### 1. Mục tiêu

PR này làm phần server của C02 (#112): gửi tin DIRECT thật, chống gửi trùng bằng `clientMessageId`, phát `MESSAGE.CREATED` sau commit. Gửi tin nhóm để ở G05 (#123). Phần client/UI (composer gửi qua transport thật) cần đăng nhập thật của #147, nên sẽ làm ở PR sau khi #147 merge.

Refs #112.

Base là nhánh C01 (#149), vì C02 dùng lại `ConversationDao.lockPair`. Commit riêng của C02 là `d4f44ed`.

#### 2. Thay đổi

- `script/v2-migrations/002_message_client_id.sql`, theo format runner F06 của #152:
  - Thêm cột `messages.client_message_id uuid`. Tin V1 giữ NULL.
  - Thêm unique index partial `(sender_id, client_message_id)`, đúng phạm vi actor + clientMessageId trong contract mục 5.
  - Ghi ledger version 2. Chạy lại thì bỏ qua.
- `MessageDao` và `SendMessageService` (`server/services/chat`):
  - Gửi lại cùng `clientMessageId` thì trả tin đã lưu với `duplicate=true`, kể cả khi sau đó đã bị chặn.
  - Kiểm actor là participant, rồi khóa hai dòng `users` theo ID tăng dần bằng `FOR SHARE`. Kiểm trạng thái hai phía và block trong lúc giữ khóa, sau đó mới INSERT, tất cả trong một transaction (contract mục 5).
  - `INSERT ... ON CONFLICT (sender_id, client_message_id) DO NOTHING`. Hai lần gửi lại song song chỉ ra một tin.
- `MessageHandlers`:
  - `MESSAGES.SEND` validate payload: `conversationId` chuỗi số, `clientMessageId` UUID chuẩn, không nhận `actorId` hoặc trường lạ, DIRECT không nhận `encryptedContent`.
  - Phát `MESSAGE.CREATED` sau commit, chỉ khi tin mới. Người nhận là mọi socket của participant còn thấy tin, gồm cả socket khác của người gửi.
  - Lỗi DB, kể cả lúc commit, trả `DEPENDENCY_UNAVAILABLE`, không báo thành công.
- `docs/v2/messages.md`: DTO, mã lỗi, transaction, event.
- `scripts/checks/MessageCheck.java` và `scripts/verify-jdbc.ps1 -Check Message` (nạp thêm migration 002).

Chưa nối `ServerMain`. Sau khi #147 merge chỉ cần thêm `MessageHandlers.install(dispatcher, database)` cạnh `ConversationHandlers.install`.

#### 3. Kiểm chứng

| Kiểm tra | Kết quả |
|---|---|
| `MessageCheck`, PostgreSQL 16 (Docker `postgres:16`), nạp `01` + `02` + migration 002, TLS thật | PASS 47, chạy 3 lần |
| `ConversationCheck` trên cùng schema đã migrate | PASS 47 |
| Chạy lại migration 002 | Bỏ qua, ledger giữ 1 dòng version 2 |
| Đột biến: bỏ `ON CONFLICT`, bỏ kiểm trùng trước, bỏ kiểm block, bỏ kiểm trạng thái, bỏ `FOR SHARE`, bỏ lọc participant, phát event cho cả tin gửi lại, cho trùng ID khác hội thoại, đếm `length()` thay code point | 9/9 làm check FAIL |
| Đột biến: phát event cho mọi participant thay vì người còn thấy tin | Sống. Với DIRECT hai cách cho cùng kết quả, chỉ khác ở nhóm (G05) |
| `mvn --batch-mode --no-transfer-progress clean verify` (Docker `maven:3.9-eclipse-temurin-21`) | exit 0 |

Các ca chính trong check:
- Người nhận có hai socket đều nhận event, socket của người gửi cũng nhận, người ngoài hội thoại không nhận.
- Gửi lại tuần tự và 16 luồng song song cùng `clientMessageId`: một dòng, một event. Cùng ID sang hội thoại khác thì `CONFLICT`.
- Không phải participant hoặc hội thoại không tồn tại thì `NOT_FOUND`. Hội thoại nhóm bị từ chối. Block hai chiều, người nhận bị khóa hoặc đã xóa thì `FORBIDDEN`.
- Validation: rỗng, NUL, 4001 ký tự, 4000 emoji vẫn hợp lệ, `actorId`, `encryptedContent`, sai kiểu.
- Commit lỗi (trigger deferred chỉ tạo trong check): không trả thành công, không có dòng, không có event. Gửi lại cùng ID thì thành công.
- `block_user` đang giữ khóa: SEND chờ rồi bị `FORBIDDEN`. Gửi lại tin đã lưu trước block vẫn trả tin cũ.

Lệnh tái hiện (chưa chạy được trên máy Minh vì không có PostgreSQL 16 bản Windows, mới kiểm cú pháp script):

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Message
```

#### 4. Cần reviewer xác nhận

@AnhPham2710apg nhờ Anh xem thêm, @buikhoa130406 xem điểm 2:
1. Giới hạn 4000 ký tự (đếm code point) cho một tin do Minh tự đặt, contract chưa có con số này.
2. Số migration 002 nối sau 001 `auth_version` của #152. Runner F06 chạy theo tên file nên hai file không đụng nhau.
3. Gửi lại tin đã lưu sau khi bị chặn vẫn trả tin cũ (không lặp side effect, theo contract mục 5), thay vì `FORBIDDEN`.

#### 5. Khai báo AI

Có dùng Claude Code (Opus 5.5) hỗ trợ code, check, đột biến và mô tả PR. Log AI sẽ ghi ở phiên kế tiếp của Minh.

---

## Comment trả lời review #145 (F05)

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/145#issuecomment-7300558651

@AnhPham2710apg Đã sửa lỗi constructor tại 606c400.

- `writer` tạo bằng `unstarted` và gán trước, `pinger` hẹn lịch xong, sau đó mới `writer.start()` rồi mới chạy `client-reader`. EOF hay lỗi ghi lúc nào cũng gặp `writer` khác null và `pinger` đã hẹn lịch.
- Regression trong `ClientTransportCheck`: Socket trả `InputStream.nullInputStream()` / `OutputStream.nullOutputStream()`, `Runnable::run`, 2000 lần tạo rồi đóng. Đếm lỗi constructor và lỗi luồng nền qua default uncaught handler.
  - Code cũ: FAIL, 161 lỗi constructor, 74 lỗi luồng nền.
  - Code sửa: PASS 443, chạy 5 lần đều pass.
- `ServerNetworkCheck` PASS 53. `mvn --batch-mode --no-transfer-progress clean verify` trên Docker `maven:3.9-eclipse-temurin-21`: exit 0.

Nhờ Anh re-review.

---

## Mô tả PR #157 (C04)

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/157

#### 1. Mục tiêu

PR này làm phần server của C04 (#114): tải lịch sử bằng keyset, đồng bộ sau khi offline, ACK giao/đọc chỉ tăng. Phần client (chặn response cũ khi chuyển hội thoại, gửi ACK khi hiển thị) cần đăng nhập thật của #147, nên làm ở PR sau.

Refs #114.

Base là nhánh C02 (#153). Commit riêng của C04 là `2500efb`.

#### 2. Thay đổi

- `MESSAGES.LIST`:
  - Request `{ conversationId, beforeMessageId?, afterMessageId?, pageSize? }`. Chỉ dùng một trong hai cursor.
  - Đọc qua `visible_messages`, nên tin ẩn, tin trước mốc xóa lịch sử và tin ngoài ranh giới rời nhóm không xuất hiện.
  - `items` luôn tăng dần theo `messageId`. `nextCursor` là ID cũ nhất khi lùi trang, ID mới nhất khi tiến trang.
  - LIST không tự ghi `delivered`.
- `MESSAGES.ACK_DELIVERED` / `ACK_READ`:
  - Một câu `UPDATE` với `GREATEST` trên dòng participant đã khóa `FOR UPDATE`, nên con trỏ chỉ tăng kể cả khi nhiều ACK chạy song song.
  - `ACK_READ` đẩy cả `delivered` (DB có CHECK `read <= delivered`).
  - Tin phải nằm trong phần actor thấy, nếu không thì `NOT_FOUND`.
  - Event `MESSAGE.DELIVERY_CHANGED` sau commit, chỉ khi con trỏ thật sự đổi, tới participant còn trong hội thoại.
- `MessageHistoryService`, `MessageDao`, `MessageHandlers`, `docs/v2/messages.md`.
- `scripts/checks/MessageHistoryCheck.java` và `scripts/verify-jdbc.ps1 -Check MessageHistory`.

#### 3. Kiểm chứng

| Kiểm tra | Kết quả |
|---|---|
| `MessageHistoryCheck`, PostgreSQL 16 (Docker `postgres:16`), nạp `01` + `02` + migration 002, TLS thật | PASS 38 |
| Đột biến: đọc bảng `messages` thay `visible_messages`, bỏ kiểm participant, cursor `<=`, không đảo thứ tự, cursor sai phía, ACK delivered/read không `GREATEST`, ACK bỏ kiểm visibility, luôn phát event, bỏ `FOR UPDATE` | 10/10 làm check FAIL |
| `MessageCheck` / `ConversationCheck` | PASS 47 / 47 |
| `mvn --batch-mode --no-transfer-progress clean verify` (Docker `maven:3.9-eclipse-temurin-21`) | exit 0 |

Các ca chính trong check:
- Lùi hết trang bằng `beforeMessageId`, tiến bằng `afterMessageId`, khớp danh sách đầy đủ.
- Tin ẩn, đã xóa lịch sử, ngoài ranh giới rời nhóm không hiện và không ACK được.
- Người nhận offline nhận đủ tin sau login. LIST không ghi delivered. ACK lùi hoặc lặp không đổi con trỏ và không phát event.
- 65 ACK_READ đồng thời với ID ngẫu nhiên: con trỏ cuối bằng ID lớn nhất.

Lệnh tái hiện (chưa chạy được trên máy Minh vì không có PostgreSQL 16 bản Windows, mới kiểm cú pháp script):

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check MessageHistory
```

#### 4. Cần reviewer xác nhận

@AnhPham2710apg nhờ Anh xem:
1. Thêm `afterMessageId` vào `MESSAGES.LIST` để đồng bộ sau offline. Contract mục 6 hiện chỉ có `beforeMessageId`. Nếu đồng ý, Minh cập nhật contract.
2. `items` trả tăng dần (thứ tự hiển thị) cho cả hai chiều.

#### 5. Khai báo AI

Có dùng Claude Code (Opus 5.5) hỗ trợ code, check, đột biến và mô tả PR. Log AI sẽ ghi ở phiên kế tiếp của Minh.

---

## Mô tả PR #158 (C05)

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/158

#### 1. Mục tiêu

PR này làm phần server của C05 (#115): ẩn tin và xóa lịch sử, chỉ phía người thao tác. Phần UI làm sau khi #147 merge.

Refs #115.

Base là nhánh C04 (#157). Commit riêng của C05 là `2017c30`.

#### 2. Thay đổi

- `MESSAGES.HIDE` `{ conversationId, messageIds }`, 1 đến 100 ID, không trùng:
  - Mỗi ID phải là tin actor đang thấy trong hội thoại, hoặc tin actor đã ẩn (ẩn lại là retry hợp lệ).
  - Một ID sai (hội thoại khác, ngoài quyền) thì từ chối cả yêu cầu với `NOT_FOUND`, không ẩn một phần.
- `MESSAGES.CLEAR` `{ conversationId, throughMessageId }`:
  - Ghi `cleared_before_message_id`, chỉ tăng (`GREATEST` trong một câu `UPDATE`). Xóa lại hoặc gửi mốc cũ trả mốc hiện tại.
  - Tin mốc phải thuộc hội thoại và nằm trong ranh giới lịch sử của actor.
- Hai lệnh dùng chung predicate với tải và tìm (`visible_messages`), nên LIST, SEARCH, `lastMessage`, `unreadCount` cập nhật theo.
- `docs/v2/messages.md` và thêm ca vào `MessageHistoryCheck`.

#### 3. Kiểm chứng

| Kiểm tra | Kết quả |
|---|---|
| `MessageHistoryCheck` (C04 + C05), PostgreSQL 16 Docker, migration 002, TLS thật | PASS 63 |
| Đột biến: bỏ kiểm ID, nhận ID hội thoại khác, từ chối ẩn lại, cho ID trùng, CLEAR không `GREATEST`, mốc hội thoại khác, bỏ ranh giới lịch sử, CLEAR không lọc actor | 8/8 làm check FAIL |
| `mvn --batch-mode --no-transfer-progress clean verify` | exit 0 |

Các ca chính:
- A ẩn hoặc xóa thì B vẫn thấy. Đăng nhập lại vẫn giữ kết quả.
- ID của hội thoại khác bị từ chối và không ẩn một phần.
- Mốc xóa không lùi. Mốc ngoài ranh giới (vào nhóm sau tin đó) bị từ chối.
- Danh sách hội thoại: xóa hết thì `lastMessage` null, `unreadCount` 0.
- 32 CLEAR đồng thời: mốc cuối bằng ID lớn nhất.

#### 4. Cần reviewer xác nhận

@AnhPham2710apg HIDE và CLEAR không phát event. Socket khác của cùng người dùng thấy kết quả ở lần tải kế tiếp. Nếu cần đồng bộ ngay giữa nhiều máy thì thêm event riêng cho actor.

#### 5. Khai báo AI

Có dùng Claude Code (Opus 5.5) hỗ trợ code, check, đột biến và mô tả PR. Log AI sẽ ghi ở phiên kế tiếp của Minh.

---

## Mô tả PR #159 (C06)

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/159

#### 1. Mục tiêu

PR này làm phần server của C06 (#116): tìm lịch sử và nạp đoạn quanh tin để cuộn tới đúng vị trí. Phần UI (nhấp kết quả, highlight) làm sau khi #147 merge.

Refs #116.

Base là nhánh C05 (#158). Commit riêng của C06 là `b0afd81`.

#### 2. Thay đổi

- `MESSAGES.SEARCH` `{ query, conversationId?, cursor?, pageSize? }`:
  - Dùng hàm DB `search_messages`: cùng predicate `visible_messages`, bỏ tin mã hóa, `ILIKE` có escape `%`, `_`, `\`.
  - `query` được cắt khoảng trắng, 1 đến 200 ký tự. Có `conversationId` mà actor không tham gia thì `NOT_FOUND`.
  - Kết quả `{ conversationId, messageId, senderUserId, snippet, createdAt }`, mới nhất trước, keyset theo `messageId`. `snippet` tối đa 120 ký tự quanh chỗ khớp đầu tiên.
- `MESSAGES.AROUND` `{ conversationId, messageId, pageSize? }`:
  - Trả đoạn tăng dần chứa tin đích, khoảng `(pageSize-1)/2` tin cũ hơn và phần còn lại mới hơn.
  - `olderCursor` / `newerCursor` dùng tiếp làm `beforeMessageId` / `afterMessageId` của `MESSAGES.LIST`.
  - Tin đích phải là tin actor đang thấy, nếu không thì `NOT_FOUND`.
- `docs/v2/messages.md` và thêm ca vào `MessageHistoryCheck`.

#### 3. Kiểm chứng

| Kiểm tra | Kết quả |
|---|---|
| `MessageHistoryCheck` (C04 + C05 + C06), PostgreSQL 16 Docker, migration 002, TLS thật | PASS 87, chạy 3 lần |
| `MessageCheck` / `ConversationCheck` trên cùng nhánh | PASS 47 / 47 |
| Đột biến: tìm thẳng bảng `messages`, bỏ kiểm participant, cursor `<=`, snippet từ đầu tin, bỏ kiểm query rỗng, AROUND bỏ kiểm tin đích, cắt sai phía cũ, mất `newerCursor` | 8/8 làm check FAIL |
| `mvn --batch-mode --no-transfer-progress clean verify` | exit 0 |

Các ca chính:
- Tin ẩn và tin của hội thoại không tham gia không xuất hiện. Không phân biệt hoa thường. `%`, `_`, `\` là ký tự thường.
- Lọc theo hội thoại, phân trang khớp danh sách một lần, kết quả rỗng, query không hợp lệ.
- AROUND ở giữa, đầu, cuối hội thoại. Cursor nối tiếp được với LIST hai chiều. Tin đã ẩn, tin hội thoại khác, người ngoài đều `NOT_FOUND`.

#### 4. Cần reviewer xác nhận

@AnhPham2710apg
1. Gần đầu hoặc cuối hội thoại, AROUND trả đoạn ngắn hơn `pageSize`, không bù phía còn lại. Client tải thêm bằng LIST.
2. SEARCH trả thêm `senderUserId` và `createdAt` ngoài 3 trường trong contract, để UI hiển thị kết quả.

#### 5. Khai báo AI

Có dùng Claude Code (Opus 5.5) hỗ trợ code, check, đột biến và mô tả PR. Log AI sẽ ghi ở phiên kế tiếp của Minh.

---

## Comment trả lời review #149 (C01)

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/149#issuecomment-7301236925

@AnhPham2710apg Đã sửa theo review.

**Trạng thái actor** (`dbc9398`)
- `openDirect` kiểm người mở available trên chính kết quả `lockPair`, trước kiểm người nhận, block và INSERT. Người mở bị khóa hoặc xóa trong lúc chờ khóa thì trả `SESSION_REVOKED` (cùng mã với guard của dispatcher).
- Regression `actorStateRaceChecks` trong `ConversationCheck`: một kết nối JDBC giữ `FOR UPDATE` hàng actor; request `OPEN_DIRECT` qua guard rồi phải chờ; kết nối kia đổi actor sang `LOCKED` (lượt 2: `deleted_at=now()`) và commit; request phải nhận `SESSION_REVOKED` và không còn dòng `conversations` nào cho cặp đó.
- Đột biến: bỏ kiểm actor, hoặc bỏ `FOR SHARE` trong `lockPair`, đều làm check FAIL.
- `MESSAGES.SEND` của C02 (#153) đã kiểm cả hai phía từ đầu (`allMatch(available)`) nên không dính lỗi này.

**F05**
- Đã ghép `606c400` (sửa constructor EOF của #145) vào nhánh này (`c3b6b37`).

**Kiểm chứng** (Claude chạy, PostgreSQL 16 Docker, JDK 21.0.13)
- `ConversationCheck` PASS 55. `ClientTransportCheck` 443, `ServerNetworkCheck` 53, `TlsCheck` 11 PASS.
- Đã ghép xuống chuỗi C02 #153 → C04 #157 → C05 #158 → C06 #159. Trên đầu chuỗi: `ConversationCheck` 55, `MessageCheck` 47, `MessageHistoryCheck` 87 PASS; `mvn --batch-mode --no-transfer-progress clean verify` exit 0.

Ba quy tắc nghiệp vụ: Minh sẽ hỏi cả nhóm chốt riêng ở comment sau.

---

## Comment đề xuất 3 quy tắc C01/C02 cho nhóm

Link: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/149#issuecomment-7301269709

@AnhPham2710apg @buikhoa130406 Nhờ cả nhóm chốt 3 quy tắc C01/C02. Minh đề xuất giữ như code hiện tại:

1. **Có block (một trong hai chiều) mà đã có DIRECT từ trước:** `OPEN_DIRECT` trả `FORBIDDEN`. Lịch sử cũ vẫn xem được qua `CONVERSATIONS.LIST` và `MESSAGES.LIST`. `MESSAGES.SEND` bị chặn.
2. **DIRECT chưa có tin** (A mở nhưng chưa gửi) vẫn hiện trong danh sách của B, nằm cuối danh sách vì chưa có tin.
3. **Bên bị chặn nhận `FORBIDDEN`** với thông báo chung "Không thể nhắn tin với người dùng này.", không đổi sang `NOT_FOUND`.

Nếu ai không đồng ý điểm nào thì comment số điểm và phương án muốn đổi. Không có ý kiến khác đến hết 03/12 thì Minh ghi 3 điểm này vào contract `docs/v2/conversations.md` và S03 #102 dùng cùng quy tắc.
