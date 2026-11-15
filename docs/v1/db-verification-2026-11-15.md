# Kiểm chứng schema V1 — 15/11/2026

Đã chạy `scripts/verify-v1-schema.ps1` trên PostgreSQL server 16.16 trong cluster tạm mới: schema và seed tạo thành công; 76 kiểm tra ràng buộc, thống kê và quy tắc đạt; ba tình huống hai kết nối đồng thời (chuyển OWNER, tạo trùng DIRECT và đóng nhóm cạnh tranh thêm thành viên) đạt. Server thử đã dừng. Các ca trong `scripts/checks/v1-schema-check.sql` chạy trong transaction rollback; kiểm tra đồng thời dùng hai kết nối riêng trong cluster tạm.

Kết quả không thay thế review độc lập #52 của Khoa/Minh, kiểm tra đầy đủ các tình huống cạnh tranh, hay chứng minh backend Java đã nối DB. Dữ liệu, mật khẩu và ciphertext là mẫu. UI cần kiểm tra thủ công trước khi chốt báo cáo.

Sau review Minh/Khoa: bỏ DEFAULT mốc lịch sử, thêm index participant theo user, chặn thay đổi membership nhóm đóng và giữ user chat-only với open_count=0. Bộ kiểm tra có ca mốc bắt buộc, vào lại không xem tin trước đó, rời không xem tin mới, không còn đủ điều kiện gửi và cạnh tranh đóng/thêm thành viên. Các ca dựng dữ liệu SQL theo protocol; chưa thay nghiệm thu API send/join backend. Log lần cuối: temp/db68-final-rereview.log, PostgreSQL 16.16, cluster thử đã dừng.
