# T12: Kiểm gửi lại, offline, kết nối lại bằng nhiều User JVM riêng (#201 CODE-14)

> Spec tự đủ. 08/12/2026 (UTC+7). Đã qua khóa tính năng 16:00: đây là việc **kiểm chứng**. Gặp lỗi chặn (mất tin, nhân bản tin, lộ plaintext, deadlock) thì sửa tối thiểu ở chỗ gốc. Không thêm tính năng mới (không thêm auto-reconnect, không lưu pending xuống đĩa).

## Bối cảnh
- Repo: Java 21, Maven, socket TLS + JSON, PostgreSQL 16.
- Worktree `C:/Users/Minh/Desktop/chatServer-t10`. Tạo nhánh mới từ T11 `9574e86` (PR #218, đã có search/CLEAR #209 và E2EE #217):
  `git switch -c feature/v2-retry-offline-check 9574e86`
  Giữ nguyên `results/T10.md` và `results/T11.md`. Ghi kết quả vào `results/T12.md`.
- Có sẵn để dùng lại:
  - `scripts/checks/TlsFaultRelay.java`: relay TLS có các chế độ `CLOSE_BEFORE_REQUEST`, `CLOSE_AFTER_RESPONSE`, `HOLD_RESPONSE`.
  - `M2NetworkCheck`, `DirectChatCheck`, `GroupSendCheck`, `E2eeSendCheck`, `E2eeDeviceCheck`: fixture login/TLS/PG16.
  - Client thật `AccountClient`/`ChatClient`/`KeyClient`.
- Hiện trạng app (không đổi):
  - Client không tự kết nối lại. UI có nút "Thử gửi lại", giữ `pending` trong bộ nhớ.
  - Server chống trùng theo `(sender_id, client_message_id)`.
- **Không push, không mở PR, không merge.**

## Việc cần làm
Thêm check `scripts/checks/RetryOfflineCheck.java` (`-Check RetryOffline`, thêm vào `verify-jdbc.ps1` và CI).

**Server và client:**
- Server production thật (dispatcher, TLS, PostgreSQL 16) chạy trong **một JVM riêng**.
- Mỗi user là **một JVM con riêng**, khởi bằng `ProcessBuilder` với cùng classpath. JVM con là driver nhỏ dùng `AccountClient`/`ChatClient`, nhận lệnh qua stdin/stdout (dòng JSON).
- Không mock server, không double.

**Ca tối thiểu:**
1. **Mất phản hồi SEND (DIRECT):**
   - A gửi qua relay `CLOSE_AFTER_RESPONSE` hoặc `HOLD_RESPONSE` rồi đóng, nên A không nhận response.
   - A đăng nhập lại (kết nối mới, cùng JVM) và gửi lại cùng `clientMessageId` và nội dung.
   - Kỳ vọng: DB chỉ có 1 tin; response lần 2 trả đúng tin đó; B nhận `MESSAGE.CREATED` đúng 1 lần.
2. **JVM người gửi chết giữa chừng:**
   - Kill JVM A ngay sau khi gửi request, trước khi nhận response.
   - Khởi JVM A mới, gửi lại cùng `clientMessageId` (driver giữ id ở stdout của test).
   - Kỳ vọng: 1 tin.
3. **Người nhận offline:**
   - B đóng JVM. A gửi 3 tin. B mở JVM mới và đăng nhập.
   - Kỳ vọng:
     - `CONVERSATIONS.LIST` có unread đúng.
     - `MESSAGES.LIST` đủ 3 tin, đúng thứ tự.
     - ACK delivered/read làm A thấy trạng thái cập nhật (theo action ACK hiện có).
4. **Server khởi động lại:**
   - Dừng JVM server khi A và B đang kết nối; client nhận lỗi hoặc đóng kết nối, không treo quá timeout.
   - Khởi server mới cùng DB. A và B đăng nhập lại.
   - Kỳ vọng: lịch sử đủ; gửi lại tin đã commit trước restart không nhân bản; gửi tin mới được.
5. **Nhóm thường và nhóm mã hóa:**
   - Lặp ca 1 với nhóm thường (3 JVM).
   - Lặp ca 1 với nhóm mã hóa: dùng `KeyClient` dựng epoch, gửi lại đúng bản mã cũ. Kỳ vọng: 1 tin; `messages_sent` chỉ tăng 1.
   - Thành viên bị loại khi đang offline, sau đó gửi lại tin cũ chưa commit: bị từ chối, không lưu.
6. **Sau CLEAR:** B xóa lịch sử (`MESSAGES.CLEAR`) khi A đang gửi lại tin đã commit trước mốc. Kỳ vọng: B không thấy lại tin đã xóa.

**Ghi rõ trong `results/T12.md`:**
- Chạy từ **source** (`target/classes` + `target/dependency`), chưa phải bản đóng gói. Bản packaged kiểm lại sau #204.
- Ca nào phát hiện lỗi: ghi expected/actual, nguyên nhân, cách sửa.

## Được sửa
`scripts/checks/RetryOfflineCheck.java` (và driver con trong cùng file hoặc file check riêng), `scripts/verify-jdbc.ps1`, `.github/workflows/ci.yml`. Chỉ khi có lỗi chặn được chứng minh: file server/client liên quan, diff nhỏ nhất, commit riêng `fix(...)`.

## Không được đụng
`LiveDirectPane.java`, `LiveGroupPane.java`, `LlmComposer.java`, `UserWorkspace.java`, `user/crypto/**`, migration, `docs/ai-logs/`, `docs/ai-evidence/`, secret.

## Tiêu chí xong
- [ ] `mvn --batch-mode --no-transfer-progress clean verify` thành công.
- [ ] `-Check RetryOffline` PASS.
- [ ] Không làm hỏng check cũ: `-Check E2eeSend`, `-Check E2eeDevice`, `-Check GroupSend`, `-Check DirectChat` PASS.
- [ ] Không còn JVM con hoặc PostgreSQL treo sau khi check xong, kể cả khi fail (dọn trong `finally`).

## Cách kiểm tra
- Build: Docker `maven:3.9-eclipse-temurin-21` (Git Bash cần `MSYS_NO_PATHCONV=1`), rồi `dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency`.
- Môi trường:
  - PostgreSQL 16: `C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin`.
  - JDK 21: `C:\Users\Minh\AppData\Local\Temp\chatserver-test-jdk21\jdk-21.0.13+9`.
- Lệnh: `scripts/verify-jdbc.ps1 -PostgresBin <pg> -Check <tên>`.

## Bàn giao
- Commit `test(chat): ...` (Refs #201). Không Co-Authored-By hay "Generated with".
- `results/T12.md` gồm:
  - head SHA, file đổi;
  - output thật của từng ca;
  - giới hạn: source vs packaged, không auto-reconnect, pending chỉ trong bộ nhớ;
  - mục **"Giải thích cho vấn đáp"**: vì sao gửi lại không nhân bản, vì sao bản mã gửi lại không tăng bộ đếm, ca server restart chứng minh gì.
- Caveman, ponytail. Không bịa kết quả.
