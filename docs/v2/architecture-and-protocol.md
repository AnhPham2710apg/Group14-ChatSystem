# Kiến trúc và giao thức V2

Task [#87](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/87), baseline `04c2664`, ngày 27/11/2026. Bản này là đầu vào review giao diện kết nối của Anh, Minh và Khoa. Reviewer xác nhận ở PR của #87 trước khi các nhánh tích hợp sử dụng contract. Phiên bản giao thức được đề xuất là `1`.

## 1. Phân tầng và sở hữu

```text
JavaFX view/controller
  → client service
  → socket transport
  → server handler/dispatcher
  → business service
  → DAO/JDBC
  → PostgreSQL 16
```

| Package đề xuất | Trách nhiệm | Người sở hữu |
|---|---|---|
| `common.protocol` | Envelope, action, error, DTO dùng chung, không có JavaFX/JDBC | Minh tích hợp, Anh/Khoa review DTO miền mình |
| `user.services`, `admin.services` | Adapter client, trạng thái phiên, tác vụ nền | Chủ miền chức năng |
| `user.transport` | Socket, request correlation, timeout, event subscription | Minh |
| `server.network` | TLS listener, handler, framing, writer queue, dispatcher | Minh |
| `server.session` | Actor/role theo kết nối, đăng xuất và thu hồi phiên | Minh, Anh tích hợp xác thực |
| `server.services` | Quy tắc nghiệp vụ, quyền, transaction, điều phối DAO | Anh tài khoản/social/LLM, Khoa Admin/nhóm/spam, Minh chat/lịch sử |
| `server.dao` | PreparedStatement, đọc/ghi DB và mapping | Chủ miền dữ liệu |
| `server.persistence` | Connection factory và transaction boundary | Anh |

Giữ UI, CSS và form đã có, đưa truy cập DB/luật nghiệp vụ vào các tầng trên. Kiểu dữ liệu service/DAO dùng Java thuần. Các class preview tiếp tục phục vụ gallery. Workspace ứng dụng nhận client service qua constructor hoặc factory lắp ráp để có thể sử dụng backend thật.

Minh sở hữu thay đổi chính trong `MainChatController` và transport. Anh cung cấp adapter tài khoản/social/LLM, Khoa cung cấp adapter nhóm/spam. Trước khi cùng sửa controller, thống nhất PR tích hợp và người thực hiện. Thư mục common là đầu vào chung, mọi thay đổi envelope/DTO cần review các miền bị ảnh hưởng theo CONTRIBUTING.

## 2. Framing và tài nguyên

- TCP/TLS truyền từng frame gồm 4 byte signed integer big-endian chỉ số byte JSON, tiếp theo là JSON UTF-8. Length phải trong khoảng 1 đến 1.048.576 byte. Kiểm length trước khi cấp bộ đệm, đọc đủ length hoặc kết thúc kết nối khi EOF giữa frame.
- Một frame chứa một object JSON. Không cho lồng nhiều request trong một frame. Từ chối UTF-8/JSON không hợp lệ, envelope thiếu hoặc version không hỗ trợ.
- Một read loop và một writer queue có giới hạn cho mỗi socket. Nhiều tác vụ phản hồi/event phải ghi qua cùng writer. Queue đầy được xử lý bằng đóng kết nối chậm và giải phóng phiên.
- Dispatcher dùng executor có giới hạn và giới hạn request đang xử lý mỗi kết nối. Giới hạn queue/thread và timeout nằm trong cấu hình server, có giá trị mặc định được kiểm trong #90. Lệnh AUTH và thay đổi phiên được tuần tự hóa theo kết nối.
- Client dùng requestId để ghép response, còn event đi tới subscriber theo phiên hiện tại. Timeout loại pending request; response trễ được bỏ qua. Khi logout/đăng nhập lại, callback phiên cũ không cập nhật UI.
- I/O mạng, JDBC, BCrypt, mail và LLM chạy ngoài JavaFX Application Thread. Cập nhật UI dùng `Platform.runLater`. Lỗi mạng giữ bản nháp và thể hiện trạng thái để người dùng thử lại.

## 3. Envelope và kiểu dữ liệu

Client gửi `SYSTEM.PING` sau 30 giây không gửi frame. Server đóng socket sau 90 giây không nhận frame. Hai khoảng thời gian có cấu hình. Mảng `messageIds` và `memberUserIds` tối đa 100 phần tử, vượt giới hạn trả `VALIDATION_ERROR`.

Các miền dùng `common.protocol.Protocol.GSON` với adapter ISO-8601 cho LocalDate, Instant và OffsetDateTime trên JDK 21.

| Trường | Request | Response | Event |
|---|---|---|---|
| version | số nguyên `1` | `1` | `1` |
| type | `REQUEST` | `RESPONSE` | `EVENT` |
| requestId | UUID do client tạo | UUID của request | vắng mặt |
| action | action trong mục 6 | action của request | tên event trong mục 7 |
| payload | object, có thể rỗng | object khi thành công | object |
| success | vắng mặt | boolean | vắng mặt |
| error | vắng mặt | object khi thất bại | vắng mặt |

Response thành công có payload và không có error. Response lỗi có error và không có payload. `error` gồm `code`, `message` an toàn để hiển thị và `fieldErrors` tùy chọn cho lỗi form. Server log liên kết requestId với lỗi nội bộ, không gửi stack trace/SQL/secret cho client.

`userId` và `groupId` là integer dương. `conversationId` và `messageId` là decimal string của BIGINT dương để giữ đủ độ chính xác khi ghi nhận qua công cụ JSON. Java chuyển chúng sang long có kiểm tra phạm vi. Request ID và launch ID là UUID string. Ngày sinh là `yyyy-MM-dd` hoặc null, timestamp là ISO-8601 UTC, ví dụ `2026-11-27T08:00:00Z`. UI chuyển thời gian hiển thị theo múi giờ Việt Nam.

Danh sách phân trang có `items`, `hasMore`, `nextCursor` nullable. API lịch sử/tìm kiếm dùng cursor ổn định theo ID và khóa sắp xếp tương ứng. Size mặc định 50, tối đa 100. Các trường tên sort lấy từ whitelist từng action, query dùng PreparedStatement. DB/service lấy thời gian chuẩn cho thao tác, không tin timestamp client để xác định quyền hoặc kỳ thống kê.

## 4. Xác thực và quyền

- Trước login chỉ cho `AUTH.REGISTER`, `AUTH.LOGIN`, `AUTH.RESET_PASSWORD`, `SYSTEM.PING`. Hạn chế tần suất và kích thước trước cả thao tác BCrypt/SMTP.
- Đăng ký luôn cấp USER, ACTIVE ở server. Payload đăng ký không nhận role/status. Mỗi socket có tối đa một actor xác thực. Login lần nữa phải logout trước, trả CONFLICT nếu socket đã có actor.
- Login thành công gắn actor/role vào server session theo socket. Response trả public profile. Client không gửi actorId, role hoặc quyền để thay cho session trong các lệnh tiếp theo.
- Cho phép nhiều socket của một tài khoản. Registry ánh xạ userId tới các phiên. Online khi có ít nhất một phiên hợp lệ, offline khi phiên cuối đóng, hết hạn hoặc bị thu hồi.
- Logout thu hồi socket hiện tại. Đổi/reset mật khẩu, admin đặt mật khẩu, khóa hoặc xóa mềm thu hồi mọi phiên mang version cũ của tài khoản sau commit. Bằng chứng mới đăng nhập sau commit được giữ. Client nhận `SESSION.REVOKED` rồi đóng session và về login. Nếu không nhận event, server vẫn từ chối yêu cầu tiếp theo.
- Mỗi request đã xác thực kiểm lại trạng thái actor. Lệnh Admin cần ADMIN ở server. Đọc/sửa profile dùng actorId của session. Target userId chỉ được nhận tại các action quản trị hoặc quan hệ có kiểm quyền.
- Account LOCKED/deleted không login/gửi/tải tin. Chỉ admin được thay đổi trạng thái user. Lời mời, block, nhóm, tin, lịch sử và spam đều kiểm quyền trên tài nguyên.
- TLS client xác minh truststore và hostname server. Cấu hình DB và private keystore nằm tại server. Credential DB không được gửi qua giao thức client.

## 5. Ghi DB, sự kiện và gửi lại

Khi mất kết nối, client giữ bản nháp, kết nối lại và yêu cầu người dùng đăng nhập lại. Không giữ mật khẩu để tự đăng nhập. `sessionId` là định danh kết nối phục vụ đối chiếu, không phải bearer token và không dùng để resume. Sau login, tải lại dữ liệu được quyền thấy và gộp tin theo `messageId`.

Phiên gửi có thể nhận cả response `MESSAGES.SEND` và event `MESSAGE.CREATED`. Client gộp theo `messageId`, ghép bản nháp theo `clientMessageId` để chỉ hiển thị một bản tin.

DB V2 dùng `auth_version` tăng khi password_hash, status, deleted_at hoặc role thực sự đổi. Xác thực trả version nội bộ đã kiểm trong transaction. Bind sau commit, lưu version theo socket rồi đối chiếu DB ngay sau bind và trước mỗi lệnh cần xác thực. Version, role hoặc trạng thái không khớp thì thu hồi phiên. Sửa hồ sơ thông thường giữ version. Migration V2 tách khỏi schema V1. `revokeOlderThan` sau commit báo ngay tới các socket có version nhỏ hơn version vừa commit; không thu hồi nhầm đăng nhập mới chạy xen kẽ. Kiểm DB/version bảo vệ cả trường hợp sự kiện bị bỏ lỡ. Mở khóa không khôi phục phiên cũ; no-op trạng thái không phát thu hồi.

LOGIN sai mật khẩu, tài khoản khóa hoặc đã xóa đều trả `INVALID_CREDENTIALS` với thông báo chung. Seed V1 dùng BCrypt `$2a$` cost 10, đăng ký V2 dùng cost 12. Hash không được thư viện hỗ trợ bị từ chối và vẫn ghi audit FAILED. Không gửi password/hash/auth_version trong public profile.

- Service mở transaction, truyền cùng Connection cho các DAO tham gia. DAO đóng Statement/ResultSet của mình, caller quản lý Connection. Một Connection không dùng đồng thời giữa hai handler.
- Thứ tự khóa liên miền theo contract DB là users tăng dần ID → chat_groups → conversations → conversation_participants. Không giữ JDBC transaction khi chờ SMTP/LLM/network client.
- Phát event sau commit. Nếu socket không nhận event, lần tải kế tiếp phải đọc được trạng thái DB đã commit. Lỗi commit không trả thành công.
- Gửi DIRECT phải giữ khóa cần thiết từ khi kiểm trạng thái/block tới khi INSERT. Hàm kiểm quyền tách ra rồi thả khóa trước INSERT không đáp ứng transaction gửi.
- RequestId phục vụ ghép phản hồi. RequestId không tự bảo đảm chống ghi trùng. SEND dùng clientMessageId UUID giữ nguyên khi retry, có ràng buộc DB/migration ở #112. ActorId lấy từ session, phạm vi khóa chống trùng phải gắn actor và clientMessageId.
- ACCEPT/BLOCK/HIDE/CLEAR và các thao tác khác phải xử lý trạng thái đã áp dụng khi retry. Server trả trạng thái cuối hợp lệ, không lặp side effect. Việc đăng ký trùng trả CONFLICT.
- ACK giao/đọc chỉ tăng và phải thuộc hội thoại actor có quyền. Client chỉ gửi ACK sau khi nhận dữ liệu. Keyset/history visibility dùng cùng predicate cho tải và tìm.
- Reset mail theo username+email trả phản hồi chung. #98 thiết kế pending reset riêng để xử lý SMTP lỗi và retry an toàn, cùng migration nếu cần. Trước khi bàn giao #98, thống nhất thời điểm kích hoạt mật khẩu và xử lý yêu cầu đồng thời, không đánh dấu gửi mail thành công chỉ từ thao tác tạo hash.

## 6. Action và payload miền

Các trường liệt kê trong bảng là trường nghiệp vụ. Envelope, actor từ session, pageSize/cursor và validation dùng quy tắc chung. Mỗi miền bổ sung Java record cùng kiểm tra round-trip khi triển khai task của mình. Nếu cần đổi trường hoặc action thì cập nhật contract trong PR của miền trước khi tích hợp.

| Action | Request payload | Response payload | Quyền / owner |
|---|---|---|---|
| SYSTEM.PING | rỗng | serverTime | public / Minh |
| AUTH.REGISTER | username, password, fullName, email, address?, dob?, gender | userId | public / Anh |
| AUTH.LOGIN | username, password | user public profile, sessionId | public / Anh+Minh |
| AUTH.LOGOUT | rỗng | loggedOut=true | session / Anh+Minh |
| AUTH.RESET_PASSWORD | username, email | accepted=true, thông báo chung | public / Anh |
| ACCOUNT.GET | rỗng | user public profile | actor / Anh |
| ACCOUNT.UPDATE | fullName, email, address?, dob?, gender | user public profile | actor / Anh |
| ACCOUNT.CHANGE_PASSWORD | currentPassword, newPassword | changed=true | actor / Anh |
| USERS.SEARCH | query?, cursor?, pageSize? | paged public user summaries | session, predicate block / Anh |
| FRIENDS.LIST | query?, onlineOnly?, cursor?, pageSize? | paged user summaries + online | actor / Anh |
| FRIEND_REQUESTS.LIST | query?, cursor?, pageSize? | paged incoming requests | người nhận / Anh |
| FRIEND_REQUESTS.SEND | targetUserId | trạng thái quan hệ | actor / Anh |
| FRIEND_REQUESTS.ACCEPT | friendshipId | trạng thái quan hệ | người nhận / Anh |
| FRIEND_REQUESTS.REJECT | friendshipId | removed=true | người nhận / Anh |
| FRIENDS.REMOVE | targetUserId | removed=true | một đầu quan hệ / Anh |
| BLOCKS.ADD | targetUserId | blocked=true | actor / Anh |
| BLOCKS.REMOVE | targetUserId | blocked=false | actor / Anh |
| BLOCKS.LIST | query?, cursor?, pageSize? | paged userId/username/fullName của các mục do actor chặn | actor; không liệt kê người chặn mình / Anh |
| CONVERSATIONS.LIST | cursor?, pageSize? | paged hội thoại và cursor cá nhân | participant có quyền / Minh |
| CONVERSATIONS.OPEN_DIRECT | targetUserId | conversationId | session, trạng thái/block / Minh |
| MESSAGES.SEND | conversationId, clientMessageId, đúng một trong content hoặc encryptedContent | message, duplicate | sender hợp lệ / Minh |
| MESSAGES.LIST | conversationId, beforeMessageId?, pageSize? | paged messages | visibility actor / Minh |
| MESSAGES.AROUND | conversationId, messageId, pageSize? | đoạn chứa tin và cursor hai phía | visibility actor / Minh |
| MESSAGES.ACK_DELIVERED | conversationId, messageId | lastDeliveredMessageId | actor / Minh |
| MESSAGES.ACK_READ | conversationId, messageId | lastReadMessageId, lastDeliveredMessageId | actor / Minh |
| MESSAGES.HIDE | conversationId, messageIds | hiddenMessageIds | actor có quyền / Minh |
| MESSAGES.CLEAR | conversationId, throughMessageId (tùy chọn) | clearedBeforeMessageId | Chỉ xóa phía actor. Khi bỏ mốc, server lấy ID lớn nhất của tin actor còn thấy trong transaction sau khi khóa. Khi gửi mốc, server vẫn kiểm tra ranh giới lịch sử như trước. Hội thoại chưa có mốc và không còn tin hiển thị trả về `"0"`. |
| MESSAGES.SEARCH | query, conversationId?, cursor?, pageSize? | paged conversationId/messageId/snippet | visibility actor / Minh |
| GROUPS.CREATE | name, memberUserIds, encrypted | group và conversationId | actor, ít nhất 1 người khác / Khoa |
| GROUPS.LIST | query?, sort?, cursor?, pageSize? | paged groups | membership / Khoa |
| GROUPS.GET | groupId | group, members, roles | membership / Khoa |
| GROUPS.RENAME | groupId, name | group | theo G01 / Khoa |
| GROUPS.ADD_MEMBERS | groupId, memberUserIds | group membership | theo G01 / Khoa |
| GROUPS.REMOVE_MEMBER | groupId, targetUserId | group membership | admin nhóm theo G01 / Khoa |
| GROUPS.SET_ROLE | groupId, targetUserId, role | group membership | theo G01, không tự gán OWNER / Khoa |
| GROUPS.LEAVE | groupId, successorUserId? | trạng thái nhóm cuối | actor, kế nhiệm OWNER / Khoa |
| DEVICES.REGISTER | deviceId, identityPublicKey, signingPublicKey | device | actor, mỗi tài khoản một thiết bị hiệu lực |
| DEVICES.REVOKE | deviceId | device với revokedAt | thiết bị của actor |
| DEVICES.LIST | userIds | devices còn hiệu lực | actor và user có chung nhóm với actor |
| GROUPS.SET_ENCRYPTION | groupId, encrypted | group | OWNER |
| GROUP_KEYS.PREPARE | groupId, creatorDeviceId | keyVersion, recipients (danh sách device) | OWNER, đủ thiết bị nhận khóa |
| GROUP_KEYS.PUBLISH | groupId, keyVersion, creatorDeviceId, envelopes | keyVersion, state=ACTIVE | OWNER, gói khớp snapshot |
| GROUP_KEYS.MINE | groupId | envelopes gồm keyVersion, state, sender (device), suiteVersion, encapsulatedKey, wrappedKey, signature | thành viên hiện tại, epoch thuộc lần gia nhập hiện tại và thiết bị nhận còn hiệu lực |
| SPAM.SUBMIT | targetUserId, reasonCode, reasonDetail? | reportId | actor, đã nhận DIRECT / Khoa |
| APP.OPEN | launchId | recorded=true | actor, chống đếm trùng / Khoa |
| LLM.CONTEXT | conversationId | tối đa10 messageId/senderId/text excerpt | visibility actor, không E2EE / Anh |
| LLM.REWRITE | conversationId, draft, style, contextMessageIds=[], consent=true | rewrittenText | quyền + chấp thuận ngữ cảnh, không E2EE / Anh |
| LLM.SUGGEST | conversationId, draft?, style?, contextMessageIds, consent=true | suggestions | quyền + chấp thuận ngữ cảnh, không E2EE / Anh |
| ADMIN.USERS.LIST | query?, status?, sort?, cursor?, pageSize? | paged users | ADMIN / Khoa |
| ADMIN.USERS.CREATE | dữ liệu đăng ký USER | user public profile | ADMIN / Khoa |
| ADMIN.USERS.UPDATE | targetUserId, thông tin được phép đổi | user public profile | ADMIN / Khoa |
| ADMIN.USERS.SET_STATE | targetUserId, ACTIVE/LOCKED/DELETED | trạng thái cuối | ADMIN / Khoa |
| ADMIN.USERS.SET_PASSWORD | targetUserId, newPassword | changed=true | ADMIN / Khoa |
| ADMIN.LOGINS.LIST | targetUserId?, order, cursor?, pageSize? | paged loginId, userId?, attemptedUsername, fullName, status, loginTime | ADMIN / Khoa |
| ADMIN.FRIENDS.LIST | targetUserId, cursor?, pageSize? | paged user summaries | ADMIN / Khoa |
| ADMIN.FRIEND_STATS.LIST | query?, comparator? (LT/EQ/GT/GE/LE), threshold?, sort?, cursor?, pageSize? | directFriends, friendsWithTwoHops | ADMIN / Khoa |
| ADMIN.GROUPS.LIST | query?, sort?, cursor?, pageSize? | groups, members/admin qua detail | ADMIN / Khoa |
| ADMIN.GROUPS.GET | groupId | group, members, roles | ADMIN / Khoa |
| ADMIN.SPAM.LIST | from?, until?, username?, sort?, cursor?, pageSize? | paged reports | ADMIN / Khoa |
| ADMIN.SPAM.RESOLVE | reportId, PROCESSED/DISMISSED | report | ADMIN, PROCESSED qua khóa account / Khoa |
| ADMIN.REGISTRATIONS.LIST | from, until, query?, sort?, cursor?, pageSize? | paged users | ADMIN / Khoa |
| ADMIN.ACTIVITY.LIST | from, until, query?, comparator? (LT/EQ/GT/GE/LE), threshold?, sort?, cursor?, pageSize? | openCount, directChatCount, groupChatCount | ADMIN / Khoa |
| ADMIN.STATS.MONTHLY | year, REGISTRATIONS/ACTIVITY | 12 month/count entries | ADMIN / Khoa |

`ADMIN.LOGINS.LIST`: `attemptedUsername` giữ username lúc đăng nhập; `fullName` là họ tên hiện tại của tài khoản, rỗng nếu không còn user liên kết. LEFT JOIN giữ dòng audit có `userId` NULL. Thứ tự keyset theo `loginTime` + `loginId`. Comparator LT/EQ/GT/GE/LE tương ứng `<`/`=`/`>`/`>=`/`<=`; không đổi ý nghĩa GE/LE. Bỏ comparator để không lọc theo ngưỡng.

`user public profile` gồm userId, username, fullName, email, address, dob, gender, status, role, createdAt. `public user summary` chỉ gồm userId, username, fullName và online nếu người gọi được thấy. Password/hash không có trong DTO phản hồi. Gender dùng MALE/FEMALE/OTHER. Giới hạn độ dài theo schema, UI gửi chuỗi nhập còn service chuẩn hóa và kiểm lại. Khoảng thời gian dùng `[from, until)`, UI chuyển ngày kết thúc bao gồm sang đầu ngày tiếp theo theo Asia/Ho_Chi_Minh.

`device` gồm userId, deviceId, identityPublicKey, signingPublicKey, fingerprint, createdAt, revokedAt. Gói gửi vào `GROUP_KEYS.PUBLISH` gồm deviceId, encapsulatedKey, wrappedKey, signature. Các trường nhị phân dùng Base64 chuẩn có padding. Quy tắc phân phối khóa nằm trong [contract E2EE](e2ee-server-contract.md).

`encryptedContent` gồm `ciphertext` (Base64 chuẩn có padding), `keyVersion` (số nguyên dương) và `senderDeviceId` (UUID). Khung bản mã dài 29–16.029 byte và bắt đầu bằng byte phiên bản 1. DIRECT gửi `encryptedContent` nhận `VALIDATION_ERROR`. Nhóm thường gửi bản mã hoặc nhóm mã hóa gửi `content` nhận `CONFLICT`. Nhóm mã hóa chỉ nhận tin từ thiết bị còn hiệu lực trong epoch ACTIVE hiện tại. Mỗi epoch lưu tối đa 4.294.967.296 tin. Gửi lại cùng `clientMessageId` trong hội thoại trả tin đã lưu với `duplicate = true` và giữ nguyên bộ đếm.

`Message` dùng chung trong SEND, LIST, AROUND và `MESSAGE.CREATED`. Tin nhóm mã hóa có `encrypted = true`, `content = null` và `encryptedContent`. Dữ liệu V1 có thể thiếu `senderDeviceId`. Tìm kiếm bỏ qua tin mã hóa và các action `LLM.*` trả `FORBIDDEN` trong hội thoại mã hóa. Quy tắc lưu và gửi lại nằm trong [contract E2EE](e2ee-server-contract.md).

## 7. Event

| Event | Payload | Người nhận |
|---|---|---|
| SESSION.REVOKED | reason, revokedAt | mọi phiên bị thu hồi |
| PRESENCE.CHANGED | userId, online | bạn bè ACCEPTED còn hợp lệ, không có block hai chiều |
| FRIENDS.CHANGED | peerUserId, relationState=REFRESH_REQUIRED | hai đầu quan hệ; tải lại trạng thái được quyền thấy |
| ACCOUNT.CHANGED | targetUserId | chính user và Admin được phép |
| MESSAGE.CREATED | conversationId, message | participant còn quyền tại thứ tự commit |
| MESSAGE.DELIVERY_CHANGED | conversationId, userId, delivered/read cursor | participant có quyền |
| GROUP.CHANGED | groupId, changeType | thành viên có quyền, người bị loại nhận thông báo mất quyền |
| GROUP_KEYS.CHANGED | groupId, keyVersion, state=ACTIVE | thành viên hiện tại sau khi giao dịch kích hoạt epoch commit |

Event là tín hiệu cập nhật, client có thể tải lại trạng thái đã commit khi cần. Chỉ sự kiện MESSAGE.CREATED mang bản tin. Listener phải kiểm phiên/hội thoại hiện tại và hủy đăng ký khi view đóng. Nội dung event được giới hạn theo quyền người nhận, không broadcast toàn bộ dữ liệu tài khoản hoặc nhóm tới mọi kết nối.

S04 dùng PresencePublisher nền với hàng đợi giới hạn, nhận tín hiệu socket đầu/cuối từ registry và dùng cùng predicate FRIENDS.LIST để gửi PRESENCE.CHANGED. Không chạy JDBC dưới khóa registry; người lạ/PENDING/cặp block không nhận event. Client tải lại danh sách thay vì ghi trực tiếp online từ event. LLM.CONTEXT và consent/contextMessageIds là bổ sung contract trong nhánh completion, còn cần review; chi tiết [llm-integration.md](llm-integration.md).

S02 phát FRIENDS.CHANGED sau commit và chỉ khi dữ liệu đổi. relationState=REFRESH_REQUIRED là tín hiệu bắt buộc tải lại S01, không phải trạng thái quan hệ để ghi thẳng vào cache; notification của các transaction đồng thời có thể đến khác thứ tự. Quy tắc retry và trường response cụ thể: [friendship-actions.md](friendship-actions.md).

Quyết định Anh04/12/2026: chỉ FRIEND được xem online; USERS.SEARCH và FRIEND_REQUESTS.LIST trả online=false cho người lạ/PENDING, kể cả có phiên hợp lệ. #103 và UI chat dùng cùng predicate cho presence, không suy online từ socket hoặc hội thoại nếu chưa là bạn. Xóa bạn/block làm tải lại danh sách và xóa cache presence không còn quyền thấy.

`SESSION.REVOKED.reason` là thông tin hiển thị/ghi log, không phải mã lỗi LOGIN hoặc bằng chứng quyền. Các giá trị gồm `PASSWORD_CHANGED`, `ACCOUNT_LOCKED`, `ACCOUNT_DELETED`, `ROLE_CHANGED`, `ACCOUNT_UNAVAILABLE`. Client luôn dọn phiên và về login cho event này, không rẽ nhánh xác thực/phân quyền theo reason. LOGIN bị từ chối trước khi hoàn tất gắn phiên hợp lệ chỉ trả lỗi request, không phát event thu hồi phiên.

## 8. Mã lỗi

| Code | Xử lý client |
|---|---|
| VALIDATION_ERROR | hiển thị fieldErrors và giữ dữ liệu form |
| UNAUTHENTICATED / SESSION_REVOKED | dọn phiên và về login |
| FORBIDDEN | báo không đủ quyền, refresh trạng thái liên quan |
| INVALID_CREDENTIALS | thông báo đăng nhập chung |
| NOT_FOUND | tài nguyên không tồn tại hoặc cần che sự tồn tại |
| CONFLICT | trạng thái đã đổi, định danh trùng hoặc version sai |
| RATE_LIMITED | giữ form, chỉ thử lại sau khoảng server chỉ định |
| UNSUPPORTED_VERSION / UNKNOWN_ACTION | báo lỗi tương thích |
| DEPENDENCY_UNAVAILABLE | DB/mail/LLM không sẵn sàng, giữ dữ liệu nhập |
| INTERNAL_ERROR | thông báo chung, giữ requestId để đối chiếu server log |

Server đóng kết nối khi framing không thể khôi phục an toàn. Với envelope hợp lệ có requestId, trả lỗi theo action và tiếp tục xử lý khi phù hợp. Client phân biệt timeout của mình với error do server trả. Chi tiết lỗi auth/reset không tiết lộ mật khẩu hoặc sự tồn tại của cặp username/email qua response reset.

## 9. Ví dụ

REGISTER request, các giá trị chỉ phục vụ minh họa contract.

```json
{"version":1,"type":"REQUEST","requestId":"8dfdc3f9-8c1e-41ee-8ec4-706af189dc15","action":"AUTH.REGISTER","payload":{"username":"demo.user","password":"DemoV2!2026","fullName":"Người dùng demo","email":"demo@example.test","address":null,"dob":null,"gender":"OTHER"}}
```

```json
{"version":1,"type":"RESPONSE","requestId":"8dfdc3f9-8c1e-41ee-8ec4-706af189dc15","action":"AUTH.REGISTER","success":true,"payload":{"userId":101}}
```

```json
{"version":1,"type":"RESPONSE","requestId":"8dfdc3f9-8c1e-41ee-8ec4-706af189dc15","action":"AUTH.REGISTER","success":false,"error":{"code":"CONFLICT","message":"Tên đăng nhập hoặc email đã được sử dụng."}}
```

LOGIN request và response lỗi.

```json
{"version":1,"type":"REQUEST","requestId":"37769f1a-f41b-4ef2-9871-98f555e52457","action":"AUTH.LOGIN","payload":{"username":"demo.user","password":"wrong-password"}}
```

```json
{"version":1,"type":"RESPONSE","requestId":"37769f1a-f41b-4ef2-9871-98f555e52457","action":"AUTH.LOGIN","success":false,"error":{"code":"INVALID_CREDENTIALS","message":"Thông tin đăng nhập không hợp lệ."}}
```

Login thành công trả public profile đầy đủ ở mục 6 và sessionId UUID. Ví dụ phản hồi của tài khoản demo.

```json
{"version":1,"type":"RESPONSE","requestId":"37769f1a-f41b-4ef2-9871-98f555e52457","action":"AUTH.LOGIN","success":true,"payload":{"sessionId":"6af12380-3c15-4821-baf9-9437fca50d33","user":{"userId":101,"username":"demo.user","fullName":"Người dùng demo","email":"demo@example.test","address":null,"dob":null,"gender":"OTHER","status":"ACTIVE","role":"USER","createdAt":"2026-11-27T08:00:00Z"}}}
```

```json
{"version":1,"type":"EVENT","action":"SESSION.REVOKED","payload":{"reason":"ACCOUNT_LOCKED","revokedAt":"2026-11-27T08:05:00Z"}}
```

## 10. Tiêu chí review và bàn giao

- Minh xác nhận framing, requestId, executor/writer queue, session, sự kiện và adapter client cho #89–#91.
- Khoa xác nhận action Admin/nhóm/spam và quyền ở #119. Các action khóa/role nhóm tiếp tục áp dụng bảng quyền được duyệt ở G01.
- Anh nhận #88/#93–#103/#129–#131 theo interface trên. #88 cung cấp Connection riêng từng thao tác và transaction dùng chung Connection giữa DAO.
- Mỗi nhóm triển khai có kiểm chứng serialization/validation cho DTO của mình, response muộn, quyền trái phép và DB lỗi giữa chừng khi phù hợp.
- SQL tích hợp và quyết định 15/11 là nguồn quy tắc nghiệp vụ. Migration chống gửi trùng, reset pending và khóa nhóm được review ở task tương ứng trước khi áp dụng.

Nguồn hiện hành gồm [DB tích hợp](../v1/database-v1.md), [quyết định nhóm](../v1/decisions-2026-11-15.md), [miền A](../v1/data-contract-a.md), [CONTRIBUTING](../../CONTRIBUTING.md) và các subtask liên kết trong #87–#138.

