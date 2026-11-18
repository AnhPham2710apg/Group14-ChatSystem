# PR78 — kiểm bổ sung build, SQL, server và DPI Windows

Head: `dff35dbf138c5c48e1ede5c5a7e0c4846f0aeaa4`; API GitHub xác nhận không đổi, PR OPEN. Theo yêu cầu tiếp tục kiểm, không sửa source ứng dụng hoặc cấu hình người dùng.

## Đã chạy

- Docker image có sẵn `maven:3.9-eclipse-temurin-21`, network none, snapshot PR tách riêng: `mvn --batch-mode --no-transfer-progress -o clean verify` exit0, BUILD SUCCESS. Maven báo No tests to run; không tính đây là test nghiệp vụ.
- PostgreSQL16.15 từ image có sẵn `postgres:16-alpine`, container riêng `chatserver-pr78-dff35db-pg16`, network none, data tmpfs, không publish port. DDL/seed/schema check exit0, 12 bảng, 76 integrated assertions PASS. Không kết nối DB cá nhân.
- Bản bash tạm của ba tình huống `scripts/checks/v1-schema-concurrency.ps1`, giữ SQL/điều kiện kiểm: chuyển OWNER cạnh tranh, tạo DIRECT trùng và đóng nhóm trong lúc thêm thành viên đều PASS. Ngoài exit code, đã kiểm log có đúng 3 PASS và không có FAIL. Container thử đã dừng/xóa.
- Khởi động `ServerMain` thật bằng JDK21 hai lần với config tạm và cổng trống: chế độ TCP và TLS đều listen/accept TCP. Client có timeout2s; server test được terminate trong finally, không để lại JVM.
- Probe Windows bằng API GetDpiForMonitor/GetSystemMetrics: primary effective DPI120x120 (125%), một màn hình1920x1080. Không đổi display settings. Chạy NativeRobotCheck không truyền glass.win.uiScale: log forcedScale=null, actualScale=1.25/1.25, 16 checks PASS, gồm DOB blur/submit, Tab/ShiftTab, nhập dialog và Escape. JVM exit0.

## Giới hạn backend đã tái hiện

`ServerMain.java` dòng43 chỉ accept rồi log; lời gọi ClientHandler vẫn comment. TCP nhận payload thử nhưng không trả lời trong2s. Với TLS, TCP connect được nhưng start handshake timeout2s: server không có handler/read/handshake để tiến hành trao đổi TLS. Đây là thiếu triển khai backend hiện tại, không phải kết quả auth/chat PASS hoặc regression mới của PR78. Không có DAO/DriverManager hoặc luồng auth thật trong source hiện tại để kiểm xuyên UI–server–database.

TrustManager trust-all trong TLSUtil vẫn là rủi ro đã nêu ở review trước. Chưa thử MITM/tải cao hoặc triển khai giao thức mới. Cần backend/ClientHandler và kết nối DB trước khi có thể xác nhận chức năng đăng nhập/chat thật. Không thêm backend trong lượt review này.

## Bằng chứng

[Raw logs, smoke script, concurrency script và display probe](pr78-backend-2026-11-17/). Script server-smoke.py chạy ServerMain thật, chỉ tách config/cổng và tạo client có timeout; không thay bằng server giả. Thông tin đăng nhập gửi thử chỉ là chuỗi vô hiệu, không phải tài khoản thật.

Đã kiểm DPI Windows hiện tại125% và scale JavaFX ép theo process150% ở lượt trước. Chưa đổi Windows sang150% hoặc thử chuyển giữa nhiều màn hình. Không approve/merge/push. Phần sinh viên tự thực hiện/kiến thức tự xác nhận: Minh tự bổ sung.
