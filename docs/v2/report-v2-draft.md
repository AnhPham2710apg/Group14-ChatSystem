# Báo cáo V2 — bản nháp kỹ thuật cập nhật 08/12/2026

Phục vụ #136, theo [kế hoạch hoàn tất 08/12](v2-finish-plan-2026-12-08.md). Đây là tài liệu theo source tích hợp và kiểm tự động, chưa phải báo cáo nghiệm thu RC cuối hoặc tự đánh giá có xác nhận của sinh viên.

## Phạm vi và phiên bản

Ứng dụng chat JavaFX có User/Admin và Server riêng, kết nối TLS tới PostgreSQL16 qua server. Bản tích hợp hiện tại là PR222: runtime sau merge8ebf847, recovery/multi-HIDEbc47212 và dependency909f852. Các bản185/39677a7/515a5bc là lịch sử, không đại diện source mới. dev/main chưa nhận toàn bộ chuỗi tích hợp. [Kết quả kiểm thực tế](anh-completion-status.md) ghi lệnh, log, mức đạt và phần chưa nghiệm thu.

Chat DIRECT và GROUP thường, account/social, Admin và activity/spam đã có trong nhánh tích hợp. Không tiếp tục mô tả C07 là preview chưa nối server. Runtime E2EE đã được ghép, kiểm source/UI gồm gửi/giải mã/rotation/rejoin và recovery historical signer. Live UserApp40 mới đã đạt Gemini rewrite/suggest và SMTP reset/activation sau opt-in; xác nhận inbox mới và full packaged RC còn riêng. [Kết quả/SHA/giới hạn](e2ee-integration-progress-2026-12-08.md).

## Kiến trúc, class và luồng thực thi

[Sơ đồ hệ thống hiện tại](system-design-current.md) gồm phân tầng, quan hệ lớp, sequence gửi tin, sequence LLM và quan hệ dữ liệu. [Kiến trúc/giao thức](architecture-and-protocol.md) mô tả request/response/event, action/DTO/lỗi, quyền và ranh giới sở hữu file.

- JavaFX gọi typed client services qua AccountClient/ClientTransport. I/O, JDBC, BCrypt, SMTP và HTTP provider ở ngoài JavaFX thread; callback UI được đưa về JavaFX thread.
- ServerMain.createDispatcher ghép account, profile/password, Admin, social/block, nhóm, activity/spam, hội thoại/tin nhắn và LLM. Identity/quyền lấy từ session server; client không tự quyết role.
- Service giữ transaction và gọi DAO với cùng Connection. JdbcDatabase commit/rollback; event chỉ phát sau commit. Khóa liên miền theo users → chat_groups → conversations → participants.
- PostgreSQL có ledger migrations001–007 trên bản tích hợp. History/search/LLM context dùng predicate visible_messages. Nhiều khoảng group_history_intervals giữ tin từng được thấy và ẩn tin lúc vắng mặt khi rời/vào lại nhóm.

## Phần tài khoản, social và LLM của Anh

Đăng ký lưu BCrypt; đăng nhập ghi audit, bind session có authVersion. Đổi mật khẩu/khóa/xóa thu hồi phiên sau commit; no-op/unlock không khôi phục phiên cũ. UI dùng đăng nhập thật để vào workspace, có loading/lỗi/logout và giữ dữ liệu theo tài khoản.

Social đọc danh bạ và quan hệ từ DB, hỗ trợ lời mời/hủy bạn/block. Presence chỉ chia sẻ giữa bạn bè còn hợp lệ, theo socket đầu/cuối; dữ liệu directory vẫn là nguồn xác định khi event bị bỏ lỡ. Các thao tác dùng user_id thật, không gán online từ một nhãn UI giả.

Reset dùng mật khẩu chờ B lưu hash có hạn 10 phút; A còn hiệu lực trước khi kích hoạt B. SMTP chạy ngoài transaction, lỗi gửi không thay A; tài khoản/email/password thay đổi làm vô hiệu pending tương ứng. Lượt live đã kiểm gửi SMTP và kích hoạt qua API bằng B giữ trong RAM; người dùng đã xác nhận nhận thư, còn luồng UI trên RC để nghiệm thu trọn #98; [setup và checklist live](live-services-setup.md) mô tả cách thực hiện.

LLM có rewrite/suggest qua Gemini REST, giới hạn input/output, timeout/quota và mapping lỗi. Người dùng xem context và xác nhận trước khi gửi; server kiểm quyền/context trước và sau provider. UI không tự gửi tin và không áp callback cũ khi draft/view/session đổi. Chat encrypted bị chặn LLM ở UI/server. Các kiểm double cũ không chứng nhận provider thật. [Lượt live mới](live-services-acceptance-2026-12-07.md) đã gọi rewrite/suggest thật với gemini-3.5-flash-lite; chưa coi là đã nghiệm thu mọi thao tác composer trên RC.

## Phần nhóm, Admin và chat cần thành viên xác nhận

Nguồn server chat C01–C06 của Minh, Admin/M2/GROUP và crypto/schema của Khoa được giữ provenance; phần ghép UI, GROUP send/rejoin mới và các runner do trợ lý thực hiện theo yêu cầu Anh được ghi riêng. Giao task tiếp tục cho Minh/Khoa không thay đổi tác giả phần đã viết trước đây.

Minh bổ sung/xác nhận mục mạng/chat/triển khai, Khoa bổ sung/xác nhận Admin/nhóm/mã hóa/DB theo bản cuối đã review. B2/LT-GT/global search/CLEAR đã sửa và kiểm; runtime E2EE/source UI đã ghép và đạt các ca ghi trong report mới, vẫn chờ review/RC. Không gọi source/UI tự động là full acceptance. [Matrix](acceptance-matrix.md) ghi rõ owner, ca nghiệm thu và blocker.

## Hướng dẫn chạy

1. Chuẩn bị JDK21, PostgreSQL16; dùng script DB theo [release-database.md](release-database.md), schema/seed và migrations001–007. Dùng DB thử riêng cho acceptance; không chạy runner vào DB đang sử dụng.
2. Build release theo [release.md](release.md), chọn ZIP Server/User/Admin và giữ JAR/lib/certs/config cùng role. Dùng bộ artifact của cùng một SHA/hash.
3. Sửa config.properties ngoài JAR: Server dùng DB và server host/port; client dùng host/port/truststore. Không chuyển cấu hình DB hoặc server private keystore cho client. Chạy run-server.bat trước rồi run-user.bat/run-admin.bat.
4. Đăng ký/đăng nhập thật, cập nhật hồ sơ/đổi mật khẩu, bạn bè/lời mời/block; mở DIRECT từ người được chọn hoặc GROUP thường. Admin đăng nhập đúng role để quản lý và xem dữ liệu DB.
5. Muốn thử reset/LLM thật, cấu hình local theo live-services-setup.md rồi khởi động lại Server với đúng environment. Không dùng email/model placeholder trong config làm bằng chứng hoạt động.
6. Muốn tái lập kiểm tự động, dùng lệnh trong anh-completion-status.md. Preflight giải nén role ZIP, chạy Server và client từ các thư mục riêng, kiểm DB upgrade/restore và đổi cấu hình không rebuild.

## Ảnh và kết quả kiểm

Ảnh source UI theo thiết kế V1 trước lượt mới: [ui-unification.md](ui-unification.md). Các ảnh dưới đây được chụp trong preflight đạt trên User/Admin JAR giải nén, với AUTH/TLS/PG16 thật và dữ liệu thử. Đây là kiểm tự động do trợ lý, không phải xác nhận kiểm tay của thành viên hay toàn bộ RC.

![DIRECT từ User JAR, hai UserApp/JVM trao đổi thật](../ai-evidence/member1_24127014/anh-execution-2026-12-07/pair-sender-chat.png)

![Presence offline sau khi JVM của bạn đóng](../ai-evidence/member1_24127014/anh-execution-2026-12-07/pair-sender-social-offline.png)

![Admin JAR tải danh sách user thật](../ai-evidence/member1_24127014/anh-execution-2026-12-07/Admin.png)

Kết quả runner và hash chính xác xem anh-completion-status.md và thư mục docs/ai-evidence/member1_24127014/anh-execution-2026-12-07. Giữ cả lượt preflight thất bại do fixture đếm lượt mở app giả định baseline0; không chỉ chọn log xanh để báo cáo.

## Phân công và đóng góp cần xác nhận

| Thành viên | Phần trách nhiệm theo kế hoạch | Tỷ lệ đóng góp / xác nhận |
|---|---|---|
| AnhPham2710apg | Account/social/AI, điều phối tích hợp, matrix, acceptance, báo cáo | Chờ Anh xác nhận; chưa tự điền tỷ lệ |
| NguyenTienMinh2510 | Mạng/chat, retry/search/CLEAR, đóng gói | Chờ Minh xác nhận; chưa tự điền tỷ lệ |
| buikhoa130406 | Admin/GROUP/E2EE/DB, hồ sơ/video | Chờ Khoa xác nhận; chưa tự điền tỷ lệ |

Tổng tỷ lệ cuối phải 100% sau khi cả ba xác nhận. Từng người cung cấp tự đánh giá/phần học được/hạn chế và Git/AI evidence có thật. Nhật ký AI ghi riêng phần trợ lý làm, nguồn code và kiểm tự động; không nhận là tự code hoặc tự kiểm tay.

## Cửa cần đóng trước nộp

- Các chức năng còn thiếu và E2EE phải có kiểm trên cùng bản tích hợp cuối; SMTP đã có xác nhận nhận thư, luồng reset/LLM/composer cần nghiệm thu trên UI/RC cuối; Gemini API và SMTP submission/backend đã có bằng chứng live riêng.
- Review độc lập và full RC #135 sau mọi dependency; ảnh/video/báo cáo theo đúng RC đó.
- Link GitHub: [repo](https://github.com/AnhPham2710apg/Group14-ChatSystem), [Project](https://github.com/users/AnhPham2710apg/projects/2), [điều phối](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/186).
- Link YouTube/video, bản tự đánh giá có xác nhận và biên nhận nộp: chưa xác minh đầy đủ; không tạo link hoặc kết luận giả.
- #138 đóng ZIP/tag/hash sau khi cả ba đối chiếu; artifact preflight không tự trở thành bộ nộp cuối.
