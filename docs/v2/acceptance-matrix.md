<!-- CURRENT-REQUESTED-REVIEWS-20261209 -->
> Review hiện hành09/12: Khoa đã COMMENTED đúng848f421, xác nhận fix P3/native psql và kiểm PowerShell riêng; chưa có DB acceptance độc lập203 hoặc APPROVED. Anh đã xử lý14review request (8log approve/3code changes requested/3draft comment), còn0request cho Anh; chuẩn bị portable RC kit đúng3ZIP/source848f421, chưa xác nhận đã chuyển được sang máy Khoa. [Review/kit/evidence/giới hạn](review-progress-2026-12-09.md). Các snapshot dưới giữ lịch sử; task tổng chưa Done, hồ sơ vẫn để sau code.
<!-- /CURRENT-REQUESTED-REVIEWS-20261209 -->

<!-- CURRENT-ANH-SCOPE-20261209 -->
> Ưu tiên code theo chỉ đạo mới: #131 Done theo scope composer, #133/#135/#202/#205 In Review; #136/báo cáo/video/tự đánh giá/slide để sau, không chặn task code. Anh7 Done/18 In Review/2 In progress. [Tiêu chí Done L03](anh-scope-done-2026-12-09.md) · [Native psql và kiểm lỗi SMTP từ JAR](native-psql-acceptance-2026-12-09.md). Không đóng cha/E04/RC tổng hoặc nhận hồ sơ đã xong; số cũ bên dưới giữ lịch sử.
<!-- /CURRENT-ANH-SCOPE-20261209 -->
<!-- CURRENT-P3-LITERAL-20261209 -->
> Review mới: Khoa COMMENTED đúng b6a9bd5 (recovery/multi-HIDE/Gson/CI); P3 LiteralPath đã sửa và kiểm354 trên mỗi PowerShell7/5.1, full RC PowerShell7 với3 ZIP [RC] đạt. [Fix/log/giới hạn](literal-rc-paths-2026-12-09.md). Khoa còn chờ independent RC203 để chốt; Minh chưa review. Lượt full legacy5.1 dừng ở native psql NOTICE, giữ FAIL riêng. Không thêm live/đổi runtime; task tổng chưa Done.
<!-- /CURRENT-P3-LITERAL-20261209 -->
> Tiếp tục #131 ngày09/12: [callback chậm trên ZIP RC](llm-composer-rc-2026-12-09.md) đạt135 assertions/5 ca âm bằng fixture, default fixture46 vẫn đạt; không thêm live, không đổi ứng dụng/ZIP. #131 chuyển In Review, chưa Done; tổng task chi tiết Anh6 Done/15 In Review/6 In progress. Các snapshot review/CI/count trước đó giữ đúng head/lượt đã ghi.
> Cập nhật09/12: account/social/history/Admin/fault/restore từ cùng ZIP đã đạt; live RC46 đạt một lượt riêng cùng hash và người dùng đã nhận email. [Báo cáo full RC và scope/review](full-rc-progress-2026-12-09.md). Còn review độc lập222 và hồ sơ/kiểm chéo chung.

> Cập nhật09/12: hai UserApp JVM đồng thời từ cùng ZIP candidate đã đạt trao khóa/gửi/giải mã, kick–rejoin, mở JVM mới/cùng kho khóa, creator-left và DB restore/rerun001–007. [nghiệm thu E2EE nhiều UserApp JVM09/12](e2ee-userapp-rc-2026-12-09.md). Chưa có review Minh/Khoa trên155141a; full RC/live cùng artifact đã đạt tự động, còn review/kiểm chéo và hồ sơ.

> Cập nhật hiện hành: chuỗi backend217/218/221 và UI223 đã ghép vào nhánh222; bản sửa historical signer của Anh ởbc47212, dependency đồng bộ tại909f852. PR223 gốc vẫn65825ed/Changes requested; không tự approve bản sửa do mình viết. [Kết quả, SHA và giới hạn](e2ee-integration-progress-2026-12-08.md).
>
> Source: Device59, Send46, E03 33, G06 thường29, encrypted races23, RetryOffline6 JVM riêng, GroupUi117, DirectUi81 đạt theo từng lượt. Live UserApp Gemini+SMTP40 đạt sau một lượt được người dùng cho phép. Các kết quả này chưa thay reviewer độc lập hoặc full RC/ZIP cuối. Các số07/12 bên dưới là lịch sử theo đúng scope.

# Ma trận nghiệm thu V2 — #133

Các số kiểm lịch sử07/12 bên dưới thuộc base #185 `0e65f9a` và acceptance `39677a7`/`515a5bc`; các dòng được cập nhật08/12 ghi rõ source/evidence mới. Đối chiếu checklist Final Project.pdf trang2–5 đã dùng trong kế hoạch. Trạng thái local không thay nghiệm thu RC hoặc merge dev/main.

**L = có code và bằng chứng kiểm cục bộ (mới hoặc được dẫn từ #185 trước đó); P = một phần/luồng chưa nghiệm thu; B = thiếu hành vi bắt buộc hoặc còn ca chặn.** Không dùng L làm Done. Cột cuối là tiêu chí phải đạt, không phải toàn bộ đã chạy. Chi tiết lệnh/log/SHA/người kiểm và đủ 19 task Anh: [kết quả thực hiện](anh-completion-status.md). Snapshot đầy đủ 52 task: [audit](v2-completion-audit-2026-12-07.md). Phân công/hạn 08/12: [kế hoạch](v2-finish-plan-2026-12-08.md).

Fresh run của Anh: backend account/social/reset/LLM với PG16/TLS; AccountUi54, RevocationUi38, CompletionUi40; release preflight bổ sung hai UserApp/JVM khác PID từ ZIP giải nén, gửi/nhận/presence/draft. SMTP/LLM trong các regression/preflight cũ là double hoặc không được gọi. Lượt live mới riêng tại `15752ea` đã đạt Gemini rewrite/suggest và SMTP submission/backend reset (10/10), người dùng đã xác nhận nhận thư; xem [bằng chứng live](live-services-acceptance-2026-12-07.md). Các hàng Admin/GROUP khác tiếp tục dẫn bằng chứng code/#185 hoặc packaged, không nhận là vừa chạy lại mọi thao tác UI.

## Đính chính sau khi đọc trực tiếp đề gốc ngày 07/12

Đã đọc/render đầy đủ trang 2–5 của Final Project.pdf. B2 yêu cầu danh sách login theo thời gian và có thời gian/username/họ tên; **không yêu cầu filter login theo tên hoặc khoảng thời gian**. Nhận định trước coi các filter đó là bắt buộc của đề là sai; filter vẫn là scope nội bộ nhóm đã lên kế hoạch, không dùng riêng việc thiếu filter để kết luận thiếu B2. Lượt code 08/12 đã thêm fullName API/UI; AdminFinalCheck 74 đạt trên PG16/TLS. Tên là tên hiện tại của user liên kết, attemptedUsername giữ tên lúc đăng nhập.

B7c/B8c ghi bằng/nhỏ hơn/lớn hơn; base cũ chỉ EQ/LE/GE; code 08/12 bổ sung LT/GT, giữ GE/LE tương thích và đã kiểm biên/phân trang trong AdminFinalCheck 74. U8/U9: code 08/12 nối người đang online/kết quả tìm vào form tạo nhóm thật; CodeAUi56 đã kiểm chọn sẵn user, hủy/tạo, nút cũ và giữ nháp. Chờ review và RC. [Audit API key và checklist final](api-key-and-final-v2-audit-2026-12-07.md).

## Gate còn mở sau full RC tự động

| Mức | Yêu cầu | Owner / task | Đầu ra cần bổ sung |
|---|---|---|---|
| Review/RC | E2EE và rotation | Khoa/Minh/Anh #125–#128/#202 | Backend và UI đã ghép; recovery/rotation/history source đạt. Khoa đã đọc delta recovery tại b6a9bd5; còn fix P3 được chốt và independent artifact203 |
| RC | Live UI/RC cuối | Anh #98/#129–#131 | Live RC46 cùng User/Server ZIP đã đạt Gemini rewrite/suggest, SMTP reset/activation/revoke; inbox RC đã xác nhận. Còn reviewer chốt tổng |
| Review | Họ tên trong danh sách đăng nhập | Anh #189, Minh review; cha #106 Khoa | 189 đã Done, source/review/AdminFinal74 đạt; còn RC tổng. Filter tên/thời gian là phần nhóm thêm |
| Review/RC | So sánh thống kê đúng biên | Anh #190; cha #107/#109 Khoa | Đã có LT/EQ/GT và kiểm biên/phân trang AdminFinal74 trên222; 190 đã Done; còn RC tổng |
| Review/RC | Search toàn bộ | Minh #116/#191 | #209 đã ghép222; DirectChatUi73 kiểm hit ngoài trang/bộ lọc, draft và quyền; còn RC |
| Review/RC | CLEAR phạm vi toàn bộ | Minh #115/#192 | #209 đã ghép222; DirectChat39/Ui73 kiểm snapshot server, trang cũ và phía peer; còn RC |
| Đã sửa/source đạt | Khóa đồng thời MINE/PREPARE | Minh #196, PR217/e3b6a79 | APPROVED; Device59 + mutation khóa cũ FAIL40P01; đã vào222. Không tiếp tục xem head a7c4220 là blocker hiện hành |
| Review/RC | Phục hồi khóa lịch sử trong UI | Khoa #198; delta tích hợp Anh bc47212 | MINE-authorized historical signer + OOB fingerprint; GroupUi117 và09/12 hai UserApp JVM cùngZIP/restore đạt creator-left/reopen/same-device, sai fingerprint/ẩn gap/rotate. Khoa đã đọc delta b6a9bd5; còn chốt RC203 |
| RC | Retry sau đổi mode | Minh #197, PR218/dcf12b1 | Send46 và RetryOffline6 trên chuỗi tích hợp đạt; không tăng row/quota. Cần cùng RC/hash cuối |
| Review/RC | Inventory gói khi tái sử dụng output | Minh #204, PR220/35c4d4a | Đã mergeff18acb trong222, regression22 đạt. Khoa cần re-review head mới sau finding1075755 |
| Review/RC | Race/integration cuối | Khoa/Minh/Anh #124/#118/#202 | Regular G06 29 + encrypted SEND/kick/leave/OWNER-lock 23 qua row barrier đạt; fault6 JVM riêng đạt; review/RC còn riêng |
| P0 | Review và RC | Anh/cả nhóm #135 | Review khác tác giả, đúng dependency; ZIP cuối nhất quán SHA/hash |
| P1 | Hồ sơ cuối | Anh/Khoa/Minh #136–#138 | Báo cáo/video/tự đánh giá/xác nhận/ZIP và biên nhận thật |

## Evidence hiện hành cho từng chức năng

[Checklist57 dòng](final-v2-checklist.md) hiện đối chiếu từng yêu cầu với UI/API/source đúng scope09/12; ưu tiên cột evidence đó khi đọc các số kiểm lịch sử trong bảng dưới. Bảng dưới giữ contract/ca tối thiểu, không xác nhận mọi ca đã kiểm packaged. Head155141a CI4/4, #95/#103 Done; [bàn giao review và task](rc-review-handoff-2026-12-09.md).

## Admin — đề trang 2

| Mã | Yêu cầu | Issue / chủ trì | API / màn hình | Mức hiện tại | Ca nghiệm thu tối thiểu |
|---|---|---|---|---|---|
| B1a | Danh sách, lọc tên/username/state, sort tên/ngày | #104 Khoa | ADMIN.USERS.LIST / Users | L: code/kiểm local; chờ review RC | Unicode, trạng thái, cursor/sort, không trùng/mất dòng |
| B1b | Thêm/sửa/xóa | #105 Khoa | ADMIN.USERS.CREATE/UPDATE/SET_STATE | L: AdminM1/Network; chờ review RC | Dữ liệu thật; trùng email/username; rollback; xóa mềm |
| B1c | Khóa/mở khóa | #105 Khoa + #99 Anh | ADMIN.USERS.SET_STATE / hai User | L: Revocation81/UI38 + packaged API | Revoke sau commit, no-op/unlock; UI và guard |
| B1d | Đặt mật khẩu | #105 Khoa + #99 Anh | ADMIN.USERS.SET_PASSWORD | L: Revocation81/UI38 + packaged API | Cũ sai/mới đúng, nhiều socket, rollback không revoke |
| B1e | Lịch sử theo user | #106 Khoa | ADMIN.LOGINS.LIST | L: targetUserId + fullName; chờ review RC | userId không nhầm sau rename, thứ tự qua tháng/năm |
| B1f | Danh sách bạn theo user | #106 Khoa + #100 Anh | ADMIN.FRIENDS.LIST | L: code/kiểm local; chờ review RC | Account/quan hệ/block/deleted theo contract |
| B2 | Danh sách đăng nhập theo thời gian, có username/họ tên | #106 Khoa | ADMIN.LOGINS.LIST | L: code fullName và AdminFinal74; CodeAUi56 đạt; chờ RC tổng | Đủ thời gian/username/họ tên và đúng thứ tự; filter là phần nội bộ thêm |
| B3 | Nhóm: sort/filter, thành viên/admin | #122 Khoa | ADMIN.GROUPS.LIST/GET | L: M2 trước đó + packaged; chưa full UI RC | Phân biệt ADMIN hệ thống/nhóm, metadata theo quyền |
| B4 | Spam: sort thời gian/username, filter, khóa | #110 Khoa | ADMIN.SPAM.LIST/RESOLVE | L: M2 trước đó + packaged; chờ RC | Reason cố định/processed_at, chu kỳ sau unlock |
| B5 | Người đăng ký mới theo khoảng, sort/filter | #108 Khoa | ADMIN.REGISTRATIONS.LIST | L: code/kiểm local; chờ RC | [from,until), timezone, Unicode |
| B6 | Biểu đồ đăng ký theo năm/12 tháng | #108 Khoa | ADMIN.STATS.MONTHLY | L: code/kiểm local; chờ RC | Đủ 12 tháng, tháng 0, ranh giới năm |
| B7 | Bạn trực tiếp/hai bước, sort/filter/comparator | #107 Khoa | ADMIN.FRIEND_STATS.LIST | L: LT/EQ/GT và GE/LE, AdminFinal74 + CodeAUi56; chờ RC tổng | Quy tắc 2A; `=`, `<`, `>` đúng biên, không đếm trùng/self/deleted |
| B8 | Hoạt động: mở app, chat người/nhóm, filter | #109 Khoa + #123 Minh | APP.OPEN, ADMIN.ACTIVITY.LIST | L: LT/EQ/GT và GE/LE, AdminFinal74 + CodeAUi56; chờ RC tổng | Launch không trùng, chat thật, thời gian và `=`, `<`, `>` đúng biên |
| B9 | Biểu đồ người mở app theo năm | #109 Khoa | ADMIN.STATS.MONTHLY | L: code/kiểm local; chờ RC | DISTINCT user theo tháng, đủ 12 tháng |

## User — đề trang 3

| Mã | Yêu cầu | Issue / chủ trì | API / màn hình | Mức hiện tại | Ca nghiệm thu tối thiểu |
|---|---|---|---|---|---|
| U1 | Đăng ký | #93/#95 Anh | AUTH.REGISTER / Register | L: Registration97/AccountUi54 | RegistrationCheck, AccountUiCheck; lưu thật/validation |
| U2 | Cập nhật hồ sơ | #96 Anh | ACCOUNT.GET/UPDATE / Profile | L: Profile75/AccountUi54/packaged | ProfileCheck; lỗi/rollback; save/reopen; không sửa role |
| U3 | Random mật khẩu gửi email | #98 Anh | AUTH.RESET_PASSWORD + LOGIN | L: SMTP/backend live + nhận thư; chờ RC | Email thật; pending10phút; A hoạt động tới kích hoạt B |
| U4 | Đổi mật khẩu | #97 Anh | ACCOUNT.CHANGE_PASSWORD | L: Password50/AccountUi54/Revocation | PasswordChangeCheck, AccountUiCheck; current/confirm/revoke |
| U5 | Đăng nhập | #94/#95 Anh | AUTH.LOGIN/LOGOUT | L: Auth100/Network171/AccountUi54 | Audit commit, rename race, timeout/retry, role/version |
| U6a | Danh sách bạn/filter/online | #100/#103 Anh | FRIENDS.LIST / Social | L: Directory169/UI/pair-JVM presence | DB thật, filter/visibility/presence đúng quyền |
| U6b | Tìm và gửi yêu cầu kết bạn | #100/#101 Anh | USERS.SEARCH, FRIEND_REQUESTS.SEND | L: Directory169/Friendship138/UI | Không thấy người block mình; send hai chiều đồng thời |
| U6c | Hủy bạn | #101 Anh | FRIENDS.REMOVE | L: Friendship138/CompletionUi40 | Actor là một đầu; retry không lặp side effect |
| U6d | Block và hủy bạn, chặn yêu cầu mới | #102 Anh | BLOCKS.ADD/REMOVE/LIST | L: Block110/UI/packaged | Hai chiều độc lập; unblock không tự khôi phục |
| U7 | Lời mời: filter, accept/reject | #100/#101/#103 Anh | FRIEND_REQUESTS.* | L: Friendship138/CompletionUi40 | Người ngoài không accept, accept/block đồng thời |
| U8 | Bạn online/filter/chat/tạo nhóm | #103 Anh + #117 Minh/#120 Khoa | Social → DIRECT/GROUP | L: social online → form chọn sẵn/tạo/hủy, CodeAUi56; chờ review RC | ID thật, event first/last socket, điều hướng đúng |
| U9 | Tìm username/tên rồi chat/nhóm | #100/#103 Anh | USERS.SEARCH → open/create | L: kết quả tìm → form chọn sẵn/group thật, CodeAUi56; chờ review RC | Block/deleted, lọc Unicode và actor phiên hiện tại |
| U10 | Báo spam người đã chat tới mình | #110 Khoa | SPAM.SUBMIT / dialog | L: M2 trước đó + packaged; chờ RC | Đã nhận DIRECT; không tự report; reason/detail |
| U11a | Chat online thời gian thực | #112/#113/#117/#118 Minh | MESSAGES.SEND / event | L: DIRECT API + hai UserApp/JVM | Hai client nhận sau commit, reconnect/retry giữ clientMessageId, trạng thái gửi đúng, không duplicate |
| U11b | Offline xem sau | #114/#117 Minh | LIST/ACK | L: DIRECT + restored; chờ full fault RC | Restart/login lại, không mất tin, cursor đơn điệu |
| U11c | Xem lịch sử | #114/#117 Minh | MESSAGES.LIST | L: DIRECT history/packaged; chờ RC | Keyset, visibility, thứ tự ID |
| U11d | Xóa toàn bộ lịch sử của mình | #115/#117/#192 Minh | MESSAGES.CLEAR | L:209 đã ghép222; DirectChat39/Ui73 kiểm watermark/trang cũ; chờ RC | Không xóa phía peer; giữ hội thoại từng có tin |
| U11e | Xóa một/vài dòng của mình | #115/#117 Minh; delta Anh bc47212 | MESSAGES.HIDE / multi-selection | L: chọn nhiều và DirectUi81 đạt hai dòng không liền nhau, giữ peer; chờ review/RC | Tối đa100 ID; actor-local, giữ unselected/peer, callback không lẫn chat |
| U11f | Tìm trong hội thoại và định vị | #116/#117 Minh | SEARCH/AROUND | L: API/UI; chờ RC | Đúng message/conversation; không thấy tin ẩn |
| U11g | Tìm toàn bộ và định vị | #116/#117/#191 Minh | SEARCH/AROUND | L:209 đã ghép222; DirectChatUi73 kiểm hit ngoài trang/bộ lọc; chờ RC | Không vượt visibility, Unicode/wildcard/cursor |
| U11h | LLM sửa/gợi ý chat | #129–#131 Anh | LLM.CONTEXT/REWRITE/SUGGEST / composer | L: live UserApp40 đạt rewrite/suggest/consent/cancel/apply; chờ review/RC | Không tự SEND, giữ draft/stale; nhóm mã hóa chặn LLM |
| U12a | Tạo nhóm tối thiểu một người khác | #120 Khoa | GROUPS.CREATE | L: code/kiểm local; chờ RC | Nhóm/member/participant nguyên tử |
| U12b | Đổi tên | #120 Khoa | GROUPS.RENAME | L: code/kiểm local; chờ RC | Quyền, tên hợp lệ, event sau commit |
| U12c | Thêm thành viên | #121 Khoa | GROUPS.ADD_MEMBERS | L: interval005/packaged; chờ RC | Không trùng, ACTIVE, biên lịch sử khi vào lại |
| U12d | Gán admin nhóm | #121 Khoa | GROUPS.SET_ROLE | L: code/kiểm local; chờ RC | Không giả role/OWNER hoặc tự nâng quyền |
| U12e | Xóa thành viên đúng quyền | #121/#124 Khoa | GROUPS.REMOVE_MEMBER | L: quyền có; G06 WIP chưa tích hợp | MEMBER bị từ chối, send/kick race |
| U12f | Chat nhóm | #123 Minh + #122 Khoa | MESSAGES.SEND / group event | L: GROUP thường packaged; chờ RC | Membership/history, offline/broadcast, leave/kick |
| U12g | Mã hóa nhóm | #125–#128 Khoa/Minh + Anh tích hợp | KeyClient/GroupChatCrypto/epoch/encrypted SEND | L: Device59/Send46/GroupUi117/epoch33/race23/fault6; chờ review/RC | OOB verification; fail closed; rejoin gap; creator-left recovery; rotation/revoke |

## Kỹ thuật và bản nộp — đề trang 4–5

| Cửa kiểm | Owner / issue | Chứng cứ yêu cầu |
|---|---|---|
| Phân tầng | Anh #87/#133, cả ba sửa miền mình | ArchitectureCheck bytecode + negative fixture; backend compile không JavaFX; sơ đồ class/sequence |
| Thread/network/TLS | Minh #89–#91/#118 | TLS negative cert, frame/EOF/timeouts, slow peer, shutdown, response đảo thứ tự, UI phản hồi |
| Transaction/quyền | Chủ miền + #133 | Rollback/deferred commit, actor giả, concurrency barrier, event sau commit |
| Session/cache | Anh #99 | Admin thật + hai User, mất event, callback cũ, đổi account không lộ dữ liệu |
| DB release | Khoa #92/#134 | Fresh/upgrade/rerun/backup/restore; lỗi migration rollback, ledger và dữ liệu V1 |
| JAR/cấu hình | Minh #132, Anh #135 | Server/User/Admin từ ZIP; đổi cấu hình không rebuild; không thiếu class/resource/native |
| Git từng người | Khoa #137, mỗi người xác nhận | Ảnh commit và commit thật; không suy từ tỷ lệ hoặc ảnh UI |
| Báo cáo nhóm/phân công/đóng góp | Anh #136, cả ba | Tổng100; nội dung từng người xác nhận, code/ảnh theo cùng RC |
| Thiết kế hệ thống/DB và kỹ thuật nổi bật | Anh/Khoa/Minh #136 | Sơ đồ phân tầng/thread/network/transaction, schema hiện hành, mô tả đúng implementation |
| Hướng dẫn có ảnh/video/GitHub | #136/#137 | Link YouTube thực, ảnh theo RC và thao tác chạy thật |
| Tự đánh giá/AI | #137, từng thành viên | Mẫu tự đánh giá và khai báo/evidence có thật, không nhận test trợ lý là tự test |
| ZIP cuối/hash/biên nhận | Minh #138, Anh #135 | Cấu trúc src/release/script/git/report đúng đề; hash artifact đã nghiệm thu |

## Kết quả lịch sử trước lượt 07/12 (không phải chạy lại)

S02, PR172 sourceb1fd12a, 03/12/2026: Friendship138/SocialDirectory162 và hồi quy PG16/TLS Windows PASS; CI run47095510164 đạt2/2, Maven73/Architecture2463 + negative. Kiểm barrier SEND/ACCEPT/REJECT/BLOCK, ID thay thế, rollback bốn API, event sau commit và đúng phiên. Không tính API block/UI/#102/#103 hoặc bản dev đã nghiệm thu. Chi tiết: [friendship-actions.md](friendship-actions.md).

S01, PR171 code1417e37, 03/12/2026: PG16/TLS Windows SocialDirectoryCheck157 PASS; JDBC23/Registration97/Authentication100/Lifecycle13/AccountNetwork183/Profile75 PASS. CI run47051208304 đạt2/2. Đã kiểm quyền, visibility, cursor/keyset, snapshot online và race khóa actor; không tính UI social/#101–#103 hoặc bản dev đã đạt. Chi tiết: [social-directory.md](social-directory.md).

### Kiểm nhánh A07 ngày 02/12/2026

PR170 source `ac0f23d`, base tích hợp #169/#154: SessionRevocation81 và RevocationUi38 PASS với PG16/TLS/JavaFX Windows, AccountUi52 PASS. Có no-op/unlock, commit rollback, login mới xen notification, guard mất event và bản nháp riêng theo tài khoản. Maven/Architecture2538 + negative PASS; CI run46905881496 đạt 2/2. Đây là chứng cứ nhánh A07; #154 còn draft, không chuyển các mục B1 hoặc toàn hệ thống sang Done. Chi tiết: [account-session-revocation.md](account-session-revocation.md).

Với mỗi mã: `RC/head — môi trường — lệnh/thao tác — expected/actual — log/ảnh — người kiểm — ngày — pass/fail và lỗi`. Không chỉ ghi “đã xong”. Trạng thái Project theo nghiệm thu/merge thực, có PR chưa đủ Done. Kiểm tay keyboard/resize của Anh còn cần xác nhận riêng trên bản sẵn sàng chạy.
