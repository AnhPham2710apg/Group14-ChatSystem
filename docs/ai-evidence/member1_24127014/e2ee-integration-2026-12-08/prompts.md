# Yêu cầu và khai báo AI

Nguyên văn yêu cầu tiếp tục:
> Cập nhật checklist theo tình hình mới, kiểm tra #223 đã sửa chưa rồi tiếp tục tích hợp E2EE theo kế hoạch. Task nào đủ điều kiện hoàn thành thì tick Done nhé. Task nào của tôi còn cần làm thì tiếp tục thực hiện nhé

Xác nhận bổ sung của người dùng cho đúng một lượt dịch vụ thật:
> Cho phép một lượt live SMTP/Gemini

Codex ghép backend217/218/221 và UI223 trên222, giữ source/tác giả Minh/Khoa. PR223 gốc không đổi; Codex sửa historical signer verification ở nhánh tích hợp, thêm regression creator-left và multi-HIDE/races/package-crypto-restore, đồng bộ Gson theo pom, cập nhật checklist/runbook/nháp report/design. Đã đọc rules CONTRIBUTING; không tự approve222 hoặc merge dev/main. Khác biệt review COMMENTED với APPROVED được giữ rõ; không gán test tự động cho sinh viên tự nghiệm thu/hiểu bài.

Live invocation đầu bị auto-review chặn trước khi chạy vì thiếu xác nhận xuất payload/email; người dùng đã cho phép rõ ràng sau đó. Chỉ một lượt live được thực hiện, Gemini2 request dữ liệu giả và SMTP1 reset tới inbox thử đã cấu hình. Lượt đó PASS40; không ghi secrets/generated password/provider raw body vào log. Không nhận việc SMTP submission là xác nhận inbox mới.

Fixture multi-hide đầu FAIL ở thao tác gửi hai tin liên tiếp khi nút còn disabled; sửa riêng fixture chờ send hoàn tất và kiểm nội dung thay vì tổng trang có giới hạn50, rồi UI81 PASS. Giữ cả logFAIL/PASS. Lệnh sửa fixture đầu sai anchor newline dừng trước sửa/chạy, không gọi live. Bản sửa recovery và encrypted-race do AI viết phải có reviewer khác tác giả; test PASS không thay approval.
