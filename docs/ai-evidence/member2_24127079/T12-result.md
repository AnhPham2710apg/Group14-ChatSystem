# T12 — Kiểm gửi lại, offline và restart (#201)

Nhánh `feature/v2-retry-offline-check`. HEAD khi kiểm chứng là `9574e86f9672854ca7835df76ce8030d1bf5029b` cộng với diff T12. Mã Java đã chạy có Git blob `606bebd0bcf1a81daa7f62c7f11fdbf847be15a2`.

- `scripts/checks/RetryOfflineCheck.java` chạy dispatcher production trong một Server JVM, còn A/B/C chạy các User JVM riêng qua TLS và PostgreSQL 16. Driver nhận lệnh JSON qua stdin/stdout và gọi `AccountClient`, `ChatClient`, `GroupClient`, `KeyClient`.
- `scripts/verify-jdbc.ps1` thêm `-Check RetryOffline`, dùng lớp ứng dụng đã build bằng Maven. `.github/workflows/ci.yml` chạy check trong job PostgreSQL 16.
- `results/T12.md` lưu kết quả. Không có thay đổi trong mã ứng dụng, migration hoặc báo cáo T10/T11.

## Output PostgreSQL 16.16 và JDK 21.0.13+9

```text
PASS 1 DIRECT: same message=5, rows=1, B MESSAGE.CREATED=1
T12 sender in flight: pid=32524 clientMessageId=98b2f238-fd9d-4625-9fd8-cf8e1005b40c
PASS 2 sender JVM: restarted pid=37276, message=6, rows=1
PASS 3 offline B: unread=3 then 0, history=[7, 8, 9], delivered=9, read=9
PASS 4 server restart: pids=39028->42508, EOF=58ms, history=[5, 6, 7, 8, 9], retry=5, fresh=10
PASS 5a regular group: message=11, rows=1, B and C MESSAGE.CREATED=1 each
PASS 5b encrypted group: message=12, rows=1, content=NULL, messages_sent=0->1
PASS 5c offline removal: old ciphertext retry NOT_FOUND, rows=0, messages_sent unchanged
PASS 6 CLEAR with SEND queued: retry=5, prior latest=10, B sees only fresh=13
PASS RetryOffline: 6 scenarios (separate Server/User JVMs, TLS + PostgreSQL 16)
PASS fresh PostgreSQL 16 JDBC verification
server stopped
```

Ở ca 2, PostgreSQL xác nhận SEND đang đợi khóa hàng trước khi A bị kill. Parent giữ `clientMessageId` và gửi lại qua JVM A mới. Ở ca 6, PostgreSQL xác nhận cả CLEAR và SEND đang đợi cùng khóa. B nhận mốc CLEAR là `10`, chỉ thấy tin mới `13` và không nhận event cho retry `5`.

## Build và hồi quy

| Lệnh | Output |
| --- | --- |
| `mvn --batch-mode --no-transfer-progress clean verify` | `BUILD SUCCESS`, biên dịch 140 file, `No tests to run`. JDBC chạy qua runner riêng. |
| `mvn --batch-mode --no-transfer-progress dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency` | `BUILD SUCCESS`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeSend` | `PASS E2eeSend (41 checks, TLS + PostgreSQL 16)`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeDevice` | `PASS E2eeDevice (56 checks, TLS + PostgreSQL 16)`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check GroupSend` | `PASS DirectChatCheck: 39`, `PASS GroupSendCheck: 29`, `PASS M2NetworkCheck: 52 checks`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check DirectChat` | `PASS DirectChatCheck: 39`. |

Maven chạy trong Docker `maven:3.9-eclipse-temurin-21`. YAML và cú pháp Bash của bước CI được kiểm tại máy. Log cục bộ ở `target/t12-*.log`.

## Lượt chạy lỗi và cleanup

- Ở 5c, kỳ vọng ban đầu `FORBIDDEN`, thực tế `NOT_FOUND`. Sau khi B rời nhóm, `MessageDao.findTarget` loại participant có mốc rời nên từ chối SEND ngay khi tìm hội thoại. Sửa kỳ vọng của check thành `NOT_FOUND` và giữ kiểm tra 0 row, quota giữ nguyên. Đây là hành vi production hiện tại.
- PowerShell 5.1 báo lỗi khi chuyển hướng `psql NOTICE` từ stderr. Chạy lại với `Tee-Object` chỉ ghi stdout. Lượt compile sau đó phát hiện `verifyFingerprint` nhận `byte[]`; driver được sửa để truyền đúng kiểu.
- Đường chạy lỗi ở 5c và lượt đạt đều được kiểm sau khi thoát. Không còn JVM `RetryOfflineCheck`, `postmaster.pid` hay file mật khẩu tạm trong cluster tương ứng.

## Giới hạn

- Check chạy từ source, dùng `target/classes` và `target/dependency`. Kiểm lại với bản đóng gói sau #204. GitHub Actions chưa chạy trên remote.
- Mỗi lần kết nối lại đều đăng nhập chủ động. Ứng dụng chưa có auto-reconnect. `pending` chỉ nằm trong RAM. Ca kill dùng payload test giữ ở parent, nên không chứng minh ứng dụng khôi phục pending sau khi JVM chết.

## Giải thích cho vấn đáp

1. **Vì sao gửi lại không nhân bản?** Server tìm tin theo `(sender_id, client_message_id)` và trả bản đã lưu. Unique index bảo vệ cả khi hai request chạy đồng thời. Server chỉ phát `MESSAGE.CREATED` khi INSERT tạo tin mới.
2. **Vì sao gửi lại bản mã không tăng bộ đếm?** Server kiểm tra tin đã lưu trước khi tăng `messages_sent`. Tăng bộ đếm và INSERT cùng transaction, nên khi hai request tranh cùng một ID, giao dịch thua rollback khoản tăng. Ca 5b dùng cùng một bản mã và thấy `messages_sent` chỉ tăng từ `0` lên `1`.
3. **Ca restart chứng minh gì?** Cả hai User JVM phát hiện mất kết nối trong giới hạn 10 giây. Sau khi đăng nhập lại vào Server JVM mới dùng cùng PostgreSQL, hai bên đọc lại đủ lịch sử, retry giữ ID cũ và tin mới vẫn được gửi, nhận.
