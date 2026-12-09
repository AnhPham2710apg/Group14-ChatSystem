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
# Checklist hiện hành đối chiếu Final V2 — 08–09/12/2026

Nguồn: Final Project.pdf trang2–5 trong workspace LTUDJ; kế hoạch tổng11/27 và chỉ đạo code-first #186. Head đã được Khoa review222/b6a9bd5 (runtime909f852, ZIP/JAR không đổi), CI4/4 trước bản sửa P3 tại [run48238028003](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48238028003); source, UI và packaged checks có scope riêng. [Kết quả/SHA/log/giới hạn hiện hành](full-rc-progress-2026-12-09.md),[matrix](acceptance-matrix.md),[runbook](rc-acceptance-runbook.md).

57 dòng chức năng =28 Admin +29 User, không là57 task độc lập. Ô RC cuối để trống đến khi có cùng RC/hash và reviewer khác tác giả; task con Done không tự tích cả mục Final V2. Mục hồ sơ vẫn bắt buộc dù đã được hoãn sau code. PDF không ghi ngày giờ hạn nộp cụ thể; mốc12/12 cần đối chiếu hệ thống môn học. Slide không được liệt kê là đầu ra bắt buộc trong PDF này.

Các blocker lỗi thời đã bỏ:217/e3b6a79 APPROVED và đã ghép;220/35c4d4a đã ghép.223 gốc vẫn65825ed; delta recovery đã được Anh sửa trong222/bc47212, GroupUi117 đạt; Khoa đã đọc delta tại b6a9bd5, còn chốt RC độc lập203. Live source40 giữ scope cũ; live RC46 trên cùng ZIP đã đạt09/12 và inbox đã được xác nhận.

## Tiêu chí E2EE bổ sung đã nghiệm thu09/12

- [x] Hai UserApp JVM đồng thời từ cùng ZIP User; Server JAR/PG16 riêng; trao khóa, gửi/giải mã và giữ nháp.
- [x] Kick/rejoin/rotate, mở JVM mới cùng kho khóa; creator-left/historical signer xác minh fingerprint sai/đúng.
- [x] DB backup/restore/rerun001–007, UserApp mới giải mã5 tin có quyền, không thấy gap; ZIP/JAR hash không đổi.
- [ ] Reviewer khác tác giả kiểm delta222 và kiểm chéo RC đã có bằng chứng tự động; chốt hồ sơ/bộ nộp cuối.

[Actual từng phase, hash, log/ảnh và giới hạn](e2ee-userapp-rc-2026-12-09.md). Đây là tick tiêu chí kiểm tự động;57 ô Final RC bên dưới còn chờ nghiệm thu tổng có reviewer. Task #95/#103 đã CLOSED/completed và Project Done sau CI155141a; không tự đóng backend hoặc task cha.

## Full RC mở rộng09/12

- [x] Account UI53, social/group UI103, social/search/AROUND/CLEAR/multi-HIDE156 từ User ZIP.
- [x] Admin UI427 + semantic API43; bổ sung report-lock/revoke/unlock UI27 từ Admin ZIP.
- [x] Admin và hai UserApp E2EE JVM đồng thời, fault6 từ role JARs, DB001–007/restore/port; hashes giữ nguyên.
- [x] Live RC46: Gemini2/SMTP1, reset/activation/revoke và người dùng xác nhận nhận email RC.
- [x] Khoa đã review đọc mã delta recovery/multi-HIDE/Gson/CI trên b6a9bd5; P3 đã có fix và kiểm LiteralPath.
- [ ] Chốt review fix P3 và kiểm chéo RC203; Minh review; hồ sơ/đóng góp/video/tự đánh giá/ZIP cuối.

[Expected/actual, nguồn review và điều kiện Done95/103](full-rc-progress-2026-12-09.md). Live/fault có Server test assembler từ cùng JAR; nhiều API semantic checks không bị gọi là mọi control UI đã được bấm. Các ô Final RC bên dưới vẫn chờ reviewer nghiệm thu tổng.

## Review và trạng thái task đối chiếu09/12

Khoa đã COMMENTED thêm tại b6a9bd5 ngày09/12, đọc recovery/multi-HIDE/Gson/CI và nêu P3 đường dẫn ZIP. P3 đã sửa/kiểm theo báo cáo mới; Khoa vẫn chờ independent RC203 trước khi chốt. Hai review cũ a6a9642/1075755 giữ lịch sử; quyết định PR vẫn CHANGES_REQUESTED. Minh chưa review và request đang pending. Không gọi COMMENTED là APPROVED hoặc suy Khoa đã kiểm3 ZIP.

27 task chi tiết `[V2]` của Anh: **Done7 / In Review18 / In progress2**. Done: #95, #103, #131, #189, #190, #193, #194. Không dùng tỷ lệ task này làm phần trăm57 chức năng. [Bàn giao kiểm chéo và việc còn lại](rc-review-handoff-2026-12-09.md).

Các ô dưới là **Final RC có reviewer**, chưa phải cột “đã có code”. Evidence09/12 được đối chiếu từng hàng; phần source/fixture/API/GUI được ghi riêng. Những biên chưa có kiểm packaged riêng vẫn giữ điều kiện kiểm chéo, không tự nhận đã đạt.

## Admin — trang2

| RC | Mã | Yêu cầu | Kế hoạch/owner | Code/evidence và điều kiện còn lại |
|---|---|---|---|---|
| [ ] | B1a | Danh sách user; lọc tên/username/state; sort tên/ngày tạo | B01 #104 Khoa | Admin UI427 tải bảng; API43 kiểm query/sort/cursor/state. Chờ reviewer kiểm chéo filter/Unicode theo dataset cuối |
| [ ] | B1b | Thêm/cập nhật/xóa user | B02 #105 Khoa | Admin UI427 tạo/sửa/xóa mềm và API kiểm persist; validation/rollback nguồn cũ, chờ reviewer kiểm chéo |
| [ ] | B1c | Khóa/mở khóa | B02/A07 #105/#99 Khoa/Anh | Admin UI427 khóa/mở; spam UI27 xác nhận revoke và login sau unlock; nhiều socket có source Revocation, chờ review tổng |
| [ ] | B1d | Admin cập nhật mật khẩu | B02/A07 #105/#99 Khoa/Anh | Admin UI427 đặt mật khẩu qua form: cũ bị từ chối/mới login được; rollback/revoke source riêng, chờ review tổng |
| [ ] | B1e | Lịch sử đăng nhập theo user | B03 #106 Khoa | Admin API43 chọn đúng userId, có username/fullName/time; UI427 có cột họ tên. Rename/null-user/order biên cần kiểm chéo |
| [ ] | B1f | Danh sách bạn theo user | B03/S01 #106/#100 Khoa/Anh | Admin API43 đúng danh sách bạn của user chọn; quyền/block/deleted có nguồn cũ, chờ review tổng |
| [ ] | B2 | Danh sách login theo thời gian; thời gian/username/họ tên | B03/CODE02 #106/#189 Khoa/Anh | Admin UI427/fullName và API43 audit; #189 Done theo review riêng. Thứ tự toàn bộ/biên thời gian cần reviewer chốt |
| [ ] | B3a | Nhóm: sort tên/thời gian tạo | G04 #122 Khoa | Admin UI427 hiển thị bảng nhóm; API43 NAME_ASC. Các chiều sort/keyset còn cần kiểm chéo |
| [ ] | B3b | Nhóm: lọc tên | G04 #122 Khoa | Admin API43 query tìm đúng nhóm fixture; UI427 hiển thị. Unicode/biên dữ liệu cần kiểm chéo |
| [ ] | B3c | Xem thành viên nhóm | G04 #122 Khoa | Admin UI427 bảng thành viên, API43 detail đúng nhóm hai thành viên; chờ reviewer tổng |
| [ ] | B3d | Xem admin nhóm | G04 #122 Khoa | Admin API43 đúng một OWNER trong detail; nguồn guard phân biệt role hệ thống/nhóm, chờ review tổng |
| [ ] | B4a | Spam: sort thời gian/username | B07 #110 Khoa | Admin UI427 bảng spam; API43 USERNAME_ASC/status. Sort thời gian/hai chiều cần kiểm chéo |
| [ ] | B4b | Spam: lọc thời gian | B07 #110 Khoa | Có from/until nguồn M2; RC09/12 không chứng nhận riêng mọi biên timezone; reviewer kiểm thêm |
| [ ] | B4c | Spam: lọc username | B07 #110 Khoa | Admin API43 username/status chọn đúng report sau dismiss; chờ reviewer kiểm chéo |
| [ ] | B4d | Spam: khóa tài khoản bị báo cáo | B07/B02 #110/#105 Khoa | Spam UI27 khóa qua xác nhận: LOCKED/PROCESSED/revoke, unlock/login mới, report cũ giữ processed; chờ reviewer |
| [ ] | B5 | Danh sách đăng ký mới theo khoảng thời gian | B05 #108 Khoa | Admin API43 date/name đúng hai user mới và khoảng rỗng; giao tháng/năm/timezone còn cần kiểm chéo |
| [ ] | B5a | Đăng ký mới: sort tên/ngày tạo | B05 #108 Khoa | Admin API43 CREATED_ASC/date/name; UI427 bảng. Sort còn lại/paging cần reviewer chốt |
| [ ] | B5b | Đăng ký mới: lọc tên | B05 #108 Khoa | Admin API43 query registrations chọn đúng fixture; Unicode cần kiểm chéo |
| [ ] | B6 | Biểu đồ đăng ký: chọn năm,12 tháng/count | B05 #108 Khoa | Admin UI427 render chart12 tháng, API43 trả12 tháng; tháng0/giao năm cần reviewer kiểm chéo |
| [ ] | B7 | User +2 cột bạn trực tiếp/bạn của bạn | B04 #107 Khoa | Admin API43 direct/two-hop không đếm self/trùng fixture; blocked/deleted có nguồn, chờ review tổng |
| [ ] | B7a | Thống kê bạn: sort tên/ngày tạo | B04 #107 Khoa | Admin UI427 bảng friend stats; sort/paging nguồn cũ, reviewer kiểm chéo artifact |
| [ ] | B7b | Thống kê bạn: lọc tên | B04 #107 Khoa | Admin API43 query/count fixture; reviewer kiểm thêm biên tên |
| [ ] | B7c | Lọc số bạn trực tiếp bằng/nhỏ hơn/lớn hơn N | B04/CODE03 #107/#190 Khoa/Anh | Admin UI427 đủ LT/EQ/GT/LE/GE; API43 kiểm strict/equal biên; #190 Done, còn review RC tổng |
| [ ] | B8 | Hoạt động theo khoảng: mở app/chat người/chat nhóm | B06 #109 Khoa +G05 Minh | Admin API43 có APP.OPEN thật từ UserApp; pair/E2EE kiểm DIRECT/GROUP. Launch-id/retry nguồn riêng, chờ review tổng |
| [ ] | B8a | Hoạt động: sort tên/ngày tạo | B06 #109 Khoa | Admin UI427 bảng activity; sort/keyset còn cần reviewer kiểm chéo |
| [ ] | B8b | Hoạt động: lọc tên | B06 #109 Khoa | Admin API43 query/date activity fixture; chờ reviewer kiểm biên tên |
| [ ] | B8c | Lọc số hoạt động bằng/nhỏ hơn/lớn hơn N | B06/CODE03 #109/#190 Khoa/Anh | Admin UI427 choices LT/EQ/GT/LE/GE; API43 exact subset openCount đúng biên; #190 Done, chờ review tổng |
| [ ] | B9 | Biểu đồ số người mở ứng dụng theo năm/tháng | B06 #109 Khoa | Admin UI427 chart activity12 tháng, API43 đủ12; DISTINCT/tháng0 có nguồn, reviewer kiểm chéo dataset |

B2 không bắt buộc filter tên/thời gian; chỉ yêu cầu thứ tự thời gian và thời gian/username/họ tên. B7c/B8c cần `<`, `=`, `>`; bản hiện tại có LT/EQ/GT, giữ GE/LE và đã kiểm biên.

## User — trang3

| RC | Mã | Yêu cầu | Kế hoạch/owner | Code/evidence và điều kiện còn lại |
|---|---|---|---|---|
| [ ] | U1 | Đăng ký | A01/A03 #93/#95 Anh | User ZIP Account UI53 đăng ký/validation/confirm/login; #95 Done UI, #93 backend còn In Review |
| [ ] | U2 | Cập nhật hồ sơ | A04 #96 Anh | Account UI53 save/cancel/duplicate email/DOB/relogin; ProfileCheck kiểm quyền source riêng; #96 còn In Review |
| [ ] | U3 | Random mật khẩu và gửi email | A06 #98 Anh | Live RC46 cùng hash: form reset, A trước kích hoạt/B kích hoạt/A bị từ chối/revoke/pending0; inbox xác nhận. Lỗi/rate-limit source, #98 In Review |
| [ ] | U4 | Cập nhật mật khẩu | A05 #97 Anh | Account UI53 form đổi mật khẩu/cũ-sai/mới-đúng/revoke; nhiều socket source riêng; #97 In Review |
| [ ] | U5 | Đăng nhập | A02/A03 #94/#95 Anh | Account UI53 login/loading/lỗi/logout/disconnect; #95 UI Done, #94 backend còn review state/role/audit |
| [ ] | U6a | Bạn bè, lọc tên, online/offline | S01/S04 #100/#103 Anh | Social/history UI156 và pair11/7 online/offline; #103 UI Done; source first/last socket cần review backend #100 |
| [ ] | U6b | Tìm tên và gửi lời mời | S01/S02 #100/#101 Anh | History UI156 gửi lời mời, Social103 chọn user thật; visibility/race nguồn riêng, #100/#101 In Review |
| [ ] | U6c | Hủy kết bạn | S02 #101 Anh | History UI156 hủy bạn thật; retry/idempotence nguồn riêng, #101 In Review |
| [ ] | U6d | Block/hủy bạn, không cho gửi lại lời mời | S03 #102 Anh | History UI156 block/unblock và server chặn lời mời sau block; race/hai chiều nguồn riêng, #102 In Review |
| [ ] | U7a | Danh sách lời mời, lọc tên | S01/S04 #100/#103 Anh | History UI156 danh sách lời mời, Social103 search/selection; paging/account quyền nguồn riêng, chờ reviewer |
| [ ] | U7b | Đồng ý/từ chối lời mời | S02 #101 Anh | History UI156 đồng ý/từ chối; forged actor/accept-block source riêng, #101 In Review |
| [ ] | U8 | Bạn online, lọc tên, chat/tạo nhóm | S04/CODE06 #103/#193 Anh +Minh/Khoa | Social103 và pair11/7 chọn đúng online user/chat/group/cancel; #103/#193 Done theo scope riêng, chờ review tổng |
| [ ] | U9 | Tìm username/tên, ẩn người block mình, chat/nhóm | S01/S04 #100/#103 Anh | Social103/history156 search/real ID/open/create/stale picker/revoke; #103 UI Done, #100 backend In Review |
| [ ] | U10 | Báo spam người đã chat tới mình | B07 #110 Khoa | Social103 report từ DIRECT, Admin427 dismiss và spam27 lock; quyền report nguồn M2 riêng, chờ reviewer |
| [ ] | U11a | Chat online thời gian thực | C02/C03/C07/C08 Minh | Pair11/7 và hai UserApp E2EE JVM từ cùng ZIP gửi/nhận/decrypt; chờ review tổng |
| [ ] | U11b | Gửi offline, xem sau | C04/C07 #114/#117 Minh | Fault6 role JAR kiểm offline/unread/ACK/restart/kill-reopen; chờ review tổng |
| [ ] | U11c | Xem lịch sử | C04/C07 #114/#117 Minh | History156/search/AROUND; restored crypto UI22 đọc5 tin có quyền/ẩn gap. Biên cursor nguồn riêng, chờ review tổng |
| [ ] | U11d | Xóa toàn bộ lịch sử phía mình | C05/CODE05 #115/#192 Minh | History156 CLEAR từ AROUND xóa cả80 tin actor/giữ peer; #192 Done, chờ review tổng |
| [ ] | U11e | Xóa một hoặc vài dòng | C05/C07 Minh + Anh tích hợp | History156 HIDE hai dòng không liền nhau giữ dòng giữa/peer83; max100/callback nguồn riêng; Khoa đã đọc delta b6a9bd5; còn chốt RC203 |
| [ ] | U11f | Tìm trong cuộc chat và định vị | C06/C07 #116/#117 Minh | History156 hit ngoài50 dòng, AROUND và giữ draft; hidden/permission nguồn riêng, chờ reviewer |
| [ ] | U11g | Tìm tất cả cuộc chat và định vị | C06/CODE04 #116/#191 Minh | History156 global search xuyên filter/định vị/giữ nháp; #191 Done, chờ review tổng |
| [ ] | U11h | LLM chỉnh/gợi ý chat | L01–L03 #129–#131 Anh | Live RC46 Gemini2: consent/cancel/rewrite/suggest/Apply/no SEND, encrypted guard có source/E2EE. Callback chậm/cũ có fixture135 trên ZIP; #131 Done theo scope L03, backend/RC tổng còn mở |
| [ ] | U12a | Tạo nhóm có tối thiểu1 người khác | G02 #120 Khoa | Social103 chọn đúng real IDs/cancel/create; E2EE nhiều JVM nhóm có thành viên khác; chờ review tổng |
| [ ] | U12b | Đổi tên nhóm | G02 #120 Khoa | GroupUi117/source kiểm rename/event; RC mới không chứng nhận riêng mọi peer/state; reviewer kiểm chéo |
| [ ] | U12c | Thêm thành viên | G03 #121 Khoa | E2EE cùng ZIP cấp epoch/kick/rejoin/history intervals; chờ review delta/reviewer tổng |
| [ ] | U12d | Gán admin nhóm | G03 #121 Khoa | GroupUi117/source role guards, Admin API43 phân biệt OWNER; reviewer kiểm thao tác gán admin trên RC |
| [ ] | U12e | Xóa thành viên chỉ admin được làm | G03/G06 #121/#124 Khoa | E2EE cùng ZIP kick/rejoin; races source/CI riêng kiểm SEND/kick/leave/OWNER-lock; chờ reviewer delta |
| [ ] | U12f | Chat nhóm | G05 #123 Minh | Social103 nhóm thường; E2EE owner46/member24/reopen17/creator-left27/restored22; fault6 retry/offline; chờ reviewer |
| [ ] | U12g | Mã hóa nhóm | E01–E04 Khoa/Minh + Anh tích hợp | Hai UserApp JVM đồng thời, sai/đúng fingerprint, rotate/rejoin/creator-left/restore đạt cùng ZIP; Khoa đã đọc recovery/Gson/CI tại b6a9bd5; review fix P3/RC tổng còn mở |

## Hồ sơ/ZIP nộp — trang4–5

| Nộp | Bắt buộc | Đã thấy | Điều kiện còn lại |
|---|---|---|---|
| [ ] | Git và mỗi thành viên có commit | Có commit của cả3 trong refs local; ảnh Git có ởdocs/v1/git-commits/{anh,khoa,minh} | Chọn ảnh phù hợp bản cuối và đưa đúng thư mục git trong ZIP; số commit không là tỷ lệ đóng góp |
| [ ] | ZIP cósrc chạy được của2 phân hệ | Có source User/Admin/Server | Chưa có ZIP Final V2 được nghiệm thu đủsrc/release/script/git/report |
| [ ] | release có ít nhất Admin.jar/User.jar | Có build3 role JAR và role ZIP preflight | Đóng cùng RC/hash; Server.jar là phần kiến trúc nhóm cần kèm để chạy |
| [ ] | File config sửa DB/kết nối là chạy được JAR | Cùng RC09/12 đổi DB/port qua API, hash giữ nguyên; crypto UI restore cùng endpoint | Kiểm lại trên final RC; User/Admin chỉ nhận config client, DB credentials ởServer |
| [ ] | script tạo CSDL | R03/RC09/12 fresh/upgrade/rollback/rerun001–007 và restore đạt; script có sẵn | Đưa schema/migrations đúng RC và kiểm fresh/upgrade/restore trênartifact cuối |
| [ ] | git chứa ảnh commit từng người | Có ảnh V1 của cả3 | Chưa kiểm vị trí/tính cập nhật trong ZIP Final V2 |
| [ ] | Báo cáo: thông tin nhóm | Có tài liệu nhóm/nháp | Ghép vào báo cáo cuối, đúng thành viên/MSSV |
| [ ] | Báo cáo: công việc mỗi người | Có phân công/nguồn code/nháp | Xác nhận nội dung theo thực tế cuối |
| [ ] | Báo cáo: bảng đóng góp tổng100 | Nháp đang “chờ xác nhận” | Cả3 tự xác nhận; không suy từ commits hoặc đểAI tự điền |
| [ ] | Báo cáo: chức năng/kỹ thuật nổi bật/làm thêm | Có nháp kỹ thuật | Chỉ mô tả phần đã chạy, phân biệt thiết kế và hiện thực |
| [ ] | Báo cáo: thiết kế hệ thống | Có system-design-current/architecture | Cập nhật theo RC có crypto, tránh sơ đồ baseline185 lỗi thời |
| [ ] | Báo cáo: thiết kế CSDL | Có schema/ERD/tài liệu | Cập nhật migrations001–007 và quan hệ/device/epoch/history |
| [ ] | Báo cáo: hướng dẫn sử dụng có ảnh | Có ảnh09/12 account/social/Admin/LLM và E2EE riêng, hướng dẫn trong report draft | Bổ sung đủ luồng và ảnh đúng RC, đặc biệt E2EE/reset/LLM |
| [ ] | Link YouTube demo | Chưa xác minh link V2 cuối trong phạm vi đã đọc | Quay sau code ổn định, link mở được và demo đủ chức năng |
| [ ] | Link GitHub | Có repo/Project links | Gắn link repo/tag/SHA trong báo cáo cuối |
| [ ] | Báo cáo tự đánh giá đúng mẫu | Issue137 còn mở; chưa thấy bản V2 hoàn chỉnh đúng mẫu trong source đã đọc | Lấy mẫu môn, từng người điền/xác nhận, kèm gói cuối |
| [ ] | ZIP đúng cấu trúc, báo cáo đủ nội dung | Hiện chỉ role preflight ZIP | Minh206 code bundle rồi138 full submission; Anh135/205 kiểm hash/cấu trúc/run; không dùng ZIP role thay ZIP nộp |

## Phần việc của Anh đã tiến triển

Task #95/#103 đã Done theo scope UI, cùng #189/#190/#193/#194; các task con193/194 có review/test khác tác giả ở207/208 và các kiểm mới:CodeAUi496, ProviderBoundary12, ServerSecret27, live40 và scan theo phạm vi. Các điều kiện bàn giao được ghi riêng khi cập nhật issue; COMMENTED không bị đổi thành APPROVED toànPR.195/197/201 có review độc lập và primitive/backend/fault checks tương ứng. Parents account/social/LLM và188/133/202/205/135/136 vẫn cần scope review/RC/hồ sơ của mình.

Ưu tiên còn lại: reviewer độc lập cho delta recovery/multi-HIDE/Gson/CI/acceptance222 → encrypted UserApp hai JVM cùng ZIP candidate đã đạt; live RC46/inbox đã đạt; còn RC được reviewer chốt → chốt code bundle → report/ảnh/git/video/tự đánh giá → ZIP nộp/hash. Không tự approve222, merge dev/main, điền đóng góp hoặc nộp bài.
