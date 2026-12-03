# Phiên #023 — Lời mời và hủy kết bạn (#101)

- Ngày: 03/12/2026. Công cụ: Codex/ChatGPT trong Codex Desktop; không khai giờ từng prompt/model khi không có nguồn.
- Yêu cầu nguyên văn: “Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp”; sau kế hoạch S02, Anh trả lời “ok do it”.

## Trợ lý thực hiện

Kiểm Project/review, tạo worktree riêng từ S01/PR171, triển khai SEND/ACCEPT/REJECT/REMOVE. Tách handler → service → DAO, khóa users theo ID tăng dần trước friendship, recheck hint theo đúng ID sau khi chờ. Giữ lời mời ngược chiều, không tự accept; retry không tác động lời mời mới, rollback không phát event.

FRIENDS.CHANGED là invalidation sau commit, gửi đúng hai bên và kiểm proof hiện hành, không ghi trạng thái cũ thẳng vào cache. Dùng tryLock không chờ AUTH writer của socket khác; lỗi notification không biến ghi đã commit thành thất bại. Không thêm schema/migration V1 hoặc UI; #102/#103 là task tiếp theo.

Viết kiểm PG16/TLS với barrier pg_blocking_pids, gửi hai chiều/accept/reject/block/thay ID cùng lúc, stale actor/target, deferred commit chặn ACK/event, rollback cả bốn API và quyền/scope event. Test SQL fixture chỉ tồn tại trong cụm tạm.

## Phần của Anh

Anh duyệt kế hoạch và yêu cầu triển khai. Source/kiểm tự động trong phiên này do trợ lý hỗ trợ; không ghi thành lệnh Anh tự chạy, tự đánh giá hoặc test UI thủ công. Anh giữ quyền quyết định trước merge dev/main; UI được nghiệm thu khi nối #103. Cách chạy và quy tắc: [friendship-actions.md](../../v2/friendship-actions.md).
