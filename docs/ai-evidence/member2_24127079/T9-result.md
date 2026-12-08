# T9 — Cài đặt trợ lý AI và kiểm chứng JavaFX

Nhánh `feature/v2-llm-settings` từ `85333a1`. Giữ nguyên commit WIP `0e7486aab547f618e0013194344a6c9428ceeeb0`, bổ sung commit kiểm chứng `2461355d92de10fd80c32d9d53fbc250a9aa1018`. Nhánh local đi trước remote một commit tại thời điểm kiểm tra.

## File thay đổi

- `src/main/java/com/group14/user/SettingsPane.java` tạo hai tùy chọn AI, hộp đồng ý chia sẻ và bộ chọn giọng văn.
- `src/main/java/com/group14/user/UserWorkspace.java` thêm nút Cài đặt trên rail, cấp cài đặt theo ID tài khoản và gắn trợ lý vào chat thật.
- `src/main/java/com/group14/user/LlmComposer.java` chuyển thành bộ điều khiển ẩn. Gợi ý xuất hiện trong `promptText` và có thể điền bằng Tab. Lần gửi đầu sửa bản nháp, lần sau mới gửi.
- `src/main/resources/com/group14/user/styles/user-style.css` định dạng panel Cài đặt bằng token hiện có.
- `scripts/checks/CompletionUiCheck.java` kiểm tra luồng Cài đặt và chat JavaFX qua TLS/PostgreSQL 16, đếm request AI, dùng provider double, dọn `Preferences` của hai tài khoản fixture và chụp ảnh.
- `docs/v2/system-design-current.md` cập nhật mô tả luồng AI và bảo vệ bản nháp.

## Lệnh và kết quả

Maven chạy bằng `maven:3.9-eclipse-temurin-21`, bind mount worktree vào `/work`.

```text
mvn --batch-mode --no-transfer-progress clean verify
BUILD SUCCESS — 128 source files, No tests to run

mvn --batch-mode --no-transfer-progress dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency
BUILD SUCCESS — 6 JAR được sao vào target/dependency

git diff --check 85333a1 HEAD
Exit 0 — không có output
```

```powershell
$env:JAVA_HOME = 'C:\Users\Minh\AppData\Local\Temp\chatserver-test-jdk21\jdk-21.0.13+9'
$t9Pg = 'C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin'
$t9Fx = 'C:\Users\Minh\AppData\Local\Temp\claude\s\303546429817\scratchpad\fx'
& .\scripts\verify-jdbc.ps1 -PostgresBin $t9Pg -Check Completion -WithUi -JavaFxModules $t9Fx -JavaFxNative $t9Fx
& .\scripts\verify-jdbc.ps1 -PostgresBin $t9Pg -Check DirectChat -WithUi -JavaFxModules $t9Fx -JavaFxNative $t9Fx
```

| Bộ kiểm tra | Kết quả | Log |
| --- | --- | --- |
| `Completion -WithUi` | Exit 0. `JdbcFoundationCheck` 23, `CompletionCheck` 79, `AccountUiCheck` 54, `CompletionUiCheck` 89. `PASS fresh PostgreSQL 16 JDBC verification`. | `target/t9-completion.log` |
| `DirectChat -WithUi` | Exit 0. `JdbcFoundationCheck` 23, `DirectChatCheck` 32, `AccountUiCheck` 54, `DirectChatUiCheck` 37. `PASS fresh PostgreSQL 16 JDBC verification`. | `target/t9-directchat.log` |

`CompletionUiCheck` đi qua các ca mặc định tắt với 0 request AI, Hủy khi hỏi đồng ý, lựa chọn theo tài khoản, gợi ý khi mở chat và nhận tin, Tab điền bản nháp, bỏ qua ô đang có chữ, bỏ qua nhóm mã hóa, Enter và nút Gửi hai lần, giữ bản gốc khi provider lỗi và bỏ phản hồi cũ khi người dùng sửa bản nháp.

## Ảnh JavaFX

- `target/t9-settings.png` — Cài đặt với hai tùy chọn bật và giọng Trang trọng.
- `target/t9-chat-suggestion.png` — gợi ý xuất hiện trong ô nhập, có hướng dẫn dùng Tab.

## Giới hạn

Các lượt AI dùng provider double. Server dùng giới hạn sẵn có một lượt tạo nội dung mỗi 10 giây theo tài khoản. Gợi ý tự thử lại một lần khi gặp giới hạn nếu ô nhập còn trống và hội thoại còn hợp lệ. Sửa văn phong gặp lỗi giữ bản gốc để người dùng có thể gửi ở lần nhấn sau.

## Giải thích cho vấn đáp

Ứng dụng lưu lựa chọn AI theo ID tài khoản trên máy. Mỗi tùy chọn hỏi đồng ý chia sẻ ở lần bật đầu tiên. Khi ô nhập trống, app có thể dùng tối đa 10 tin gần nhất để hiện gợi ý. Người dùng bấm Tab để lấy gợi ý vào bản nháp. Khi bật sửa văn phong, lần nhấn gửi đầu tiên đưa bản nháp đi sửa. Lần nhấn sau gửi bản sửa hoặc bản gốc nếu có lỗi. Mỗi lần đổi hội thoại hoặc sửa bản nháp, app tăng số revision để phản hồi đến muộn không ghi đè nội dung mới.
