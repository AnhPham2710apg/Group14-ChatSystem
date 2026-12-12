# Review độc lập phiên #030: báo cáo của Codex worker

Codex CLI (gpt-6.3-astra, effort medium) chạy qua Orca trong worktree `chatServer-t9` ở `dev` `0b69e74`, ngày 12/12/2026 22:48–22:54. Chép nguyên văn từ `report.md` của worker. Tổng hợp ở issue [#232](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/232).

## Đối chiếu repo 0b69e74 và bundle V2

Đường dẫn tính từ repo, trừ khi có tiền tố ZIP/. Java/ viết tắt cho src/main/java/com/group14/. Kiểm tra độc lập, chỉ đọc repo và bundle. Thử đóng gói trên bản sao riêng.

## Cao

### 1. Lệnh cài DB từ ZIP dừng sau khi đã ghi dữ liệu

ZIP/README-RUN.md:7–14 gọi script/v2-db.ps1. ZIP/script/v2-db.ps1:26–32 chạy 01, seed tùy chọn và migrations rồi gọi **scripts/checks/v2-schema-check.sql**. scripts/package-code-bundle.ps1:78–84 và ZIP/SHA256SUMS.txt:33 đặt file tại **script/checks/v2-schema-check.sql**. Test-Path đường dẫn số nhiều tại gốc ZIP trả False.

Nếu các bước trước thành công, psql -f cuối không mở được file. Fresh lần nữa bị chặn vì public đã có bảng (v2-db.ps1:23–25). Đặt check tương đối với $PSScriptRoot tại checks/v2-schema-check.sql để dùng chung cả hai layout. Với DB đã chạy xong migrations, chạy riêng check ở đúng đường dẫn.

### 2. Lệnh đóng gói mặc định tự chép launcher lên chính nó

docs/v2/release.md:6 hướng dẫn ./scripts/package-release.ps1. scripts/package-release.ps1:6,13 mặc định đích là release, dòng 84–85 lấy launcher từ chính release rồi chép vào đích. Đã chạy -SkipBuild với staging dựng từ các JAR và lib của ZIP trong rv-codex/pack-probe. PowerShell dừng tại dòng 84 với “Cannot overwrite the item …run-server.bat with itself.” Các JAR đã được chép trước lỗi. Chỉ chép launcher khi đường dẫn đích khác release gốc. Luồng tạo ZIP có đích riêng ở scripts/package-code-bundle.ps1:63,73–74.

### 3. Hướng dẫn chạy chính và Docker Compose chỉ khởi tạo DB V1

README.md:72–80 và docker-compose.yml:16–17 chỉ nạp 01, 02. README.md:7 cũng chỉ nêu 001 và 004 cho server reset. Java/server/dao/UserDao.java:15,155 dùng auth_version do script/v2-migrations/001_auth_version.sql:24 thêm. Java/server/dao/MessageDao.java:25–26,49–51 dùng client_message_id và sender_device_id do 002_message_client_id.sql:16 và 007_message_sender_device.sql:17 thêm trong cùng thư mục.

Sau 01–02, truy vấn tài khoản gặp thiếu cột. Chỉ bổ sung 001 và 004 vẫn thiếu cột chat. Hướng dẫn chạy scripts/v2-db.ps1 -Mode Migrate trên DB V1 sau khi sao lưu, hoặc Fresh -Demo trên DB trống. Ghi rõ Compose chỉ init V1.

## Trung bình

### 4. Check cuối có thể báo PASS dù schema chưa đủ cho release

scripts/v2-db.ps1:29–33 chỉ yêu cầu có ít nhất một file migration rồi chạy scripts/checks/v2-schema-check.sql:4–19, vốn chỉ kiểm 001. Trong khi đó scripts/checks/release-migration-check.sql:3–26 yêu cầu ledger 1–7 và các cấu trúc mới. 007_message_sender_device.sql:12–15 bỏ qua nếu ledger đã ghi 007.

Ví dụ thư mục chỉ còn 001 trên DB mới, hoặc DB ghi 007 nhưng thiếu messages_sent, đều có thể qua check cuối dù không đạt check release. Dùng thêm release-migration-check.sql trong runner và đóng kèm file này tại scripts/package-code-bundle.ps1:83–84. Lỗi này độc lập với đường dẫn ở mục 1.

### 5. README trong ZIP trỏ tới tài liệu không được đóng gói

ZIP/src/README.md:7–10,68 trỏ tới docs/v2/anh-completion-status.md, docs/JAVAFX-SETUP.md và docs/v1/database-v1.md. scripts/package-code-bundle.ps1:45–46,57 chọn README.md nhưng bỏ docs. ZIP/SHA256SUMS.txt:93 có src/README.md và kiểm tra thư mục ZIP/src/docs trả False.

Người đọc bản offline không mở được hướng dẫn SDK và DB. Đóng kèm các trang cần thiết hoặc thay README trong bản xuất bằng hướng dẫn tự đủ.

## Thấp

### 6. Tài liệu phát hành liệt kê thiếu bốn migration

docs/v2/release-database.md:3 mô tả bộ hiện tại chỉ có 001–003. scripts/v2-db.ps1:29–31 chạy tất cả file SQL, scripts/checks/release-migration-check.sql:10–20 yêu cầu 001–007. Người đối chiếu thủ công có thể chấp nhận DB thiếu reset, lịch sử nhóm và thông tin thiết bị. Sửa danh sách hoặc dẫn đến thư mục migration chuẩn.

### 7. README hướng dẫn bấm nút demo đã bị thay ở UserApp

README.md:79 mô tả nút “Xem thử trò chuyện”. Java/user/UserApp.java:43–45 dùng constructor hai tham số. Java/user/AuthWorkspace.java:23–25 tạo nút ở footer V1 nhưng dòng 31–38 thay footer bằng nhãn TLS. Người chạy scripts/run-user.bat không thấy nút. Hướng dẫn đăng nhập thật và tách phần preview.

### 8. Cây thư mục README chỉ sai keystore

README.md:296–297 ghi src/main/resources/certs/chat_keystore.p12, đường dẫn này không tồn tại. Java/common/config/AppConfig.java:57–60 và Java/common/security/TLSUtil.java:32–44 dùng certs/server-keystore.p12 và certs/client-truststore.p12 từ thư mục chạy. Người thay chứng chỉ theo README sẽ sửa nhầm file. Cập nhật cây thư mục và phân biệt hai store.

### 9. Banner server luôn ghi cổng 8814 và TLS bật

scripts/run-server.bat:2,5 in cố định. Java/server/ServerMain.java:52–59,69 lấy port và TLS từ Java/common/config/AppConfig.java:54–56. Khi đổi server.port hoặc server.tls.enabled, banner mâu thuẫn với listener thật. Bỏ thông số cố định và dùng log Java đã có.

## Đã kiểm, chưa thấy xung đột khác trong phạm vi sau

- Tính lại SHA-256 từng file, đủ 398/398 khớp. Ngoài manifest và chính SHA256SUMS.txt, thư mục giải nén có 334 file dưới src/target/, không kết luận chúng thuộc ZIP gốc. Script xóa target trước khi lập manifest (scripts/package-code-bundle.ps1:75–76,127–137).
- Ba JAR đọc được, CRC hợp lệ, main class, phân chia package và các file Class-Path khớp pom.xml:143–183, launcher và lib. Các dòng DB 31–33 trong ZIP/release/config.properties khớp README-RUN. Hai store có mặt và khớp hash.
- Đối chiếu literal action/event giữa user, admin và server có 66 tên chung. Bốn tên GROUPS.GET/LIST và ADMIN.GROUPS.GET/LIST được ghép động tại Java/server/network/GroupHandlers.java:60–63. Chưa xác minh hết từng payload, mã lỗi và đường đi runtime.
- Đối chiếu tĩnh schema, seed và các cột JDBC nêu trên theo thứ tự 01 → 02 → 001–007. Tin mã hóa cũ ở script/02_dummy_data_postgres.sql:46–47 được phép tồn tại vì 007_message_sender_device.sql:18 dùng NOT VALID. Chưa chạy PostgreSQL 16, Maven hay phiên JavaFX thật.
- Không thấy marker merge ở source, script, release, pom.xml, README và tài liệu V2 đã quét. Bỏ qua tài liệu lịch sử gắn rõ snapshot cũ khi đánh giá hướng dẫn hiện hành.