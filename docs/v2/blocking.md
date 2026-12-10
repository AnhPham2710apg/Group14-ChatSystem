# S03 — Block/unblock và quyền chat (#102)

## Phạm vi và API

Nhánh dựa trên S02 đã đồng bộ sửa gate169 và privacy171. ServerMain đăng ký BlockHandlers; nghiệp vụ/transaction ở BlockService, SQL ở BlockDao. Dùng hàm V1 block_user hiện có; không sửa schema/seed V1 hoặc thêm migration sản phẩm. Model chỉ chứa dữ liệu, không phụ thuộc persistence/session. FriendshipDao dùng cùng predicate blockedEitherWay; chat có thể dùng BlockDao khi giữ khóa users qua thao tác được bảo vệ.

| Action | Payload | Kết quả |
|---|---|---|
| BLOCKS.ADD | targetUserId | blocked=true |
| BLOCKS.REMOVE | targetUserId | blocked=false |
| BLOCKS.LIST | query?, cursor?, pageSize? | items/hasMore/nextCursor; mỗi item chỉ userId/username/fullName của mục do actor chặn |

BLOCKS.LIST bổ sung để người dùng bỏ chặn sau khi mở lại app, kể cả không có hội thoại cũ. Nó không liệt kê người chặn mình, không trả online/email/authVersion/status. Cả tài khoản target khóa/xóa mềm vẫn được liệt kê trong danh sách do mình chặn để dọn dữ liệu lịch sử. USER.SEARCH/FRIENDS.LIST vẫn loại cặp block hai chiều; không mở ngoại lệ tìm kiếm để hỗ trợ unblock.

ID là int32 dương, không self; actor/proof lấy từ socket, không nhận blockerId/actorId/role từ JSON. ADD cần target tồn tại; REMOVE thiếu chiều chặn là no-op. Giữ được hai chiều độc lập. Query dùng substring literal, giới hạn100 code point; page mặc định50/tối đa100, keyset blocked_id tăng dần. Cursor dùng cùng codec S01 nhưng scope BLOCKS/actor/query; không thay định dạng cursor S01.

## Transaction và retry

Khóa users theo ID tăng dần bằng FOR UPDATE, kiểm actor ACTIVE/chưa xóa/authVersion sau khóa. Block không đổi authVersion hoặc thu hồi phiên đăng nhập của ai. Target khóa/xóa mềm vẫn có thể được chặn hoặc bỏ chặn như thao tác bảo vệ/dọn contact lịch sử.

ADD gọi block_user để xóa mọi friendship PENDING/ACCEPTED của cặp và thêm chiều chặn của actor trong cùng transaction. Lặp lại không ghi lại timestamp/phát event nếu dữ liệu không đổi. Nếu dữ liệu legacy còn friendship bên cạnh block, ADD sẽ dọn quan hệ đó.

REMOVE chỉ xóa chiều do actor sở hữu, giữ chiều ngược; không tạo lại bạn hoặc lời mời. Nếu có block của actor và một friendship legacy sai lệch còn sót, dọn friendship cùng transaction để việc unblock không làm sống lại quan hệ cũ. Khi không có block của actor, REMOVE không xóa quan hệ mới hợp lệ.

FRIENDS.CHANGED=REFRESH_REQUIRED phát sau commit tới các socket có proof hợp lệ của hai bên, không nói lý do block/unblock. SocialNotifications dùng chung với S02, giữ tryLock/read-guard và best-effort sau commit. Client103 tải lại từ đầu, bỏ cursor và cache presence không còn quyền; chỉ FRIEND được xem online.

## Kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Block
./scripts/verify-block-chat.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin'
```

BlockCheck dùng AUTH.LOGIN/TLS/PG16 thật: ownership, hai chiều độc lập, quyền JSON, danh sách owned/filter/cursor, khóa/xóa mềm, legacy cleanup, retry/no event, SEND/ACCEPT/BLOCK đồng thời, actor đổi version khi đang chờ, commit rollback cả quan hệ và block. DatabaseBarriers dùng pg_locks/pg_blocking_pids hiện thời, không đoán thứ tự bằng sleep. Friendship138 được chạy lại sau khi tách SocialNotifications dùng chung.

BlockChatCheck biên dịch sáu file C01/C02 và migration002 pin tại scripts/checks/chat-integration-ref.txt (PR153 ebdac421). Chỉ xuất source thiếu vào target; không checkout/sửa nhánh Minh hoặc code sản phẩm. Migration002 được nạp vào DB TEST ONLY để kiểm integration, không thêm vào schema V1. CI có step độc lập chạy cùng BlockChatCheck với AUTH thật, không mock actor.

Kết quả local04/12: Block110, SocialDirectory169, Friendship138 cùng hồi quy nền PASS; BlockChat25 PASS. Đã kiểm block commit trước SEND mới bị từ chối, SEND commit trước giữ tin/lịch sử và retry không nhân bản; mở lại DIRECT bị chặn, visible_messages còn đúng quyền lịch sử. PG tạm dừng bình thường.

## Phạm vi đánh giá dependency chat

Đánh giá tĩnh ghi nhận C01/C02 chưa truyền authVersion từ handler vào các service ghi. Đây là cơ sở đề nghị review ranh giới quyền, không xác nhận đã có request trái quyền hoặc sự cố runtime. Theo yêu cầu Anh, bỏ chế độ probe và các khẳng định tái hiện khỏi patch S03; không kiểm hoặc tái hiện race phiên cũ. BlockChat25 chỉ kiểm nghiệp vụ block/chat với phiên hợp lệ; không thay kết luận an toàn toàn C01/C02 và không tự approve PR149/153. Chi tiết dữ kiện và phương án xử lý: [review-c01-c02-auth-version.md](review-c01-c02-auth-version.md).

UI/client adapter và presence event thuộc #103. Không cần Anh test tay UI tại S03; reviewer kiểm backend trước, tích hợp lại sau khi nền/chat được duyệt và hỏi Anh trước merge dev/main.
