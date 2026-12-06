# Tích hợp M2 trong một workspace — 06/12/2026

## Source và phạm vi

Nhánh riêng `integration/v2-m2-workspace-20261206` từ #181 tại5a15c5a. Lấy chọn lọc DAO/service/handler nhóm, hoạt động, spam, UI LiveGroupPane/AdminM2Pane và runner từ M2 #165 tại `4c2d6c81d71d9173eb0afdd310c4daf04733a7b7`. Phần mở rộng Admin được áp dụng bằng three-way diff từ8b658a1; đã hòa giải2 conflict AdminHandlers/AdminService. Không merge toàn bộ branch M2, không đổi branch của Khoa/Minh hoặc main/dev; dependency draft chưa tự trở thành approved.

Giữ factory production của #181, account/reset/Admin/social/LLM/DIRECT và migration001–004. Không chép ServerMain/UserApp/AccountClient/SessionRegistry cũ đè lên bản mới. [Kế hoạch thực hiện](next-steps-after-pr181.md), [mapping nền](m2-integration-contract.md).

## Thay đổi

- GroupHandlers và ActivitySpamHandlers được cài vào factory production. Handler lấy snapshot phiên nguyên tử; service recheck version/quyền trong transaction.
- Giữ StateChange có authVersion và revokeOlderThan. SpamResolution mới trả version đã commit để handler khóa từ spam cũng chỉ revoke phiên cũ; GroupEvents thông báo account/group sau commit. Không đưa network/session vào service.
- ClientConnection ghi acceptedAt từ server để APP.OPEN không nhận thời điểm do client tùy ý cấp. UserApp giữ launchId theo lần chạy, retry giới hạn cùng ID, mỗi account chỉ ghi một lần; không chờ I/O trên FX thread.
- GroupClient và SpamClient dùng AccountClient hiện có. Không cài ConversationClient/LiveConversationPane thứ hai làm mất nonce/draft/history của DIRECT.
- Nút Nhóm mở trang quản lý trong UserWorkspace; quay lại giữ draft. Tạo/thêm thành viên dùng MemberPicker tìm theo tên/tên đăng nhập, không yêu cầu nhập raw ID. Rời view/khóa tài khoản/logout đóng dialog, hủy subscription và bỏ callback cũ.
- DIRECT nhận peerUserId thật từ conversation metadata/social selection. Báo cáo spam dùng peer này, reason cố định và validation detail; server vẫn kiểm người nhận đã nhận DIRECT từ người bị báo. Không suy target từ title/conversationId.
- Admin thêm activity, biểu đồ hoạt động, spam và danh sách/roster nhóm. Đóng view cũng đóng xác nhận xử lý spam, không phát sinh thao tác khóa sau khi view đã bị hủy.
- Gửi GROUP vẫn bị chặn ở pane/send service cho tới G05; LLM attachment bị vô hiệu khi vào trang quản lý nhóm. Không có gửi nhóm hoặc crypto thật trong phạm vi này.

## Kiểm đã chạy local

PG16 tạm, JDK21, JavaFX21.0.2 Windows; test tự động do trợ lý. Không dùng DB manual-test của người dùng. Các bộ dùng AUTH.LOGIN thật và factory production; mail/provider là double không được gọi.

| Bộ kiểm | Kết quả / giới hạn |
|---|---|
| M2NetworkCheck | PASS52: group CRUD/member/quyền/history visibility, APP.OPEN, Admin activity/spam/cycle/revocation |
| M2UiCheck | PASS16: group owner/member và Admin component qua event; chart12 tháng; report từ LiveDirectPane |
| M2WorkspaceUiCheck cuối | PASS34: UserApp thật, picker chọn tên, group→DIRECT giữ draft, khóa user khi picker mở, relogin, spam đúng peer, launch count1; đóng Admin confirmation không khóa target |
| Hồi quy DIRECT | Backend32, AccountUi54, DirectChatUi34 PASS trên bản ghép |
| Hồi quy fault UI | DirectFailureUi37 PASS: lost/late response, nonce/draft và actor isolation |
| JdbcFoundation | PASS23 trong các cluster kiểm, không cộng lặp thành số ca mới |

M2NetworkCheck có fixture SQL cho lịch sử GROUP. Điều này kiểm quyền/history, **không** chứng nhận Group SEND/broadcast/offline thật (G05). M2Ui là component test trong cùng JVM; UserApp test cũng cùng JVM với server/test clients, chưa thay full RC nhiều tiến trình JAR.

Hai ảnh source cuối đã mở kiểm trực quan: [nhóm](../ai-evidence/member1_24127014/m2-workspace-2026-12-06/groups.png), [DIRECT/spam](../ai-evidence/member1_24127014/m2-workspace-2026-12-06/direct-spam.png). Đây là dữ liệu fixture, không phải người dùng thực hoặc nghiệm thu tay của Anh/Khoa/Minh.

## Lượt chưa được tính đạt

- Compile đầu được dừng khi đã có source mới; không lấy log compile dở làm kết quả source cuối.
- Lượt M2 backend đầu khởi chạy trước dependency copy hoàn tất, dừng vì thiếu SMTP runtime jars; sau khi Maven hoàn tất mới chạy lại và đạt52. Không sửa schema/test để che dependency thiếu.
- Bản ghép thử đầu có2 conflict thật. Giữ version-scoped revocation của nhánh mới, ghép thêm hook GroupEvents và result version cho spam; không lấy nguyên revokeAll từ M2 cũ.
- Lượt workspace UI đầu đạt30; sau bổ sung lifecycle Admin confirmation đã chạy lại, đạt34. Không cộng30 và34 thành64 ca.

## Tái lập

```powershell
mvn --batch-mode --no-transfer-progress verify dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check M2
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check M2 -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check DirectChat -WithUi -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check DirectFailure -WithUi -UiOnly -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

Chờ toàn bộ runner/PG dừng trước clean/package. Maven không có test trong src/test; các runner được gọi riêng. CI backend được thêm GroupClient/SpamClient/M2NetworkCheck, không chạy native JavaFX UI trên Linux.

## Bản đóng gói source cuối

Maven clean/package release Windows BUILD SUCCESS; đã kiểm đường dẫn target thuộc worktree và các PG runner đã dừng trước clean. ArchitectureCheck **PASS4999** dependency edges cùng negative fixtures; ba role JAR/manifest/entrypoint/jdeps đạt. Wrapper cuối exit0, PG đã dừng, không đổi main code giữa build và preflight `-SkipBuild`.

Evidence local `dist/preflight-14366eef4d594439a8fe1bba8c2816c4`. [Log packaged](../ai-evidence/member1_24127014/m2-workspace-2026-12-06/packaged.log), [SHA256](../ai-evidence/member1_24127014/m2-workspace-2026-12-06/SHA256SUMS.txt).

| Kiểm từ bản giải nén | Kết quả |
|---|---|
| Account API/TLS | API12, ping2 PASS |
| DIRECT hai client JVM riêng + Server.jar | Sender6, peer3 PASS |
| M2 bằng client JAR/lib, không server classes/JDBC | Full10 PASS: launch dedup, create/rename/role/remove/owner-leave, spam dedup/dismiss/Admin list |
| User/Admin UI smoke và executable entrypoint | User5/Admin3 PASS; entrypoint sống qua5s, không suy ra full UI acceptance |
| R03 fresh/upgrade/rollback/retry và ledger001–004 | PASS |
| V2 dump/restore/rerun và đổi DB/port không build lại | PASS; fingerprint thêm group_members/app_open_events/spam_reports; hash3 JAR giữ nguyên |
| API sau restore | Account3/ping2, M2 restored4 PASS: roster/owner transfer, report và activity còn đúng |

ReleaseM2Check chỉ dùng AccountClient/GroupClient/SpamClient từ User.jar đã giải nén; không tự đọc DB để thay kết quả API. Các fixture group ở bước này là group thường và không SEND GROUP, không gọi crypto hoặc mail/provider thật.

## Còn chờ

Review độc lập #154/#165 và nhánh này trên đúng head; các PR #177–#181 vẫn cần review. Không tự approve hoặc đóng task theo số kiểm đạt. G05/G06, E01–E04, live SMTP/Gemini, UI test tay, full RC/report/video/ZIP cuối còn chờ. Nhiều task Todo đã có code nhưng Project chưa được đổi thay owner.
