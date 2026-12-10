> Cập nhật09/12: account/social/history/Admin/fault/restore từ cùng ZIP đã đạt; live RC46 đạt một lượt riêng cùng hash và người dùng đã nhận email. [Báo cáo full RC và scope/review](full-rc-progress-2026-12-09.md). Còn review độc lập222 và hồ sơ/kiểm chéo chung.

> Cập nhật09/12: hai UserApp JVM đồng thời từ cùng ZIP candidate đã đạt trao khóa/gửi/giải mã, kick–rejoin, mở JVM mới/cùng kho khóa, creator-left và DB restore/rerun001–007. [nghiệm thu E2EE nhiều UserApp JVM09/12](e2ee-userapp-rc-2026-12-09.md). Chưa có review mới của Minh/Khoa trên222; full RC/live artifact và hồ sơ còn mở.

# Tiếp tục tích hợp E2EE và phần việc của Anh — 08–09/12/2026

Nhánh222 `integration/v2-reviewed-code-20261208`; source head trước docs `cc79fa0283720f0efc5e83606506ada7e875bb76`, CI run48113737356 SUCCESS4/4. Runtime sau recovery/multi-HIDEbc47212 và Gson909f852. Chưa merge dev/main; không tự approve222 hoặc gọi đây là full RC đã nghiệm thu.

## Thay đổi đã thực hiện

- #223 gốc vẫn65825ed, chưa có bản sửa mới. Ghép nguồn Khoa ở8ebf847 rồi Anh sửa recovery tạibc47212: dialog xác minh kết hợp thiết bị thành viên hiện tại với historical sender lấy từ các envelope `GROUP_KEYS.MINE` đã cấp quyền. Chỉ fingerprint được cung cấp độc lập mới tạo trust; không tự tin fingerprint server, không mở rộng DEVICES.LIST và không lấy key cho device revoked/người ngoài.
- Ghép backend/crypto/fault đã review qua46b7708, giữ ancestry của211/213/217/218/221 và nguồn tác giả. Conflict duy nhất ở selector verify-jdbc được ghép union để giữ LiveServicesUi opt-in/fixture cùng các check E2EE. UI merge giữ helper chờ quyền gửi và fix fixture picker của222; không lấy lại214 trùng source.
- Final U11e: cho chọn nhiều tin, typed client gửi array IDs qua HIDE đã có. UI chặn quá100; server giữ validation/permission/transaction. UI kiểm hai dòng không liền nhau, giữ dòng giữa và toàn bộ phía peer.
- Thêm E2eeMembershipRaceCheck qua production TLS/PG16 và row-lock barrier: SEND mã hóa vs kick/leave/khóa OWNER; đúng một hoặc không row theo thứ tự commit, counter khớp row, epoch retire, actor bị kick/leave bị chặn, successor còn quyền chỉ nhận duplicate đã commit; fresh send bằng epoch retired bị chặn và không fallback plaintext. Thêm CI trên DB mới riêng, không dùng DB đã bị các regression khác thay đổi.
- Đồng bộ Gson2.13.2 theo pom: thay lib2.10.1 cũ và đưa các jar cũ sinh ra ra ngoài runtime dependency folders, giữ dưới target thay vì xóa. Kiểm và gói cuối không còn nạp hai phiên bản. Release CI compile thêm crypto acceptance bằng đúng client-only JAR/lib.
- Thêm ReleaseE2eeCheck: chạy crypto từ User JAR/lib với Server JAR process riêng, hai TLS sessions; reopen fixture keystores, trao envelope, gửi/decrypt, cùng nonce không nhân row, không lộ plaintext qua search. Sau DB restore/đổi port/rerun migration đọc và giải mã lại đúng dữ liệu. Không đưa keystore thử hoặc DB dump vào evidence Git.

## Kiểm chứng và giới hạn từng lượt

| Lượt | Actual | Scope/giới hạn |
|---|---|---|
| Build/compile/architecture/role | BUILD SUCCESS; compile142; architecture5874 + fixture âm/DTO;3 role JAR PASS | Source dependency graph; không thay UI/RC |
| Device/Send |59 /46 PASS | TLS/PG16, crypto client thật; đã ghép API/head217/218 |
| Epoch/G06 |33 /29 PASS | G06 này là nhóm thường; không cộng nó thành encrypted scenarios |
| Encrypted contention |23 checks,3 race scenarios PASS | Row barrier qua production TLS; row/counter0/0,1/1,0/0 ở lượt lưu; branch-dependent assertion count không là số scenario |
| RetryOffline |6 scenarios PASS | Server/User JVM tách riêng từ source classpath; không gọi là JAR UserApp acceptance |
| Source UI trước Gson alignment | Direct73, Group117, M2Ui23, M2Workspace34, DirectFailure40 PASS | Group117 gồm creator-left/reopen/same-device, fingerprint sai/đúng, ẩn rejoin-gap và new-owner rotation |
| Multi-HIDE cuối | Direct81 PASS | Fixture đầu FAIL vì gửi lần2 khi button disabled; sửa riêng fixture chờ send và content checks qua paging, không tăng timeout hoặc bỏ assertion; giữ logFAIL |
| Phần Anh sau Gson alignment | CodeAUi496; AdminFinal74; ProviderBoundary12 PASS | UI social→group/cancel/stale/draft/revoke và API Admin/provider boundary; provider boundary dùng injection local, không gọi live |
| UI cuối sau Gson alignment | Direct81/Group117/M2Ui23/M2Workspace34/DirectFailure40 PASS | Một source JVM/nhiều windows; không nhận là2 encrypted UserApp JVM từ ZIP |
| Store/package cuối | ServerSecret27; PackageInventory22 PASS | DPAPI/ACL/atomicity và actual launcher child environment; unknown stores/junction bị reject trước ghi |
| E02 crypto source211 | Cipher17/Envelope+keystore26 PASS | Crypto/check files ở9f276b8 khớp review checkout217/e3b6a79; restart/wrong key/signature/AAD/recipient/keystore checks |
| Live UserApp được opt-in riêng |40 PASS; Gemini2 requests, SMTP1 accepted | Rewrite/suggest/consent/cancel/apply/no SEND và reset/old-new activation/revoke/pending; source UI run trước alignment909f852. Không nhận inbox xác nhận mới hoặc live trên artifact cuối |
| Full packaged preflight | PASS001–007, API/DIRECT/PairUI/M2/GROUP/User/Admin/restore/external config | dist/preflight-4e4b6fc2dbc846daa2a1ea9eb84eeda7; hai UserApp JVM thật cho chat thường; chưa crypto API bổ sung trong lượt này |
| Packaged crypto bổ sung | E2EE full8/restored6 PASS, R03001–007/restore/config PASS | dist/preflight-5eb94b261c59460399a072dd81f0bb15; SkipUi, hai TLS sessions trong một client-check JVM và Server JAR riêng. Không thay full encrypted UserApp multi-process |
| So hash hai lượt package |3/3 JAR hashes giống nhau | ZIP hashes khác do PREFLIGHT metadata, ghi riêng trong run-metadata.json; không lấy ZIP hash lượt khác làm kết quả cùng artifact |
| CIcc79fa0 |4/4 SUCCESS | Có backend regressions, epoch/G06/encrypted contention DB riêng, client-only package compile, role boundaries và Windows store/launcher/package gates |

Các số là assertions theo runner, có ca trùng; không cộng thành số chức năng độc lập. Một lượt live duy nhất được chạy sau khi người dùng chọn rõ “Cho phép một lượt live SMTP/Gemini”. Invocation trước đó bị auto-review chặn trước chạy; không bypass. Không có thêm live call sau lượtPASS.

## Task con đủ điều kiện đóng và phạm vi review

- #195 CODE-08: source211/9f276b8, Minh APPROVED; Anh đọc primitives/keystore và chạy E02 17/26 trên source crypto/check files đã đối chiếu giống head211, không tự review source mình viết. Đủ bàn giao client crypto; parent126/UI198/fullRC không tựDone.
- #197 CODE-10: source218/dcf12b1 đã approved, các file SendMessageService/MessageDao/E2eeSendCheck không đổi trong integration; Send46, packaged crypto8/6 và contention kiểm quyền/epoch/row/quota. Đủ server encrypted send/history; không nhận full parent128.
- #201 CODE-14: source221/40cf74c đã approved đúng head, RetryOfflineCheck không đổi,6 scenarios multi-JVM và DirectFailureUi40/draft/account isolation đạt. Đủ task bàn giao runner/fault theo scope source; parent118/full packaged E2EE còn riêng.
- #193 CODE-06: source flow ở207/1f0b14f và presentation208/85333a1 đã được Khoa review dạng COMMENTED kèm M2Workspace34/M2Ui23/group UI. CodeAUi496 mới xác nhận selection/cancel/stale/draft/account revoke qua UserApp thật. Các đổi sau của hai pane là style208 đã được review; không gọi COMMENTED là APPROVED toàn PR.
- #194 CODE-07: phần provider/launcher/store từ207 không đổi; Khoa đã review CODE-A và chạy ProviderBoundary12. Lượt này ProviderBoundary12/ServerSecret27/PackageInventory22/liveUI40 và scan source/evidence/artifact được lưu. Đủ phạm vi cấp secret riêng/endpoint; không tự đóng129/130/131 hoặc205.

Review Khoa207: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/207#pullrequestreview-6242306197
Review Khoa208: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/208#pullrequestreview-6242303252

Phân biệt tiêu chí task bàn giao với merge: checklist CODE yêu cầu reviewer khác tác giả và kiểm liên quan; review COMMENTED có đọc/test đúng phạm vi được ghi đúng loại, không biến thành approval. CONTRIBUTING mục5 yêu cầu member khác APPROVE trước merge dev. #222 vẫn Changes requested/chờ review delta mới; không self-approve hoặc merge dev/main. Không đóng193/194 từ lời hứa review: đã có review/test của Khoa trước đó và lượt kiểm phạm vi hiện tại; bằng chứng không thay review mới cho delta recovery/multi-HIDE của Anh.

## Phần Anh còn phải làm / cửa chưa đủ Done

- #188/#87: contract hiện thực và owner/file map đã cập nhật; còn review/đối chiếu chung trên bản cuối, không tự ghi cả3 đã duyệt.
- #133/#202: matrix/runbook/DAG/source tích hợp đã cập nhật; chờ reviewer khác tác giả kiểmbc47212/Gson/CI/new acceptance code trên head mới. Không tựapprove222.
- #205/#135: encrypted UserApp hai JVM từ cùng ZIP candidate đã đạt09/12, gồm restart/creator-left/restore. Còn final live scope đúng artifact, full chức năng RC và review độc lập. [Actual/hash/log](e2ee-userapp-rc-2026-12-09.md).
- #98/#129–#131 và account/social parents: live40 không còn FAIL503 ở lượt mới, nhưng scope review/task cha và final RC còn phải đối chiếu; không đóng hàng loạt.
- #136: technical report/design đã sửa theo source mới; bảng đóng góp100%, ảnh/video/bản tự đánh giá đúng mẫu và xác nhận từng người vẫn chưa tự điền. Theo code-first, phần trình bày cuối làm sau acceptance.
- #203/#204/#206: đã có package/DB/crypto restore candidate và hashes cho Minh/Khoa kiểm chéo; code bundle cuối cần reviewer/RC, không tự nhận đây là gói nộp đủsrc/release/script/git/report.

## Tái lập

JDK21.0.12, PostgreSQL16.16, JavaFX21.0.2/Windows. Chạy các selector E2eeDevice/E2eeSend/G06/E2eeRace/RetryOffline/CodeA của scripts/verify-jdbc.ps1 với PostgresBin fixture; GroupSend -WithUi -UiOnly dùng nhiều cửa sổ UserApp. Provider fixture dùng -UseFixtureProviders; live cần phép rõ ràng và -AllowLiveServices. Full verify-release-preflight trên source đã build; crypto full/restored tự chạy trong script mới, dùng client-only JAR/lib. Đọc metadata để phân biệt lượt full UI trước và SkipUi bổ sung, không gộp scopes.

[Prompt/log/hashes/ảnh và run-metadata](../ai-evidence/member1_24127014/e2ee-integration-2026-12-08/). AI/Codex thực hiện các bước nêu trên theo yêu cầu, giữ nguồn Minh/Khoa; không xác nhận thay sinh viên hiểu bài hoặc tự nghiệm thu tay.