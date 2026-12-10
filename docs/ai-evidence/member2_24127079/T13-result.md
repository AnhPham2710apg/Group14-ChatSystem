# T13 · #204 CODE-17 · Chuẩn bị đóng gói V2

Ngày kiểm 08/12/2026 (UTC+7). Worktree `C:/Users/Minh/Desktop/chatServer-t9`, nhánh `feature/v2-rc-package-prep`. Base tích hợp `85333a1af824463178b4474f5f19a0d32f997a5c`.
Head cục bộ `94653f2bbfc3d6d3c5062e601ff4acc7363e7743`, sửa `scripts/package-release.ps1`, `scripts/verify-release-preflight.ps1`, `scripts/checks/ReleaseUiCheck.java`. Chưa push, mở PR hay merge.

## Build và cây thư mục

```powershell
docker run --rm --mount "type=bind,source=$((Get-Location).Path),target=/app" --mount "type=bind,source=$env:USERPROFILE/.m2,target=/root/.m2" -w /app maven:3.9-eclipse-temurin-21 mvn --batch-mode --no-transfer-progress clean verify
./scripts/package-release.ps1 -OutDir target/t13-package
python scripts/checks/check-secret-boundaries.py
git diff --check
```

- `clean verify` exit 0, `BUILD SUCCESS`. Maven báo `No tests to run` ở Surefire. Các smoke dưới đây chạy riêng.
- `package-release.ps1` exit 0, Docker `maven:3.9-eclipse-temurin-21` build classifier `win` thành công. Gói staging có 25 file, 12.767.294 byte.
- `check-secret-boundaries.py` exit 0, `PASS tracked secret boundary: 931 files; no matched values printed`.

```text
target/t13-package/
  ChatAdmin.jar
  ChatServer.jar
  ChatUser.jar
  config.properties
  run-admin.bat
  run-server.bat
  run-server.ps1
  run-user.bat
  server-secret-store.ps1
  certs/
    client-truststore.p12
    server-keystore.p12
  lib/
    checker-qual-3.42.0.jar
    gson-2.10.1.jar
    jakarta.activation-2.0.1.jar
    jakarta.mail-2.0.1.jar
    javafx-base-21.0.2.jar
    javafx-base-21.0.2-win.jar
    javafx-controls-21.0.2.jar
    javafx-controls-21.0.2-win.jar
    javafx-fxml-21.0.2.jar
    javafx-fxml-21.0.2-win.jar
    javafx-graphics-21.0.2.jar
    javafx-graphics-21.0.2-win.jar
    jbcrypt-0.4.jar
    postgresql-42.7.2.jar
```

| JAR | Byte | SHA-256 |
| --- | ---: | --- |
| `ChatAdmin.jar` | 341.373 | `A154864EEDC7D1BC3C05D2530C082EC2193C716DEA4D65F45B668607535456D2` |
| `ChatServer.jar` | 329.307 | `0B4C63B97607A681748E8F14E8B4CBD4D1EA600676D5E8A5BF06CA8B3340A93A` |
| `ChatUser.jar` | 299.796 | `9D4E85C3C26F823913B76CB66ADE89D9AB3E9052022D380D45EF9A40643BA9E9` |

`javafx-graphics-21.0.2-win.jar` chứa 54 DLL Windows. Dùng JavaFX đóng trong `lib/` thay cho đường dẫn SDK/JAR ngoài gói để smoke kiểm đúng artifact.

## Kiểm ranh giới gói

- `./.planning/t13-release/check-package.ps1` exit 0. Từ chối repo root, root có dấu phân cách cuối, parent, sibling tuyệt đối và junction thử trong `target/` trước khi ghi file. Thêm file `.p12` giả vào thư mục đầu vào rồi đóng gói lại bằng `-SkipBuild`. `certs/` của staging chỉ có đúng hai store dev đã nêu.
- Hai `.bat` User/Admin chạy từ staging với Java giả lập. Cả hai chuyển đúng thư mục làm việc, truyền đúng `-jar Chat<Role>.jar` và loại khỏi process Java cả chín biến thử có tên theo Windows store/LLM/SMTP. Probe chỉ dùng dữ liệu giả.
- Kiểm file ẩn, nội dung entries ở tất cả JAR, file list và config trong từng ZIP client. Không phát hiện `.env`, file secret-store, private key dạng file riêng hay config/keystore nhúng trong JAR. User/Admin chỉ nhận `client-truststore.p12`, launcher đúng role và config client. Không có cấu hình DB, keystore Server, SMTP hoặc provider trong ZIP client.
- `keytool -list -v` và SHA-256 xác nhận hai store của staging trùng fixture dev đã track. Truststore chứa `trustedCertEntry`. Keystore Server dev chứa `PrivateKeyEntry`. Staging giữ config mẫu dùng giá trị PostgreSQL local mặc định đã track, còn ZIP client không có dòng DB.

## Smoke từ gói

```powershell
$env:JAVA_HOME = 'C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9'
$env:PGOPTIONS = '-c client_min_messages=warning'
./scripts/verify-release-preflight.ps1 -PostgresBin 'C:/Users/Minh/AppData/Local/Temp/chatserver-t8-edb-16.16/pgsql/bin' -SkipBuild
```

- PostgreSQL 16.16 tạm trên loopback, JDK 21.0.13 và JavaFX Windows gói trong `lib/`. Preflight tạo config theo role, thay host/port và thông số kết nối DB cho phép thử. UI chạy trên JavaFX Windows trong phiên desktop, không dùng Monocle.
- Lượt đầu dừng khi Windows PowerShell 5.1 chuyển `NOTICE` của `psql` thành `NativeCommandError`. Lệnh tái lập trên giới hạn thông báo `psql` ở mức `WARNING` trở lên cho cụm thử, đồng thời vẫn dùng `ON_ERROR_STOP=1`.
- Lượt trước khi tách nhóm kiểm thử đã qua `ReleaseApiCheck`, `ReleaseDirectCheck`, `ReleasePairUiCheck`, `ReleaseM2Check`, `ReleaseGroupCheck`, rồi timeout tại bước User UI riêng khi chờ rời màn hình đăng nhập. Các nhóm từ cùng một IP loopback dùng chung bộ đếm xác thực của Server. Bản runner cuối khởi động lại Server JAR trước nhóm M2/GROUP/UI, dùng cùng config và DB tạm.

| Vai trò | Kết quả từ gói |
| --- | --- |
| Server | PASS. `ChatServer.jar` mở cổng 62388 với TLS trên PostgreSQL 16.16 tạm. `PASS ReleaseApiCheck ping: 2`, `PASS ReleaseApiCheck full: 12 (actual Server.jar/client.jar over TLS; no live mail/provider)`. |
| User | PASS. `java -jar ChatUser.jar` còn chạy sau 5 giây. Runner JavaFX chỉ dùng JAR và `lib/` của ZIP, chụp màn hình login, đăng nhập thật qua TLS rồi tải danh sách bạn bè. `PASS ReleaseUiCheck User: 5`. Hai JVM User độc lập cũng qua `ReleasePairUiCheck` với 11 và 7 assertion. |
| Admin | PASS. `java -jar ChatAdmin.jar` còn chạy sau 5 giây. Runner JavaFX chỉ dùng JAR và `lib/` của ZIP, chụp màn hình login, đăng nhập thật qua TLS rồi tải bảng người dùng từ DB. `PASS ReleaseUiCheck Admin: 3`. |

Ảnh [User login](../dist/preflight-2b1ae1fc42c24304b92e11962a529c63/User-login.png), [Admin login](../dist/preflight-2b1ae1fc42c24304b92e11962a529c63/Admin-login.png), [User sau đăng nhập](../dist/preflight-2b1ae1fc42c24304b92e11962a529c63/User.png) và [Admin sau đăng nhập](../dist/preflight-2b1ae1fc42c24304b92e11962a529c63/Admin.png). JavaFX ghi cảnh báo `Unsupported JavaFX configuration` khi dùng classpath. Hai entrypoint và smoke UI vẫn qua.

Preflight cuối exit 0, in `PASS release preflight`. `jdeps --missing-deps` không liệt kê dependency thiếu cho ba JAR. Sha của ba JAR trong ZIP sau giải nén trùng staging. R03, DIRECT, M2, GROUP và các check restore đều PASS. Server khởi động lại từ DB restore ở cổng TLS 63376 với JAR cùng hash. PostgreSQL đã dừng và preflight đã xoá file mật khẩu thử.

- [Log Maven verify](../.planning/t13-release/maven-verify.log) và [log đóng gói Windows](../.planning/t13-release/package.log).
- [Log containment, allowlist và hai launcher](../.planning/t13-release/check-package.log).
- [Log preflight cuối](../.planning/t13-release/preflight-final.log) và [SHA-256 của ba ZIP](../dist/preflight-2b1ae1fc42c24304b92e11962a529c63/SHA256SUMS.txt).

## Đối chiếu R01

| Finding của Anh tại `1ceae99` | Đã có trong base tích hợp | Sửa và kiểm ở T13 |
| --- | --- | --- |
| P1. `OutDir` có thể trỏ repo root hoặc ra ngoài trước khi thay `lib/`. | `1b0bad3` chuẩn hoá đường dẫn tuyệt đối và chặn đường dẫn ngoài repo. | Bỏ dấu phân cách cuối trước khi đối chiếu root. Kiểm các thư mục output, `lib/`, `certs/` và thư mục cha để từ chối junction/reparse point trước build hoặc ghi file. |
| P2. Gói vào `OutDir` mới thiếu ba launcher. | `1b0bad3` chép ba `.bat`. Bản tích hợp có thêm launcher PowerShell và secret-store helper cho Server. | Preflight lấy launcher từ staging để phát hiện lỗi chép file. |
| Bổ sung khi đọc script tích hợp | Staging chép theo glob mọi file `certs/*.p12`, kể cả file local đặt thêm. | Chỉ chép hai tên store dev. Preflight đọc cả hai từ staging và đưa riêng truststore vào ZIP client. |

[PR #163 và review của Anh](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/163)

## Điều kiện còn chờ

- #194 vẫn mở. Tích hợp đã có Windows-protected store cho Server và launcher client loại các biến store đã biết. Việc cấp secret riêng, xác nhận lại SMTP/Gemini thật và review độc lập vẫn thuộc #194. [Issue #194](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/194)
- #202 vẫn mở. Anh cần chốt SHA tích hợp, review/CI và merge map của các dependency. Build lại và chạy smoke trên SHA đó trước khi chốt RC. [Issue #202](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/202)

## Giải thích cho vấn đáp

- JAR mỏng chứa code theo role, `lib/` chứa thư viện dùng lúc chạy, trong đó có các JAR JavaFX Windows mang DLL native. Launcher đổi thư mục làm việc sang chỗ đặt JAR, nên ứng dụng đọc `config.properties` và `certs/` cạnh JAR. Sửa `server.host`/`server.port` trong config rồi chạy lại để đổi địa chỉ kết nối.
- Chuẩn bị PostgreSQL và schema, cấu hình DB/TLS ở bộ Server rồi chạy `run-server.bat`. `run-user.bat` và `run-admin.bat` dùng riêng gói client tương ứng, cùng địa chỉ TLS và truststore để kiểm chứng chỉ Server.
- Client chỉ cần xác minh Server và đăng nhập bằng tài khoản ứng dụng qua TLS. Password DB hoặc keystore, key Gemini và App Password SMTP cấp quyền đi thẳng vào tài nguyên Server hoặc dịch vụ bên ngoài. Đưa chúng vào launcher/config client sẽ giao những quyền đó cho người nhận gói. Truststore client giữ chứng chỉ công khai. Khóa riêng TLS và helper đọc Windows store chỉ phục vụ Server.
- `target/t13-package` là staging chứa cả ba role và keystore dev. Hai ZIP role User/Admin là các bộ dùng để phân phối cho client trong lượt thử.
