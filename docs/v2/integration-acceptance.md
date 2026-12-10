# Nhánh tích hợp Anh — 04/12/2026

## Phạm vi và nguồn

`integration/v2-anh-acceptance-20261204` được tạo từ completion #177 head09ddd50, ghép thử revocation #170 headaf285cb (bao gồm Admin #154 head8b658a1). Đây là nhánh kiểm riêng; **không phải dev/main hoặc RC được duyệt**. #170 approved không thay việc review #154 đang draft. Không sửa nhánh của Minh/Khoa hoặc merge protected branches.

Đã xử lý sáu xung đột: CI, runner JDBC, ServerMain, evidence index, AI log và acceptance matrix. Giữ nội dung hai phía và các giới hạn kiểm lịch sử. Tài liệu đã sửa trạng thái #142/#147/#169 thành APPROVED theo GitHub04/12, không tiếp tục coi review cũ là blocker.

## Thay đổi tích hợp

- `ServerMain.createDispatcher` là factory lắp ráp chung cho server và kiểm tích hợp: account/reset, profile/password, Admin, social/friendship/block, LLM và PING. Test chỉ thay mailer/provider; không thay actor, guard hoặc quyền.
- Đổi mật khẩu, Admin state/password và kích hoạt reset dùng chung `revokeOlderThan` theo version đã commit. Alias `revokeOlder` gọi cùng implementation để giữ tương thích; registry vẫn phát first/last signal cho presence.
- Runner `-Check Acceptance` chạy cùng schema001/004 và các bộ cũ/mới, thay việc chọn một phía khi xử lý conflict. UIOnly chạy RevocationUi và CompletionUi tuần tự, không coi đó là backend acceptance.
- CI giữ cả Admin/revocation, completion và pinned block/chat. Maven -D được quote khi chạy .cmd qua PowerShell; lỗi tham số ở lần gọi đầu đã được sửa, không tính lần đó là build pass.

## Kết quả local đã ghi nhận

Môi trường: Windows, JDK21, JavaFX21.0.2, PostgreSQL16 tạm. Mật khẩu DB test sinh riêng; không dùng DB cá nhân. Các cụm test đã dừng trong finally.

| Kiểm | Kết quả | Log local |
|---|---|---|
| Maven verify/dependencies | BUILD SUCCESS,99 source | acceptance-build.log |
| SDK compile | Compiled99 | acceptance-sdk.log |
| Architecture bytecode | PASS3493 + JDBC/DTO fixtures âm | acceptance-architecture.log |
| Hồi quy account | JDBC23, Registration97, Authentication100, Lifecycle18, Network171, Profile75, PasswordChange50 | acceptance-backend.log |
| Admin/revocation | AdminM1 21, AdminNetwork6, SessionRevocation81 | acceptance-backend.log |
| Social/completion | Directory169, Friendship138, Block110, Completion79 | acceptance-backend.log |
| Tương tác chéo production assembly | Acceptance18 | acceptance-backend.log |
| UI qua factory production | RevocationUi38, CompletionUi40 | acceptance-ui.log |

Acceptance18 kiểm: reset pending qua dispatcher thật; Admin đặt mật khẩu làm pending cũ vô hiệu và thu hồi hai socket; tài khoản khác vẫn dùng được; no-op unlock giữ phiên mới; Admin khóa trong lúc LLM đang chờ làm kết quả muộn bị từ chối; unlock không hồi sinh proof cũ; login mới được phép; xóa mềm bị guard từ chối và không còn trong truy vấn bạn bè. Presence kiểm bằng sự kiện và danh bạ thật.

Mail và provider là test doubles. SQLState42501 xuất hiện ở các ca lỗi rollback của runner cũ; log cũng có WARN presence refresh skipped. PASS không chứng nhận event delivery bền vững hay dịch vụ ngoài đã hoạt động. Maven không có test src/test; các runner Java được chạy riêng.

```powershell
mvn --batch-mode --no-transfer-progress verify dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
java scripts/checks/ArchitectureCheck.java target/classes --self-test
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Acceptance
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Acceptance -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

## Project và phần chờ

Đã cập nhật và đọc lại Project #2: #102 In Review; #98/#103/#129/#130/#131 In progress. Không task nào chuyển Done. #133 giữ In progress, #135/#136 vẫn Todo. Phạm vi19 subtask Anh hiện là11 In Review,6 In progress,2 Todo (không cộng issue cha).

- Review độc lập #176/#177 và nhánh tích hợp; chốt Admin dependency #154. Không tự approve hoặc đổi kết luận review của thành viên.
- SMTP/Gemini thật vẫn chưa chốt inbox/model/credentials. Không gửi email hoặc gọi provider thật trong lượt này.
- C07 của Minh phải nối ID/mode thật vào social callback/composer; group/E2EE và schema002/003 còn thuộc dependency nhóm. Bản ghép vẫn có chat V1 preview, không gọi đó là nhắn tin thật.
- Trước #135: tích hợp các dependency đã được duyệt, chạy DB fresh/upgrade/rerun/backup/restore và Server/User/Admin từ ZIP cùng RC. Các kiểm local trên không thay bước này.
- #136 cần ảnh/hướng dẫn theo RC, thông tin đóng góp và tự đánh giá do từng người xác nhận.

## Đối chiếu tĩnh dependency C01

Đọc đúng source PR149 head11bd85b: openDirect chỉ thêm participant cho actor, nên quy tắc A mở trống chỉ A thấy đã có code; không tiếp tục báo là chưa triển khai. Participant không bị xóa trong logic này nên không dựa số tin visible để ẩn hội thoại sau CLEAR.

Handler/service vẫn nhận actorId mà không truyền authVersion vào transaction openDirect; đây là nhận xét tĩnh về ranh giới proof. Không kiểm probe phiên cũ, không khẳng định đã tái hiện request trái quyền hoặc có người dùng bị ảnh hưởng. ConversationCheck trên head này dùng LOGIN giả cho business checks, nên riêng kết quả bộ đó không chứng nhận tích hợp AUTH thật. Chưa post review/approve PR149 từ lượt này.
