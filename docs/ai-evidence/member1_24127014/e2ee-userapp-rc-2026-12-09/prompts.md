# Prompt và nguồn thực hiện

Người dùng yêu cầu kiểm Minh/Khoa đã review222 chưa, tiếp tục phần Anh, nghiệm thu E2EE bằng2–3 UserApp JVM từ cùng ZIP candidate và tick Done khi đủ điều kiện.

Codex tạo ReleaseE2eePairUiCheck + verify-e2ee-userapp-rc.ps1, điều khiển UserApp thật qua JavaFX controls. App code chỉ lấy từ ZIP/JAR; helper riêng không nằm trong release. Server JAR/PostgreSQL16 fixture riêng. Hai UserApp chạy đồng thời; người nhận mở lại bằng JVM mới qua ba giai đoạn, rồi một JVM sau restore. Không gọi SMTP/Gemini.

Lượt đầu đạt trao khóa/kick/rejoin/reopen/creator-left, fail assertion restore do ô ListView ngoài viewport. Giữ first-restored-failure.log/png. Fixture sửa thành cuộn từng dòng đã tải qua ListView thật, bổ sung encrypted DTO không rỗng và chính xác5 tin được phép. Không sửa runtime, không tăng timeout/bỏ assertion. Lượt sau tất cả phase đạt.

Ảnh chỉ chứa fixture .test, username/tin giả và public state. Không xuất private keystore, TLS keys, DB dump/cluster hoặc config DB fixture. result.txt chứa PID/hash công khai. Không phải nghiệm thu tay hay approval thay Minh/Khoa. Secret scan có scope riêng và hash manifest được tính từ Git blobs để tránh CRLF làm lệch.
