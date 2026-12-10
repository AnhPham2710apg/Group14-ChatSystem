# T11 — Gửi tin và lịch sử mã hóa (#197)

Worktree `C:/Users/Minh/Desktop/chatServer-t10`, nhánh `feature/v2-e2ee-encrypted-send`. HEAD `9574e86f9672854ca7835df76ce8030d1bf5029b` (`feat(e2ee): gửi và đọc lịch sử tin nhắn nhóm mã hóa`, Refs #197 #128). Tạo nhánh từ T10 `353a87a`, tích hợp #209 `97b4238` qua commit `5340b71` sạch. Bản WIP `bd3156c` đã được gộp vào commit triển khai local. Giữ nguyên `results/T10.md`.

## Đã làm

- `MessageHandlers.java` nhận đúng một payload tin thường hoặc mã hóa, kiểm Base64 chuẩn có padding, phiên bản khung và độ dài. SEND, LIST, AROUND và MESSAGE.CREATED dùng cùng bộ dựng JSON.
- `SendMessageService.java`, `GroupEpochDao.java` và `MessageDao.java` kiểm thiết bị thuộc epoch ACTIVE, tăng quota rồi lưu trong cùng giao dịch. Xử lý gửi lại đồng thời ở trường hợp còn quota và trường hợp chạm quota tại lượt gửi đầu.
- `EncryptedContent.java` và `ChatClient.java` bổ sung DTO bản mã và API `sendEncrypted`. DTO giữ `senderDeviceId = null` ở bản ghi mã hóa cũ.
- `E2eeSendCheck.java` bổ sung check TLS + PostgreSQL 16 với `GroupMessageCipher` và `KeyClient`. Tái sử dụng fixture từ `E2eeDeviceCheck.java`. `GroupSendCheck.java` cập nhật kỳ vọng lỗi plaintext vào nhóm mã hóa thành `CONFLICT`. Đã nối runner `scripts/verify-jdbc.ps1` và `.github/workflows/ci.yml`.
- `docs/v2/architecture-and-protocol.md` cập nhật payload, mã lỗi, DTO và xử lý gửi lại.

## Kiểm chứng

Tất cả lệnh trong bảng exit 0. Maven dùng Docker `maven:3.9-eclipse-temurin-21`. JDBC dùng JDK 21.0.13+9 và PostgreSQL 16.16. Lượt JavaFX dùng bộ JAR 21.0.2 tại `%LOCALAPPDATA%/Temp/claude/s/303546429817/scratchpad/fx` cho cả module path và native path.

| Lệnh | Kết quả |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean verify` | `BUILD SUCCESS`, biên dịch 140 file Java. Maven báo `No tests to run` vì integration check chạy qua runner riêng. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeSend` | `PASS E2eeSend (41 checks, TLS + PostgreSQL 16)`. Bao gồm giải mã event, LIST/AROUND, DB chỉ có bản mã, các lỗi payload/epoch/thiết bị, 40 lượt gửi qua hai socket, retry tranh quota, search và LLM. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E2eeDevice` | `PASS E2eeDevice (56 checks, TLS + PostgreSQL 16)` và SQL xác nhận bản cài migration 001–007, chạy lại 007. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check E03Epoch` | `PASS E03 group epoch lifecycle: 33 checks`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check G06` | `PASS E03 group epoch lifecycle: 33 checks`, `PASS G06NetworkCheck: 29 regular-group checks via TLS`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check GroupSend` | `PASS DirectChatCheck: 39`, `PASS GroupSendCheck: 29`, `PASS M2NetworkCheck: 52 checks`. |
| `scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check DirectChat -WithUi -JavaFxModules <fx> -JavaFxNative <fx>` | `PASS DirectChatCheck: 39`, `PASS AccountUiCheck: 54 checks`, `PASS DirectChatUiCheck: 73` qua hai cửa sổ UserApp. |
| `java scripts/checks/ArchitectureCheck.java target/classes --self-test` | `PASS ArchitectureCheck: 5698 project dependency edges`. Cả hai nhóm fixture kiến trúc pass. |
| `python scripts/checks/check-secret-boundaries.py` và `git diff 5340b71 HEAD --check` | `PASS tracked secret boundary: 868 files; no matched values printed`, Git exit 0. |

Lượt E2eeSend đầu exit 1 do test dồn 20 request/socket vào giới hạn 16 request đang xử lý. Đổi thành 20 vòng, mỗi vòng gửi qua hai socket trước khi đợi kết quả. Hai ca retry tranh quota dùng khóa hàng PostgreSQL để buộc hai lượt gửi cùng chờ, rồi kiểm tra cả ID tin và bộ đếm. Lượt Maven đầu exit 1 vì gắn `target` trên tmpfs. Chạy lại trong thư mục build tạm của container và giữ bằng chứng local.

Log stdout/stderr và ảnh chụp lưu dưới `(git rev-parse --absolute-git-dir)/t11-planning`. Ảnh ở thư mục con `ui/` và có bản xem nhanh trong `target/`: [tìm tin cũ qua AROUND](../target/t8-search-around.png), [lịch sử sau CLEAR](../target/t8-history-after-clear.png), [cửa sổ A](../target/direct-chat-user-a.png), [cửa sổ B](../target/direct-chat-user-b.png). Đã mở hai ảnh AROUND và CLEAR để đối chiếu với kết quả check.

## Giới hạn

- Luồng E2EE đã kiểm qua client và TLS thật. UI E2EE thuộc #198. GitHub Actions chưa chạy trên remote.

## Giải thích cho vấn đáp

1. **Vì sao không gọi `requireSendEpoch`?** Gửi tin đã giữ `chat_groups FOR SHARE`. Hàm đó lấy `FOR UPDATE`; hai lượt gửi có thể cùng giữ khóa chia sẻ rồi chờ nhau nâng khóa. `canSend` đọc trạng thái epoch trong khi khóa nhóm hiện tại ngăn các giao dịch thu hồi hoặc công bố epoch.
2. **Vì sao gửi lại không tăng bộ đếm?** Server tìm theo `(sender_id, client_message_id)` trước khi tăng. Nếu hai giao dịch cùng qua bước đọc, thao tác insert duy nhất chọn một giao dịch thắng. Giao dịch còn lại rollback khoản tăng và đọc lại tin đã commit. Khi lượt thắng dùng hết quota, lượt còn lại kiểm tra tin đã commit sau khi `UPDATE` trả 0.
3. **Vì sao server không kiểm được AAD?** AES-GCM xác thực AAD bằng cùng khóa nhóm dùng để giải mã. Server biết metadata công khai và định dạng khung. Client nắm khóa nhóm và kiểm được tag bằng metadata đó.
