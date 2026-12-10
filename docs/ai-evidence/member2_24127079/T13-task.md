# T13: Chuẩn bị đóng gói role JAR và launcher/config (#204 CODE-17, bản thử)

> Spec tự đủ. 08/12/2026 (UTC+7), hạn #204 là 19:00. Đây là **bản chuẩn bị**: #204 còn chờ #194 (secret Server, Anh) và #202 (tích hợp code, Anh), nên chưa chốt RC. Mục tiêu: tìm sớm lỗi đóng gói để sửa trước 19:00.

## Bối cảnh
- Worktree `C:/Users/Minh/Desktop/chatServer-t9`. Tạo nhánh mới từ nhánh tích hợp mới nhất của Anh:
  `git fetch origin && git switch -c feature/v2-rc-package-prep origin/integration/v2-rc-followup-20261208`
  Kiểm `git log -1` ra `85333a1`; head mới hơn thì ghi lại SHA.
- File có sẵn:
  - `scripts/package-release.ps1` (R01, đã sửa containment ở #163/#187);
  - `release/config.properties`, `release/run-server.bat`, `release/run-server.ps1`, `release/run-user.bat`, `release/run-admin.bat`, `release/server-secret-store.ps1`;
  - CI có bước `jdeps` cho `target/release/Chat${role}-${classifier}.jar`.
- **Không push, không mở PR, không merge.**

## Việc cần làm
1. Build rồi chạy `scripts/package-release.ps1` (đọc script để biết tham số). Liệt kê nội dung gói:
   - 3 JAR Server/User/Admin;
   - `lib/`, native JavaFX nếu có;
   - `certs/`, `config.properties` mẫu, launcher.
2. Smoke từng role từ **gói đã đóng** (không chạy từ source):
   - Server khởi với PostgreSQL 16 tạm và config mẫu, mở cổng TLS.
   - User và Admin JAR mở được tới màn đăng nhập. Dùng JavaFX Windows ở đường dẫn dưới; chạy headless/Monocle nếu script hỗ trợ, không thì ghi lý do.
   - Một lượt đăng nhập TLS từ client đóng gói tới server đóng gói: dùng check sẵn có (`ReleaseM2Check`, `verify-release-preflight.ps1` hoặc tương đương; đọc script để chọn đúng).
3. Kiểm an toàn:
   - Launcher User/Admin không đọc, không nhận và không chứa secret của Server (DB password, provider key, keystore password).
   - Gói không chứa `.env`, key thật, keystore server có mật khẩu thật.
   - Chạy `python scripts/checks/check-secret-boundaries.py` nếu có.
4. Đối chiếu finding R01 (PR #163 và review của Anh): bản tích hợp đã có fix nào, còn thiếu gì. Ghi bảng trong `results/T13.md`.
5. Lỗi đóng gói nhỏ và rõ ràng (đường dẫn, thiếu file, launcher sai) thì sửa trong `scripts/package-release.ps1` hoặc `release/*`, commit riêng. Lỗi cần đổi code app thì chỉ ghi lại.

## Được sửa
`scripts/package-release.ps1`, `release/**`, script kiểm release trong `scripts/` (chỉ khi cần cho smoke).

## Không được đụng
`src/**`, migration, `.github/`, `docs/ai-logs/`, `docs/ai-evidence/`, secret thật.

## Tiêu chí xong
- [ ] `mvn --batch-mode --no-transfer-progress clean verify` thành công.
- [ ] Gói đủ 3 role.
- [ ] Smoke server, user, admin từ gói: PASS hoặc lý do cụ thể.
- [ ] Không có secret Server trong launcher hay gói client.
- [ ] Bảng finding R01.

## Cách kiểm tra
- Docker `maven:3.9-eclipse-temurin-21` (`MSYS_NO_PATHCONV=1` với Git Bash).
- Môi trường:
  - PostgreSQL 16: `C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin`.
  - JDK 21: `C:\Users\Minh\AppData\Local\Temp\chatserver-test-jdk21\jdk-21.0.13+9`.
  - JavaFX Windows JAR: `C:\Users\Minh\AppData\Local\Temp\claude\s\303546429817\scratchpad\fx`.
- Đóng gói vào `target/` trong repo (script chặn đường ra ngoài repo).

## Bàn giao
- Commit (nếu có sửa) `fix(release): ...` (Refs #204 #132). Không Co-Authored-By hay "Generated with".
- `results/T13.md` gồm:
  - SHA base và head;
  - cây thư mục gói, kích thước, SHA-256 từng JAR;
  - lệnh đã chạy và output thật;
  - bảng finding R01;
  - những gì còn chờ #194/#202;
  - mục **"Giải thích cho vấn đáp"**: vì sao launcher client không được chứa secret server, gói gồm những gì và chạy thế nào.
- Caveman, ponytail. Không bịa kết quả.
