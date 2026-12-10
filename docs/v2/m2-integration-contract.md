# Contract ghép M2 với DIRECT — 06/12/2026

Đối chiếu tĩnh #180 tại3b72cc7 với nhánh M2 #165 tại `4c2d6c81d71d9173eb0afdd310c4daf04733a7b7`. Đây là bảng ghép cụ thể để review, chưa phải kết quả chạy group/Admin M2 và chưa xác nhận owner đồng ý. Không chép toàn bộ UserApp/ServerMain/AccountClient từ M2 đè lên bản DIRECT mới.

| M2 hiện có | DIRECT hiện có | Cách ghép đề xuất / tiêu chí |
|---|---|---|
| ConversationClient chứa cả group, list/history và spam | ChatClient giữ conversation/message, nonce, send/retry, ACK/search/hide/clear | Giữ ChatClient cho chat. Tách GroupClient và SpamClient dùng cùng AccountClient; chỉ chuyển phần group/spam cần thiết, không tạo AccountClient/socket riêng |
| Conversation ID/message ID là String trong DTO; group/user ID int | ID chat là long nội bộ, serialize chuỗi thập phân ở JSON; user int | Chuyển ID ở adapter, giữ wire string cho bigint. Không đổi sang JSON number hoặc lấy int cho conversation/message. GroupId vẫn int |
| Message DTO không giữ conversationId/clientMessageId | ChatClient.Message có đầy đủ cả hai | Không thay DTO đang phục vụ retry/dedup bằng bản rút gọn. Gắn group metadata ở model thích hợp, giữ nonce và account scope |
| LiveConversationPane đọc conversation/history và report spam trong dialog riêng | LiveDirectPane điều phối selection/draft/pending/LLM | Không cài song song hai view cùng dùng liveConversations/liveMessages và trạng thái chat. Thêm report vào hội thoại DIRECT đang chọn, target lấy peer thật; backend vẫn kiểm quyền |
| LiveGroupPane là UI quản lý nhóm với GROUPS.* | UserWorkspace hiện chưa cài group view; chọn GROUP khóa gửi/AI | Ghép trang quản lý nhóm qua lifecycle của UserWorkspace. Chuyển đến group chat chỉ sau G05/E04 có send/mode/key thật; không bỏ guard GROUP trước thời điểm đó |
| GROUPS.CREATE/RENAME/GET/LIST/ADD_MEMBERS/REMOVE_MEMBER/SET_ROLE/LEAVE | Production factory đã cài account/Admin/social/LLM/DIRECT | Cài thêm GroupHandlers vào factory, giữ handler hiện có. So transaction/lock order giữa group và chat, không sử dụng dispatcher LOGIN giả |
| GroupMembershipService.Actor(userId,version), GroupService overload nhận authVersion | ClientConnection.requireSession trả snapshot nguyên tử | Handler group dùng snapshot từ socket, truyền version xuống transaction. M2 đã có kiểm version trong membership; không mô tả nhầm là hoàn toàn chưa kiểm session |
| GROUP.CHANGED payload groupId + changeType; GroupEvents gửi sau commit, kiểm version/role recipient | MESSAGE.CREATED và DELIVERY_CHANGED typed subscriptions theo AccountClient generation | GroupClient subscribe GROUP.CHANGED, hủy khi đóng view/session; ACCESS_LOST đóng group/draft/LLM attachment liên quan và reload quyền. Không tự coi signal là state authoritative |
| SPAM.SUBMIT targetUserId/reasonCode/reasonDetail → reportId | DIRECT có peer thật ở list nhưng model hiện chỉ id/type/title/unread | Bổ sung peer metadata typed từ CONVERSATIONS.LIST rồi truyền target; không suy ra userId từ title hoặc conversationId. Không dùng caller tự cấp role |
| APP.OPEN dùng UUID launchId, AccountClient; UserApp M2 có retry giới hạn | UserApp mới giữ draft/pending, disconnect → login, logout cleanup | Chuyển logic record launch riêng: giữ UUID theo lần chạy, chống đếm trùng theo quy tắc DB, retry cùng UUID có giới hạn. Giữ lifecycle/draft cleanup mới; không chép lại toàn UserApp cũ |
| Group membership và Admin account events có hook liên quan GroupEvents | Admin/session integration và LLM đang có trong factory | Chỉ thêm hook sau commit phù hợp; không phát event trước transaction hoặc sửa version/revoke semantics đã kiểm. Review với Khoa trước kết luận |

## Thứ tự ghép và kiểm

1. Backend group/activity/spam trong nhánh tích hợp riêng, giữ factory production. Compile không JavaFX và chạy check group/Admin có thật sau khi đối chiếu fixture/schema. Review source #154/#165 đúng head.
2. Typed GroupClient/SpamClient và một workspace, kiểm mất quyền/đổi view/logout/dialog, real ID/cursor và account generation. Giữ DirectFailureCheck/Ui như regression cho callback/draft/retry.
3. Chạy DIRECT+group cùng DB với Admin và hai–ba User. Kiểm activity/spam theo chu kỳ, send/kick/leave/OWNER. G05 chưa có trong nhánh DIRECT; không lấy group CRUD làm group-send acceptance.
4. Ghép crypto riêng sau contract group/epoch; thiếu khóa không fallback, LLM tắt trong E2EE. Chỉ mở gửi GROUP khi production path đã có bằng chứng.

Lượt này chỉ đọc source của các lớp nêu trên và lập mapping; chưa merge #165/#173, chưa chạy ca group hoặc gọi dịch vụ thật. Các phần mật mã và lock/event phải được review lại trên bản ghép, không suy diễn đã tương thích từ bảng này.
