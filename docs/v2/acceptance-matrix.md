# Ma trận nghiệm thu V2 — #133

Đối chiếu Final Project.pdf trang 2–5. **N = cần triển khai/ghép và nghiệm thu; P = có code trên PR nhưng chưa nghiệm thu bản tích hợp.** Không dùng P làm Done. Lượt khởi tạo 02/12 dựa dev `0abb5ee` và PR account #166 `1016bda`, Admin #154, chat #149/#153/#157–#159, nhóm #155/#165 và DB #168. Chỉ chuyển đạt khi có head RC, lệnh, log/ảnh và người kiểm.

Các API ghi dưới là contract F01 hoặc họ API tương ứng, không phải khẳng định mọi handler đã có trên dev. Ca kiểm trong cột cuối là tiêu chí; tên runner chỉ ghi khi đã có file. Kết quả lịch sử theo PR, không tự nhận đã chạy lại trong lượt matrix.

Cập nhật 04/12: **L = có code và một phần kiểm local trên nhánh anh-completion; chưa nghiệm thu bản tích hợp, chưa tương đương Done.** Chi tiết phạm vi/kết quả và phần chờ ở [anh-completion-status.md](anh-completion-status.md).

Nhánh ghép thử #170/#177: [integration-acceptance.md](integration-acceptance.md). Giữ riêng kết quả bản ghép với log từng PR; các task chưa được đánh Done chỉ từ việc tạo nhánh này.

## Admin — đề trang 2

| Mã | Yêu cầu | Issue / chủ trì | API / màn hình | Mức hiện tại | Ca nghiệm thu tối thiểu |
|---|---|---|---|---|---|
| B1a | Danh sách, lọc tên/username/state, sort tên/ngày | #104 Khoa | ADMIN.USERS.LIST / Users | P #154 | Unicode, trạng thái, cursor/sort, không trùng/mất dòng |
| B1b | Thêm/sửa/xóa | #105 Khoa | ADMIN.USERS.CREATE/UPDATE/SET_STATE | P #154 | Dữ liệu thật; trùng email/username; rollback; xóa mềm |
| B1c | Khóa/mở khóa | #105 Khoa + #99 Anh | ADMIN.USERS.SET_STATE / hai User | P #154 | Revoke sau commit, no-op/unlock; UI và guard |
| B1d | Đặt mật khẩu | #105 Khoa + #99 Anh | ADMIN.USERS.SET_PASSWORD | P #154 | Cũ sai/mới đúng, nhiều socket, rollback không revoke |
| B1e | Lịch sử theo user | #106 Khoa | ADMIN.LOGINS.LIST | P #154 | userId không nhầm sau rename, thứ tự qua tháng/năm |
| B1f | Danh sách bạn theo user | #106 Khoa + #100 Anh | ADMIN.FRIENDS.LIST | P #154 | Account/quan hệ/block/deleted theo contract |
| B2 | Danh sách đăng nhập thời gian/username/họ tên | #106 Khoa | ADMIN.LOGINS.LIST | P #154 | Lọc/phân trang, timezone, không lộ password |
| B3 | Nhóm: sort/filter, thành viên/admin | #122 Khoa | ADMIN.GROUPS.LIST/GET | P #165 | Phân biệt ADMIN hệ thống/nhóm, metadata theo quyền |
| B4 | Spam: sort thời gian/username, filter, khóa | #110 Khoa | ADMIN.SPAM.LIST/RESOLVE | P #165 | Reason cố định/processed_at, chu kỳ sau unlock |
| B5 | Người đăng ký mới theo khoảng, sort/filter | #108 Khoa | ADMIN.REGISTRATIONS.LIST | P #154 | [from,until), timezone, Unicode |
| B6 | Biểu đồ đăng ký theo năm/12 tháng | #108 Khoa | ADMIN.STATS.MONTHLY | P #154 | Đủ 12 tháng, tháng 0, ranh giới năm |
| B7 | Bạn trực tiếp/hai bước, sort/filter/comparator | #107 Khoa | ADMIN.FRIEND_STATS.LIST | P #154 | Quy tắc 2A, không đếm trùng/self/deleted |
| B8 | Hoạt động: mở app, chat người/nhóm, filter | #109 Khoa + #123 Minh | APP.OPEN, ADMIN.ACTIVITY.LIST | P #165 | launchId không đếm trùng, chat thật, khoảng thời gian |
| B9 | Biểu đồ người mở app theo năm | #109 Khoa | ADMIN.STATS.MONTHLY | P #165 | DISTINCT user theo tháng, đủ 12 tháng |

## User — đề trang 3

| Mã | Yêu cầu | Issue / chủ trì | API / màn hình | Mức hiện tại | Ca nghiệm thu tối thiểu |
|---|---|---|---|---|---|
| U1 | Đăng ký | #93/#95 Anh | AUTH.REGISTER / Register | P #141/#147 | RegistrationCheck, AccountUiCheck; lưu thật/validation |
| U2 | Cập nhật hồ sơ | #96 Anh | ACCOUNT.GET/UPDATE / Profile | P #161 | ProfileCheck; lỗi/rollback; save/reopen; không sửa role |
| U3 | Random mật khẩu gửi email | #98 Anh | AUTH.RESET_PASSWORD + LOGIN | L pending/server/UI; chưa có email thật | Email thật; pending10phút; A hoạt động tới kích hoạt B |
| U4 | Đổi mật khẩu | #97 Anh | ACCOUNT.CHANGE_PASSWORD | P #166 | PasswordChangeCheck, AccountUiCheck; current/confirm/revoke |
| U5 | Đăng nhập | #94/#95 Anh | AUTH.LOGIN/LOGOUT | P #142/#147 | Audit commit, rename race, timeout/retry, role/version |
| U6a | Danh sách bạn/filter/online | #100/#103 Anh | FRIENDS.LIST / Social | P đọc #171; L UI/event, chờ nghiệm thu presence | DB thật, filter/visibility/presence đúng quyền |
| U6b | Tìm và gửi yêu cầu kết bạn | #100/#101 Anh | USERS.SEARCH, FRIEND_REQUESTS.SEND | P server #171/#172; L UI tìm/gửi đã có check | Không thấy người block mình; send hai chiều đồng thời |
| U6c | Hủy bạn | #101 Anh | FRIENDS.REMOVE | P server #172; L UI, chờ kiểm thao tác đầy đủ | Actor là một đầu; retry không lặp side effect |
| U6d | Block và hủy bạn, chặn yêu cầu mới | #102 Anh | BLOCKS.ADD/REMOVE/LIST | L S03 Block110/BlockChat25; chưa tích hợp dev | Hai chiều độc lập; unblock không tự khôi phục |
| U7 | Lời mời: filter, accept/reject | #100/#101/#103 Anh | FRIEND_REQUESTS.* | P server #171/#172; L UI, chờ kiểm accept/reject đầy đủ | Người ngoài không accept, accept/block đồng thời |
| U8 | Bạn online/filter/chat/tạo nhóm | #103 Anh + #117 Minh/#120 Khoa | Social → DIRECT/GROUP | N | ID thật, event first/last socket, điều hướng đúng |
| U9 | Tìm username/tên rồi chat/nhóm | #100/#103 Anh | USERS.SEARCH → open/create | P tìm #171; N UI | Block/deleted, lọc Unicode và actor phiên hiện tại |
| U10 | Báo spam người đã chat tới mình | #110 Khoa | SPAM.SUBMIT / dialog | P #165 | Đã nhận DIRECT; không tự report; reason/detail |
| U11a | Chat online thời gian thực | #112/#113/#117/#118 Minh | MESSAGES.SEND / event | P server #153 | Hai client nhận sau commit, reconnect/retry giữ clientMessageId, trạng thái gửi đúng, không duplicate |
| U11b | Offline xem sau | #114/#117 Minh | LIST/ACK | P server #157 | Restart/login lại, không mất tin, cursor đơn điệu |
| U11c | Xem lịch sử | #114/#117 Minh | MESSAGES.LIST | P server #157 | Keyset, visibility, thứ tự ID |
| U11d | Xóa toàn bộ lịch sử của mình | #115/#117 Minh | MESSAGES.CLEAR | P server #158 | Không xóa phía peer; giữ hội thoại từng có tin |
| U11e | Xóa một/vài dòng của mình | #115/#117 Minh | MESSAGES.HIDE | P server #158 | Max100 ID, nguyên tử, quyền, retry |
| U11f | Tìm trong hội thoại và định vị | #116/#117 Minh | SEARCH/AROUND | P server #159 | Đúng message/conversation; không thấy tin ẩn |
| U11g | Tìm toàn bộ và định vị | #116/#117 Minh | SEARCH/AROUND | P server #159 | Không vượt visibility, Unicode/wildcard/cursor |
| U11h | LLM sửa/gợi ý chat | #129–#131 Anh | LLM.CONTEXT/REWRITE/SUGGEST / composer | L backend/composer; chờ provider thật và C07 | Provider thật; timeout/quota; giữ draft; E2EE bị tắt |
| U12a | Tạo nhóm tối thiểu một người khác | #120 Khoa | GROUPS.CREATE | P #155 | Nhóm/member/participant nguyên tử |
| U12b | Đổi tên | #120 Khoa | GROUPS.RENAME | P #155 | Quyền, tên hợp lệ, event sau commit |
| U12c | Thêm thành viên | #121 Khoa | GROUPS.ADD_MEMBERS | P #165 | Không trùng, ACTIVE, biên lịch sử khi vào lại |
| U12d | Gán admin nhóm | #121 Khoa | GROUPS.SET_ROLE | P #165 | Không giả role/OWNER hoặc tự nâng quyền |
| U12e | Xóa thành viên đúng quyền | #121/#124 Khoa | GROUPS.REMOVE_MEMBER | P #165 | MEMBER bị từ chối, send/kick race |
| U12f | Chat nhóm | #123 Minh + #122 Khoa | MESSAGES.SEND / group event | N | Membership/history, offline/broadcast, leave/kick |
| U12g | Mã hóa nhóm | #125–#128 Khoa + Minh | Epoch/envelope + encrypted SEND | P schema #156, N runtime | Client crypto thật, key/nonce/signature, thiếu khóa fail closed |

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

## Mẫu ghi kết quả

S02, PR172 sourceb1fd12a, 03/12/2026: Friendship138/SocialDirectory162 và hồi quy PG16/TLS Windows PASS; CI run47095510164 đạt2/2, Maven73/Architecture2463 + negative. Kiểm barrier SEND/ACCEPT/REJECT/BLOCK, ID thay thế, rollback bốn API, event sau commit và đúng phiên. Không tính API block/UI/#102/#103 hoặc bản dev đã nghiệm thu. Chi tiết: [friendship-actions.md](friendship-actions.md).

S01, PR171 code1417e37, 03/12/2026: PG16/TLS Windows SocialDirectoryCheck157 PASS; JDBC23/Registration97/Authentication100/Lifecycle13/AccountNetwork183/Profile75 PASS. CI run47051208304 đạt2/2. Đã kiểm quyền, visibility, cursor/keyset, snapshot online và race khóa actor; không tính UI social/#101–#103 hoặc bản dev đã đạt. Chi tiết: [social-directory.md](social-directory.md).

### Kiểm nhánh A07 ngày 02/12/2026

PR170 source `ac0f23d`, base tích hợp #169/#154: SessionRevocation81 và RevocationUi38 PASS với PG16/TLS/JavaFX Windows, AccountUi52 PASS. Có no-op/unlock, commit rollback, login mới xen notification, guard mất event và bản nháp riêng theo tài khoản. Maven/Architecture2538 + negative PASS; CI run46905881496 đạt 2/2. Đây là chứng cứ nhánh A07; #154 còn draft, không chuyển các mục B1 hoặc toàn hệ thống sang Done. Chi tiết: [account-session-revocation.md](account-session-revocation.md).

Với mỗi mã: `RC/head — môi trường — lệnh/thao tác — expected/actual — log/ảnh — người kiểm — ngày — pass/fail và lỗi`. Không chỉ ghi “đã xong”. Trạng thái Project theo nghiệm thu/merge thực, có PR chưa đủ Done. Kiểm tay keyboard/resize của Anh còn cần xác nhận riêng trên bản sẵn sàng chạy.
