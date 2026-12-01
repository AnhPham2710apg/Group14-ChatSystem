# Evidence B01–B05 — 01/12/2026

Nguồn: hội thoại Java hiện tại, OpenAI Codex desktop; prompt nguyên văn: “Hãy tiến hành thực hiện và hoàn thành các task có deadline trong hôm nay”. Chưa xác minh giờ từng prompt/model cụ thể.

Codex đọc issue #104–#108, contract F01, auth integration `5aabc32`, triển khai DAO/service/handler và UI Admin live. Kiểm toàn source JDK21; trên PG16.15 disposable dùng schema V1 và migration A02 của Anh: `AdminM1Check` PASS 21 checks, `AdminNetworkCheck` PASS 6 checks trên TLS loopback. Các test gồm phân trang/filter, quyền ADMIN, userId ổn định, BCrypt, khóa/soft delete, kế nhiệm OWNER, lịch sử/bạn bè/thống kê/tháng, event revoke sau commit. Cluster đã dừng. Chưa chạy UI native/Maven CI online, S01/S03/G01 vẫn cần review, chưa hoàn thành nghiệm thu cả nhóm. Phát hiện hai candidate auth_version migration ở F06/A02; không áp dụng chồng.

Khoa yêu cầu thực hiện bảy task M1. Chưa xác nhận Khoa tự chạy test, tự đọc/hiểu toàn bộ code hoặc approve thiết kế; cần tự đọc và test sau review. Các hành động, lập trình và kiểm thử ở đây do Codex hỗ trợ. Phần còn lại G02/E01 có evidence riêng trên nhánh tương ứng.
