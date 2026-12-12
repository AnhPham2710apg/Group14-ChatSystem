# Review độc lập phiên #030: báo cáo của Claude worker

Claude Code (claude-sonnet-5-5) chạy qua Orca trong worktree `chatServer-t9` ở `dev` `0b69e74`, ngày 12/12/2026 22:48–22:56. Chép nguyên văn từ `report.md` của worker. Tổng hợp ở issue [#232](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/232).

## Review conflict: repo `0b69e74` và bundle code V2

Không sửa gì trong worktree. Bằng chứng chạy thật dùng container `postgres:16` tạm (đã xoá) và shim psql trong `rv-claude/dbtest/`.

## Cao

### C1. `script/v2-db.ps1` trong bundle gọi file check không tồn tại
- Gọi: `bundle/script/v2-db.ps1:32` → `Join-Path $root 'scripts/checks/v2-schema-check.sql'` (`$root` là gốc bundle).
- Đóng gói: `scripts/package-code-bundle.ps1:83-84` chép file đó vào `script/checks/`. Bundle không có `scripts/` ở gốc.
- Đã chạy đúng lệnh ở `bundle/README-RUN.md:10` (thêm `-Demo`, `-Psql` shim) trên DB rỗng: 01, 02 và các migration chạy xong, bước cuối báo `...\bundle\scripts\checks\v2-schema-check.sql: No such file or directory`, `PostgreSQL script failed`.
- Ảnh hưởng: người chấm làm theo hướng dẫn từ ZIP luôn thấy lỗi và không có dòng `PASS`. Chạy lại `-Mode Fresh` bị chặn vì schema không còn rỗng (`v2-db.ps1:24-25`). `-Mode Migrate` lỗi lại đúng chỗ đó.
- `scripts/checks/CodeBundleCheck.py:33` chỉ kiểm file có mặt trong ZIP, không chạy script, nên lỗi lọt.
- Sửa: ở `scripts/v2-db.ps1:32` dùng `Join-Path $PSScriptRoot 'checks/v2-schema-check.sql'` (đúng cả trong repo lẫn bundle), rồi đóng gói lại và tạo lại `SHA256SUMS.txt`.

### C2. Hướng dẫn cài DB trong `README.md` và `docker-compose.yml` thiếu toàn bộ migration V2
- Hướng dẫn: `README.md:70-74` chỉ chạy 01, 02 (hoặc `docker compose up -d`). `docker-compose.yml:16-17` chỉ mount 01, 02.
- Code: `UserDao.java:14-15` (`AUTH_COLUMNS`, dùng cho đăng nhập ở dòng 55) select `auth_version`. Cột này chỉ có sau `script/v2-migrations/001_auth_version.sql`.
- Đã xác nhận: DB chỉ nạp 01 + 02 → `SELECT user_id,auth_version FROM public.users` báo `ERROR: column "auth_version" does not exist`.
- Ảnh hưởng: cài theo README (bản này cũng nằm trong ZIP ở `src/README.md`) hoặc Compose thì server V2 không đăng nhập được. `README.md:7` chỉ nhắc 001 và 004, không đủ 001–007. `bundle/README-RUN.md` thì đúng, hai hướng dẫn trong cùng ZIP mâu thuẫn nhau.
- Sửa: README mục 4 trỏ sang `scripts/v2-db.ps1 -Mode Fresh [-Demo]`; Compose mount thêm 001–007 theo thứ tự, hoặc bỏ phần Compose.

## Trung bình

### C3. README mục 4: `compile.bat` không chạy được nếu chỉ làm theo mục này
- `README.md:75-78`: bước 2 chạy `scripts/compile.bat`, không có bước Maven trước đó.
- `scripts/javafx.ps1:31-32`: thiếu `target/dependency/jakarta.mail-2.0.1.jar` thì `throw 'Resolve runtime dependencies first...'`.
- Ảnh hưởng: clone hoặc giải nén mới, chạy bước 2 là lỗi ngay. Lệnh cần thiết chỉ nằm trong khối ghi chú ở `README.md:7`.
- Sửa: thêm lệnh `mvn dependency:copy-dependencies ...` vào bước 2.

### C4. Mật khẩu DB của Compose khác config
- `docker-compose.yml:11` `postgrespassword`; `config.properties:39` và `release/config.properties:32` `postgres`.
- `README.md:74` có ghi nhận nhưng chưa sửa. Chạy Compose rồi chạy server với config mặc định sẽ bị từ chối xác thực.
- Sửa: đổi `docker-compose.yml:11` thành `postgres`.

### C5. `src/README.md` trong ZIP trỏ tới tài liệu không có trong ZIP
- `README.md` có 127 link nội bộ khác nhau; kiểm với `bundle/src/` thì cả 127 đều thiếu (`docs/`, `CONTRIBUTING.md`).
- `scripts/package-code-bundle.ps1` (dòng `$candidates`) không đưa `docs`, `CONTRIBUTING.md` vào gói. Trong khi `README.md:88` nói báo cáo và nhật ký AI nằm ở `docs/ai-logs/`, `docs/ai-evidence/`.
- Ảnh hưởng: người đọc ZIP không mở được minh chứng hay hướng dẫn nào. Nếu docs được nộp riêng thì ghi rõ điều đó trong `README-RUN.md`.
- Sửa: thêm `docs` vào gói, hoặc ghi một dòng trong `README-RUN.md` chỉ nơi lấy docs.

## Thấp

### C6. Các câu trong README mâu thuẫn với code/cây file hiện tại
| README | Thực tế |
|---|---|
| `:10` "Backend Java chưa được nối vào schema này" | DAO dùng trực tiếp schema này (`UserDao.java:14-15`, `MessageDao.java:50`) |
| `:64`, cuối mục 6 "giai đoạn starter, còn TODO" | Bản V2 đầy đủ |
| `:49`, `:297` cert ở `src/main/resources/certs/chat_keystore.p12` | Không tồn tại; cert ở `certs/server-keystore.p12` (`config.properties`, `AppConfig.java:57`) |
| `:79` nút "Xem thử trò chuyện" ở màn đăng nhập | Constructor thật thay footer, nút biến mất (`AuthWorkspace.java:37`; nút tạo ở `:23`) |
| Cây mục 6: `docs/BATCH-1-WBS-DRAFT.md` | File không tồn tại |

Sửa: cập nhật mục 3, 4, 6.

### C7. `release/config.properties` thiếu cấu hình mail/LLM có trong `config.properties` gốc
- Gốc: `config.properties:43-53` có `mail.smtp.host`, `mail.sender.email`, `llm.api.model`. `release/config.properties` không có khoá nào.
- Code: `SmtpResetMailer.java` lấy `CHAT_SMTP_USER`/`mail.sender.email` và `CHAT_SMTP_HOST`/`mail.smtp.host`, thiếu thì ném `SMTP is not configured`; `GeminiProvider.java:35-36` thiếu model thì LLM không khả dụng.
- Ảnh hưởng: từ `release/`, nếu chỉ đặt `CHAT_SMTP_PASSWORD` và `CHAT_LLM_KEY` thì reset mật khẩu và AI vẫn lỗi. Dùng `scripts/configure-live-services.ps1` thì không sao vì script lưu đủ host/user/model. `README-RUN.md` không nhắc gì tới hai tính năng này.
- Sửa: thêm các khoá không bí mật vào `release/config.properties`, hoặc một đoạn trong `README-RUN.md`.

### C8. `db.host`, `db.port`, `db.name` có trong config nhưng code không đọc
- `release/config.properties:28-30`, `config.properties:35-37`; `AppConfig.java:62-66` chỉ đọc `db.url`, `db.user`, `db.password`.
- Header `release/config.properties` bảo sửa file này là chạy được; sửa `db.host` thì không có tác dụng. `README-RUN.md:18-19` đã chỉ đúng `db.url`.
- Sửa: xoá ba khoá (nhớ cập nhật số dòng 31-33 ghi trong `package-code-bundle.ps1`).

### C9. Tài liệu V2 cũ (chỉ trong repo, không vào ZIP)
- `docs/v2/admin-m1.md:17`: `script/migrations/001_account_auth_version.sql` không tồn tại; thực tế là `script/v2-migrations/001_auth_version.sql`.
- `docs/v2/release-database.md:3`: "Bộ hiện tại gồm 001, 002, 003"; thực tế 001–007.

## Ghi chú (thiếu thông tin, chưa tính là conflict)
- `README-RUN.md` không ghi tài khoản demo. Mật khẩu `DemoV1!2026` chỉ có trong comment `02_dummy_data_postgres.sql:2`.
- Lệnh mặc định ở `README-RUN.md:10` không có `-Demo`, nên không có tài khoản ADMIN nào để dùng `run-admin.bat`.

## Đã kiểm, không thấy lỗi
- `SHA256SUMS.txt`: 398 dòng, hash khớp, không thiếu file. (Thư mục bundle đang giải nén có thêm 334 file `src/target/` ngoài manifest, là output build sau khi giải nén; script đóng gói xoá `target` trước khi nén.)
- `bundle/src/**` và `bundle/script/**` trùng nội dung với repo (bỏ qua CR); `bundle/release` các file chạy và config trùng `release/` trong repo.
- Không còn merge conflict marker trong file tracked.
- Manifest 3 JAR: main class đúng (`ServerMain`, `UserLauncher`, `AdminLauncher`); tên JAR khớp `run-*.bat`, `run-server.ps1`, `package-release.ps1`, `pom.xml`.
- Cert `release/certs` và `src/certs`: mở được bằng mật khẩu trong config, truststore cùng fingerprint với keystore, SAN `localhost`/`127.0.0.1`, hạn tới 03/2029.
- Port 8814, host, tên DB mặc định khớp giữa config, `AppConfig`, Compose, `scripts/run-server.bat`.
- Số dòng `db.url`/`db.user`/`db.password` trong `README-RUN.md` đúng.
- Action/event client gửi đều có handler server (kể cả `GROUPS.*`/`ADMIN.GROUPS.*` đăng ký qua prefix).
- Field và giá trị sort/filter của màn Admin khớp `AdminHandlers`/`AdminDao`; mã lỗi client dựa vào (`DEPENDENCY_UNAVAILABLE`, `RATE_LIMITED`) khớp. Không soát từng field của mọi pane User.
- 01 → 02 → 001–007 chạy được trên PG16 rỗng; seed không vi phạm constraint; `v2-schema-check.sql` chạy riêng thì qua.
- Hash BCrypt trong seed khớp `DemoV1!2026`.
- Tin mã hoá giả trong seed không làm client lỗi (`GroupChatCrypto.open` trả `null` khi thiếu `senderDeviceId`), và `docs/v2/release-database.md` đã nói rõ đây là dữ liệu minh hoạ.
- Chưa làm: chạy UI, build lại JAR để so byte với source, `mvn verify`.
