# Bàn giao review và dependency — 05/12/2026

## Các yêu cầu review thực tế

Đã gửi review request PR176 cho `buikhoa130406` và `NguyenTienMinh2510`, sau đó đọc lại reviewRequests. Đây là yêu cầu review, không phải approve. PR177 và178 vẫn draft; không tự chuyển Ready hoặc tự duyệt. Các nhận xét sau cần reviewer khác tác giả xác nhận trên đúng head.

| Phần | Người đối chiếu đề xuất | Nội dung cần xem |
|---|---|---|
| #176 blocking | Khoa backend, Minh chat | Atomic friendship cleanup, two-way block, owned list, SEND/block serialization |
| #177 reset/migration004 | Khoa | Pending activation, rollback/send ambiguity, auth-version invalidation, ledger001–004 |
| #177 social/composer | Minh | Shared AccountClient, typed adapters, subscription lifecycle, stale callbacks/draft |
| #177 LLM | Khoa + Minh theo miền | Visibility/consent, group locks, E2EE rejection, provider errors, context preview |
| #178 integration | Minh review độc lập; Khoa kiểm contract Admin | Production dispatcher, version-scoped revocation, schema004 với Admin, AcceptanceCheck18 |
| Release preflight | Minh R01, Khoa R03 | Role JAR filters, local config, client-only bundles, canonical migration assets và backup/restore |

Không tính việc ghép Admin #154 trong #178 là review toàn bộ Admin thay Khoa. Không lấy CI xanh làm kết luận của reviewer.

## Bàn giao C07 cho Minh

- Dùng AccountClient của phiên đang đăng nhập cho adapter chat, cùng request/subscription lifecycle; không tạo actor hoặc role từ JSON client.
- `UserWorkspace.connectSocial(SocialClient, Consumer<SocialClient.Person>)` nhận callback mở chat; dùng `person.userId()` để lấy DIRECT thật. Sau khi chọn hội thoại thật, cập nhật controller chat và gọi `setLiveConversation(long conversationId, boolean encrypted)`.
- Reset attachment khi mất quyền/đổi view/logout. Mode thay đổi phải cập nhật composer; server vẫn kiểm E2EE/quyền độc lập. Không dùng ID/tên hội thoại mẫu làm ID thật.
- Factory `ServerMain.createDispatcher` là điểm nối handler C01–C06. Giữ account/reset/Admin/social/LLM/PING hiện có; không thay dispatcher production bằng LOGIN giả.
- Re-review C01/C02 đúng head trước tích hợp. Ở source C01 đã xem11bd85b, opener-only participant đã có; nhận xét authVersion là đối chiếu tĩnh, không phải kết quả probe. Thống nhất proof dạng dữ liệu thuần qua handler→service và kiểm trong transaction theo thứ tự khóa hiện hành.
- Nghiệm thu: hai tiến trình User, DIRECT trống, tin đầu, offline/retry/ACK, CLEAR/HIDE/search, block khi gửi, callback cũ, composer cancel/apply và E2EE bị tắt.

## Dịch vụ ngoài và báo cáo

Inbox/model/credentials chưa được Anh chốt. Không gửi secret trong PR/chat. Chỉ chạy live SMTP/Gemini sau khi có test inbox/model và cấu hình ngoài Git; ghi kết quả thật riêng với test doubles. Báo cáo/ảnh preflight phải ghi rõ source và phạm vi, không gọi đó là RC hoặc xác nhận kiểm tay của thành viên.
