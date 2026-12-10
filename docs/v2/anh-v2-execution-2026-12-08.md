# Thực hiện phần V2 của Anh — 08/12/2026

Theo kế hoạch người dùng đã yêu cầu thực hiện: làm phần không bị chặn, kiểm cập nhật Minh/Khoa, review/tích hợp phần đạt vào222 và giữ UI V1. Đây là báo cáo từng phạm vi, không phải xác nhận toàn bộ V2/RC hoặc sinh viên đã tự nghiệm thu/đọc hiểu.

## Base và thay đổi thực hiện

Base222/a6a9642, production runtime7a47181. `src/main` không đổi trong lượt này. UI giữ V1/nút phụ trắng/cuộn ngang/AI icon opt-in. Thêm `LiveServicesUiCheck` và selector opt-in/fixture trong verify-jdbc, CI compile-only/kiểm guard; cập nhật acceptance-matrix, handoff base và runbook RC. Không đưa call SMTP/Gemini vào CI. Scope nguyên bản của #217/#218/#220/#221 không bị sửa hoặc approve lại khi head không đổi.

## Kết quả thực tế mới

| Phạm vi | Expected | Actual |
|---|---|---|
| #189 lịch sử đăng nhập | Có họ tên user liên kết, không mất audit row khi user thiếu; phân trang ổn | AdminFinal74 PASS qua AUTH/TLS/PG16, có name/null-user audit |
| #190 bộ lọc | LT/EQ/GT đúng cả friend/activity, giữ LE/GE tương thích, kiểm bằng ngưỡng/phân trang | AdminFinal74 PASS, không cộng hai dòng thành148 case |
| #193 UI tạo nhóm | Social/online/search chọn đúng user_id, cancel/account/revoke giữ draft và dữ liệu phiên | CodeAUi496 PASS trên UserApp/Admin thật qua TLS/PG16; ảnh render trong evidence |
| #194 endpoint | Production chỉ route Google được duyệt; loopback chỉ qua test injection | ProviderBoundary12 PASS, không gọi mạng trong suite này |
| #194 store/launcher | DPAPI/ACL/integrity/atomic; User/Admin không kế thừa secret/store path | ServerSecret27 PASS, thực sự chạy JVM con qua launcher; không chứng nhận cách ly khỏi chương trình cùng tài khoản Windows |
| #98 UI SMTP | Form reset gửi mail thật, mật khẩu cũ dùng được trước kích hoạt, mới kích hoạt/revoke/consume pending | Nhóm SMTP của lượt liveUI thứ3 PASS; người dùng xác nhận “Đã nhận email” trong chat. Password kích hoạt lấy từ RAM adapter SMTP thật, không đọc inbox hoặc log password |
| #129–#131 live Gemini UI | Consent trước request; nhận output rồi Apply, không SEND ngầm | Chưa đạt: liveUI lượt2/3 không nhận suggestion. Lượt3 ghi providerCalls1/success0/DEPENDENCY_UNAVAILABLE; HTTP probe riêng trả503/UNAVAILABLE. Không suy thành outage toàn dịch vụ hoặc lỗi key/model |
| Harness fixture | Chạy đủ UI rewrite/suggest/reset/activation bằng provider doubles, AUTH/TLS/PG16 thật | Final fixture40 PASS; chờ history load trước chụp ảnh. Lượt fixture trước39 PASS; không cộng các lượt thành scenarios hoặc thay live acceptance |

Các suite đều dùng DB fixture riêng, không reset DB demo. Kết quả SMTP riêng không làm cả suite liveUI PASS: lượt3 exit1 vì Gemini. Lượt2 có1 lần gọi provider, chưa tới SMTP. Lượt1 dừng trước scene ở helper, trước generation/reset. Probe chẩn đoán riêng dùng prompt tổng hợp và chỉ in model/HTTP status/mã lỗi đã lọc; không log key/request/output text.

## Những lỗi của bộ kiểm đã phát hiện

- LiveUI lượt1: helper await gọi root khi Stage chưa có Scene ở bước seed AUTH. Thêm guard như các harness có sẵn, không sửa runtime.
- LiveUI lượt2 chưa có mã lỗi provider, chỉ dừng khi Use không được bật. Lượt3 thêm provider category/success count và kiểm SMTP riêng; xác định partial SMTP PASS và Gemini chưa đạt. Giữ toàn bộ log FAIL, không tự kéo timeout production.
- Lượt fixture đầu bị truyền token thành từng ký tự do PowerShell splat một String thay vì string[]. Đã khai báo array tường minh trước khi splat và chạy lại full fixture. Không sửa product/UI để né test.
- Runner chờ theo cooldown10s của LlmService giữa hai request của cùng actor; không thay rate limit. Source hiện tại vẫn cần full RC E2EE/multi-process/ZIP sau khi đủ dependency.

## Đối chiếu đủ27 task V2 của Anh

| Task | Mức hiện tại và phần còn lại |
|---|---|
| #87/#88 | Có architecture/JDBC/transaction, foundation23 PASS ở từng runner mới. Cần review/docs và nghiệm thu RC đúng SHA |
| #93/#94/#95 | Account/backend/UI đã có, AccountUi54 lịch sử trên cùng runtime; còn RC role ZIP và đối chiếu tiêu chí gốc |
| #96/#97/#99 | Profile/password/revocation đã có; CodeAUi kiểm revocation/account isolation mới; còn đủ phạm vi RC |
| #98 | SMTP/UI activation mới đạt và inbox được xác nhận; còn review và role ZIP RC |
| #100/#101/#102/#103 | Social/quyền/online có code; CodeAUi mới kiểm flow UserWorkspace, không thay toàn bộ race/RC |
| #129/#130/#131 | API trước đây đã có live10/10; hiện liveUI Gemini chưa đạt503. Consent/draft và fixture phải ghi riêng; không coi API cũ chứng minh provider hiện tại đạt |
| #133 | Đã sửa các blocker/mức local lỗi thời và bổ sung evidence/runbook. Matrix tổng chưa chốt khi fullRC thiếu |
| #135/#205 | Đã chuẩn bị runbook source/liveUI/ZIP/DB/multi-process/hash. FullRC chưa chạy vì E2EE/package dependency còn bị chặn |
| #136 | Giữ bản nháp kỹ thuật hiện có; cập nhật tài liệu/evidence phục vụ code. Báo cáo/video/slide cuối sau RC ổn định |
| #186/#188 | Cập nhật base/handoff, policy rejoin và dependency, báo checkpoint thực tế. Không đổi policy đã duyệt hoặc nhận đã hoàn tất cả nhóm |
| #189/#190/#193/#194 | Kết quả mới ghi trong bảng đầu; có code/kiểm theo phạm vi, còn review và RC, Gemini đang có blocker riêng |
| #202 | Tiếp tục giữ gate review/dependency; chưa tự merge dev hoặc kéo parent đang lỗi để mang221 vào |

## Review và điều kiện tích hợp

Minh217/353a87a,218/9574e86,220/94653f2 vẫn Changes requested tại lần kiểm đầu lượt thực hiện.221/7fdae32 đã approve phạm vi test. Khoa gửi COMMENTED cho222/a6a9642 (đã tự chạy các UI suites, AdminFinal74/ProviderBoundary12) và221 (đã chạy đủ6 scenarios). COMMENTED không thay APPROVE theo CONTRIBUTING.213/394245d và214/bca5f55 vẫn draft; acceptance0ffc0e5 chỉ test/docs, chưa PR và vẫn loại hai ca rejoin mất cache/retry đổi mode khỏi kết quả báo cáo.

Giữ policy: cùng active device được nhận lại envelope từng có quyền; ẩn giai đoạn vắng, chặn revoked/outsider. Nhánh acceptance của Khoa còn ghi cần nhóm chốt policy; đây là tài liệu cần đồng bộ, không phải yêu cầu người dùng chọn lại.

Chỉ tích hợp khi Minh sửa ba lỗi có regression, Khoa bàn giao UI/epoch/acceptance đủ dependency và review exact head đạt. Từng bản ghép phải kiểm lại CI/UI/DB/fault, ghi một SHA và hash artifact; sau đó mới dùng runbook để nghiệm thu205/135. Không đóng task cha từ kết quả partial hoặc chạy lại code không đổi để nhận là fix mới.

## Evidence và việc tiếp theo

[Prompt, log PASS/FAIL, snapshot, ảnh và metadata](../ai-evidence/member1_24127014/anh-v2-execution-2026-12-08/). Không bịa giờ từng tin, không nhận auto test là sinh viên tự test. Giữ README/AI log và provenance. Lượt live Gemini tiếp theo chỉ nên thực hiện sau khi endpoint sẵn sàng hoặc có thông tin mới, ghi số request/call thực tế; không đổi key/model/endpoint production chỉ để làm xanh.

[Runbook nghiệm thu](rc-acceptance-runbook.md) là đầu ra chuẩn bị #205, không phải log đã chạy fullRC. PR222 cần member review đúng head mới; approval cũ hoặc CI của head trước không thay gate này.

## Cập nhật khi Minh/Khoa vừa push bản sửa

Trong lúc thực hiện đã fetch được217/a7c4220,218/e6d21bd,220/f63f3a3,221/e3804f8 và draft UI223/9deee47 (thay214); acceptance Khoa6626598. Đã kiểm độc lập theo bảng dưới; các nhận định head cũ ở phần đầu chỉ mô tả lúc bắt đầu, không thay kết luận cho head mới.

## Kết quả review và tích hợp mới

| PR/head | Actual độc lập | Quyết định |
|---|---|---|
|217/a7c4220|Maven/Device57 PASS. Repro service/DAO MINE user-lock prefix + prepareDevices thật với barrier: PREPARE SQLSTATE40P01, assertion no-deadlock FAIL; PG excerpt xác nhận FK KEY SHARE users và group FOR UPDATE|[Changes requested](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/217#pullrequestreview-6242883035); rejoin cũ đã sửa, P1 mới còn chặn|
|218/e6d21bd|Maven/Send46 PASS, mode retry hai chiều, wrong-mode insert và rows/counter|[Approve delta](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/218#pullrequestreview-6242884515); chưa ghép do parent217|
|220/f63f3a3|Maven/compile127; stale output reject trước ghi, marker giữ nguyên; fresh exact2 stores; full packaged preflight PASS|[Approve](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/220#pullrequestreview-6242949108); đã merge vào222 tại633d70a, không đổi src/main|
|221/e3804f8|Lượt đầu timeout12s LOGIN B sau5b; lượt2 full6 scenarios PASS, không sửa source/timeout|[Approve phạm vi test](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/221#pullrequestreview-6243024438); chưa ghép do parent217|
|223/9deee47 draft|Maven và DirectChatUi73 PASS; Group UI gốc FAIL line213 compact size. Test tạm chỉ đổi2 dòng sizing theo kích thước hiện tại, giữ assertion bounds và chạy riêng GroupSendUi88 PASS|[Commented](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/223#pullrequestreview-6243074121); giữ draft/chờ parent. Không nhận full suite gốc PASS hoặc approve toàn bộ security/UI từ test tạm|

Bản test tạm223: scene ảnh regular1106x596, đặt Stage height640 không bảo đảm giảm scene height trên màn hình hiện tại. Đổi thành `max(minHeight,currentHeight-80)` và width tương tự; runtime không đổi. File kiểm dẫn xuất/runner/log/ảnh nằm trong evidence, ghi rõ author fixture và phần reviewer điều chỉnh.

Sau merge220, chạy full preflight trên chính bản ghép633d70a PASS: role JAR/ZIP/jdeps/hash; fresh/demo/upgrade/rollback/rerun/V1 restore001–005; API12, DIRECT6+3, PairUI11+7, M210, GROUP7, User5/Admin3; V2 restore API3/M24/GROUP5, fingerprint/rerun và đổi DB/port không rebuild. Các count là assertions từng suite, không cộng thành scenarios duy nhất. Đây là chat thường/DB005; không nhận RC E2EE006/007.

Bổ sung PackageInventoryCheck6 và CI Windows để regression output cũ không bị mất: extra store bị reject trước khi đổi cert/JAR/lib; không cần build/provider hoặc private store thật. Live UI fixture final40 PASS; build release/compile128, architecture5186+negative/DTO và3 role artifacts PASS. Trạng thái CI mới/review integration được theo dõi ở222, không lấy CIa6a9642 làm kết quả của head mới.

Không có217/218/221/223 trong ancestry222 ở bản ghép này. Phần code đủ điều kiện mới gồm script220 và test/docs của Anh; toàn bộ runtime UI/source vẫn bằng7a47181. #202/#205 và full135 còn bị chặn bởi deadlock/E2EE/RC; Gemini live hiện cũng chưa đạt503. Không tự đóng issue hoặc merge dev/main.

Private audit cuối:2648 git blobs/1124 working files/7805 archive members trong scope metadata,0 configured-secret match/0 pattern candidate/0 skipped. Lượt audit đầu dừng ở BadZipFile vì regression mới cố ý đặt marker văn bản tênChatServer.jar; bản audit local bổ sung xử lý đúng marker fixture theo path+nội dung, vẫn quét byte, còn archive release hỏng khác vẫn fail. Giữ cả log đầu và code audit/JSON cuối. Không nhận kiểm mọi file/mọi remote object/cloud key policy.
