# Yêu cầu và vai trò AI — 08/12/2026

Nguồn: chat Codex hiện tại; prompt nguyên văn, không có giờ từng tin.

> Thực hiện các task V2 của Anh theo kế hoạch đi, làm ngay phần không bị chặn, kiểm tra kỹ và báo cáo kết quả thực tế. Nếu Minh/Khoa có cập nhật thì review và tích hợp phần đủ điều kiện vào #222, giữ giao diện đồng bộ nhé.

AI hỗ trợ đọc rules/source/checklist, sửa runner kiểm và CI, kiểm AUTH/TLS/PG16/UserApp, DPAPI/role launcher và provider boundary, gọi dịch vụ thật với dữ liệu tổng hợp, xem ảnh và sửa matrix/handoff/runbook. Không đổi src/main, không tự approve222, không nhận test tự động là sinh viên tự nghiệm thu/hiểu bài. Giữ cả lỗi helper, provider và lượt fixture.

Người dùng trả lời nguyên văn “Đã nhận email” sau câu hỏi xác nhận mail của lượt UI mới; không yêu cầu/gửi password trong chat. Việc kích hoạt tự động dùng quan sát RAM của mail adapter thật, không đọc hộp thư. Gemini live hiện chưa đạt; probe riêng chỉ lưu HTTP503/UNAVAILABLE, không chứa key hoặc body phản hồi.
