# GROUP thường và lịch sử nhiều khoảng — 07/12/2026

## Phạm vi và quyết định

Nhánh riêng từ #182 b990828; chưa thay branch của Minh/Khoa hoặc merge dev/main. Người dùng chọn giữ tin từng có quyền thấy và ẩn tin trong thời gian rời nhóm. Cách xử lý PR/phân công được chuẩn bị tại [bàn giao](chat-ownership-handoff-2026-12-07.md); chưa gửi message hoặc đóng/đổi owner task.

## Thay đổi

- GROUP thường đi qua SEND/nonce/storage/history/ACK/search/AROUND/HIDE/CLEAR chung với DIRECT. Actor/version từ phiên thật; không nhận role/member tự cấp từ client.
- GroupMessageDao/SendMessageService khóa users theo ID tăng dần bằng SHARE, rồi group SHARE, conversation SHARE, kiểm membership hiện tại và participant/owner/open/encryption. Nếu tập thành viên thay đổi trong lúc lấy khóa thì retry transaction giới hạn. Membership mutation dùng thứ tự tương ứng với UPDATE; send trước thì commit trước boundary departure, kick trước thì send bị từ chối. Không giữ transaction chờ provider hoặc thao tác UI.
- Duplicate GROUP chỉ được trả sau kiểm quyền gửi hiện tại; actor đã bị loại không dùng retry để đọc lại kết quả ngoài phạm vi. Nonce vẫn duy nhất theo sender, conflict conversation bị từ chối.
- Recipient query chỉ chọn member hiện tại có quyền nhìn thấy tin và account active; handler kiểm phiên còn hợp lệ trước enqueue event. Event gửi sau commit, có thể mất/trễ khi mạng lỗi; history/ACK là đường đồng bộ, không tuyên bố exactly-once delivery hoặc thu hồi frame đã gửi trước kick.
- UI dùng một workspace hiện có. groupId thật lấy từ conversation metadata, GET group kiểm mode/member trước mở gửi, GROUP.CHANGED refresh quyền; mất quyền khóa send/AI và bỏ nội dung live đang hiển thị. Spam chỉ dành DIRECT. Nhóm mã hóa vẫn chặn plaintext, không có crypto client trong lượt này.

## Migration005

`005_group_history_intervals.sql` thêm bảng interval với FK participant, một interval mở tối đa mỗi cặp conversation/user, trigger theo dõi INSERT/đổi from/through của participant. Trigger cũng theo các update departure của hàm kế nhiệm OWNER đang có. Không đổi cột history hiện tại đang dùng cho membership/send.

Migration backfill khoảng hiện tại của mọi GROUP participant, không thay DIRECT. visible_messages dùng EXISTS trên các khoảng GROUP; search_messages, last-message/unread/history/around/ACK tiếp tục qua predicate này. CLEAR kiểm khoảng được cấp quyền và vẫn cho retry tin đã ẩn/clear, không chỉ dùng khoảng rejoin mới nhất.

Migration yêu cầu004, chạy trong transaction với advisory lock chung, allocation name check và ledger rerun. Source mới cần005 trước khi chạy; không triển khai source này với schema004. Fresh/migrate dùng thứ tự file canonical.

**Giới hạn backfill:** nếu bản cũ đã ghi đè lịch sử của các lần rejoin trước khi005 được cài, các khoảng đó không còn trong DB nên migration không thể tự khôi phục. Chỉ backfill dữ liệu quyền hiện còn biết, không đoán khoảng hoặc mở toàn lịch sử. Khôi phục phần mất cũ cần evidence/backup riêng và quyết định có kiểm soát. Empty interval from>through được giữ nhưng không cấp quyền cho tin nào; rejoin ngay không có tin trong khoảng vắng là hợp lệ.

## Kiểm đã chạy trong quá trình triển khai

GroupSendCheck27 trên real AUTH/TLS/PG16: ba client, broadcast/no outsider, sequential/concurrent retry, history/search/around/ACK/hide, offline catch-up, kick/no new event, rejoin nhiều khoảng, CLEAR và hai thứ tự send/kick có DB lock barrier. Không probe phiên cũ C01 hoặc live service. Đợi bộ hồi quy source cuối để ghi kết quả tổng hợp riêng.

GroupSendUiCheck26: ba UserApp window trong cùng JVM, gửi/nhận nhóm thường, reply, member bị loại không hiện tin mới, rejoin hiện tin cũ nhưng giấu khoảng vắng và gửi lại. Ca nhóm mã hóa dùng fixture metadata để kiểm UI guard vì production API chủ động chưa cho tạo encrypted group trước contract/key; đây không phải nghiệm thu E2EE. Ảnh tự động không được ghi là thao tác tay của thành viên.

Bộ hồi quy gộp trên source hiện tại đã ghi PASS: DirectChat32, GroupSend27, M2Network52, AccountUi54, DirectChatUi34, GroupSendUi26, M2Ui16, M2WorkspaceUi34. Ca cuối DirectFailureUi timeout khi đăng nhập fixture account khác sau ngắt mạng, nên **toàn lượt gộp exit1, không ghi full PASS**. Bổ sung chẩn đoán tên fixture/notice khi thất bại (không log password), chạy riêng lại ca fault UI thì đạt37/exit0, không đổi logic application. Chưa tái hiện lại hoặc xác định nguyên nhân timeout; giữ log cả hai, không kết luận do tải máy hay đã sửa lỗi login nếu chưa đủ bằng chứng. CI backend vẫn giữ bộ DirectFailureCheck và kiểm toàn source.

Các lỗi/lượt chưa đạt:

1. Fixture UPDATE owner sang LOCKED bằng SQL đơn lẻ bị invariant OWNER của schema từ chối; chưa phải lỗi G05. Đổi sang ca group closed hợp lệ, không disable constraint để làm check qua.
2. Sau thêm interval, CLEAR cũ từ chối mốc lịch sử có quyền trước rejoin. Đã sửa DAO theo interval; bộ sau đạt27. Không nhận lượt trước là PASS.
3. UI đầu dừng ở encrypted create vì API từ chối đúng thiết kế. Sửa test thành fixture-mode guard rồi đạt26; không bỏ guard production để test qua.
4. Lượt hồi quy gộp có faultUI login timeout nêu trên; lần chạy riêng đạt không xóa hoặc thay thế log lỗi.

## Tái lập

```powershell
mvn --batch-mode --no-transfer-progress dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/pgsql/bin' -Check GroupSend -WithUi -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

Runner dùng migration001–005 trên PG16 riêng; các check khác cũng cần005 vì DAO CLEAR/visibility đã đổi. CI thêm GroupSendCheck và005 rerun/backfill check. Không chạy clean khi runner/PG còn dùng target.

## Kết quả source đóng gói

Maven clean/package Windows BUILD SUCCESS,126 source. ArchitectureCheck5034 edges cùng negative fixtures đạt. Wrapper packaged exit0 và PostgreSQL đã dừng; main source không thay đổi giữa build và kiểm `-SkipBuild`.

Evidence `dist/preflight-d79385f5a903467a8e6d7f4ec9fc6973`; [log](../ai-evidence/member1_24127014/group-send-2026-12-07/packaged.log), [SHA256](../ai-evidence/member1_24127014/group-send-2026-12-07/SHA256SUMS.txt), [ảnh ba UserApp kiểm tự động](../ai-evidence/member1_24127014/group-send-2026-12-07/group-chat.png). Ảnh chụp cửa sổ OWNER nên có cả tin khi thành viên khác vắng; ca UI kiểm riêng người vào lại không thấy tin đó.

| Phần kiểm từ ZIP giải nén | Kết quả |
|---|---|
| Ba role JAR, manifest/entrypoint, jdeps, boundary và hash | PASS |
| R03 fresh/demo/V1 upgrade/backup/rollback/retry | PASS; ledger001–005 và interval backfill/scope trên3 DB |
| Account API / DIRECT hai client JVM riêng | API12; sender6/peer3 PASS |
| M2 groups/activity/spam | Full10/restored4 PASS |
| GROUP thường/rejoin bằng client JAR/lib, không server classes/JDBC | Full7/restored5 PASS: event/retry, trước rời/sau vào lại thấy được, khoảng vắng và search không thấy |
| User/Admin UI login/social/table smoke | User5/Admin3 PASS; executable startup5s riêng, không suy thành full thao tác tay |
| Dump/restore/migration rerun và đổi DB/port | Fingerprint thêm group_history_intervals, hash3 JAR giữ nguyên; account restored3 và ping2 PASS |

ReleaseGroupCheck dùng hai AccountClient trong một JVM check riêng, nói chuyện với Server.jar process qua TLS; đây khác với ba cửa sổ UserApp cùng JVM của UI runner và hai JVM DIRECT sender/peer. Không nhận đã nghiệm thu ba tiến trình User GROUP tương tác tay hoặc E2EE. Các lượt kiểm service ngoài vẫn dùng double không được gọi.

## Còn chờ

Review độc lập quyền/lock/migration/UI, kiểm tay và full RC; G06 mới có một số ca send/kick, chưa nhận đã đủ OWNER lock/leave/mode race/rollback/crash. E2EE/rotation/key store chưa ghép; SMTP/Gemini inbox/model chưa chốt. Không đóng #123/#124 hoặc đổi assignee bằng kết quả check này.
