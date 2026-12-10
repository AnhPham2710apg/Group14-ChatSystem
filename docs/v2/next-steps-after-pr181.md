# Kế hoạch tiếp theo sau PR181 — 06/12/2026

## Trạng thái vừa đối chiếu

Đã fetch origin và đọc lại Project/open PR/CI. Nhánh hiện tại sạch tại `5a15c5a4fb5acf2f628789b6df5586dd75ed98a1` trước khi thêm tài liệu này. Remote dev vẫn0abb5ee; WIP cũ của main được giữ nguyên. Không sửa code, chạy lại test, đổi Project, gửi review hay merge trong lượt lập kế hoạch.

- #181 vẫn draft, head5a15c5a, CI success3/3. #177–#180 vẫn draft và chưa có reviewDecision; không tự coi là đã duyệt. #176 APPROVED; #149 CHANGES_REQUESTED tại11bd85b.
- DIRECT thực tế đã có ở #180; lỗi mạng có kiểm soát đã kiểm ở #181: backend18, UI37, AccountUi54 và architecture4156. Các số này là evidence đã lưu, không phải lượt test mới. [Chi tiết và giới hạn](direct-failure-acceptance.md).
- #154 Admin, #165 M2, #168 DB, #173 crypto vẫn draft. M2 tại4c2d6c8 có group management/activity/spam và UI riêng; không được hiểu là G05/group-send/E2EE đã hoàn tất. SendMessageService của M2 vẫn từ chối type khác DIRECT theo source đọc trong lượt này.
- Inbox/model/credentials SMTP/Gemini vẫn chưa được người dùng chốt trong hội thoại. Chưa có xác nhận nghiệm thu tay UI của người dùng. Không giả lập các xác nhận này.

## Danh sách task

52 task #87–#138: **Done3 / In Review11 / In progress17 / Todo21**, không thay đổi so với snapshot trước #181. Board không đo đầy đủ mức triển khai: nhiều Todo đã có code/PR/evidence.

| Owner | Project | Task |
|---|---|---|
| Anh | In Review (11) | #87, #88, #93–#97, #99–#102 |
| Anh | In progress (8) | #98, #103, #129–#131, #133, #135, #136 |
| Khoa | In progress (9) | #92, #104–#108, #119, #120, #125 |
| Khoa | Todo (10) | #109, #110, #121, #122, #124, #126–#128, #134, #137 |
| Minh | Done (3) | #89–#91 |
| Minh | Todo (11) | #111–#118, #123, #132, #138 |

[Đủ tên/owner/target của52 task](repo-review-plan-2026-12-06.md#danh-sách52-task). Không đánh Done dựa vào việc có PR hoặc chỉ CI xanh. Khi owner xác nhận, cập nhật những Todo đã triển khai sang trạng thái phù hợp và ghi rõ phần còn thiếu.

## Ưu tiên mới

**Đợt code kế tiếp là ghép M2 vào nền #181, không tiếp tục viết thêm kiểm DIRECT cùng phạm vi vừa đạt.** Chỉ chạy lại hồi quy chịu ảnh hưởng khi code chung thay đổi, có lỗi hoặc phát sinh rủi ro mới.

| Đợt | Công việc cụ thể | Owner/phối hợp | Đầu ra và điều kiện đạt |
|---|---|---|---|
| 1A — backend M2 | Tạo worktree từ5a15c5a, pin M2 tại4c2d6c8. So diff GroupDao/GroupMembershipDao, GroupService/GroupMembershipService, GroupHandlers/GroupEvents; thêm ActivityDao/SpamDao và service/handler. Hòa giải phần Admin M2 với Admin hiện tại | Khoa nghiệp vụ; Anh integration; Minh network/chat | Draft tích hợp có factory production, real auth/version, lock order/transaction và event sau commit. Compile backend không JavaFX, check group/activity/spam/Admin đúng schema. Không chép ServerMain/UserDao/AccountClient cũ đè lên bản mới |
| 1B — một workspace | Theo mapping đã có: giữ ChatClient cho chat, tách GroupClient/SpamClient từ phần M2 cần dùng. Ghép quản lý nhóm vào UserWorkspace; bổ sung peer metadata cho spam; chuyển APP.OPEN với launchId/idempotency đúng contract | Anh UI/lifecycle; Khoa group/spam; Minh chat | Không có hai màn chat cạnh tranh selection/draft. Dùng user/group/conversation ID thật; logout/mất quyền đóng dialog/subscription; DIRECT/manual retry và profile vẫn hoạt động |
| 2 — group thường | #123 G05: gửi/broadcast/offline/history/ACK theo membership và ranh giới lịch sử; #124 race send/kick/leave/OWNER. Không lấy group CRUD làm group-send acceptance | Minh send; Khoa quyền/race | Hai–ba client gửi/nhận GROUP thường, retry không trùng, mất quyền không gửi/đọc ngoài phạm vi. Chỉ bỏ guard gửi GROUP thường sau khi có đường production và bằng chứng |
| 3 — E2EE | Review/chốt #125/#126, hoàn tất rotation #127 và client/history #128. Tích hợp mode/key epoch thật với chat | Khoa crypto; Minh chat; Anh LLM/session | Kho khóa/envelope/AAD/epoch, rotation, thiếu khóa fail-closed; LLM tắt trong E2EE. GROUP thường không phải chờ E2EE mới được nghiệm thu; GROUP mã hóa chỉ mở sau E04 |
| Song song — dịch vụ thật | Chốt inbox/model, cấu hình ngoài Git; test reset qua email nhận thật và provider thật bằng dữ liệu thử, kể cả lỗi | Anh | Ghi bằng chứng thật tách khỏi double, không log mật khẩu/key. Chưa có lựa chọn/config thì giữ trạng thái pending, không chọn hộ hoặc báo live đã đạt |
| Xuyên suốt — review/matrix | Review đúng head #149/#153/#154/#165 và #177–#181; cập nhật #133 và board theo owner | Reviewer khác tác giả; Anh tổng hợp | Kết luận review cụ thể, source/evidence khớp nhau; không tự approve hoặc coi draft dependency đã được duyệt. Việc chuẩn bị bản ghép riêng không cần chờ merge vào dev |
| 4 — RC và nộp | #132/#134/#135 build/cài/upgrade/restore/multi-client từ ZIP cùng RC; #136/#137 report/ảnh/video/tự đánh giá; #138 hash/tag/ZIP/biên nhận | Anh acceptance/report; Khoa DB/hồ sơ; Minh package/nộp | Một bộ source/JAR/config/DB/report khớp nhau, lỗi chặn đã re-test, ba người xác nhận phần mình. Merge dev/main và nộp giữ bước xác nhận riêng theo kế hoạch nền |

Chi tiết cách chuyển từng DTO/event/API: [M2 integration contract](m2-integration-contract.md). Đây là đề xuất kỹ thuật; chưa tự ghi các owner đã đồng ý hoặc bản ghép đã chạy.

## Thứ tự kiểm cho đợt1

1. Trước sửa: lưu bảng SHA và diff các file dùng chung, xác định source/test nào được lấy từ M2. Giữ nguyên các worktree chủ sở hữu.
2. Sau backend: chạy migration cần thiết trên PG16 tạm; dùng AUTH thật qua factory production. Kiểm quyền/version, rollback và event sau commit; không dùng LOGIN giả thay bằng chứng auth.
3. Sau UI: Admin + ít nhất hai User, group create/member/role/leave và spam/activity thật. Kiểm callback/dialog khi đổi view/logout/khóa user. Không gán kiểm tự động thành thao tác tay của thành viên.
4. Chạy lại hồi quy account/social/DIRECT/failure do chung factory/UserApp bị ảnh hưởng. Nếu cùng phạm vi đã xanh và không đổi thêm source liên quan, chuyển sang review/đợt2 thay vì lặp kiểm vô hạn.
5. Mở draft PR với scope cuối, source pin, lỗi đã quan sát và kết quả thật; giữ main/dev và Project không bị đóng hàng loạt.

## Lịch mục tiêu và rủi ro

- 06–07/12: đợt1 backend/UI M2 và review; chuẩn bị cấu hình live-service. Đây là mục tiêu điều phối, không phải cam kết hoàn tất khi thiếu dependency.
- 07–08/12: group send/race và crypto theo contract đã chốt; cập nhật ước lượng ngay nếu chậm.
- 09–10/12: full RC acceptance và báo cáo/demo. 11–12/12: buffer sửa lỗi, đóng ZIP/nộp nếu đủ điều kiện.
- 12/12 là mốc repo; chưa xác minh hạn chính thức của môn. Không tự dời target cũ để che việc còn thiếu.
- Critical path hiện là **M2 thống nhất workspace → group send/quyền → E2EE tích hợp → full RC → báo cáo/video/ZIP**. Review và dịch vụ ngoài cũng là gate, không được suy ra từ CI.

Nguồn vừa đối chiếu: [Project #2](https://github.com/users/AnhPham2710apg/projects/2), [PR181](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/181), [CI181](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/47610838603), [M2 PR165](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/165).
