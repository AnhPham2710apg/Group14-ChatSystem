# Review #209/#217/#218 và tích hợp có điều kiện — 08/12/2026

Thực hiện theo yêu cầu chủ repo: ưu tiên review ba PR đúng head, chạy kiểm độc lập, chỉ ghép phần đủ điều kiện; tuân thủ CONTRIBUTING/AI_RULES. Đây là kết quả của code/check đã chạy, không phải nghiệm thu toàn bộ V2.

## Kết quả review trên GitHub

| PR | Head đã đọc/kiểm | Review đã gửi | Căn cứ |
|---|---|---|---|
| [#209](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/209) | `97b4238258b2c6b2740ab59db15db998662afbb6` | [APPROVED](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/209#pullrequestreview-6239000386) | Source review; build/compile; DirectChat39 + AccountUi54 + DirectChatUi73, GroupSend29 + M2Network52 PASS. DirectChat39 chạy lại trong lượt GROUP; không cộng thành ca độc lập |
| [#217](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/217) | `353a87aba48566b3505f09538aac15ee1abde54e` | [CHANGES_REQUESTED](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/217#pullrequestreview-6238958293) | Baseline E2eeDevice56 PASS, nhưng ca policy rejoin bổ sung FAIL |
| [#218](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/218) | `9574e86f9672854ca7835df76ce8030d1bf5029b` | [CHANGES_REQUESTED](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/218#pullrequestreview-6238958907) | Baseline E2eeSend41 PASS, nhưng retry sau đổi mode bổ sung FAIL; dependency217 còn blocker |

Ba checkout detached riêng được tạo từ đúng SHA, production/source PR không bị chỉnh. Maven release và compile.bat đã chạy cho cả ba. Foundation23 và kiểm cấu trúc migration có phạm vi riêng, không cộng vào số kiểm nghiệp vụ. Không gọi SMTP/Gemini thật trong review.

## Phát hiện đã tái hiện

### P1 — #217: không trả envelope từng được cấp sau rejoin

`GroupEpochDao.mine`, dòng58: `e.created_at>=current_member.joined_at` giới hạn epoch theo lần vào mới nhất. Ca thực: C đã được cấp epoch3, cùng thiết bị vẫn còn hiệu lực; remove C rồi add lại. MINE trả `[]` thay vì trả envelope3 đã từng được cấp.

Policy người dùng đã chọn là giữ tin từng có quyền thấy và ẩn khoảng vắng mặt. Snapshot `group_epoch_members`/envelope đã chứng minh quyền của thiết bị ở epoch cũ; lọc theo joined_at mới nhất làm mất khả năng lấy lại khóa giải mã lịch sử đó. Cache cũ có thể che triệu chứng, không thay được API. Contract mục3/test cũ của PR lại đang kỳ vọng không lấy khóa cũ sau rejoin, nên baseline xanh chưa chứng minh đúng quyết định người dùng.

Đề nghị Minh/Khoa sửa điều kiện theo snapshot/envelope + membership hiện tại, giữ chặn epoch vắng mặt, người ngoài nhóm và device revoked; sửa cả contract/test. Ca bổ sung dùng bản sao fixture E2eeDeviceCheck của chính head217, thay riêng expectation rejoin theo policy; không nhận là test được viết từ đầu độc lập hoàn toàn.

### P2 — #218: retry tin đã commit bị mode guard chặn

`SendMessageService.groupSend`, dòng99–102: mode guard chạy trước lookup duplicate. Ca thực: ciphertext đã commit; OWNER tắt mã hóa; actor vẫn là thành viên, cùng sender device chưa revoke; retry đúng conversation/UUID/frame/epoch/device bị `CONFLICT` thay vì trả message đã lưu.

Đây là kiểm phần retry sau commit/mode change, không thực sự làm rơi ACK. Nếu ACK đầu bị mất thì cùng lỗi khiến client không xác nhận được tin đã gửi. Đề nghị lookup duplicate đúng conversation sau guard quyền phù hợp, trước mode/epoch/counter dành cho insert mới; kiểm cả chiều plaintext→encrypted, không thêm row/counter/event và request mới sai mode vẫn bị chặn. Repro là bản sao fixture E2eeSendCheck của head218, thêm retry sau setEncryption(false).

Nguồn/runner bổ sung và log FAIL được giữ cùng evidence. Cả hai runner đều dừng DB tạm sau lỗi. Request changes đã post kèm inline file/dòng và commit_id cụ thể; không sửa nhánh của Minh hoặc tự approve phần chưa đạt.

## Phần được ghép thử

Nhánh `integration/v2-reviewed-code-20261208` tạo từ `origin/dev` `0abb5ee`, tiếp nhận baseline UI215 `fb7e13f`, rồi merge nguồn209 `97b4238` thành **`99300742798d25d23d113d2b4580af167843e04d`**. Giữ lịch sử/tác giả, không squash hoặc đóng PR gốc.

- Merge209 với UI hiện tại không conflict; delta so UI215 chỉ gồm9 file/251 thêm/23 bỏ của search/CLEAR và check/docs liên quan.
- `LiveDirectPane` của bản ghép trùng source209 đã review. CSS, button trắng, TableSizing, Admin dialogs, AI icon/consent và các thay đổi UI của215 được giữ.
- Không ghép217/218 đang có finding, hoặc draft213/214 vào baseline này. Chưa có encrypted SEND/UI/rotation đầy đủ trong bản ghép; không gọi đây là full RC.
- Approval UI215 cũ của Minh là ở f1ce62e, không thay fresh review bản UI215/fb7e13f hoặc bản ghép. PR integration vào dev vẫn cần Minh/Khoa review và approve độc lập; không merge dev/main trong lượt này.

## Kiểm bản tích hợp

Mỗi lượt phải gắn SHA9930074, dùng PostgreSQL tạm/TLS/JavaFX, không sửa Server/DB demo đang chạy. Kết quả cuối được ghi trong `run-metadata.json` và logs ở evidence; source/provider/package được tách rõ. Không cộng các lượt trùng hoặc lấy test từ head gốc nhận là đã chạy trên bản ghép.

UI chung kiểm account, DIRECT/search/CLEAR, GROUP, Admin/M2, workspace, AI và lỗi kết nối; targeted kiểm bảng/nút/icon/draft/dialog/form Admin. Backend GROUP kiểm ranh giới lịch sử rejoin/CLEAR. Build release/compile.bat, architecture/negative fixtures, role JAR và secret boundary là gate bổ sung.

Lượt UI chung đầu tiên dừng ở `GroupSendUiCheck` dòng49, ca gửi tiếp sau kick. Helper đặt draft rồi `Button.fire()` mà không chờ send-enabled; event nhóm có thể đang tải lại quyền. Đã thêm chờ send-enabled với timeout/assertion, ghi log nếu phải đợi và chạy lại toàn suite; GROUP UI29 và M2Ui23 đã qua trong lượt chạy lại. Log đầu không ghi trực tiếp trạng thái disabled tại thời điểm bấm, nên chưa chứng minh đó là nguyên nhân duy nhất của lần fail. Không đổi runtime để làm xanh. Commit `62ab625` chứa đồng bộ test và tài liệu review; `src/main` giữ nguyên tree của merge9930074. Giữ log FAIL đầu và kết quả cuối riêng, không nhận lượt đầu PASS.

Lượt thứ hai dừng ở `M2WorkspaceUiCheck` lúc chọn thành viên tạo nhóm. Ca DirectChatUi mới tạo50 tài khoản `uidirect.page.*` để kiểm search ngoài trang; picker chỉ tải50 người/trang, trong khi driver M2 chỉ đợi workspace.member xuất hiện trong trang đầu mà không tìm kiếm/tải thêm. Commit `2302499` cho driver nhập `workspace.member` qua `#memberQuery`, chờ kết quả thật và chọn record bằng ID sau khi UI trả dữ liệu; đóng dialog lỗi bằng ButtonType.CANCEL thay chữ Cancel đã được Việt hóa. Không sửa MemberPicker/service hoặc bớt kiểm tạo nhóm/DB/draft/revocation. Lượt verified trên head2302499 hoàn tất PASS; số cuối lấy từ log đã dừng DB.

## Rules PR/review và việc còn lại

PR integration dùng title `[Feature]`, body bốn mục của CONTRIBUTING, base dev, refs/dependency/SHA/actual/evidence/AI đầy đủ. Request reviewer qua API Reviewers, không chỉ mention. Không nhận author-reported E2EE56/41 là toàn bộ an toàn sau khi ca bổ sung thất bại. Evidence/log/README AI được cập nhật, sinh viên vẫn cần tự đọc hiểu/giải thích và nghiệm thu tay.

- Minh/Khoa sửa217 rejoin/contract/test và218 retry/mode; bàn giao head mới để review/retest, tránh chỉ sửa assertion cho xanh.
- Khoa chốt readiness213/214, hoàn thiện UI crypto/hai client, G06 mã hóa và migration006/007 trên bản ghép E2EE sau sửa.
- Minh tiếp tục201/204; Khoa203; Anh202/205 chỉ có thể hoàn tất sau khi đủ code/dependency/fresh review và cùng một RC/ZIP đã kiểm.
- Nghiệm thu215 UI mới và resolve216 theo icon hiện tại; không đưa đồng thời Settings212 và icon215 thành hai hành vi chưa chốt.
- Thu đủ AI log nguồn của Minh/Khoa (kể cả PR log riêng) vào bundle; approval code209 có nhắc chuẩn hóa title/body nguồn trước merge.

Lượt này tạo PR review/tích hợp, không tự đổi assignee/Done hoặc đóng parent task. Code bundle, full RC, live provider UI và hồ sơ nộp vẫn cần gate riêng, không suy từ CI xanh của phần tích hợp.

## Kết quả bản ghép cuối

Production merge9930074; final UI test head2302499 chỉ đổi test/docs. UI chung **299 PASS** /7 suites; targeted bảng/nút/AI/form Admin **496 PASS**; backend DIRECT39/GROUP29/M2Network52 PASS. Foundation23 là kiểm riêng từng runner. Build release/compile128/architecture5183+negative fixtures/3 role JAR PASS; tracked-secret boundary PASS và private scan không match/candidate/skipped trong phạm vi metadata. Giữ hai log UI chưa đạt trước đó, không cộng các lượt trùng.

Xem [evidence/hash/repro](../ai-evidence/member1_24127014/review-integration-2026-12-08/). Đây là bản tích hợp có điều kiện, không phải full202/205 hoặc full E2EE RC; CI/review của PR integration là gate tiếp theo.
