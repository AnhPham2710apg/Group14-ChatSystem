<!-- CURRENT-ANH-SCOPE-20261209 -->
> Ưu tiên code theo chỉ đạo mới: #131 Done theo scope composer, #133/#135/#202/#205 In Review; #136/báo cáo/video/tự đánh giá/slide để sau, không chặn task code. Anh7 Done/18 In Review/2 In progress. [Tiêu chí Done L03](anh-scope-done-2026-12-09.md) · [Native psql và kiểm lỗi SMTP từ JAR](native-psql-acceptance-2026-12-09.md). Không đóng cha/E04/RC tổng hoặc nhận hồ sơ đã xong; số cũ bên dưới giữ lịch sử.
<!-- /CURRENT-ANH-SCOPE-20261209 -->
<!-- CURRENT-P3-LITERAL-20261209 -->
> Review mới: Khoa COMMENTED đúng b6a9bd5 (recovery/multi-HIDE/Gson/CI); P3 LiteralPath đã sửa và kiểm354 trên mỗi PowerShell7/5.1, full RC PowerShell7 với3 ZIP [RC] đạt. [Fix/log/giới hạn](literal-rc-paths-2026-12-09.md). Khoa còn chờ independent RC203 để chốt; Minh chưa review. Lượt full legacy5.1 dừng ở native psql NOTICE, giữ FAIL riêng. Không thêm live/đổi runtime; task tổng chưa Done.
<!-- /CURRENT-P3-LITERAL-20261209 -->
> Tiếp tục #131 ngày09/12: [callback chậm trên ZIP RC](llm-composer-rc-2026-12-09.md) đạt135 assertions/5 ca âm bằng fixture, default fixture46 vẫn đạt; không thêm live, không đổi ứng dụng/ZIP. #131 chuyển In Review, chưa Done; tổng task chi tiết Anh6 Done/15 In Review/6 In progress. Các snapshot review/CI/count trước đó giữ đúng head/lượt đã ghi.
# Full RC: kiểm từ ZIP và phần việc Anh — 09/12/2026

Đã hoàn thành lượt tự động mở rộng từ **cùng bộ ZIP Server/User/Admin cố định**, cùng PostgreSQL16 fixture. Account/social/history/Admin/E2EE/fault/restore đạt; live reset/Gemini chạy một lượt riêng trên đúng User/Server ZIP hashes, người dùng đã xác nhận nhận email. Đây chưa là quyết định nghiệm thu chung hoặc approval thay Minh/Khoa.

## Snapshot review155141a (lịch sử; review b6a9bd5 ở báo cáo P3)

Lịch sử đầu lượt735dfc3: Minh chưa có review; Khoa COMMENTED a6a9642 và CHANGES_REQUESTED1075755, chưa review735dfc3. CI735dfc3 [48220262302](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48220262302) SUCCESS4/4. Finding220/35c4d4a đã ghép và kiểm trước đó; không tự coi Khoa đã duyệt lại. #223 gốc vẫn65825ed, fix recovery nằm trong222/bc47212.

Kiểm lại GitHub09/12: head155141acf024d19963b109a6359dc5f5d712c174, CI [48229777983](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48229777983) SUCCESS4/4; không có review mới của Minh/Khoa trên head này. Hai review request còn pending, decision CHANGES_REQUESTED. #95/#103 đã CLOSED/completed và Project Done; các task tổng vẫn mở. [Bàn giao cụ thể](rc-review-handoff-2026-12-09.md).

Lượt này chỉ thêm test helpers/CI compile/docs/evidence, không đổi application code, build lại hoặc sửa ZIP/JAR. Runtime hiện thực sau909f852; reference735dfc3 chỉ thêm test/docs so với runtime đó. Các delta recovery/multi-HIDE/Gson và helper/IPC mới vẫn cần reviewer khác tác giả trước merge. Không merge dev/main.

## Full RC: expected/actual và scope

| Bộ kiểm | Actual | Điều đã kiểm / giới hạn |
|---|---:|---|
| Account UI |53 PASS|Đăng ký thật, xác nhận/sai mật khẩu, loading/logout; hồ sơ lưu/hủy/duplicate email/DOB/relogin; đổi mật khẩu, cũ-sai/mới-đúng, revoke và Server disconnect. UserApp từ User JAR, Admin API fixture |
| Social/group UI |103 PASS|Online/search chọn đúng user_id tạo nhóm, cancel/stale action/draft; revoke khi picker mở, relogin, spam từ cuộc chat. API peer/owner-change fixture |
| Social/history UI |156 PASS|Gửi/đồng ý/từ chối/hủy bạn/block/unblock qua UI; server chặn peer bị block; search tin ngoài50 dòng hiện tại, AROUND, global search xuyên filter và giữ nháp; CLEAR từ trang cũ xóa cả80 tin phía actor; HIDE hai dòng không liền nhau giữ83 tin phía peer |
| Admin UI |427 PASS|User create/edit/password/lock/unlock/delete; bảng/chi tiết/cuộn ở nhiều kích thước; fullname/comparator controls, hai biểu đồ12 tháng; dismiss đúng report, không đụng pending report khác |
| Admin API trên JAR |43 PASS|Tên/sort/cursor không trùng; audit đúng user và fullname/time; friend/two-hop, LT/EQ/GT/LE/GE, registrations/date, activity/counts, monthly12, group OWNER/detail, spam filter và role guard. Đây là API semantic checks, không đổi nhãn thành mọi filter đã thao tác qua UI |
| Spam report-lock UI bổ sung |27 PASS|Khóa target từ report qua xác nhận Admin thật, report PROCESSED/stateLOCKED/revoke; mở khóa qua UI, phiên mới login được và report cũ không mở lại |
| DIRECT hai UserApp JVM |11/7 PASS|Hai process thật từ User ZIP, gửi/nhận/event, giữ nháp, presence online rồi offline khi peer đóng. API DIRECT sender6/peer3 có runner riêng |
| E2EE nhiều process |Owner46/member24/reopen17/creator-left27/restored22 PASS|Admin427 được giữ mở đồng thời với hai UserApp encrypted JVM. Fingerprint sai/đúng, cấp/unwrap/SEND/decrypt, kick/rejoin/ẩn gap, cùng kho khóa qua JVM mới, historical signer sau creator-left và rotate |
| Fault từ role JARs |6 scenarios PASS|Lost response/idempotency; kill/reopen sender; offline/unread/ACK; Server restart/EOF20ms; regular+encrypted retry và kick offline; CLEAR với SEND queued. Có DB barrier ở coordinator; User/Server child chỉ có role JAR/lib tương ứng. Server test assembler gọi production ServerMain, không nhận là tất cả ca đều chạy bằng executable entrypoint |
| DB/artifact |PASS|R03 fresh/demo/upgrade V1/rollback/rerun001–007; V1/V2 backup/restore, fingerprint19 bảng; crypto UI đọc lại5 tin có quyền sau restore; API/account/M2/GROUP/crypto restored3/4/5/6; đổi DB/port ngoài JAR và hashes không đổi |
| Services fixture trên JAR |46 PASS|Hai role JVM, provider doubles; consent/cancel/apply/no SEND, reset activation/revoke/pending-consumed. Không là live |
| Services live trên JAR |46 PASS|Người dùng cho phép mới đúng một lượt: Gemini2 requests + SMTP1 submission, không retry. Rewrite/suggest/consent/cancel/apply/no SEND; reset form, mật khẩu cũ trước activation, B kích hoạt qua UserApp, revoke/cũ-sai/pending0. Sau đó người dùng xác nhận **“Đã nhận email RC”** |

Các số là assertions theo runner, không cộng thành chức năng độc lập. Những helper mới tải application classes từ JAR/lib ZIP, không dùng target/classes/IDE. Account/social/history/spam có API peer fixture; chỉ các hàng pair/E2EE ghi rõ nhiều UserApp JVM thật. Admin GUI PID, các UserApp PID và giới hạn nằm trong metadata.

Live/fault Server assembler chỉ bọc adapter/điều khiển test, delegate lớp production từ cùng Server JAR; việc `java -jar` cả ba role cũng được kiểm trong full run. Live reset password đi Server stdout→User stdin qua OS pipe riêng trong RAM. Private stdout không thành file/log; User/Admin không nhận provider secret. Interlock ngăn helper chạy trực tiếp ra console; guard fixture46 sau hardening và ca gọi trực tiếp bị từ chối trước settings/DB/services đều đạt. Các thay đổi guard/argument/unused-code sau lượt live chỉ được compile/fixture kiểm lại, không lặp live hoặc đổi application JAR. Không xuất inbox/password/key vào evidence. Không gọi thêm live sau lượt đạt.

## Artifact và tái lập

| Role | ZIP SHA256 | JAR SHA256 |
|---|---|---|
|User|f305ee8b942e845097cbc47cd4365269ad1af86afba5f8711bd627ea8eaa8d1e|d5e61c639c21876c4b7d5511da17b41fb52f917c38935027741eddb20c01581c|
|Server|598b0a39df71f0cfa4829de658ca3bda5b8536b02cd3e4b24a853c0f368c92ae|934aae85c327fac41e3487758f30bcb24be2892f267d1053ed317f805b5b8d61|
|Admin|7181b8386a3168678ece886e9ccb13a0536396be7f9e9d1396841b11552c578e|4cf0eb92efa532a56c34c573a5250e570fc64a62d29474e36410fa2862dc79b7|

Nguồn ZIP: dist/preflight-5eb94b261c59460399a072dd81f0bb15. Full run792f255..., live65d4a729..., spam7485186... dùng cùng hash ở bảng trên. Fixture services141b63... cũng khớp. `rc-result.txt` của lượt không live giữ chữ PENDING live theo scope ban đầu; live-result/metadata và xác nhận inbox mới là supplement hoàn thành tiêu chí live trên cùng artifact, không viết lại raw log.

```powershell
./scripts/verify-full-rc.ps1 -PostgresBin '<PG16>/bin' `
  -UserZip '<candidate>/Group14-User-preflight.zip' `
  -ServerZip '<candidate>/Group14-Server-preflight.zip' `
  -AdminZip '<candidate>/Group14-Admin-preflight.zip' `
  -RuntimeRef '735dfc311fa970dc2c6d9494a9655a9351f29b3e'
# Ca B4d độc lập, cùng ba ZIP/hash:
./scripts/verify-rc-admin-spam.ps1 -PostgresBin '<PG16>/bin' -UserZip '<User ZIP>' -ServerZip '<Server ZIP>' -AdminZip '<Admin ZIP>' -RuntimeRef '735dfc311fa970dc2c6d9494a9655a9351f29b3e'
# Kiểm bridge services không gọi dịch vụ thật:
./scripts/verify-rc-services-standalone.ps1 -PostgresBin '<PG16>/bin' -UserZip '<User ZIP>' -ServerZip '<Server ZIP>' -UseFixtureProviders
```

Live dùng `-AllowLiveServices` thay fixture, chỉ sau phép riêng; script import DPAPI trong process thử và chỉ cấp secret cho Server. Không đưa credential vào command line. Hai mode thiếu/cùng bật đều bị từ chối trước setup. CI compile helpers đúng role và compile IPC/kiểm guard, không chạy desktop hoặc live tự động.

Restore E2EE UI giữ cùng host:port vì kho khóa local gắn endpoint; API kiểm cổng khác riêng, không nhận đã kiểm di chuyển endpoint của kho khóa. TLS cert test và DB fixture không đại diện triển khai production. Sáu lỗi khi chuyển harness được giữ trong fixture-failures.json/log: thứ tự bước restore, Scene chưa có, dismiss không có modal, unrelated seed reports, wildcard Windows Path và participant DIRECT. Đã sửa riêng fixture, không tăng timeout/bỏ assertion hoặc sửa runtime.

## Task Anh đủ scope bàn giao và phần còn chờ

- **#95/A03:** AuthWorkspace/UserApp/AccountFormController/AccountClient/ClientTransport không đổi blob giữa a6a9642 và735dfc3; Khoa đã review/test AccountUi54 trên a6a9642. Lượt ZIP AccountUi53 mới kiểm lại đăng ký/login/loading/lỗi/logout. F05/#91 đã closed; hành vi A02 đang chạy được trong candidate, không tự đóng #94 hoặc #5. Đủ scope bàn giao UI; đã CLOSED/completed và Project Done sau CI155141a SUCCESS4/4.
- **#103/S04:** SocialPane/SocialClient không đổi blob so với a6a9642; Khoa review Social/Nhóm tại208/85333a1 và test M2Ui23/M2Workspace34/GroupSend29 trên a6a9642. UserWorkspace chỉ thêm connectKeys ở đường nhóm; không thay social directory/presence/selection. JAR social103/history156, pair11/7 xác nhận real IDs, online/offline, nhiều lần mở/đóng directory và ảnh chỉ1 user sau các event/mutation. Đủ scope S04 thường; đã CLOSED/completed và Project Done sau CI155141a SUCCESS4/4, không đóng #8/#100–102 hoặc nhận review mới cho E2EE.
- #96/#97/#98 và các parent khác được tick phần kiểm mới đúng scope; không biến test UI/live của Anh thành review độc lập cho toàn bộ backend. #131 đã có live RC và E2EE AI guard; các ca callback chậm/fault cũ vẫn giữ scope source, không tự đổi nhãn thành packaged.
- #133/#202/#205/#135 còn review khác tác giả/kiểm chéo RC của Minh/Khoa và các điều kiện riêng. CI xanh/kiểm tự động không tự thay approval toàn PR.
- #136 có thêm ảnh/hướng dẫn và phần account/LLM/kiến trúc của Anh trong report draft. Còn xác nhận công việc/đóng góp100%, video/tự đánh giá, báo cáo chung/ZIP nộp; không tự điền thay thành viên hoặc nộp bài.

Review khác tác giả là review/test đã có đúng phạm vi source không đổi, ghi đúng loại COMMENTED; không đổi thành APPROVED735dfc3. [Khoa222](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222) đọc trạng thái thực tế tại PR; [Khoa208](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/208). Hash các source blob được lưu riêng để kiểm chứng; không chỉ dựa số PR.

[Evidence/log/ảnh/provenance/metadata](../ai-evidence/member1_24127014/full-rc-2026-12-09/) · [Checklist Final V2](final-v2-checklist.md)
