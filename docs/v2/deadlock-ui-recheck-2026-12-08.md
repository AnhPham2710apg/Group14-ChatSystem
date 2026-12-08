# Review lại deadlock217 và UI223 — 08/12/2026

Base tích hợp222/1075755. Lượt này fetch/pin source, đọc thay đổi và chạy kiểm trên worktree riêng; không sửa runtime hay gọi SMTP/Gemini. Giữ UI V1 trong222. Chỉ ghép code khi review và dependency đạt.

## #217: chưa có commit sửa deadlock

Head vẫn `a7c4220cf93972a91a2ec0e383dd02b8e5db4c60`. Minh đã trả lời nhận repro và đang sửa reader/shared lock cùng regression có barrier, nhưng chưa push thay đổi tại lượt kiểm này. CI4/4 của head cũ không thay ca khóa đồng thời.

Giữ [request changes40P01](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/217#pullrequestreview-6242883035) và [repro đã commit](../ai-evidence/member1_24127014/anh-v2-execution-2026-12-08/revised-pr-217/): MINE-prefix giữ user UPDATE, PREPARE giữ group rồi chờ FK KEY SHARE users; barrier tạo vòng chờ và PREPARE nhận40P01. Đây là service/DAO lock-prefix repro trên a7c4220, không phải hai RPC TLS trong ca bổ sung. Không chạy lại nguồn không đổi hoặc dùng prefix cũ để đánh giá một implementation khóa mới chưa có.

## #223: sửa compact đạt; phát hiện thiếu đường xác minh lịch sử

Head mới `65825edff58b33fcfd4c90c8e491ac7b73681254`, vẫn draft và dựa218/e6d21bd. So với9deee47 chỉ sửa helper Send chờ enabled và compact sizing tương đối; không đổi runtime. Maven release/compile141 PASS.

Bộ UI gốc trên head này: DirectChatUi73 PASS, GroupSendUi93 PASS, M2Ui22 PASS, rồi FAIL ở M2WorkspaceUi “Create group dialog was driven by names, not raw IDs”. Source branch chưa có fix lookup fixture qua search trong222; không nhận full aggregate suite PASS hoặc DirectFailureUi đã chạy. Counts93 có thêm wait/check từ helper Send, không cộng với các lượt88 cũ thành scenarios.

Ca bổ sung dẫn xuất từ GroupSendUiCheck của Khoa, giữ backend/crypto/UI thật qua TLS/PG16:

1. Chạy flow cấp khóa, gửi/đọc, B rời/vào lại, mở lại cùng device và đọc lịch sử được cấp như fixture tác giả.
2. A (người cấp epoch) rời nhóm mã hóa và chuyển owner choB; B vẫn là thành viên có quyền.
3. B đóng/mở UserApp lần nữa, mở cùng kho khóa; assert fingerprint vẫn bằng device B cũ PASS.
4. SessionB gọi MINE; assert vẫn có envelope được cấp trước đó với senderA PASS.
5. UI yêu cầu xác minh; bấm xác minh không mở dialog, `historical verification dialog=false`. Expectation cho phép B xác minh độc lập old creator để phục hồi history FAIL.

Nguyên nhân ở `verifyDeviceDialog`: chỉ lấy user IDs từ memberNames hiện tại, bỏ actor. Sau khiA rời, nhóm chỉ cònB nên danh sách rỗng. GroupChatCrypto mới giữ trusted map theo phiên nên không unwrap envelope senderA. UI thiếu đường nhập fingerprint A đã biết, dù backend vẫn trả envelope theo quyền lịch sử. Log notice tiếng Việt có thể mất dấu do console encoding; assertion dùng sự tồn tại dialog và các điều kiện API/device, không suy từ chuỗi log lỗi mã hóa.

Đã [request changes223](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/223#pullrequestreview-6243795312) tại đúng65825ed. Cần cho xác minh historical sender từ các envelope MINE được cấp quyền (hoặc trust persistence an toàn theo thiết kế); giữ fingerprint ngoài băng, không tự tin fingerprint server trả và không nới global device visibility. Bổ sung creator-leaves/reopen/same-device regression.

## Tích hợp và gate còn lại

218/e6d21bd và221/e3804f8 đã approve theo scope ở lượt trước, nhưng vẫn phụ thuộc217. Không ghép các parent vào222 khi40P01 chưa sửa, hoặc ghép223 có ca history recovery FAIL. 214 là lịch sử chuẩn bị, dùng223 khi đủ điều kiện để tránh trùng. 213 vẫn draft; business epoch/migrations có trong chuỗi server cần đối chiếu khi tích hợp, không kéo thêm CI thiếu dependency.

222 vẫn giữ runtime7a47181, package fixes220/633d70a, các kiểm/evidence của Anh tại1075755. Thay đổi lượt này chỉ docs/evidence; không đổi UI/source, không merge dev/main hoặc tự approve integration. CI/reviewer của head docs mới được theo dõi ở PR222, không lấy CI cũ làm head mới PASS.

## Tái lập và evidence

[Prompt, snapshots, log và fixture dẫn xuất](../ai-evidence/member1_24127014/deadlock-ui-recheck-2026-12-08/). Tạo checkout65825ed riêng, Maven resolve dependencies trước; chạy `py <evidence>/prepare-creator-left.py` với cwd checkout đó. Sau đó:

```powershell
./target/creator-left-review/verify-creator-left.ps1 -PostgresBin <pg16> -Check GroupSend -WithUi -UiOnly -JavaFxModules <fx-modules> -JavaFxNative <fx-native>
```

Script prepare chỉ tạo source/runner dưới target; source production không đổi. Runner thêm ca trên author fixture và chọn riêng GroupSendUi, không nhận các suite khác đã chạy trong lượt bổ sung. Case dùng DB/store fixture riêng, không chạm kho khóa người dùng thật. Trên head65825ed hiện tại expectation dialog FAIL; không sửa fingerprint/skip assertion để nhận PASS. Đọc diff và log trước khi dùng ca này đánh giá source head khác.

AI/Codex hỗ trợ đọc source, chạy fixture, viết ca bổ sung/review và báo cáo. Không xác nhận thay việc sinh viên đã đọc hiểu/nghiệm thu tay hoặc full E2EE/ZIP RC.
