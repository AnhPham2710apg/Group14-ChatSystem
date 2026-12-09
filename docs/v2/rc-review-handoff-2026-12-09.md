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
# Bàn giao kiểm chéo RC và checklist — 09/12/2026

Phục vụ #133/#135/#136/#202/#205. Head được kiểm là **155141acf024d19963b109a6359dc5f5d712c174**; thay đổi tài liệu tiếp theo không sửa ứng dụng hoặc role ZIP. [CI48229777983](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48229777983) SUCCESS4/4.

## Review thực tế

Minh chưa có review trên #222. Khoa đã [COMMENTED b6a9bd5](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6255228153), đọc recovery/multi-HIDE/Gson/CI và nêu P3 LiteralPath. P3 được sửa/kiểm trong lượt này; Khoa chờ independent RC203 trước khi chốt. Review cũ1075755 vẫn CHANGES_REQUESTED, không tự dismiss; request còn pending hiện là Minh. Không merge dev/main.

## Delta để reviewer đối chiếu

| Phạm vi | Bằng chứng đã có | Cần reviewer ghi rõ |
|---|---|---|
| Inventory #220/35c4d4a | Fix đã ghép; regression22, CI release/Windows | Reparse type guard trong certs, output tái sử dụng, role boundary; có giải quyết finding1075755 không |
| Recovery/multi-HIDE bc47212 | GroupUi117, DirectUi81, history156, E2EE ZIP/reopen/restore | Historical signer chỉ từ MINE-authorized history; sai/đúng fingerprint; actor-local HIDE, bound100; không nới DEVICES.LIST |
| Dependency909f852 | Gson2.13.2 đồng bộ source/lib/release, CI boundary | Runtime classpath/dependency thực tế trong role JAR/lib |
| Race735dfc3 | Fixture sửa expectation OWNER chuyển cho thành viên active; baseline committed duplicate và fresh retired-epoch denial, CI xanh | Đây là sửa fixture theo contract; không bỏ tình huống fresh-SEND bị chặn |
| Helpers/IPC155141a | Compile đúng role, fixture46, direct invocation bị guard trước settings/DB/services | Private IPC không log reset password; chỉ Server giữ secret; fixture/live mode tường minh; source của Minh được dẫn |
| Full RC/Final V2 | [Report/hash/expected-actual](full-rc-progress-2026-12-09.md), [57 dòng](final-v2-checklist.md) | Chọn kiểm chéo đúng cùng ZIP/hash, ghi ca thực tế và giới hạn; không biến API check thành GUI hoặc source check thành packaged |

Khoa đã đọc các delta recovery/multi-HIDE/Gson/CI tại b6a9bd5 đúng phạm vi review6255228153; việc kiểm chéo artifact trong bảng vẫn chờ203. Không nhận Minh đã kiểm hoặc Khoa đã approve. Reviewer dùng exact head lúc review; nếu application/ZIP đổi thì build lại và kiểm phần ảnh hưởng. Các log FAIL fixture cũ vẫn giữ, không sửa thành PASS.

## Kiểm chéo artifact không gọi dịch vụ thật

Đối chiếu SHA256 ba role ZIP và JAR với report trước khi chạy. Dùng JDK21/JavaFX21/PG16, fixture DB riêng. Full run giữ Admin mở trong phase hai UserApp E2EE JVM; không dùng hai cửa sổ chung JVM làm bằng chứng hai client.

```powershell
$candidateUser = '<User ZIP đã đối chiếu hash>'
$candidateServer = '<Server ZIP đã đối chiếu hash>'
$candidateAdmin = '<Admin ZIP đã đối chiếu hash>'
$pgBin = '<PostgreSQL16/bin>'
$checkedRef = '155141acf024d19963b109a6359dc5f5d712c174'
./scripts/verify-full-rc.ps1 -PostgresBin $pgBin -UserZip $candidateUser -ServerZip $candidateServer -AdminZip $candidateAdmin -RuntimeRef $checkedRef
./scripts/verify-rc-admin-spam.ps1 -PostgresBin $pgBin -UserZip $candidateUser -ServerZip $candidateServer -AdminZip $candidateAdmin -RuntimeRef $checkedRef
./scripts/verify-rc-services-standalone.ps1 -PostgresBin $pgBin -UserZip $candidateUser -ServerZip $candidateServer -UseFixtureProviders
```

Full run đã chứa E2EE; không cần lặp runner riêng chỉ để tăng số kiểm. Fixture services kiểm wrapper/UI với doubles, không chứng nhận live. Lượt live RC46 đã dùng đúng2 Gemini và1 SMTP sau phép riêng, người dùng xác nhận nhận thư; không tự lặp live. Nếu muốn chỉ xem chứng cứ, đọc raw logs/metadata/ảnh trong report, không cần chạy các lệnh trên.

## Những phần Anh đã tiếp tục

- [x] Đối chiếu GitHub review/CI và Project; #95/#103 CLOSED/completed, Done theo scope UI. Cùng #189/#190/#193/#194 tạo6 Done trong27 task chi tiết của Anh;15 In Review,6 In progress.
- [x] Đồng bộ57 hàng checklist với evidence UI/API/source; giữ57 ô Final RC chờ reviewer,17 cửa bộ nộp chờ gói cuối.
- [x] #133: nối matrix/checklist/runbook với cùng report/hash; bỏ gate live/inbox cũ và chỉ rõ các biên còn cần kiểm chéo.
- [x] #136: sửa nội dung nháp lỗi thời về live/RC, thêm hướng dẫn thao tác mã hóa/reset/LLM và ảnh hiện hành; giữ công việc của Minh/Khoa và đóng góp chờ xác nhận.
- [ ] #131: đã bổ sung5 ca callback chậm/lỗi từ ZIP,135 PASS/default46 PASS; chuyển In Review. Còn review/phụ thuộc E04 trước khi Done.
- [ ] #133/#135/#202/#205: kiểm chéo/review độc lập cho delta và RC tổng; CI/runner của tác giả chưa thay approval.
- [ ] #136: thành viên xác nhận nội dung và đóng góp tổng100%, video V2, tự đánh giá đúng mẫu, báo cáo chung được chốt.

Không task mới nào đủ Done chỉ nhờ cập nhật tài liệu. #95/#103 giữ Done đã có; các backend account/social/LLM còn15 In Review, task tổng còn6 In progress. Không chuyển task cha Done theo task con.

## Thứ tự hoàn tất còn lại

1. Minh/Khoa review delta trên head hiện hành và kiểm chéo RC, ghi phạm vi rõ ràng; xử lý finding mới nếu có.
2. Chốt #202/#205/#135/#133 theo đúng scope và review có thật; Minh/Khoa chốt #203/#204/#206 phụ trách DB/role release/code bundle.
3. Anh ghép xác nhận phần báo cáo #136; Khoa #137 hoàn tất video/tự đánh giá/Git-AI; đóng góp100% do cả ba xác nhận.
4. #138 tạo bộ nộp src/release/script/git/report đúng đề; kiểm cấu trúc/hash/config/run rồi mới chốt. Role ZIP preflight hiện có không tự là ZIP nộp.

Không tự ghi tỷ lệ đóng góp, lời tự đánh giá, hiểu bài/nghiệm thu tay, link video hoặc biên nhận thay sinh viên. PDF không yêu cầu slide; mốc12/12 là nội bộ repo, chưa chứng nhận hạn chính thức.
