# T19 — Đóng thử bundle code V2 (#206)

- Nhánh `feature/v2-code-bundle-206`, source `7ff0064d6907142d2073220c6fc1b00333504062`.
- `scripts/package-code-bundle.ps1` đóng ZIP. `scripts/checks/CodeBundleCheck.py` kiểm manifest và quét bundle đã giải nén.
- Dùng Java 21.0.13 và Maven 3.9.9. Maven thiếu trên PATH của phiên worker, nên bản từ Maven Central được kiểm SHA-512 và thêm vào PATH của riêng lệnh kiểm tra.

## Lệnh chạy

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/package-code-bundle.ps1 -OutDir C:/Users/Minh/Desktop/chatServer-bundle-7ff0064
```

Trong lần đóng thử, `-File` trỏ đến bản sao y nguyên của script trong `.planning/t19-code-bundle/rehearsal/` để `HEAD` vẫn là `7ff0064` và `scripts/` sạch. Lệnh lấy checkout nguồn từ thư mục hiện hành. Chạy lại với một thư mục output rỗng khi đã có ZIP.

## Kết quả

Tệp ZIP có kích thước **26.400.944 byte**. Output đóng gói:

```text
[INFO] BUILD SUCCESS
SHA-256: DC8415266A8A905345C3DF8EFC569A37F42B68A27653A6820A78AD7A6B5C972C  C:\Users\Minh\Desktop\chatServer-bundle-7ff0064\ChatSystem-V2-code-7ff0064.zip
Packaging exit=0
```

```powershell
$zip = 'C:/Users/Minh/Desktop/chatServer-bundle-7ff0064/ChatSystem-V2-code-7ff0064.zip'
$extract = Join-Path $env:TEMP ('t19-check-' + [guid]::NewGuid())
Expand-Archive -LiteralPath $zip -DestinationPath $extract
python scripts/checks/CodeBundleCheck.py $extract $zip
```

```text
ZIP: 397 unique entries with / paths
SHA256SUMS.txt: 396 entries, 0 wrong, 0 missing, 0 extra
Release: 3 role JARs, config.properties, 3 launchers present
Database: 01, 02, migrations 001-007, both PowerShell helpers and schema check present
Secret scan: 396 files, 16661 JAR entries, 0 findings
Allowed dev PKCS#12: release/certs/client-truststore.p12
Allowed dev PKCS#12: release/certs/server-keystore.p12
Allowed dev PKCS#12: src/certs/client-truststore.p12
Allowed dev PKCS#12: src/certs/server-keystore.p12
Check exit=0
```

Chạy `mvn --batch-mode --no-transfer-progress clean verify` trong `src/` của một bản giải nén mới:

```text
[INFO] No tests to run.
[INFO] BUILD SUCCESS
[INFO] Total time:  55.914 s
[INFO] Finished at: 2026-12-10T16:30:39+07:00
Maven verify exit=0
```

Lặp lệnh đóng bundle với cùng `-OutDir` và so SHA-256 trước và sau:

```text
powershell : OutDir is not empty: C:\Users\Minh\Desktop\chatServer-bundle-7ff0064
Nonempty exit=1; unchanged SHA-256=True
```

Cờ `-SkipBuild` dùng thư mục staging có các JAR và `lib/` của lần build `7ff0064` trong checkout tạm:

```text
SkipBuild exit=0
SkipBuild manifest matches full build
```

Cây cấp 2 của bundle:

```text
README-RUN.md
release
  certs
  ChatAdmin.jar
  ChatServer.jar
  ChatUser.jar
  config.properties
  lib
  run-admin.bat
  run-server.bat
  run-server.ps1
  run-user.bat
  server-secret-store.ps1
script
  01_create_database_postgres.sql
  02_dummy_data_postgres.sql
  checks
  psql-native.ps1
  v2-db.ps1
  v2-migrations
SHA256SUMS.txt
src
  .gitignore
  certs
  config.properties
  docker-compose.yml
  lib
  pom.xml
  README.md
  release
  script
  scripts
  src
```

## Giải thích cho vấn đáp

1. **Bảo vệ thư mục output.** Chuẩn hóa đường dẫn, chặn output trong repo, reparse point và thư mục có dữ liệu. Kiểm lại trước khi xuất ZIP. Lệnh di chuyển ZIP báo lỗi nếu file đích đã có.
2. **Chốt source.** Đọc SHA của `HEAD`, kiểm các path sẽ đóng và dùng `git archive` theo SHA. Bản archive loại file local chưa được Git theo dõi và chỉ lấy các thư mục build đã liệt kê. Maven và script release chạy trên bản giải nén tạm.
3. **Tạo release.** Script hiện có sinh ba JAR role cùng dependency. Bundle lấy launcher, cấu hình mẫu và hai TLS store dev đã cố định hash. Với `-SkipBuild`, người chạy phải chuẩn bị `target/release` từ chính commit đang đóng.
4. **Chuẩn bị DB.** Copy hai SQL đầu vào, migration 001–007, hai PowerShell helper và câu kiểm schema. Helper giữ cấu trúc đường dẫn để chạy trực tiếp từ bundle.
5. **Kiểm và nén.** Tạo README ghi SHA, kiểm tên file có thể chứa thông tin xác thực, rồi ghi SHA-256 với đường dẫn dùng dấu `/`. Manifest bao phủ các file payload, còn SHA-256 in ở cuối kiểm toàn bộ ZIP, gồm cả manifest.

## Phạm vi xác minh

Build Maven xác nhận source đã giải nén compile và package được. DB runtime và giao diện nằm ngoài lượt kiểm này. Maven và ZIP có timestamp, nên hash dùng để xác minh đúng artifact đã bàn giao. Khi đóng lại sau merge, kiểm SHA nguồn, manifest và hash của ZIP mới.

## Sửa sau review (Claude, commit `3aab2dc`)
Codex worker lượt 2 không khởi động được: dừng ở màn hình "Hooks need review" của Codex, quá 10 phút. Claude tự sửa:
- `scripts/package-code-bundle.ps1`: ghi `SHA256SUMS.txt` bằng LF (`WriteAllText` với `` "`n" ``) thay `WriteAllLines` (CRLF). Trước đó `sha256sum -c` báo FAILED cho mọi dòng.
- `scripts/checks/CodeBundleCheck.py`: đọc manifest dạng bytes, assert không có `\r`.

Kiểm tra:
- Đóng lại vào `C:/Users/Minh/Desktop/chatServer-bundle-7ff0064-r2`: exit 0. ZIP `ChatSystem-V2-code-3aab2dc.zip`, SHA-256 `08776F3D7B9EBAB4A2E5190FD2A3B57E3A20424CFC0E438BDD5264CF6D0705F3`. Tên ZIP theo HEAD của nhánh (`3aab2dc` = `7ff0064` + 2 commit script/check).
- Git Bash, bản giải nén: `sha256sum -c --quiet SHA256SUMS.txt` → không có dòng lỗi.
- `CodeBundleCheck.py` trên r2: 398 entries, 0 wrong/missing/extra; secret scan 398 file, 16661 JAR entries, 0 findings; exit 0.
- `CodeBundleCheck.py` trên bundle cũ (CRLF): `AssertionError: SHA256SUMS.txt must use LF line endings`.
- `mvn clean verify` trong `src/` giải nén (lượt 1, cùng source Java): BUILD SUCCESS.

Còn lại: script nằm trên nhánh `feature/v2-code-bundle-206`, chưa có trong #222. Sau khi #222 merge, rebase nhánh này lên `dev` rồi chạy lại script, hoặc mở PR đưa script vào `dev` trước. Chưa có Codex review chéo cho phần Claude sửa (worker bị chặn bởi màn hình hook).
