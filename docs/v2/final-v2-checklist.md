# Checklist hiện hành đối chiếu Final V2 — 08–09/12/2026

Nguồn: Final Project.pdf trang2–5 trong workspace LTUDJ; kế hoạch tổng11/27 và chỉ đạo code-first #186. Bản tích hợp222/ebe5e00 (runtime909f852), CI4/4; source, UI và packaged checks có scope riêng. [Kết quả/SHA/log/giới hạn](e2ee-integration-progress-2026-12-08.md),[matrix](acceptance-matrix.md),[runbook](rc-acceptance-runbook.md).

57 dòng chức năng =28 Admin +29 User, không là57 task độc lập. Ô RC cuối để trống đến khi có cùng RC/hash và reviewer khác tác giả; task con Done không tự tích cả mục Final V2. Mục hồ sơ vẫn bắt buộc dù đã được hoãn sau code. PDF không ghi ngày giờ hạn nộp cụ thể; mốc12/12 cần đối chiếu hệ thống môn học. Slide không được liệt kê là đầu ra bắt buộc trong PDF này.

Các blocker lỗi thời đã bỏ:217/e3b6a79 APPROVED và đã ghép;220/35c4d4a đã ghép.223 gốc vẫn65825ed; delta recovery đã được Anh sửa trong222/bc47212, GroupUi117 đạt nhưng phải được người khác review. Live source40 giữ scope cũ; live RC46 trên cùng ZIP đã đạt09/12 và inbox đã được xác nhận.

## Tiêu chí E2EE bổ sung đã nghiệm thu09/12

- [x] Hai UserApp JVM đồng thời từ cùng ZIP User; Server JAR/PG16 riêng; trao khóa, gửi/giải mã và giữ nháp.
- [x] Kick/rejoin/rotate, mở JVM mới cùng kho khóa; creator-left/historical signer xác minh fingerprint sai/đúng.
- [x] DB backup/restore/rerun001–007, UserApp mới giải mã5 tin có quyền, không thấy gap; ZIP/JAR hash không đổi.
- [ ] Reviewer khác tác giả kiểm head222 mới; full RC/live UI đúng artifact và các phần còn lại.

[Actual từng phase, hash, log/ảnh và giới hạn](e2ee-userapp-rc-2026-12-09.md). Đây là tick tiêu chí kiểm tự động;57 ô Final RC bên dưới còn chờ nghiệm thu tổng có reviewer. Không có task toàn phần mới đủ Done trong lượt này.

## Full RC mở rộng09/12

- [x] Account UI53, social/group UI103, social/search/AROUND/CLEAR/multi-HIDE156 từ User ZIP.
- [x] Admin UI427 + semantic API43; bổ sung report-lock/revoke/unlock UI27 từ Admin ZIP.
- [x] Admin và hai UserApp E2EE JVM đồng thời, fault6 từ role JARs, DB001–007/restore/port; hashes giữ nguyên.
- [x] Live RC46: Gemini2/SMTP1, reset/activation/revoke và người dùng xác nhận nhận email RC.
- [ ] Minh/Khoa review delta mới và kiểm chéo RC; hồ sơ/đóng góp/video/tự đánh giá/ZIP cuối.

[Expected/actual, nguồn review và điều kiện Done95/103](full-rc-progress-2026-12-09.md). Live/fault có Server test assembler từ cùng JAR; nhiều API semantic checks không bị gọi là mọi control UI đã được bấm. Các ô Final RC bên dưới vẫn chờ reviewer nghiệm thu tổng.

## Admin — trang2

| RC | Mã | Yêu cầu | Kế hoạch/owner | Code/evidence và điều kiện còn lại |
|---|---|---|---|---|
| [ ] | B1a | Danh sách user; lọc tên/username/state; sort tên/ngày tạo | B01 #104 Khoa | Có AdminDao/LiveAdminWorkspace/AdminM1; RC lọc/sort/paging/role |
| [ ] | B1b | Thêm/cập nhật/xóa user | B02 #105 Khoa | Có API/UI/DB; RC validation/duplicate/rollback/xóa mềm |
| [ ] | B1c | Khóa/mở khóa | B02/A07 #105/#99 Khoa/Anh | Có revoke/network/UI/packaged; RC nhiều session |
| [ ] | B1d | Admin cập nhật mật khẩu | B02/A07 #105/#99 Khoa/Anh | Có password/revoke; RC cũ-sai/mới-đúng/rollback |
| [ ] | B1e | Lịch sử đăng nhập theo user | B03 #106 Khoa | Có targetUserId/audit/fullName; RC rename/null-user/order |
| [ ] | B1f | Danh sách bạn theo user | B03/S01 #106/#100 Khoa/Anh | Có ADMIN.FRIENDS.LIST; RC đúng user/quyền/block |
| [ ] | B2 | Danh sách login theo thời gian; thời gian/username/họ tên | B03/CODE02 #106/#189 Khoa/Anh | Có fullName, AdminFinal74, review207;189 Done; RC tổng còn mở |
| [ ] | B3a | Nhóm: sort tên/thời gian tạo | G04 #122 Khoa | Có ADMIN.GROUPS.LIST/UI; RC hai chiều/keyset |
| [ ] | B3b | Nhóm: lọc tên | G04 #122 Khoa | Có query/UI; RC Unicode/dataset thật |
| [ ] | B3c | Xem thành viên nhóm | G04 #122 Khoa | Có GROUPS.GET/Admin group; RC theo đúng group |
| [ ] | B3d | Xem admin nhóm | G04 #122 Khoa | Có role/member detail; RC phân biệt system ADMIN/group ADMIN |
| [ ] | B4a | Spam: sort thời gian/username | B07 #110 Khoa | Có AdminM2Pane/API; RC cả hai tiêu chí |
| [ ] | B4b | Spam: lọc thời gian | B07 #110 Khoa | Có from/until; RC biên ngày/timezone |
| [ ] | B4c | Spam: lọc username | B07 #110 Khoa | Có query; RC dữ liệu thật |
| [ ] | B4d | Spam: khóa tài khoản bị báo cáo | B07/B02 #110/#105 Khoa | Có RESOLVE/state/revoke; RC chu kỳ sau unlock |
| [ ] | B5 | Danh sách đăng ký mới theo khoảng thời gian | B05 #108 Khoa | Có REGISTRATIONS.LIST; RC khoảng rỗng/giao tháng/năm |
| [ ] | B5a | Đăng ký mới: sort tên/ngày tạo | B05 #108 Khoa | Có sort whitelist; RC paging |
| [ ] | B5b | Đăng ký mới: lọc tên | B05 #108 Khoa | Có query; RC tên/Unicode |
| [ ] | B6 | Biểu đồ đăng ký: chọn năm,12 tháng/count | B05 #108 Khoa | Có chart/labels và kiểm trước; RC tháng0/giao năm |
| [ ] | B7 | User +2 cột bạn trực tiếp/bạn của bạn | B04 #107 Khoa | Có friend_statistics/2A; RC self/trùng đường/blocked/deleted |
| [ ] | B7a | Thống kê bạn: sort tên/ngày tạo | B04 #107 Khoa | Có sort/paging; RC tổng |
| [ ] | B7b | Thống kê bạn: lọc tên | B04 #107 Khoa | Có query; RC tổng |
| [ ] | B7c | Lọc số bạn trực tiếp bằng/nhỏ hơn/lớn hơn N | B04/CODE03 #107/#190 Khoa/Anh | LT/EQ/GT thật, giữ LE/GE; AdminFinal74/review;190 Done |
| [ ] | B8 | Hoạt động theo khoảng: mở app/chat người/chat nhóm | B06 #109 Khoa +G05 Minh | Có APP.OPEN/counts/AdminM2; RC launch-id/retry/chat thật |
| [ ] | B8a | Hoạt động: sort tên/ngày tạo | B06 #109 Khoa | Có sort; RC keyset |
| [ ] | B8b | Hoạt động: lọc tên | B06 #109 Khoa | Có query; RC tổng |
| [ ] | B8c | Lọc số hoạt động bằng/nhỏ hơn/lớn hơn N | B06/CODE03 #109/#190 Khoa/Anh | UI hiện “Số lượt mở”, LT/EQ/GT đã kiểm;190 Done; đối chiếu semantics mở app theo contract |
| [ ] | B9 | Biểu đồ số người mở ứng dụng theo năm/tháng | B06 #109 Khoa | Có monthly activity; RC DISTINCT user/tháng0/12 tháng |

B2 không bắt buộc filter tên/thời gian; chỉ yêu cầu thứ tự thời gian và thời gian/username/họ tên. B7c/B8c cần `<`, `=`, `>`; bản hiện tại có LT/EQ/GT, giữ GE/LE và đã kiểm biên.

## User — trang3

| RC | Mã | Yêu cầu | Kế hoạch/owner | Code/evidence và điều kiện còn lại |
|---|---|---|---|---|
| [ ] | U1 | Đăng ký | A01/A03 #93/#95 Anh | Có Registration/AccountUi; RC persistence/validation/duplicate |
| [ ] | U2 | Cập nhật hồ sơ | A04 #96 Anh | Có profile/UI; RC save/cancel/relogin/quyền |
| [ ] | U3 | Random mật khẩu và gửi email | A06 #98 Anh | SMTP live/UI đã có; RC activation/cũ-mới/rate-limit/lỗi email |
| [ ] | U4 | Cập nhật mật khẩu | A05 #97 Anh | Có password/revocation/UI; RC nhiều session |
| [ ] | U5 | Đăng nhập | A02/A03 #94/#95 Anh | Có auth/network/audit/UI; RC role/state/logout |
| [ ] | U6a | Bạn bè, lọc tên, online/offline | S01/S04 #100/#103 Anh | Có DB/presence/pair-JVM; RC first/last socket |
| [ ] | U6b | Tìm tên và gửi lời mời | S01/S02 #100/#101 Anh | Có directory/friendship/UI; RC visibility/race |
| [ ] | U6c | Hủy kết bạn | S02 #101 Anh | Có service/UI; RC retry/idempotence |
| [ ] | U6d | Block/hủy bạn, không cho gửi lại lời mời | S03 #102 Anh | Có transaction/block/API/UI; RC hai chiều/unblock |
| [ ] | U7a | Danh sách lời mời, lọc tên | S01/S04 #100/#103 Anh | Có DB/UI; RC đúng account/paging |
| [ ] | U7b | Đồng ý/từ chối lời mời | S02 #101 Anh | Có quyền/race/UI; RC actor giả/accept-block |
| [ ] | U8 | Bạn online, lọc tên, chat/tạo nhóm | S04/CODE06 #103/#193 Anh +Minh/Khoa | Có user_id thật/social→group/CodeAUi; 193 đủ scope bàn giao; còn RC tổng |
| [ ] | U9 | Tìm username/tên, ẩn người block mình, chat/nhóm | S01/S04 #100/#103 Anh | Có search/visibility/open/create; RC stale/account/cancel |
| [ ] | U10 | Báo spam người đã chat tới mình | B07 #110 Khoa | Có SPAM.SUBMIT/UI/packaged; RC quyền/đã nhận DIRECT |
| [ ] | U11a | Chat online thời gian thực | C02/C03/C07/C08 Minh | Có sender/peer User JVM thật; RC sau tích hợp crypto |
| [ ] | U11b | Gửi offline, xem sau | C04/C07 #114/#117 Minh | Có history/offline/ACK; RC restart/login/fault |
| [ ] | U11c | Xem lịch sử | C04/C07 #114/#117 Minh | Có keyset/visibility/UI; RC cursor/thứ tự |
| [ ] | U11d | Xóa toàn bộ lịch sử phía mình | C05/CODE05 #115/#192 Minh | CLEAR server watermark/AROUND/trang cũ đã sửa;192 Done; RC cuối |
| [ ] | U11e | Xóa một hoặc vài dòng | C05/C07 Minh + Anh tích hợp | Multi-selection/array HIDE đã có; DirectUi81 kiểm hai dòng không liền nhau, giữ peer; chờ review delta và RC |
| [ ] | U11f | Tìm trong cuộc chat và định vị | C06/C07 #116/#117 Minh | Có SEARCH/AROUND/UI; RC hidden/permission/cursor |
| [ ] | U11g | Tìm tất cả cuộc chat và định vị | C06/CODE04 #116/#191 Minh | Hit ngoài danh sách đã sửa/tích hợp;191 Done; RC cuối |
| [ ] | U11h | LLM chỉnh/gợi ý chat | L01–L03 #129–#131 Anh | Live UserApp40 đã PASS rewrite/suggest/consent/cancel/apply; không còn kết luận503 ở lượt mới; RC46 live đã đạt09/12/inbox xác nhận; còn review tổng |
| [ ] | U12a | Tạo nhóm có tối thiểu1 người khác | G02 #120 Khoa | Có atomic create/UI; RC thành viên đúng/cancel |
| [ ] | U12b | Đổi tên nhóm | G02 #120 Khoa | Có permission/rename/event; RC peer/state |
| [ ] | U12c | Thêm thành viên | G03 #121 Khoa | Có membership/history intervals; RC encrypted rotation |
| [ ] | U12d | Gán admin nhóm | G03 #121 Khoa | Có role/API/UI; RC không nâng quyền trái phép |
| [ ] | U12e | Xóa thành viên chỉ admin được làm | G03/G06 #121/#124 Khoa | Có server guard/UI; RC race/send/kick/OWNER |
| [ ] | U12f | Chat nhóm | G05 #123 Minh | GROUP thường packaged đạt; RC encrypted/offline/broadcast |
| [ ] | U12g | Mã hóa nhóm | E01–E04 Khoa/Minh + Anh tích hợp | Device59/Send46/GroupUi117/epoch33/encrypted races23/fault6 đạt; packaged crypto8/restored6 đạt; hai UserApp JVM từ cùng ZIP/restore đạt09/12; chờ review delta/full RC |

## Hồ sơ/ZIP nộp — trang4–5

| Nộp | Bắt buộc | Đã thấy | Điều kiện còn lại |
|---|---|---|---|
| [ ] | Git và mỗi thành viên có commit | Có commit của cả3 trong refs local; ảnh Git có ởdocs/v1/git-commits/{anh,khoa,minh} | Chọn ảnh phù hợp bản cuối và đưa đúng thư mục git trong ZIP; số commit không là tỷ lệ đóng góp |
| [ ] | ZIP cósrc chạy được của2 phân hệ | Có source User/Admin/Server | Chưa có ZIP Final V2 được nghiệm thu đủsrc/release/script/git/report |
| [ ] | release có ít nhất Admin.jar/User.jar | Có build3 role JAR và role ZIP preflight | Đóng cùng RC/hash; Server.jar là phần kiến trúc nhóm cần kèm để chạy |
| [ ] | File config sửa DB/kết nối là chạy được JAR | Có config ngoài JAR và preflight đổi DB/port giữ hash | Kiểm lại trên final RC; User/Admin chỉ nhận config client, DB credentials ởServer |
| [ ] | script tạo CSDL | Có schema/seed/migrations;217 đã kiểm001–007 riêng | Đưa schema/migrations đúng RC và kiểm fresh/upgrade/restore trênartifact cuối |
| [ ] | git chứa ảnh commit từng người | Có ảnh V1 của cả3 | Chưa kiểm vị trí/tính cập nhật trong ZIP Final V2 |
| [ ] | Báo cáo: thông tin nhóm | Có tài liệu nhóm/nháp | Ghép vào báo cáo cuối, đúng thành viên/MSSV |
| [ ] | Báo cáo: công việc mỗi người | Có phân công/nguồn code/nháp | Xác nhận nội dung theo thực tế cuối |
| [ ] | Báo cáo: bảng đóng góp tổng100 | Nháp đang “chờ xác nhận” | Cả3 tự xác nhận; không suy từ commits hoặc đểAI tự điền |
| [ ] | Báo cáo: chức năng/kỹ thuật nổi bật/làm thêm | Có nháp kỹ thuật | Chỉ mô tả phần đã chạy, phân biệt thiết kế và hiện thực |
| [ ] | Báo cáo: thiết kế hệ thống | Có system-design-current/architecture | Cập nhật theo RC có crypto, tránh sơ đồ baseline185 lỗi thời |
| [ ] | Báo cáo: thiết kế CSDL | Có schema/ERD/tài liệu | Cập nhật migrations001–007 và quan hệ/device/epoch/history |
| [ ] | Báo cáo: hướng dẫn sử dụng có ảnh | Có một số ảnh User/Admin/preflight | Bổ sung đủ luồng và ảnh đúng RC, đặc biệt E2EE/reset/LLM |
| [ ] | Link YouTube demo | Chưa xác minh link V2 cuối trong phạm vi đã đọc | Quay sau code ổn định, link mở được và demo đủ chức năng |
| [ ] | Link GitHub | Có repo/Project links | Gắn link repo/tag/SHA trong báo cáo cuối |
| [ ] | Báo cáo tự đánh giá đúng mẫu | Issue137 còn mở; chưa thấy bản V2 hoàn chỉnh đúng mẫu trong source đã đọc | Lấy mẫu môn, từng người điền/xác nhận, kèm gói cuối |
| [ ] | ZIP đúng cấu trúc, báo cáo đủ nội dung | Hiện chỉ role preflight ZIP | Minh206 code bundle rồi138 full submission; Anh135/205 kiểm hash/cấu trúc/run; không dùng ZIP role thay ZIP nộp |

## Phần việc của Anh đã tiến triển

Code/review task con193/194 có review/test khác tác giả ở207/208 và các kiểm mới:CodeAUi496, ProviderBoundary12, ServerSecret27, live40 và scan theo phạm vi. Các điều kiện bàn giao được ghi riêng khi cập nhật issue; COMMENTED không bị đổi thành APPROVED toànPR.195/197/201 có review độc lập và primitive/backend/fault checks tương ứng. Parents account/social/LLM và188/133/202/205/135/136 vẫn cần scope review/RC/hồ sơ của mình.

Ưu tiên còn lại: reviewer độc lập cho delta recovery/multi-HIDE/Gson/CI/acceptance222 → encrypted UserApp hai JVM cùng ZIP candidate đã đạt; live RC46/inbox đã đạt; còn RC được reviewer chốt → chốt code bundle → report/ảnh/git/video/tự đánh giá → ZIP nộp/hash. Không tự approve222, merge dev/main, điền đóng góp hoặc nộp bài.
