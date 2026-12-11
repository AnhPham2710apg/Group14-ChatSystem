# T19: Đóng thử bundle code V2 (#206) trên `7ff0064`

> Spec tự đủ cho worker. Worker trong worktree mới không thấy file chưa commit.

## Bối cảnh
- Repo: Chat System Nhóm 14, Java 21, JavaFX 21/FXML, Maven, TCP/TLS, PostgreSQL 16.
- Issue GitHub: #206 (CODE-19). PR tích hợp cuối là #222 (head `7ff0064`, chưa merge vào `dev`).
- Worktree: `C:/Users/Minh/Desktop/chatServer-t9`, đang detached ở `7ff0064`. Tạo nhánh `feature/v2-code-bundle-206` từ `7ff0064` (`git switch -c feature/v2-code-bundle-206 7ff0064`). Không push.
- Môi trường: `JAVA_HOME=C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9`, Maven là `mvn` trên PATH.
- Đề (phiên bản 2) yêu cầu file nén nộp bài có:
  - `src/`: mã nguồn chạy được của 2 phân hệ.
  - `release/`: ít nhất 2 jar (quản lý, người dùng) và 1 file cấu hình kết nối DB; chỉ sửa file này là chạy được jar.
  - `script/`: script tạo cơ sở dữ liệu.
  - `git/` và báo cáo do người khác làm, **không** thuộc task này.

## Mục tiêu
Tạo một lệnh lặp lại được để đóng bundle code (`src/`, `release/`, `script/`, `README-RUN.md`, `SHA256SUMS.txt`) thành một ZIP. Chạy thử trên `7ff0064` để khi #222 merge chỉ cần chạy lại cùng lệnh rồi so hash.

## Skill nên dùng
- Luôn bật: `caveman` (chat ngắn; code, commit, `results/` viết đầy đủ) và `ponytail` (ít code nhất mà vẫn đúng; không cắt validate, xử lý lỗi, bảo mật).

## Được sửa / tạo
- `scripts/package-code-bundle.ps1` (mới). Dùng lại `scripts/package-release.ps1` để build `release/`, không viết lại logic build JAR.
- `scripts/checks/` chỉ khi cần một check nhỏ cho script mới.
- `results/T19.md`.

## Không được đụng
- `src/main/`, `script/` (SQL), `scripts/package-release.ps1`, `.github/`, `docs/ai-logs/`, `docs/ai-evidence/`.

## Yêu cầu bundle
1. Tham số: `-OutDir` (mặc định `C:/Users/Minh/Desktop/chatServer-bundle`), `-SkipBuild`.
   - `OutDir` phải nằm ngoài repo, vì `mvn clean` xóa `target/`.
   - Từ chối khi `OutDir` đã tồn tại và không rỗng. Không xóa dữ liệu có sẵn.
2. `src/`: lấy từ `git archive HEAD`, gồm `pom.xml`, `src/`, `scripts/`, `script/`, `README.md` và các file build cần thiết khác để `mvn clean verify` chạy được sau khi giải nén. Không lấy `docs/ai-evidence/`.
   - Ghi commit SHA vào `README-RUN.md`. Nếu cây làm việc bẩn ở các path trên thì dừng với lỗi.
3. `release/`: output của `package-release.ps1`, gồm 3 JAR role, `lib/`, `config.properties` mẫu và launcher.
   - Không chứa private key thật, keystore cá nhân, `.env`, mật khẩu SMTP/Gemini, hay file secret store của server.
   - Nếu package-release sinh cert dev thì ghi rõ trong `README-RUN.md` đó là cert dev, tạo bằng script nào.
4. `script/`: copy `script/` (gồm `01_create_database_postgres.sql`, `02_dummy_data_postgres.sql`, `v2-migrations/001–007`), `scripts/psql-native.ps1`, `scripts/v2-db.ps1` và helper mà `v2-db.ps1` gọi tới.
5. `README-RUN.md` ngắn: tạo DB bằng file nào theo thứ tự nào, sửa `release/config.properties` ở dòng nào, lệnh chạy Server/User/Admin.
6. `SHA256SUMS.txt`: hash mọi file trong bundle (đường dẫn tương đối, dấu `/`). Sau đó nén thành `ChatSystem-V2-code-<sha7>.zip` và in SHA-256 của ZIP ra màn hình.

## Tiêu chí xong
- [ ] `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/package-code-bundle.ps1 -OutDir C:/Users/Minh/Desktop/chatServer-bundle-7ff0064` trả exit 0, tạo ZIP.
- [ ] Giải nén ZIP vào thư mục tạm mới, kiểm lại `SHA256SUMS.txt`: 0 file sai, 0 file thiếu, 0 file thừa.
- [ ] `mvn --batch-mode --no-transfer-progress clean verify` chạy trong `src/` đã giải nén: thành công.
- [ ] `release/` đã giải nén có `ChatServer.jar`, `ChatUser.jar`, `ChatAdmin.jar`, `config.properties`.
- [ ] Quét bundle không thấy secret: tên file `*.p12 *.jks *.pfx *.key *.pem .env*`, chuỗi giống API key hoặc mật khẩu thật. Ghi lệnh quét và output. Cert dev được phép nếu ghi rõ là dev.
- [ ] Chạy lại script với `OutDir` đã có dữ liệu: script dừng với lỗi, không xóa gì.
- [ ] Commit trên nhánh `feature/v2-code-bundle-206` (không push).

## Cách kiểm tra
Các lệnh ở mục Tiêu chí xong. Exit code khác 0 = task thất bại. Ghi output thật, không tóm tắt thay output.

## Bàn giao
Ghi `results/T19.md`, gồm:
- Đã làm gì, file đổi, output các lệnh kiểm tra.
- SHA-256 của ZIP, kích thước, cây thư mục cấp 2 của bundle.
- Vấn đề còn lại.
- Mục "Giải thích cho vấn đáp": giải thích từng khối của script để Minh đọc hiểu.

Commit `results/T19.md`, rồi gửi `worker_done`.

## Phản hồi review lần 1 (đã có commit `e52adc9` trên `feature/v2-code-bundle-206`)
Nhánh đã có script, checker, results. Chỉ sửa một điểm:
- `SHA256SUMS.txt` đang ghi CRLF (`WriteAllLines` trên Windows), nên `sha256sum -c SHA256SUMS.txt` trên Git Bash/Linux báo FAILED cho mọi dòng. Ghi bằng LF, ví dụ `[IO.File]::WriteAllText($path, ($manifest -join "`n") + "`n")`.
- Thêm một assertion trong `scripts/checks/CodeBundleCheck.py`: file không chứa `\r`.
- Đóng lại bundle vào OutDir mới `C:/Users/Minh/Desktop/chatServer-bundle-7ff0064-r2`. Giải nén, chạy `sha256sum -c SHA256SUMS.txt` trong Git Bash. Maven 3.9.9 đã có ở `C:/Users/Minh/AppData/Local/Temp/t19-maven-3333425cf75d42cbafa348d1de3123da/apache-maven-3.9.9/bin`, không tải lại.
- Cập nhật `results/T19.md` (hash ZIP mới, output thật), commit trên cùng nhánh, gửi `worker_done`. Không push.
