# Checklist Final V2 — 12/12/2026

Nguồn đối chiếu gồm Final Project.pdf trang 2–5, kế hoạch nhóm và #186. [Ma trận](acceptance-matrix.md) và [quy trình nghiệm thu](rc-acceptance-runbook.md) phân biệt kiểm source, API, GUI và artifact đóng gói.

## Tình trạng tích hợp

- [x] [Minh](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6276790171) và [Khoa](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6278026433) duyệt `7ff0064`. #222 đã vào dev tại `74018c1`, CI đạt 4/4. #217 và #220 đã tích hợp. #223 đóng vì #222 đã xử lý phần recovery. #224 đã sửa lỗi OutDir.
- [x] Khoa xác nhận SHA-256 [kit 4ce7b0b](https://github.com/AnhPham2710apg/Group14-ChatSystem/releases/tag/v2-rc-4ce7b0b) và bốn ZIP bên trong, kiểm Windows/PG16 cho #203. Trên `7ff0064`, Khoa kiểm thêm nâng cấp 005 có nhiều PENDING, rerun 006, ba UserApp từ JAR, ba người gửi, content NULL và restore. SMTP/Gemini dùng fixture.
- [x] Minh đã đóng #204 và [#206](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/206). Bundle `ChatSystem-V2-code-0b69e74.zip` có SHA-256 do Minh ghi nhận là `31771C469051A66FB8CBAC73F7BEA4B7268031261FEEADAD0A8F6742882F88E1`. [CI dev](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48717080661) đạt.
- [ ] #200 cần review độc lập phần kiểm bổ sung bên dưới. #133, #135 và #205 cần đối chiếu toàn bộ chức năng với cùng bộ artifact cuối. Chưa xác nhận ZIP nộp #138.

## Kiểm bổ sung #200 trên source từ dev 0b69e74

Chạy Maven verify và copy-dependencies với JDK 21, sau đó chạy trên Windows với PostgreSQL 16 tạm, TLS thật và khóa client thử.

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin $PostgresBin -Check E2eeRace
```

| Ca | Kỳ vọng và kết quả 12/12 |
|---|---|
| SEND đồng thời với tắt mã hóa | Hai request cùng chờ khóa. Tắt mã hóa đã commit, epoch cũ bị thu hồi. Kiểm hai thứ tự trên hai nhóm. SEND trước có đúng 1 bản mã và counter 1, retry trả cùng ID và không tăng quota. Tắt trước thì SEND bị từ chối, 0 hàng và counter 0. |
| PUBLISH và kick thất bại lúc commit | Hai lỗi SQLState 42501 do fixture chủ động tạo. Không nhận sự kiện, epoch vẫn PENDING sau PUBLISH và membership cùng epoch ACTIVE được giữ sau kick. Bỏ fixture và thử lại thành công, nhận sự kiện khóa, thay đổi thành viên và mất quyền. |
| Hồi quy | JdbcFoundation 23 và E2eeMembershipRace 64 đạt. Số assertion tùy thứ tự commit. Kick và leave 0 hàng, OWNER-lock 1 hàng là tin có trước. Không gọi SMTP/Gemini. |

57 dòng chức năng =28 Admin +29 User, không là57 task độc lập. Ô RC cuối để trống đến khi có cùng RC/hash và reviewer khác tác giả; task con Done không tự tích cả mục Final V2. Mục hồ sơ vẫn bắt buộc dù đã được hoãn sau code. PDF không ghi ngày giờ hạn nộp cụ thể; mốc12/12 cần đối chiếu hệ thống môn học. Slide không được liệt kê là đầu ra bắt buộc trong PDF này.

## Tiêu chí E2EE bổ sung đã nghiệm thu09/12

- [x] Hai UserApp JVM đồng thời từ cùng ZIP User; Server JAR/PG16 riêng; trao khóa, gửi/giải mã và giữ nháp.
- [x] Kick/rejoin/rotate, mở JVM mới cùng kho khóa; creator-left/historical signer xác minh fingerprint sai/đúng.
- [x] DB backup/restore/rerun001–007, UserApp mới giải mã5 tin có quyền, không thấy gap; ZIP/JAR hash không đổi.
- [x] Minh và Khoa đã kiểm chéo #222. Phạm vi từng lượt ghi ở trên.

[Actual từng phase, hash, log/ảnh và giới hạn](e2ee-userapp-rc-2026-12-09.md). Đây là tick tiêu chí kiểm tự động;57 ô Final RC bên dưới còn chờ nghiệm thu tổng có reviewer. Task #95/#103 đã CLOSED/completed và Project Done sau CI155141a; không tự đóng backend hoặc task cha.

## Full RC mở rộng09/12

- [x] Account UI53, social/group UI103, social/search/AROUND/CLEAR/multi-HIDE156 từ User ZIP.
- [x] Admin UI427 + semantic API43; bổ sung report-lock/revoke/unlock UI27 từ Admin ZIP.
- [x] Admin và hai UserApp E2EE JVM đồng thời, fault6 từ role JARs, DB001–007/restore/port; hashes giữ nguyên.
- [x] Live RC46: Gemini2/SMTP1, reset/activation/revoke và người dùng xác nhận nhận email RC.
- [x] Khoa đã review đọc mã delta recovery/multi-HIDE/Gson/CI trên b6a9bd5; P3 đã có fix và kiểm LiteralPath.
- [x] Đã chốt review P3 và kiểm chéo DB #203.
- [ ] Chốt hồ sơ, đóng góp, video, tự đánh giá và ZIP cuối sau phần code.

[Expected/actual, nguồn review và điều kiện Done95/103](full-rc-progress-2026-12-09.md). Live/fault có Server test assembler từ cùng JAR; nhiều API semantic checks không bị gọi là mọi control UI đã được bấm. Các ô Final RC bên dưới vẫn chờ reviewer nghiệm thu tổng.

## Ma trận Final RC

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
| [ ] | U12e | Xóa thành viên chỉ admin được làm | G03/G06 #121/#124 Khoa | E2EE cùng ZIP kick/rejoin; source kiểm SEND/kick/leave/OWNER-lock/mode, rollback. Chờ review test #200 |
| [ ] | U12f | Chat nhóm | G05 #123 Minh | Social103 nhóm thường; E2EE owner46/member24/reopen17/creator-left27/restored22; fault6 retry/offline, Khoa kiểm 3 JAR trên 7ff0064. Cần khớp hash cuối |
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
| [ ] | ZIP đúng cấu trúc, báo cáo đủ nội dung | Đã có code bundle #206 | Minh ghép hồ sơ, kiểm ZIP cuối và xác nhận nộp #138 |

## Thứ tự tiếp theo

1. Review phần kiểm #200 và xác nhận CI trên commit mới.
2. Ghi hash của bộ JAR/ZIP cuối, ghép kết quả từng dòng với đúng artifact, kiểm lại phần còn thiếu của #133/#135/#205.
3. Hoàn tất hồ sơ #136/#137 và kiểm gói nộp #138.
