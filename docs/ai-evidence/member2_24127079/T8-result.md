# T8 — CODE-04 #191 và CODE-05 #192

- Worktree `C:/Users/Minh/Desktop/chatServer-t8`, nhánh `feature/v2-code04-05-search-clear`.
- Base `1f0b14f`, head `97b4238258b2c6b2740ab59db15db998662afbb6`.
- Commit `7faec2ae60ecc61df7e58033545955647563470e` sửa search. Commit `97b4238258b2c6b2740ab59db15db998662afbb6` sửa CLEAR.
- Hai commit ở local để điều phối review.

## File đổi

- `src/main/java/com/group14/user/LiveDirectPane.java`
- `src/main/java/com/group14/user/services/ChatClient.java`
- `src/main/java/com/group14/server/network/MessageHandlers.java`
- `src/main/java/com/group14/server/services/chat/MessageHistoryService.java`
- `src/main/java/com/group14/server/dao/MessageDao.java`
- `docs/v2/architecture-and-protocol.md`
- `scripts/checks/DirectChatCheck.java`, `DirectChatUiCheck.java`, `GroupSendCheck.java`

## Kiểm chứng

| Lệnh | Kết quả |
|---|---|
| `mvn --batch-mode --no-transfer-progress clean verify` trong `maven:3.9-eclipse-temurin-21` | `BUILD SUCCESS`, biên dịch 127 file Java. Surefire báo `No tests to run`; các check tích hợp chạy riêng bên dưới. |
| `mvn --batch-mode --no-transfer-progress dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency` | `BUILD SUCCESS`. |
| `docker run ... postgres:16` và `psql -X -q -v ON_ERROR_STOP=1 -U postgres -d chat_t8` cho schema gốc, seed và toàn bộ migration, theo thứ tự CI | PASS. `SHOW server_version` trả về `16.16 (Debian 16.16-1.pgdg13+1)`. |
| `javac --release 21 -encoding UTF-8` và `java -cp "target/t8-backend;target/classes;lib/*;target/dependency/*" DirectChatCheck` | `PASS DirectChatCheck: 39` qua AUTH/TLS với PostgreSQL 16 Docker. |
| `java -cp "target/t8-backend;target/classes;lib/*;target/dependency/*" GroupSendCheck` | `PASS GroupSendCheck: 29` qua AUTH/TLS với PostgreSQL 16 Docker. |
| `java --module-path $fx --add-modules javafx.controls,javafx.fxml -cp "target/t8-check;target/classes;lib/*;target/dependency/*" DirectChatUiCheck` | `PASS DirectChatUiCheck: 73` trên Windows JavaFX với PostgreSQL 16 Docker. |
| `powershell -NoProfile -File scripts/verify-jdbc.ps1 -PostgresBin $pg -Check DirectChat` | PostgreSQL 16.16 native. `PASS JdbcFoundationCheck: 23 checks`, `PASS DirectChatCheck: 39`, `PASS fresh PostgreSQL 16 JDBC verification`. |
| `powershell -NoProfile -File scripts/verify-jdbc.ps1 -PostgresBin $pg -Check DirectChat -WithUi -JavaFxModules $fx -JavaFxNative $fx` | `JdbcFoundationCheck: 23`, `DirectChatCheck: 39`, `AccountUiCheck: 54`, `DirectChatUiCheck: 73` đều PASS. Runner báo `PASS fresh PostgreSQL 16 JDBC verification`. Evidence `target/jdbc-check-408d4e20e33d46e7b153375d1e9c24f6`. |
| Mutation CLEAR | Bản sao `LiveDirectPane.java` trong `target/t8-mutation` gọi `client.clear(id,rows.lastKey())`. Nạp lớp này trước `target/classes`, chạy lại `DirectChatUiCheck` trên DB sạch. Exit 1 với `AssertionError: CLEAR from old AROUND also removes newer messages`. Bản build đúng tiếp đó exit 0 với 73 checks. |
| `git diff --check 1f0b14f..HEAD` và `git diff --exit-code HEAD` | Exit 0. `results/T8.md` là báo cáo local untracked. |

`$pg` trỏ đến `pgsql/bin` từ ZIP PostgreSQL 16.16 Windows, giải nén trong `%TEMP%/chatserver-t8-edb-16.16`. Đã đối chiếu SHA-256 trước khi giải nén. `$fx` trỏ đến bộ JAR JavaFX 21.0.2 Windows lấy từ Maven cache. [Checksum của EDB](https://get.enterprisedb.com/postgresql/postgresql-16.16-3-windows-x64-binaries.zip.sha256)

Ca #191 chạy thật gồm hội thoại có sẵn nhưng bị bộ lọc loại và chữ ẩn, hội thoại ngoài 50 mục đầu, bộ lọc phù hợp được giữ, tin GROUP mở đúng, kết quả GROUP mất quyền báo lỗi, chuyển hội thoại khi đang chờ kết quả và khôi phục nháp hai hội thoại. Ảnh `target/t8-search-around.png` hiển thị đúng tin cũ đã chọn và nháp còn nguyên.

Ca #192 chạy thật gồm CLEAR khi đang xem đoạn AROUND cũ, CLEAR hội thoại trống, từ chối actor ngoài hội thoại, giữ bản sao đầy đủ của peer, tin mới vẫn xuất hiện sau CLEAR, client cũ vẫn xóa đến mốc cung cấp và từ chối ID thuộc hội thoại khác. GROUP đã kiểm tra thêm CLEAR sau khi tham gia lại và lịch sử phía thành viên khác. HIDE vẫn được kiểm tra trong các luồng cũ. Ảnh `target/t8-history-after-clear.png` hiển thị tin đến sau CLEAR.

Hai ảnh UI là ảnh chụp từ check JavaFX tự động trên dữ liệu thử. Mutation dùng lỗi cũ của CLEAR. Mã xác thực, schema và bộ dữ liệu ngoài môi trường kiểm tra không thuộc phạm vi thử.

## Giải thích cho vấn đáp

- **Tại sao trước đây thấy kết quả tìm kiếm nhưng bấm không mở được?** Server tìm trên lịch sử được phép xem, còn sidebar chỉ hiển thị các hội thoại đã tải qua bộ lọc. Bây giờ UI tìm trong danh sách đã tải trước, rồi gọi `CONVERSATIONS.LIST` theo `nextCursor` nếu cần. Khi tìm thấy và kiểm tra quyền mở được, UI bỏ bộ lọc đang che đích, chuyển hội thoại bằng `choose(...)` để giữ nháp, rồi đánh dấu và cuộn tới đúng tin trong đoạn `MESSAGES.AROUND`.
- **Nếu quyền thay đổi hoặc bấm sang hội thoại khác?** Với GROUP, client xác nhận quyền xem nhóm trước khi mở. Nếu tin hoặc hội thoại bị từ chối, UI giữ khung chat và nháp đang mở. Mỗi yêu cầu mở có số phiên; khi người dùng chuyển hội thoại hoặc tạo tìm kiếm mới, callback cũ hết hiệu lực.
- **Tại sao lấy mốc trên server?** Cuối đoạn AROUND có thể là tin rất cũ. Client mới gửi `conversationId`. Trong cùng transaction, server khóa actor và participant, rồi lấy `max(message_id)` theo `visible_messages`. Khóa actor đồng bộ với luồng gửi tin trước khi cấp ID. Server dùng mốc để cập nhật duy nhất participant của actor, nên peer vẫn đọc lịch sử, và tin có ID lớn hơn mốc vẫn hiện.
- **Client cũ và CLEAR rỗng ra sao?** Khi payload có `throughMessageId`, server dùng quy tắc kiểm tra mốc lịch sử cũ. Với CLEAR không mốc và không còn tin hiển thị, server giữ mốc đã có hoặc trả `"0"` khi chưa có mốc. HIDE vẫn xử lý theo từng ID như cũ.
