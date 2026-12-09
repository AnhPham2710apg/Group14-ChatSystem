<!-- CURRENT-REQUESTED-REVIEWS-20261209 -->
> Review hiện hành09/12: Khoa đã COMMENTED đúng848f421, xác nhận fix P3/native psql và kiểm PowerShell riêng; chưa có DB acceptance độc lập203 hoặc APPROVED. Anh đã xử lý14review request (8log approve/3code changes requested/3draft comment), còn0request cho Anh; chuẩn bị portable RC kit đúng3ZIP/source848f421, chưa xác nhận đã chuyển được sang máy Khoa. [Review/kit/evidence/giới hạn](review-progress-2026-12-09.md). Các snapshot dưới giữ lịch sử; task tổng chưa Done, hồ sơ vẫn để sau code.
<!-- /CURRENT-REQUESTED-REVIEWS-20261209 -->

<!-- CURRENT-ANH-SCOPE-20261209 -->
> Ưu tiên code theo chỉ đạo mới: #131 Done theo scope composer, #133/#135/#202/#205 In Review; #136/báo cáo/video/tự đánh giá/slide để sau, không chặn task code. Anh7 Done/18 In Review/2 In progress. [Tiêu chí Done L03](anh-scope-done-2026-12-09.md) · [Native psql và kiểm lỗi SMTP từ JAR](native-psql-acceptance-2026-12-09.md). Không đóng cha/E04/RC tổng hoặc nhận hồ sơ đã xong; số cũ bên dưới giữ lịch sử.
<!-- /CURRENT-ANH-SCOPE-20261209 -->
<!-- CURRENT-P3-LITERAL-20261209 -->
> Review mới: Khoa COMMENTED đúng b6a9bd5 (recovery/multi-HIDE/Gson/CI); P3 LiteralPath đã sửa và kiểm354 trên mỗi PowerShell7/5.1, full RC PowerShell7 với3 ZIP [RC] đạt. [Fix/log/giới hạn](literal-rc-paths-2026-12-09.md). Khoa còn chờ independent RC203 để chốt; Minh chưa review. Lượt full legacy5.1 dừng ở native psql NOTICE, giữ FAIL riêng. Không thêm live/đổi runtime; task tổng chưa Done.
<!-- /CURRENT-P3-LITERAL-20261209 -->
> Cập nhật09/12: account/social/history/Admin/fault/restore từ cùng ZIP đã đạt; live RC46 đạt một lượt riêng cùng hash và người dùng đã nhận email. [Báo cáo full RC và scope/review](full-rc-progress-2026-12-09.md). Còn review độc lập222 và hồ sơ/kiểm chéo chung.

> Cập nhật09/12: hai UserApp JVM đồng thời từ cùng ZIP candidate đã đạt trao khóa/gửi/giải mã, kick–rejoin, mở JVM mới/cùng kho khóa, creator-left và DB restore/rerun001–007. [nghiệm thu E2EE nhiều UserApp JVM09/12](e2ee-userapp-rc-2026-12-09.md). Chưa có review mới của Minh/Khoa trên222; full RC/live artifact và hồ sơ còn mở.

# Anh V2 — kết quả thực hiện và kiểm chứng 07/12/2026

Phạm vi 19 task giao cho Anh trong [kế hoạch #186](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/186), mục tiêu 08/12. Thực hiện sớm ngày 07/12 theo yêu cầu chủ repo. Không có task nào được đóng hoặc coi toàn hệ thống đã nghiệm thu từ báo cáo này.

## Cập nhật live sau khi người dùng cấu hình

Lượt opt-in tại runner `15752ea` đã đạt **10/10**, exit0: hai Gemini generation thật bằng `gemini-3.5-flash-lite`, SMTP submission thật và kích hoạt/thu hồi phiên qua AUTH/TLS/PG16. [Phạm vi và log live](live-services-acceptance-2026-12-07.md). Người dùng đã xác nhận nhận email sau lượt kiểm; B được giữ trong RAM để kiểm kích hoạt, không đọc từ inbox. Bộ kiểm cũ bên dưới vẫn là double/preflight lịch sử, không được đổi nhãn thành live.

## Source và cách kiểm

- Base ứng dụng #185: `0e65f9ad4776b9d0e87ab671703fe2fb39290e1d`. Commit mở rộng kiểm/setup `39677a7f23406517e7521112eae88d9d4f614512`, sửa fixture preflight `515a5bc23d95f098b94d3916dfc15b56ec753f3a`, không thay `src/main/java` hay pom.xml. Các thay đổi sau đó về tài liệu/marker preflight được ghi trong PR; không suy ra đã chạy lại nghiệp vụ từ commit chỉ sửa tài liệu.
- Windows, JDK21, JavaFX21, PostgreSQL16 tạm, AUTH/TLS production. Kiểm tự động do trợ lý theo yêu cầu Anh; không ghi là Anh đã kiểm tay hoặc reviewer độc lập.
- Maven verify không có JUnit suite; các runner hành vi được gọi riêng. Runtime SMTP/LLM là double trong bộ regression cũ. Người dùng đã chạy setup local; lượt LiveServices riêng mới dùng SMTP/Gemini thật, xem cập nhật ở trên.
- Source UI chạy riêng Acceptance -WithUi -UiOnly (Revocation38/Completion40) và AccountUi -WithUi -UiOnly (Account54). Không nhận chế độ đầu là đã chạy AccountUi.
- Preflight mở rộng chạy từ ZIP giải nén riêng, client classpath chỉ User.jar/lib/check runner, không dùng target/classes hay resources trong source. Hai UserApp có PID khác nhau. Không đồng nghĩa chạy nguyên bản `java -jar` với mọi thao tác tay; entrypoint JAR còn có smoke startup riêng.

## Kết quả runner mới trong lượt này

| Nguồn | Kết quả |
|---|---|
| [architecture.log](../ai-evidence/member1_24127014/anh-execution-2026-12-07/architecture.log) | PASS ArchitectureCheck: 5129 project dependency edges; PASS negative architecture fixture: fully qualified client JDBC rejected; PASS DTO architecture fixtures: 3 implementation dependencies rejected; plain DTO allowed |
| [backend.log](../ai-evidence/member1_24127014/anh-execution-2026-12-07/backend.log) | PASS JdbcFoundationCheck: 23 checks; PASS RegistrationCheck: 97 checks; PASS AuthenticationCheck: 100 checks; PASS AccountClientLifecycleCheck: 18 checks; PASS AccountNetworkCheck: 171 checks; PASS ProfileCheck: 75 checks; PASS PasswordChangeCheck: 50 checks; PASS AdminM1Check: 21 checks; PASS AdminNetworkCheck: 6 checks; PASS SessionRevocationCheck: 81 checks; PASS SocialDirectoryCheck: 169 checks; PASS FriendshipCheck: 138 checks; PASS BlockCheck: 110 checks; PASS CompletionCheck: 79 checks (local dependencies; no live email/provider claim); PASS AcceptanceCheck: 18 checks (production assembly; external dependencies doubled) |
| [account-ui.log](../ai-evidence/member1_24127014/anh-execution-2026-12-07/account-ui.log) | PASS JdbcFoundationCheck: 23 checks; PASS AccountUiCheck: 54 checks |
| [source-ui.log](../ai-evidence/member1_24127014/anh-execution-2026-12-07/source-ui.log) | PASS JdbcFoundationCheck: 23 checks; PASS RevocationUiCheck: 38 checks; PASS CompletionUiCheck: 40 checks |
| [packaged.log](../ai-evidence/member1_24127014/anh-execution-2026-12-07/packaged.log) | PASS package boundaries, jdeps, role-only ZIP extraction and hashes; PASS R03 fresh/demo/upgrade/V1-backup-restore/rollback/rerun with migrations001-005; PASS ReleaseApiCheck ping: 2; PASS ReleaseApiCheck full: 12 (actual Server.jar/client.jar over TLS; no live mail/provider); PASS ReleaseDirectCheck sender: 6 (separate client JVM, extracted User.jar/lib only); PASS ReleaseDirectCheck peer: 3 (separate client JVM, extracted User.jar/lib only); PASS ReleasePairUiCheck sender: 11 (separate UserApp JVM; extracted User.jar/lib; real AUTH/TLS/PG16; no live SMTP/LLM); PASS ReleasePairUiCheck peer: 7 (separate UserApp JVM; extracted User.jar/lib; real AUTH/TLS/PG16; no live SMTP/LLM); PASS ReleaseM2Check full: 10 (extracted client JARs; real groups/activity/spam, no group send/crypto claim); PASS ReleaseGroupCheck full: 7 (extracted client JAR/lib, regular GROUP/rejoin; no crypto claim); PASS ReleaseUiCheck User: 5 (login/social or admin smoke; chat has its own acceptance runner); PASS ReleaseUiCheck Admin: 3 (login/social or admin smoke; chat has its own acceptance runner); PASS ReleaseApiCheck ping: 2; PASS ReleaseApiCheck restored: 3; PASS ReleaseM2Check restored: 4 (extracted client JARs; real groups/activity/spam, no group send/crypto claim); PASS ReleaseGroupCheck restored: 5 (extracted client JAR/lib, regular GROUP/rejoin; no crypto claim); PASS V2 backup/restore/fingerprint/rerun and external DB/port change without JAR rebuild |

Build và release profile đều BUILD SUCCESS. Các log SQLState42501, FRIENDS.CHANGED skipped và Reset delivery unavailable là lỗi được chủ động tạo trong ca rollback/mất notification/SMTP double; runner phải kiểm trạng thái cuối đúng. Không xóa các dòng lỗi này khỏi evidence. Cuối Acceptance có WARN Presence refresh skipped; runner vẫn exit0, chưa quy kết nguyên nhân từ riêng dòng WARN. Không quan sát background exception bất ngờ trong các log thành công đã rà soát.

## Trạng thái từng task

| Task | Mức thực tế | Đầu ra / giới hạn |
|---|---|---|
| [#87](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/87) | Có bằng chứng local; chờ review tích hợp | Architecture5129 + fixture âm; protocol và #15 đã ghi ciphertext/key_version. Chưa xác nhận cả ba duyệt bản tích hợp. |
| [#88](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/88) | Có bằng chứng local; chờ review tích hợp | Jdbc23, lỗi DB/rollback trong backend. Connection/transaction thật trên PG16; không đổi implementation. |
| [#93](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/93) | Có bằng chứng local; chờ review tích hợp | Registration97 + AccountUi54; đăng ký BCrypt và validation thật. |
| [#94](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/94) | Có bằng chứng local; chờ review tích hợp | Authentication100, Lifecycle18, Network171, Acceptance; AUTH/TLS/audit/session thật. |
| [#95](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/95) | Có bằng chứng local; chờ review tích hợp | AccountUi54; thêm lượt hai UserApp/JVM từ ZIP, không qua demo. |
| [#96](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/96) | Có bằng chứng local; chờ review tích hợp | Profile75, AccountUi54 và packaged API; save/reopen và hồ sơ được restore. |
| [#97](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/97) | Có bằng chứng local; chờ review tích hợp | PasswordChange50, AccountUi54, packaged API; phiên cũ mất quyền, mật khẩu mới hợp lệ. |
| [#98](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/98) | SMTP/backend live + nhận thư đạt; chờ review/RC | SMTP chấp nhận gửi; A còn hợp lệ trước kích hoạt B, B kích hoạt và revoke phiên cũ qua API. Người dùng xác nhận nhận thư; B không được đọc từ email trong ca tự động. Còn kiểm UI/RC cuối. |
| [#99](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/99) | Có bằng chứng local; chờ review tích hợp | SessionRevocation81, RevocationUi38, Acceptance và packaged API; commit/rollback, no-op/unlock và hai phiên. |
| [#100](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/100) | Có bằng chứng local; chờ review tích hợp | SocialDirectory169, CompletionUi40 và packaged pair UI; dữ liệu/quyền/presence thật. |
| [#101](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/101) | Có bằng chứng local; chờ review tích hợp | Friendship138, CompletionUi40 và packaged API; thao tác/đồng thời/event/rollback. |
| [#102](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/102) | Có bằng chứng local; chờ review tích hợp | Block110, CompletionUi40 và packaged API. Không chạy lại BlockChat pin riêng; không nhận kiểm server chat gốc thành code mới của Anh. |
| [#103](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/103) | Có bằng chứng local; chờ review tích hợp | CompletionUi40 + hai UserApp/JVM trong ZIP: gửi/nhận, online→offline và draft. Điều hướng tạo nhóm có bằng chứng #185 trước đó, không chạy lại toàn bộ M2 UI trong lượt này. |
| [#129](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/129) | Live API đạt; chờ review/RC | Gemini gemini-3.5-flash-lite trả rewrite/suggest thật; input tổng hợp, không ghi key hoặc output text. Lỗi/timeout/quota có bằng chứng double riêng. |
| [#130](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/130) | Live API đạt; chờ review/RC | LLM.REWRITE và LLM.SUGGEST có consent/context/quyền qua production factory/TLS/PG16 tới provider thật. Full packaged UI/RC còn chờ. |
| [#131](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/131) | Backend live + composer local; chờ E04/RC | CompletionUi40 kiểm draft/cancel/callback; API có Gemini thật. Chưa nghiệm thu toàn bộ composer với provider thật hoặc runtime E2EE. |
| [#133](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/133) | Đã cập nhật matrix; chưa chốt RC | Matrix hiện tại có owner/API/UI/tiêu chí, mức local và blocker rõ; kèm snapshot 52 task. Còn phụ thuộc review và các ca E2EE/live chưa đạt. |
| [#135](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/135) | Preflight mở rộng đạt; full RC còn chặn | ZIP role-only, Server JAR/PG16, hai UserApp/JVM, DIRECT/GROUP thường, DB/restore đạt. Chưa phải reviewer độc lập, full fault/G06/E2EE/live RC cuối. |
| [#136](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/136) | Đã cập nhật bản nháp kỹ thuật; chưa chốt hồ sơ | Báo cáo/sơ đồ lớp-sequence-DB/hướng dẫn/ảnh packaged mới. Chờ #135 full RC, nội dung/xác nhận đóng góp Minh-Khoa, video và tự đánh giá thật. |

## Artifact và lệnh tái lập

Preflight local: `C:\Users\admin\.codex\worktrees\v2-anh-execution\Group14-ChatSystem\dist\preflight-a977500297ba4550bc5497645c58d58f`. File SHA256SUMS.txt và JAR-SHA256SUMS.txt trong thư mục evidence ghi hash ZIP/JAR thực tế. Đây là artifact thử nghiệm, chưa phải ZIP nộp cuối.

```powershell
mvn --batch-mode --no-transfer-progress verify dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency
java scripts/checks/ArchitectureCheck.java target/classes --self-test
./scripts/verify-jdbc.ps1 -PostgresBin <PG16/bin> -Check Acceptance
./scripts/verify-jdbc.ps1 -PostgresBin <PG16/bin> -Check Acceptance -WithUi -UiOnly -JavaFxModules <FX/lib> -JavaFxNative <FX/native>
./scripts/verify-jdbc.ps1 -PostgresBin <PG16/bin> -Check AccountUi -WithUi -UiOnly -JavaFxModules <FX/lib> -JavaFxNative <FX/native>
mvn --batch-mode --no-transfer-progress -Prelease -Djavafx.platform=win package
./scripts/verify-release-preflight.ps1 -PostgresBin <PG16/bin> -SkipBuild
```

Không clean target khi runner đang dùng DB tạm nằm trong target. Preflight lượt đầu FAIL tại ReleaseM2Check vì assertion openCount==1 giả định chưa có lượt mở app; hai UserApp mới đã ghi APP.OPEN trước đó. Sửa kiểm đo baseline→baseline+1 sau hai request cùng launchId, không đổi sản phẩm. Giữ packaged-first-failed.log và m2-first-failed.err; lượt sau chạy lại toàn bộ preflight. Marker C07 pending cũng được sửa ở lượt sau. Không biến preflight thành RC cuối.

## Các cửa chưa thể đóng

1. Lượt kiểm trước setup chưa có cấu hình; lượt live mới đã có Gemini thật và SMTP submission thật. Người dùng đã xác nhận nhận email; còn review và full packaged UI/RC. Không yêu cầu gửi secret vào chat.
2. E2EE #125–#128, các khoảng thiếu Admin/search/CLEAR và WIP G06 thuộc phần Minh/Khoa chưa được tích hợp vào base này. Chưa nghiệm thu full RC #135 khi phụ thuộc còn thiếu.
3. Khoa/Minh phải review độc lập các delta và dependency trước merge. Lượt trợ lý chạy kiểm trong chat của Anh không thay xác nhận reviewer.
4. Báo cáo cuối cần ảnh/video theo RC, phần nội dung và đóng góp/tự đánh giá từng người có xác nhận. Không tự điền tỷ lệ hoặc biên nhận nộp.

Còn giữ nguyên dev/main và các PR gốc. [Báo cáo nháp](report-v2-draft.md), [thiết kế hiện tại](system-design-current.md), [ma trận nghiệm thu](acceptance-matrix.md).
