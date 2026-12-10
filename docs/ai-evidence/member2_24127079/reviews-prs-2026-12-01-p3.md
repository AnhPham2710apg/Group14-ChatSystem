# Review và mô tả PR trên GitHub phiên #020 (2026-12-01)

Bản sao nguyên văn nội dung Claude Code đăng dưới tên Minh, theo yêu cầu của Minh.

## Review #147 (COMMENT), 21:41 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/147))

@AnhPham2710apg Minh re-review head `a0a76e0`.

**5 điểm ở review trước của Minh (`5aabc32`): đã xử lý hết**
1. F05: transport trên nhánh giống hệt `dev` sau #145 (`git diff origin/dev` không còn khác ở `user/transport`). `authVersion` và `SessionCheck` được giữ.
2. LOGIN bị thu hồi giữa auth và bind: đã đổi sang `unbind` rồi ném `INVALID_CREDENTIALS`, không còn gửi `SESSION.REVOKED`.
3. Rate limit: đã ghi cách tăng `server.auth.attempts.per.window` khi demo/kiểm tải trong `docs/v2/account-session-integration.md`.
4. Đăng xuất lúc mất kết nối: `AccountClient.logout()` không mở socket mới.
5. `SessionRegistry.bind`: đã bỏ nhánh `isClosed()` thừa.

**Đồng ý với P2 của Khoa (login timeout)**
- Đọc code thấy đúng: `AccountClient.request` (`AccountClient.java:55`) chỉ trả lỗi timeout cho UI, vẫn giữ `transport` cũ. Server bind trễ vào socket đó, nên lần thử sau đi qua `AccountHandlers.java:46` và nhận `CONFLICT` "Vui lòng đăng xuất trước.".
- Đề xuất: khi `AUTH.LOGIN` thất bại mà không phải `RemoteError` (timeout, mất kết nối), gọi `reset()` để lần thử sau dùng socket mới. Socket cũ đóng thì server `unbind`, phiên trễ không còn dùng được.

**Kiểm chứng** (Claude chạy theo yêu cầu của Minh, JDK 21.0.13)
- `mvn --batch-mode --no-transfer-progress clean verify` trên Docker `maven:3.9-eclipse-temurin-21`: BUILD SUCCESS.
- `ClientTransportCheck` 445, `ServerNetworkCheck` 53, `TlsCheck` 11, `AccountClientLifecycleCheck` 8: PASS.
- Các check có DB chạy trên head #161 (đã gồm toàn bộ #147), PostgreSQL 16 Docker, nạp 01 + 02 + `001_auth_version.sql` hai lần: `JdbcFoundationCheck` 23, `RegistrationCheck` 97, `AuthenticationCheck` 86, `AccountNetworkCheck` 171 PASS.
- Migration `001_auth_version.sql` cùng format ledger/advisory lock với `002_message_client_id.sql` của C02 (#153), hai bản dùng version khác nhau nên không đụng nhau.
- Chưa chạy `AccountUiCheck` (cần JavaFX SDK).

Minh chờ bản sửa P2 rồi review lại.

## Review #161 (COMMENT), 21:42 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/161))

@AnhPham2710apg Minh review phần client/UI lifecycle ở head `6ca5d5c`.

**Ổn**
- `ProfileClient` chỉ đi qua `AccountClient.request`, nên phản hồi của phiên cũ (sau đăng xuất hoặc mất kết nối) bị bỏ nhờ `generation`. `UserApp` kiểm thêm `activeWorkspace` và `userId` trước khi đổi tên hiển thị.
- `ProfilePane` bỏ callback cũ bằng `revision` và `getScene()==null`. Rời trang khi đang tải hoặc đang lưu thì không ghi đè form mới.
- Mỗi lần mở trang hồ sơ đều đọc lại DB. Nút đổi mật khẩu bị khóa nên không chạy đường thành công giả của bản preview.
- `SESSION_REVOKED` từ `ACCOUNT.GET/UPDATE`: server `revoke`, client nhận `SESSION.REVOKED` và về màn đăng nhập.

**Nhỏ**
1. Lưu bị timeout (`ProfilePane.java:57`, thông báo ở dòng 73): server có thể đã commit, nhưng UI báo "Không thể hoàn tất yêu cầu" và giữ form cũ. Có thể gọi `load()` khi lỗi không phải `RemoteError` để form hiện đúng dữ liệu trong DB.
2. Mở lại trang hồ sơ khi lần lưu trước chưa xong: `ACCOUNT.GET` mới có thể chạy song song và đọc bản trước khi `UPDATE` commit (server cho nhiều request đang xử lý trên một kết nối). Form hiện dữ liệu cũ; lưu tiếp thì ghi đè. Ít gặp, có thể ghi chú hoặc chờ lần lưu trước xong rồi mới tải.
3. #161 dựng trên #147 nên cũng dính P2 login timeout Khoa nêu ở #147. Sửa ở `AccountClient` thì nhánh này nhận luôn.

**Kiểm chứng** (Claude chạy theo yêu cầu của Minh, JDK 21.0.13, PostgreSQL 16 Docker, nạp 01 + 02 + `001_auth_version.sql` hai lần)
- `mvn --batch-mode --no-transfer-progress clean verify` trên Docker `maven:3.9-eclipse-temurin-21`: BUILD SUCCESS.
- `JdbcFoundationCheck` 23, `RegistrationCheck` 97, `AuthenticationCheck` 86, `AccountNetworkCheck` 171, `ProfileCheck` 68, `AccountClientLifecycleCheck` 8, `ServerNetworkCheck` 53: PASS.
- Chưa chạy `AccountUiCheck` và chưa test tay giao diện (cần JavaFX SDK).

## Review #139 (APPROVE head `e1fe090`), 21:55 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/139))

@AnhPham2710apg Minh approve lại head `e1fe090`. Commit mới chỉ thêm đoạn `SESSION.REVOKED.reason` trong `docs/v2/architecture-and-protocol.md`, khớp với code: #147 đã đổi LOGIN bị từ chối sang `unbind` (không phát event), #161 thu hồi phiên với `ACCOUNT_UNAVAILABLE` nằm trong danh sách reason. Anh merge được.

## Mô tả PR #163 (R01), 21:47 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/163))

Closes #132 (R01).

## Thay đổi
- `pom.xml`: profile `release` tạo 3 JAR mỏng và `lib/` (JavaFX 21.0.2 bản Windows qua `-Djavafx.platform=win`):
  - `ChatServer.jar`: `common`, `server`. Không có code client.
  - `ChatUser.jar`: `common`, `user`, `preview`. Không có code server.
  - `ChatAdmin.jar`: `common`, `user`, `admin`, `preview`. Không có code server.
  - UI client V1 còn dùng lớp `com.group14.preview.*` (lần đóng gói đầu `jdeps` báo thiếu), nên hai JAR client giữ gói này.
- `scripts/package-release.ps1`: build (dùng `mvn`, không có thì Docker `maven:3.9-eclipse-temurin-21`), chép JAR, `lib/`, `certs/` vào `release/`. File sinh ra đã thêm vào `.gitignore`.
- `release/run-server.bat`, `run-user.bat`, `run-admin.bat`: `cd` vào `release/` rồi chạy JAR, nên đọc `config.properties` và `certs/` cạnh JAR. Dùng `%JAVA_HOME%\bin\java` nếu có.
- `AppConfig`: in `[WARN]` khi không tìm thấy `config.properties`.
- `scripts/checks/ReleasePingCheck.java`: client trong `ChatUser.jar` gửi `SYSTEM.PING` qua TLS theo config.
- `docs/v2/release.md`: cách build, chạy, đổi cấu hình.

## Cách chạy
```powershell
./scripts/package-release.ps1
release\run-server.bat
release\run-user.bat
release\run-admin.bat
```
Đổi DB/host/port: sửa `release/config.properties`, chạy lại, không build lại.

## Kiểm chứng (Claude chạy, Windows, JDK 21.0.13)
- `package-release.ps1` (qua Docker): BUILD SUCCESS. `mvn --batch-mode --no-transfer-progress clean verify`: BUILD SUCCESS.
- `jdeps --missing-deps` trên cả 3 JAR với `lib/*`: không thiếu class. Không JAR nào chứa `*.p12` hay `config.properties`.
- `ChatServer.jar` + `ReleasePingCheck` từ `release/`: `PASS ReleasePingCheck serverTime=...`, server nghe ở 8814.
- Đổi `server.port=18814` trong `release/config.properties`, không build lại: server nghe ở 18814, ping PASS.
- `run-server.bat` với `JAVA_HOME` JDK 21: ping PASS.
- `ChatUser.jar`, `ChatAdmin.jar`: mở JavaFX và còn chạy sau 8 giây, chỉ có cảnh báo `Unsupported JavaFX configuration` (JavaFX trên classpath, đã ghi trong docs).
- Chạy JAR ở thư mục không có config: in `[WARN] Khong thay config.properties ...`.

## Chưa làm
- Ảnh chụp User/Admin chạy từ JAR: Minh tự chụp.
- Server hiện chỉ có `SYSTEM.PING` trên `dev`; handler account/chat có khi #147 và chuỗi C01–C06 merge. JAR chỉ cần đóng gói lại.
