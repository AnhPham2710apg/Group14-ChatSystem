# Kiểm chứng schema V1 — 15/11/2026

Đã chạy `scripts/verify-v1-schema.ps1` trên PostgreSQL server 16.16 trong cluster tạm mới: schema và seed tạo thành công; 66 kiểm tra ràng buộc, thống kê và quy tắc đạt; hai kết nối đồng thời kiểm tra chuyển OWNER và tạo trùng hội thoại DIRECT đạt. Server thử đã dừng. Các ca trong `scripts/checks/v1-schema-check.sql` chạy trong transaction rollback; kiểm tra đồng thời dùng hai kết nối riêng trong cluster tạm.

Kết quả không thay thế review độc lập #52 của Khoa/Minh, kiểm tra đầy đủ các tình huống cạnh tranh, hay chứng minh backend Java đã nối DB. Dữ liệu, mật khẩu và ciphertext là mẫu. UI cần kiểm tra thủ công trước khi chốt báo cáo.
