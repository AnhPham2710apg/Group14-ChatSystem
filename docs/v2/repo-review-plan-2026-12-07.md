# Repo, task và kế hoạch — 07/12/2026

## Snapshot đã xác minh

Fetch origin, đọc Project #2/open PR/review/comment/CI và source trên nền #182. Head b9908283f750f6964aea243e20d5006ee6d6fbf2, worktree sạch trước khi viết kế hoạch; dev vẫn0abb5ee. Main có WIP cũ được giữ nguyên. Lượt này không chạy lại test, sửa code, đổi Project, gửi comment/review hoặc merge.

- #182 draft, CI3/3; chưa có comment/review. #177–#181 cũng draft, chưa được coi là approved. #176 approved; #149 vẫn Changes requested tại11bd85b.
- M2 đã được ghép và kiểm trong #182: backend52, componentUI16, UserAppUI34, packaged M2 full10/restored4; hồi quy account/DIRECT/fault và DB restore. Đây là evidence06/12 đã lưu, không phải lượt chạy mới. [Phạm vi](m2-workspace-integration.md).
- GROUP SEND chưa triển khai trong bản ghép: SendMessageService vẫn từ chối non-DIRECT và LiveDirectPane vẫn guard GROUP. Không tiếp tục lập kế hoạch “ghép M2 từ đầu”.
- Mới có PR183 AI log Minh tại4096260; đã đọc comment Minh ở #180 và review COMMENTED ở #165. Những trao đổi này chưa phải quyết định của chủ repo/nhóm.

## Hai điểm cần chốt trước G05

**Chia việc và chuỗi PR gốc:** Minh hỏi trên #180 ai giữ C07 #117, có giữ/đóng chuỗi #149/#153/#157–#159, và C03/C08 có tiếp tục do Minh làm trên nền #181 không. Minh đang tạm không sửa chuỗi gốc để tránh trùng. Đề xuất để chủ repo xác nhận: ghi rõ server C01–C06 nguồn Minh; phần UI/tích hợp do trợ lý thực hiện theo yêu cầu Anh, không tự gán thành đóng góp tay của Anh/Minh. Minh tiếp tục review chat và phần C03/C08 còn thiếu trên nền tích hợp đã chọn. Chuỗi gốc chỉ đóng/supersede sau khi đã giữ provenance và có quyết định rõ; không tự đóng trong lượt này.

**Lịch sử khi rời/vào lại nhóm:** review Minh ở #165 nêu participant chỉ có một khoảng. Đã đối chiếu code bản #182: join upsert from=max+1, through=NULL, ghi đè khoảng cũ; visible_messages chỉ kiểm khoảng hiện tại. Đây là nhận xét tĩnh có căn cứ, chưa chạy ca tái hiện mới. Không được tự tuyên bố group history đã đúng toàn bộ vì backend52 xanh.

Đề xuất quy tắc để nhóm chốt: giữ các đoạn lịch sử từng có quyền, giấu khoảng vắng mặt, mở đoạn mới khi rejoin. Nếu chọn quy tắc này, cần lưu nhiều khoảng visibility và cập nhật visible_messages để history/search/around/unread/ACK dùng chung predicate; thêm migration có backfill/rerun và kiểm giữ CLEAR/HIDE. Không chỉ hạ from về mốc cũ vì sẽ lộ tin trong khoảng vắng. Nếu nhóm muốn chỉ giữ đoạn mới nhất, cần ghi rõ quyết định và sửa tài liệu/test tương ứng. Chưa coi đề xuất là lựa chọn đã được duyệt.

## Task Project

52 task: **Done3, In Review11, In progress17, Todo21**. Không đổi so với06/12; có nhiều task Todo đã có source/PR/evidence.

| Owner | Done | In Review | In progress | Todo |
|---|---|---|---|---|
| Anh | — | #87,#88,#93–#97,#99–#102 | #98,#103,#129–#131,#133,#135,#136 | — |
| Khoa | — | — | #92,#104–#108,#119,#120,#125 | #109,#110,#121,#122,#124,#126–#128,#134,#137 |
| Minh | #89–#91 | — | — | #111–#118,#123,#132,#138 |

Đầy đủ tên task và target: [snapshot52 task](repo-review-plan-2026-12-06.md#danh-sách52-task); trạng thái hiện tại đã được đọc lại ngày07/12, không lấy tài liệu cũ thay truy vấn Project. Không tính số Done thành phần trăm code hoàn thành.

## Kế hoạch ưu tiên

| Ưu tiên | Việc cụ thể | Chủ trì/phối hợp | Điều kiện kết thúc |
|---|---|---|---|
| P0 | Chốt ownership C07/C03/C08 và disposition PR chat gốc; xác định base cho Minh làm G05. Chuẩn bị câu trả lời/bảng provenance trước khi gửi ra GitHub | Anh quyết; Minh/Khoa phối hợp | Mỗi task có phạm vi/owner rõ, không triển khai trùng. Không gửi hộ hoặc đóng PR khi chưa được yêu cầu |
| P0 | Chốt rejoin visibility; viết ca rời→tin trong khoảng vắng→vào lại, cùng CLEAR/HIDE/search/around/ACK | Khoa quyền/schema; Minh history/send; Anh review | Quy tắc ghi rõ; nếu nhiều khoảng thì migration/backfill/rerun/restore và predicate thống nhất đều đạt |
| P1 | G05 #123: GROUP thường qua cùng đường SEND/history/ACK, nonce chống trùng, kiểm membership/version trong transaction; broadcast chỉ tới phiên còn quyền; offline catch-up | Minh; Khoa review lock/membership, Anh integration | Ba client gửi thật; người bị loại không nhận tin mới; sender retry không tạo duplicate. Không lấy SQL fixture group làm group SEND evidence |
| P1 | G06 #124: send/kick/leave/OWNER lock, rejoin/history boundary, rollback không event và after-commit event | Khoa + Minh | Kiểm đồng thời có barrier, thứ tự users→chat_groups→conversations được thống nhất; không suy ra race đã đúng từ kiểm tuần tự |
| P1 | Nối GROUP thường vào workspace hiện tại; lấy type/mode/groupId thật, bỏ guard chỉ khi backend đã đạt; reset draft/LLM khi mất quyền | Minh + Anh | Một workspace, không gửi nhầm DIRECT cũ; event/đổi chat/logout không ghi đè draft. GROUP thường có thể nghiệm thu trước E2EE |
| P1 song song | Review #154/#165/#177–#182 trên đúng head; chốt cách đưa chuỗi approved vào dev. Không chỉ làm thêm tính năng trên stack ngày càng dài | Reviewer khác tác giả; Anh điều phối | Kế hoạch merge có dependency DAG, CI cho từng head mới, không mất source/provenance. Approved chưa đồng nghĩa merged |
| P1 song song | Chốt inbox/model và secrets local, live SMTP/Gemini dùng dữ liệu thử | Anh | Nhận/kích hoạt email thật, provider thật và lỗi có kiểm soát; chưa có config thì pending, không tự chọn hoặc khai đã đạt |
| P2 | E01–E04: review crypto/schema, key storage/envelope/epoch/rotation và client/history | Khoa crypto; Minh chat; Anh LLM | Hai client giải mã đúng; thiếu/sai khóa fail-closed; người bị loại không nhận epoch mới; E2EE tắt LLM |
| P2 | Full RC #132/#134/#135: build ZIP source cuối, nhiều client/Admin, group/crypto/live service và DB upgrade/restore | Anh acceptance; Minh package; Khoa DB | Cùng commit/tag/hash; mọi lỗi chặn có fix/re-test, độc lập review |
| P3 | #133/#136–#138: matrix/report/ảnh/hướng dẫn/Git/AI/tự đánh giá/video, ZIP/biên nhận | Anh report; Khoa hồ sơ/video; Minh nộp | Nội dung khớp RC và phần đóng góp được từng người xác nhận; không viết thay tự đánh giá |

## Merge và lịch mục tiêu

Minh đề xuất merge chuỗi approved07/12 trong evidence PR183. Đây chưa phải authorization merge. Đặc biệt #170 dựa dependency Admin draft, #177–#182 lấy chọn lọc tài sản nhiều nhánh: phải đối chiếu DAG và diff trên head mới trước khi chốt thứ tự, không merge tuần tự chỉ theo số PR.

- 07/12: chốt hai quyết định phối hợp, review/head và visibility, chuẩn bị G05 trên base thống nhất. Nếu chưa chốt, tiếp tục công việc độc lập như matrix/review tĩnh và thiết kế test, không tự thay quy tắc.
- 07–09/12: G05/G06 và crypto tích hợp theo dependency thực tế, đồng thời live service. Mốc cũ08/12 có rủi ro cao vì group SEND/E2EE còn thiếu; cập nhật ước lượng minh bạch, không cam kết đủ chỉ dựa lịch.
- 09–10/12: full acceptance/report/demo nếu đạt gate;11–12/12: buffer lỗi và nộp. 12/12 là mốc repo, chưa xác minh hạn chính thức trên hệ thống môn.
- Critical path: **quy tắc rejoin + base/owner → G05/G06 → E2EE → full RC → report/video/ZIP**. Review và live services cũng là gate.

## Bước triển khai kế tiếp đề xuất

Làm bảng quyết định C07/PR gốc và rule rejoin thành kết quả có thể duyệt; sau khi chốt, tạo nhánh riêng từ head tích hợp đã chọn để triển khai visibility/G05. Giữ WIP main, không đổi task owner hoặc gửi message/đóng PR thay người dùng. Kế hoạch này được lưu cục bộ, chưa commit/push.

Nguồn: [Project2](https://github.com/users/AnhPham2710apg/projects/2), [comment Minh #180](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/180), [review #165](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/165), [PR183](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/183), [CI182](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/47635897240).
