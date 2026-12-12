# Kiểm gói bàn giao R04 — 05/12/2026

Khoa yêu cầu kiểm phần có thể làm trong lúc chờ nhánh chat tích hợp. Codex chạy độc lập trên PR #179 tại `5d5968414be00aed1d212e8b5a0210c93c14d5ed` trong worktree riêng. Môi trường gồm Windows, Temurin 21.0.12.1, PostgreSQL 16.15 tạm trên loopback và Maven portable 3.9.11 đã kiểm SHA-512. [PR #179](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/179)

## Đóng gói và kiểm thử

- Build sạch với profile `release` thành công. `ReleaseArtifactCheck` kiểm ba JAR, điểm khởi chạy, thư viện theo manifest và ranh giới giữa Server với hai client. Cả ba gói ZIP qua kiểm `jdeps`, kiểm lại SHA-256 và có đúng JAR, launcher, cấu hình và chứng chỉ theo vai trò. Khóa riêng của Server chỉ có trong ZIP Server.
- Các script/check R03 đã đối chiếu và migration 002/003 trong bản thử khớp với PR #168 tại `7fcda17`. [PR R03 #168](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/168)
- Cài mới, dữ liệu demo, nâng cấp V1, kiểm rollback và chạy lại migration 001–004 đều đạt. Sao lưu và phục hồi V2 giữ nguyên dấu vân tay của các bảng được kiểm và sổ migration. Server chạy lại trên DB phục hồi với cổng mới, qua 3 ca API và giữ nguyên mã SHA-256 của cả ba JAR.
- API qua TLS đạt 12 ca. User đạt 5 ca và Admin đạt 3 ca kiểm giao diện từ JAR đã giải nén. Hai JAR client cũng khởi động được trong lượt kiểm 5 giây. Ảnh User hiển thị danh sách bạn bè lấy từ DB và ảnh Admin hiển thị 10 bản ghi trong bảng người dùng.

Lượt hoàn chỉnh thoát mã 0. Log chính nằm tại `dist/khoa-pr179-preflight-pwsh7.log` trong worktree `Group14-Verify-PR179`. Thư mục `dist/preflight-ed614727920f495baec227bf3edfff69/` giữ SHA-256, ảnh User/Admin và log từng bước. PostgreSQL tạm đã dừng và file mật khẩu tạm đã được xóa.

## Tương thích PowerShell

Windows PowerShell 5.1 dừng ở `scripts/v2-db.ps1` khi `psql` ghi một thông báo `NOTICE` về bảng `v2_schema_migrations` đã tồn tại. Lần này chỉ đạt đến bước kiểm ZIP. Từ PowerShell 7.6.9, chạy lại cùng source và dùng `-SkipBuild` để dùng ba JAR vừa build từ chính commit này. Để tái lập từ đầu, chạy `verify-release-preflight.ps1` bằng PowerShell 7 với đường dẫn PostgreSQL và Maven tương ứng.

## Phạm vi nghiệm thu còn lại

Các lượt kiểm trong phiên do Codex thực hiện. R04 còn cần bản tích hợp của nhóm để chạy chat thật với nhiều client, gửi và đọc tin nhóm mã hóa, rồi kiểm lại trên gói bàn giao cuối. Các ca SMTP và nhà cung cấp AI thật cũng cần cấu hình của nhóm. [R04 #135](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/135)
