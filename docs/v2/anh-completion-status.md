# Anh V2 — trạng thái triển khai và kiểm chứng 04/12/2026

Nhánh `feature/v2-anh-completion`, stacked trên blocking #176 và chuỗi account/social hiện có. Đây là trạng thái code/check local, **không phải nghiệm thu V2 hoặc xác nhận đã tích hợp dev/main**.

## Đã triển khai

| Issue | Đầu ra | Giới hạn nghiệm thu |
|---|---|---|
| #102 | Blocking PR176, owned list, cleanup nguyên tử, hai chiều độc lập | Chờ reviewer; không merge |
| #103 | SocialClient/SocialPane thật, search/paging/actions, private first/last-socket presence, vòng đời subscription/dialog | Điều hướng chat/tạo nhóm chờ C07/G02; không gọi preview là chat thật |
| #98 | Pending reset, SMTP adapter, form, activation/audit/version revocation; migration004 | Chưa chốt inbox/credentials, chưa nhận email thật |
| #129/#130 | Gemini REST, context preview/consent, quyền/session/E2EE guards, timeout/quota/response limits | Chưa chốt model/key; chưa gọi Gemini thật |
| #131 | Composer loading/cancel/apply và bỏ callback cũ; đóng consent khi đổi view/session | Chờ C07 cung cấp conversationId/mode thật; AI vô hiệu trong chat preview |
| #133 | Runner mới, regression lifecycle, cập nhật contract/matrix/evidence | Review độc lập và ma trận toàn nhóm còn chờ |
| #135/#136 | Hướng dẫn chạy và dữ kiện/bằng chứng kỹ thuật cho báo cáo | Chưa có release candidate được nghiệm thu ZIP/DB backup-restore; không nhận tự đánh giá thay thành viên |

## Kết quả kiểm đã ghi nhận

Môi trường local Windows, JDK21, JavaFX21.0.2, PostgreSQL16 tạm; kiểm tự động do trợ lý. Các DB test được dừng sau lượt chạy. Maven verify không có test trong src/test; runner hành vi được gọi riêng.

| Kiểm | Kết quả | Log local trong target/ |
|---|---|---|
| Maven verify, source cuối | BUILD SUCCESS; 95 source files | completion-build-final.log |
| SDK helper sau sửa dependency | Compiled95 | sdk-compile-final.log |
| Architecture bytecode + fixtures âm | PASS3153; client JDBC và DTO→implementation bị bắt | completion-architecture-final.log |
| Completion backend | PASS79 + JDBC23, mail/provider doubles; TLS/PG16 thật | completion-presence-final.log |
| Completion JavaFX mở rộng | PASS40 + JDBC23; reset/social/consent/draft, provider double | completion-ui-full.log |
| Block/chat pin C01/C02 | PASS25 + JDBC23 | block-chat-final.log |
| Hồi quy account/social/block local | Registration97, Authentication100, Lifecycle18, Network171, Profile75, Directory169, Friendship138, Block110 | regression-block-current.log |
| UI account trước lượt UI mở rộng | PASS52; không nhận là Anh tự test tay | completion-ui-after.log |

Chạy lại trên checkout đã resolve dependency:

```powershell
mvn --batch-mode --no-transfer-progress verify dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
java scripts/checks/ArchitectureCheck.java target/classes --self-test
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Completion
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Completion -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
./scripts/verify-block-chat.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin'
```

`UiOnly` chỉ chạy runner UI mới, không chứng nhận backend79. Không chạy song song các lượt UI trên cùng desktop. PR176 có CI2/2 xanh trên head6388c3a; CI của nhánh completion được ghi theo head PR riêng, không lấy kết quả PR176 thay thế.

## Lỗi đã quan sát và sửa

- Fixture kiểm mới ban đầu thiếu history_visible_from_message_id và dùng created_by không có trong schema V2. Sửa fixture, không thay schema để làm test qua.
- Ca group race trước sửa thất bại với `LLM must wait for concurrent encryption mutation before reading context`. DAO nay khóa group/conversation/participant trước kiểm quyền. Bộ cuối kiểm cả encryption/membership commit trước đọc và thay đổi mode trong provider call.
- Runner UI ban đầu kẹt khi tự xác nhận modal; watchdog có lượt gây native glass.dll crash. Composer chuyển sang dialog bất đồng bộ, đóng khi invalidation; test chọn đúng dialog ID. Lượt mở rộng cuối PASS40. NPE lookup form sau đổi page cũng được sửa trong runner bằng applyCss/layout trước lookup.
- Không tính những lượt thất bại trên là PASS. Lỗi native không được khái quát thành lỗi nghiệp vụ hay khẳng định nguyên nhân JDK ngoài bằng chứng đã có.

## Cửa còn chờ trước release

1. GitHub04/12 đã xác nhận #142/#147/#169 APPROVED; chúng không còn blocker review cũ. Reviewer độc lập vẫn cần đọc #176/#177 và contract004/LLM. #170 kế thừa #154 draft nên bản ghép thử không tự biến Admin thành approved. Không tự approve hoặc thay quyết định reviewer.
2. Minh nối C07 với social chat callback và setLiveConversation; Khoa/Minh tích hợp group/E2EE và schema canonical002/003. Acceptance40 không chứng nhận luồng chat thật hoặc crypto.
3. Anh chốt test inbox và model; cấu hình secrets ngoài Git. Nhận email thật, kích hoạt password nhận được, thử SMTP lỗi có kiểm soát; gọi provider thật bằng dữ liệu giả và kiểm lỗi.
4. Sau khi tích hợp, nghiệm thu Admin+nhiều User, offline/retry, DB fresh/upgrade/rerun/backup/restore và Server/User/Admin từ ZIP cùng RC. Chốt ảnh, hash, báo cáo và xác nhận đóng góp theo RC đó.

Không merge dev/main hoặc đánh task Done từ bảng này.
