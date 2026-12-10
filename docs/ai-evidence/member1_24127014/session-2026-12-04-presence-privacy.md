# Phiên #025 — Online chỉ dành cho bạn bè

Ngày04/12/2026, Codex/ChatGPT trong Codex Desktop. Người dùng chốt nguyên văn “Chỉ bạn bè thấy online (khuyến nghị)” và yêu cầu “ok do it” sau kế hoạch sửa review/online/#102. Không suy giờ prompt/model từ commit.

Đưa sửa gate169 vào nhánh171, giữ cả evidence các nhánh khi giải quyết conflict append nhật ký. DAO chỉ trả online=true cho friendship ACCEPTED + target ACTIVE + proof version khớp; block/deleted vẫn lọc trước LIMIT. Người lạ và lời mời chờ trả false. Cập nhật contract PRESENCE.CHANGED và ranh giới cho #103/UI chat. Thêm kiểm TLS với socket thật cho bạn bè/người lạ/PENDING và chuyển ACCEPTED → hủy bạn khi peer vẫn đăng nhập.

Kiểm do trợ lý chạy; Anh chốt chính sách và triển khai, không nhận là tự test hoặc tự đánh giá cá nhân. Nhánh S01 được request review lại khi head đổi; chưa merge dev/main. Chi tiết: docs/v2/social-directory.md.
