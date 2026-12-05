# Đóng gói JAR Server, User, Admin (R01 #132)

## Build

```powershell
./scripts/package-release.ps1
```

- Script chạy `mvn -Prelease -Djavafx.platform=win clean package`. Máy không có `mvn` thì script build bằng Docker `maven:3.9-eclipse-temurin-21`.
- `-Djavafx.platform=win` lấy JavaFX 21.0.2 bản Windows, kể cả khi build trên Linux.
- Kết quả nằm trong `release/` (các file sinh ra đã có trong `.gitignore`):

| File | Nội dung |
|---|---|
| `ChatServer.jar` | `com.group14.common`, `com.group14.server`. Không có code client |
| `ChatUser.jar` | `common`, `user`, `preview` (UI V1 còn dùng lớp preview). Không có code server |
| `ChatAdmin.jar` | `common`, `user`, `admin`, `preview`. Không có code server |
| `lib/` | Thư viện chung, nạp qua `Class-Path` trong manifest |
| `certs/` | Chứng chỉ dev chép từ `certs/`. Máy chỉ chạy client chỉ cần `client-truststore.p12` |
| `config.properties` | Cấu hình ngoài JAR, file có sẵn trong repo |

## Chạy

- Cần JDK 21 trở lên. Nếu đặt `JAVA_HOME` thì dùng `%JAVA_HOME%\bin\java`, không thì dùng `java` trên PATH.
- Chạy `release/run-server.bat`, `release/run-user.bat` hoặc `release/run-admin.bat`. Mỗi file `cd` vào `release/` trước khi chạy JAR, nên JAR đọc `config.properties` và `certs/` nằm cạnh nó.
- Đổi DB, host hoặc port: sửa `release/config.properties` rồi chạy lại. Không cần build lại.
- Không tìm thấy `config.properties` trong thư mục đang chạy thì JAR in `[WARN] Khong thay config.properties ...` và dùng giá trị mặc định.
- JavaFX nạp từ classpath nên in cảnh báo `Unsupported JavaFX configuration: classes were loaded from 'unnamed module'`. Cảnh báo này không ảnh hưởng chạy.

## Kiểm chứng

Từ `release/`, khi server đang chạy:

```powershell
java -cp "ChatUser.jar;lib/*" ../scripts/checks/ReleasePingCheck.java
```

Check này gửi `SYSTEM.PING` qua TLS theo `config.properties`, trả `PASS ReleasePingCheck serverTime=...`.
