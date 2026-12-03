# S02 — Lời mời và hủy kết bạn (#101)

## Phạm vi

Nhánh riêng từ S01/PR171 (`91a857c`). ServerMain đăng ký FriendshipHandlers; handler chuyển JSON/socket sang FriendshipService, transaction và quyền ở service, SQL trong FriendshipDao. FriendshipChange là kết quả đã commit, không có tham chiếu network/UI/JDBC. Không đổi schema/seed V1 hoặc thêm migration. UI/client adapter thuộc #103; API block/unblock thuộc #102.

## API và retry

| Action | Request | Response và quy tắc |
|---|---|---|
| FRIEND_REQUESTS.SEND | targetUserId | friendshipId, relationship, changed. Tạo PENDING_OUT nếu chưa có; lặp lại giữ ID. Có lời mời ngược chiều trả PENDING_IN, không tự accept. Đã là bạn trả FRIEND, changed=false. |
| FRIEND_REQUESTS.ACCEPT | friendshipId | Cùng response SEND; chỉ người nhận ban đầu. PENDING → ACCEPTED; người nhận lặp lại trên cùng ID trả FRIEND/changed=false. ID cũ bị xóa trả NOT_FOUND, không tác động lời mời mới. |
| FRIEND_REQUESTS.REJECT | friendshipId | removed=true; chỉ người nhận được xóa PENDING đang tồn tại. ID không còn tồn tại là no-op để retry; không tìm/xóa lời mời thay thế. Đã ACCEPTED trả CONFLICT, dùng FRIENDS.REMOVE để hủy bạn. |
| FRIENDS.REMOVE | targetUserId | removed=true; actor hủy quan hệ ACCEPTED với target. Không có quan hệ hoặc chỉ có PENDING là no-op; không xóa một lời mời mới xuất hiện sau lần hủy bạn trước. |

Các ID phải là số nguyên dương int32, không nhận string/float/null/trường dư. SEND/REMOVE không chấp nhận self. Actor/authVersion lấy từ socket; không nhận actorId/role/authVersion từ JSON. Người ngoài hoặc người gửi dùng ACCEPT/REJECT trên một lời mời đang tồn tại bị FORBIDDEN. No-op không ghi DB hoặc phát FRIENDS.CHANGED.

SEND/ACCEPT cần target ACTIVE/chưa xóa và không block ở bất kỳ chiều nào; trường hợp target không khả dụng dùng FORBIDDEN chung. REMOVE/REJECT vẫn cho actor hợp lệ dọn quan hệ với peer khóa/xóa hoặc bị block. Guard Dispatcher và service cùng kiểm phiên; actor mất hiệu lực khi chờ khóa trả SESSION_REVOKED.

## Khóa và transaction

Service khóa hai hàng users bằng FOR UPDATE theo user_id tăng dần, kiểm lại actor/version và target dưới khóa; sau đó mới khóa/thay đổi friendship. Cùng thứ tự với block_user và chat, không tạo luồng khóa friendship → users.

ACCEPT/REJECT đọc ID ban đầu chỉ để xác định cặp cần khóa, không tin snapshot đó để ghi. Sau khi khóa users, đọc lại đúng friendshipId FOR UPDATE và kiểm cặp/requester. Nếu ID đã bị xóa/thay thế trong lúc chờ, không chấp nhận hoặc xóa quan hệ mới. UNIQUE cặp chuẩn hóa trong schema là lớp bảo vệ cuối; service tuần tự hóa cả lúc chưa có hàng friendship.

JdbcDatabase commit trước khi trả kết quả cho handler. Lỗi deferred constraint tại commit rollback cả trạng thái/ID quan hệ và không trả thành công hay phát event. Không giữ khóa khi chờ socket hoặc dịch vụ ngoài.

## Event

Khi `changed=true`, handler gửi `FRIENDS.CHANGED` cho các socket đang gắn với hai đầu quan hệ; không gửi tới người ngoài. Payload `{peerUserId, relationState:"REFRESH_REQUIRED"}` theo hướng từng người nhận. Đây là yêu cầu tải lại S01, không phải trạng thái quan hệ để áp thẳng vào cache. Hai transaction có thể commit gần nhau và notification đến khác thứ tự; đọc lại mới tránh áp state cũ hoặc tái hiện quan hệ đã block/xóa.

Handler kiểm lại actor/version của từng socket nhận; socket đã đổi tài khoản hoặc proof cũ không nhận event. Dùng tryLock đọc không chờ AUTH writer của socket khác, tránh vòng chờ giữa các handler đang giữ khóa đọc. Notification là best effort: lỗi đọc guard/gửi event sau commit không biến thao tác đã commit thành phản hồi ghi thất bại.

Offline không nhận event; lượt tải kế tiếp vẫn thấy DB đã commit. S01/#103 phải hủy listener theo phiên/view và không nhận callback của tài khoản cũ. Phát event không tự gửi nội dung profile, email hoặc token.

## Kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Friendship
java scripts/checks/ArchitectureCheck.java target/classes --self-test
```

Runner dùng PG16 tạm/TLS thật, chạy lại S01 và nền tài khoản. FriendshipCheck kiểm các luồng/retry/quyền, hai SEND ngược chiều, accept song song, accept/reject, block thắng SEND/ACCEPT, thay ID lúc chờ, target/actor mất hiệu lực. Barrier dựa pg_blocking_pids; không dùng sleep đoán thứ tự commit. Deferred trigger/advisory lock kiểm không ACK/event trước commit; lỗi commit từng INSERT/UPDATE/DELETE kiểm rollback và không có event. Fixture là TEST ONLY, không cài vào ServerMain/schema phát hành.

S02 chưa thay giao diện. Không cần Anh nghiệm thu UI ở bước này; kiểm thao tác người dùng và nhiều cửa sổ ở #103. Evidence tự động là phần trợ lý chạy, không ghi thành Anh tự test tay. PR nền phải được review/tích hợp, retarget và kiểm trên dev trước khi đề nghị Anh cho phép merge.

## Kết quả 03/12/2026

Source `b1fd12a`, PG16/TLS Windows: JDBC23, Registration97, Authentication100, Lifecycle13, AccountNetwork183, Profile75, SocialDirectory162 và Friendship138 đều PASS. Maven verify cuối73 source, Architecture2463 cạnh và negative fixture trên Windows cũng PASS (process build heap256MB). Runner dừng PG tạm trong finally. SQLState42501 của bốn ca commit rollback và WARN notification là lỗi fixture có chủ đích; assertion kiểm DB/response/event tương ứng đều đạt.

CI run47095510164 đạt2/2: Maven73 source, Architecture2463 cạnh + negative fixture; backend Friendship138/SocialDirectory162 và TLS11/ServerNetwork54/ClientTransport445 PASS. [PR172](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/172) dựa #171, không phải bản đã merge vào dev.

Lượt local đầu dừng do native memory JVM, không tính PASS. Lượt chạy lại dùng JAVA_TOOL_OPTIONS ở process kiểm: heap128MB, code cache32MB, ActiveProcessorCount2; không thay cấu hình sản phẩm hoặc môi trường người dùng. CI đầu phát hiện barrier dùng pg_stat_activity không thấy đủ waiter; đổi sang đồ thị pg_locks hiện thời, giữ nguyên kiểm hai tác vụ phải thật sự chờ trước khi thả khóa. Không bỏ assertion hoặc chỉ tăng timeout để làm xanh.
