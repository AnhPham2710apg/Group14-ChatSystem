# Mất kết nối, mất phản hồi và retry DIRECT — 06/12/2026

Nhánh riêng từ #180 tại3b72cc7, giữ nguyên WIP main và bản kế hoạch06/12 ở worktree cũ. Không merge dev/main, đổi review #149 hoặc đánh Done cho task của Minh. Phần này thực hiện P0.2 và một phần P0.3 của [kế hoạch](repo-review-plan-2026-12-06.md).

## Thay đổi

- Thêm TlsFaultRelay chỉ trong scripts/checks: TLS ở cả hai leg, chuyển frame AUTH/response/event thật; không tạo actor/LOGIN/success giả. Mode ngắt trước chuyển request, ngắt sau response hoặc giữ response với barrier có timeout. Không thêm hook vào server production.
- DirectFailureCheck dùng dispatcher production, PG16 và AUTH.LOGIN thật; kiểm retry với nonce cũ và DB row count. CI backend cài thêm bộ này và helper.
- DirectFailureUiCheck dùng UserApp thật qua relay, kiểm draft/pending/account isolation và phản hồi muộn. Runner PG16 thêm mode DirectFailure/UiOnly.
- Sửa avatar authenticated đang giữ chữ/tên mẫu V1: lấy initials/accessibility/tooltip từ fullName thật và cập nhật sau khi lưu hồ sơ. Gallery chưa authenticated vẫn giữ mẫu V1.
- Chuẩn bị [mapping M2](m2-integration-contract.md) theo head4c2d6c8: giữ một workspace, không ghi đè ChatClient/nonce/draft bằng ConversationClient/LiveConversationPane cũ. Chưa ghép group trong lượt này.

## Kết quả đã kiểm

DirectFailureCheck **PASS18**, JdbcFoundation23; PostgreSQL thử đã dừng. Các kiểm có ý nghĩa nghiệp vụ gồm:

| Fault / tình huống | Quan sát kiểm được |
|---|---|
| Mất response SEND sau commit | Frame production success đã được relay nhận; client nhận mất kết nối, peer nhận event; DB có đúng một row |
| Đăng nhập mới, retry nonce đã commit | Giữ một row/messageId, không phát thêm MESSAGE.CREATED |
| Ngắt trước relay chuyển SEND | DB chưa có row; retry nonce đó tạo đúng một row |
| Response bị giữ vượt request timeout | Client nhận TimeoutException; row đã commit; release response muộn + retry không nhân tin |
| Pending limit2 trong lúc response bị giữ | Request vượt mức bị RATE_LIMITED; hai request đã nhận hoàn tất sau release |
| ChatServer dừng, khởi tạo lại trên cùng DB | Worker terminate; đăng nhập mới tải lại history và retry nonce cũ không trùng |

DirectFailureUiCheck **PASS37** (gồm wait/semantic checks, không phải37 kịch bản độc lập). Kiểm UserApp qua TLS relay: pending nonce/draft còn sau đăng nhập lại cùng actor; actor khác không thấy; retry success không xóa draft đã sửa; pre-forward disconnect retry một lần; timeout/late response; đổi hội thoại khi SEND đang chờ không đổi selection/xóa draft chat khác. Lượt đầu runner NPE vì helper gọi Stage.getScene trước app.start; sửa helper rồi chạy lại, không tính lượt lỗi là PASS. Đây là lỗi runner, không khẳng định là lỗi ứng dụng.

AccountUiCheck **PASS54** sau sửa avatar, gồm hai assertion identity mới; kiểm hồi quy register/login/profile/password/draft/logout. UI37 chạy trước sửa avatar và không chứng nhận hình thức avatar mới; Account54 chạy source có sửa avatar. Không phát hiện lỗi mới trong logic retry production ở các ca trên; phần logic đó đã có từ #180, không mô tả bộ kiểm mới là đã sửa lại toàn bộ retry.

Source cuối Maven release BUILD SUCCESS; ReleaseArtifactCheck đạt3 role/entrypoint/manifest/boundary, jdeps cả Server/User/Admin không có missing dependency. ArchitectureCheck **PASS4156** edges và negative fixtures. Chỉ thay main UI identity, không đổi chat protocol/DB/packaging; không chạy lại toàn bộ packaged DB preflight của #180 và không nhận kết quả cũ thành kiểm mới.

## Tái lập

```powershell
mvn --batch-mode --no-transfer-progress dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check DirectFailure
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check DirectFailure -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check AccountUi -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

Không chạy clean khi runner/PG còn dùng target. Bộ kiểm chỉ hoạt động trên DB tạm; không sử dụng DB manual-test của người dùng. Mail/provider là double không được gọi. Các kiểm trong-process/server restart dùng cùng JVM, không phải kill JVM, crash PG hoặc mất điện; relay là lỗi mạng có kiểm soát, không phải thao tác ngắt NIC vật lý.

## Giới hạn và phần còn chờ

- Reconnect hiện yêu cầu đăng nhập lại và retry thủ công; không lưu mật khẩu để tự đăng nhập, draft chỉ giữ trong cùng tiến trình ứng dụng. Chưa nhận C03/C08 hoàn tất.
- UI resize/bàn phím/focus và hai–ba cửa sổ JAR do người dùng thao tác chưa được xác nhận trong lượt này. Không gán test tự động thành nghiệm thu tay của thành viên.
- Review độc lập #177–#180 và nhánh này; group/Admin M2/crypto vẫn cần ghép và kiểm trên cùng head. Mapping source không phải group acceptance.
- SMTP/Gemini inbox/model/credentials chưa chốt; không gọi thật. Full RC/report/video/ZIP cuối còn chờ.

Evidence được lưu dưới docs/ai-evidence/member1_24127014/direct-failure-2026-12-06; log gốc tại worktree ghi cả lượt runner lỗi và lượt sửa đạt. Không lấy CI/packaged evidence của #180 thay kiểm source mới.
