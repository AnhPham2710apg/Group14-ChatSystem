# Rà soát repo và kế hoạch tiếp theo — 05/12/2026

## Căn cứ kiểm tra

Đọc lại GitHub Project #2 (98 item), 52 task V2 #87–#138, open PR/review/head, CI #179 và source của nhánh preflight. Không chạy lại test hoặc gọi SMTP/Gemini trong lượt rà soát này. Kết quả local trước đây được dẫn về evidence, không nhận là kết quả mới.

- Main worktree `Group14-ChatSystem` tại ed975bf có WIP sẵn; không sửa/reset/stash. Remote dev tại 0abb5ee.
- Worktree preflight tại 5d5968414be00aed1d212e8b5a0210c93c14d5ed sạch trước khi thêm tài liệu kế hoạch này. #179 là draft stacked trên #178, không phải code đã merge dev/main.
- #176 APPROVED bởi buikhoa130406 trên đúng head6388c3a, review ngày05/12. Các mô tả cũ “chờ reviewer #176” chỉ phản ánh thời điểm trước review này.
- #177 head09ddd50, #178 c6f8f0c, #179 5d59684 vẫn draft, chưa có reviewDecision. CI #179 run47482387102 đạt3/3.
- #149 vẫn CHANGES_REQUESTED tại11bd85b. Source đã đọc trước cho thấy opener-only participant đã sửa; trạng thái review vẫn cần người review đối chiếu lại đúng head. Không tự khẳng định nhận xét cũ còn nguyên hoặc đổi review khi chưa kiểm lại.
- `UserApp` vẫn gọi `connectSocial(..., null)`; hook `setLiveConversation` có sẵn nhưng không chứng nhận C07 đã nối. UserWorkspace còn preview V1.
- #163 R01 đã có PR dù Project #132 Todo; #168 R03 vẫn draft dù Project #134 Todo. Todo không đồng nghĩa chưa có code. Không tự đổi trạng thái task của thành viên trong lượt lập kế hoạch.

## Danh sách task hiện tại

52 task: **3 Done, 11 In Review, 17 In progress, 21 Todo**. Không tính parent issue hoặc PR vào số này.

| Owner | Tổng | Done | In Review | In progress | Todo |
|---|---:|---:|---:|---:|---:|
| Anh |19|0|11|8|0|
| Khoa |19|0|0|9|10|
| Minh |14|3|0|0|11|

| Mảng | Task và trạng thái Project | Chủ trì | Việc còn lại thực chất |
|---|---|---|---|
| Nền kiến trúc/JDBC | #87 F01, #88 F02 In Review | Anh | Chuỗi PR approved; tích hợp có review, giữ phân tầng |
| TLS/server/client transport | #89 F03, #90 F04, #91 F05 Done | Minh | Hồi quy trên bản ghép khi có thay đổi liên quan |
| PG16/CI | #92 F06 In progress | Khoa | Chốt migration canonical và dependency #152 |
| Account | #93 A01, #94 A02, #95 A03, #96 A04, #97 A05, #99 A07 In Review | Anh | Review bản ghép Admin/session; không lấy approved từng PR thay nghiệm thu tích hợp |
| SMTP reset | #98 A06 In progress | Anh | Inbox/config chưa chốt; nhận email/kích hoạt thật và lỗi SMTP có kiểm soát |
| Social backend | #100 S01, #101 S02, #102 S03 In Review | Anh | #171/#172/#176 approved; tích hợp lại với chat trên head được chọn |
| Social UI/presence | #103 S04 In progress | Anh | Nối mở chat/nhóm thật với C07/G02, kiểm lifecycle/event |
| Admin M1 | #104 B01–#108 B05 In progress | Khoa | #154 draft: review và nghiệm thu đủ CRUD/audit/friend stats/chart; preflight không bao phủ mọi màn |
| Activity/spam | #109 B06, #110 B07 Todo | Khoa | #165 draft có code; review và kiểm chu kỳ mở/khóa/unlock trên bản tích hợp |
| DIRECT backend | #111 C01, #112 C02 Todo | Minh | Re-review #149; review #153, ghép auth/session production đúng contract |
| Reconnect/history/search | #113 C03, #114 C04, #115 C05, #116 C06 Todo | Minh | #157–#159 có server PR; còn tích hợp retry/ACK/visibility và bằng chứng |
| Chat UI/multi-client | #117 C07, #118 C08 Todo | Minh | Nối UI với API/event thật; hai–ba client, offline/retry và gửi không trùng |
| Quyền/tạo nhóm | #119 G01, #120 G02 In progress | Khoa | #151/#155 draft; chốt owner/membership, create/rename |
| Quản lý nhóm | #121 G03, #122 G04 Todo | Khoa | Review #165 và nối quyền/UI/event thật |
| Tin nhóm | #123 G05 Todo | Minh | Membership/history/broadcast/offline theo contract nhóm |
| Race nhóm | #124 G06 Todo | Khoa | Send/kick/leave/khóa OWNER trên bản ghép |
| Schema mã hóa | #125 E01 In progress | Khoa | #156 draft; canonical epoch schema, không lấy migration tồn tại làm bằng chứng crypto |
| Crypto | #126 E02, #127 E03, #128 E04 Todo | Khoa | #173 draft cho E02; kho khóa/envelope/rotation và tích hợp hai client/history |
| LLM | #129 L01, #130 L02, #131 L03 In progress | Anh | Model/key chưa chốt; live provider và conversation ID/mode thật; E2EE luôn tắt LLM |
| Packaging | #132 R01 Todo | Minh | #163 đã có skeleton; #179 kiểm preflight, chưa RC cuối |
| Matrix | #133 R02 In progress | Anh | Mapping toàn nhóm và evidence trên cùng RC |
| Release DB | #134 R03 Todo | Khoa | #168 draft; #179 chỉ lấy chọn lọc assets, không tự duyệt toàn PR |
| Acceptance/report | #135 R04, #136 R05 In progress | Anh | Preflight đã đạt; còn nhiều client/chat/group/crypto/live service và report theo RC |
| Hồ sơ/demo | #137 R06 Todo | Khoa | Ba bộ Git/AI/tự đánh giá và video được các thành viên xác nhận |
| ZIP cuối/nộp | #138 R07 Todo | Minh | Sau R04–R06: cấu trúc, hash/tag, xác nhận ba người, biên nhận |

## Thứ tự triển khai đề xuất

| Ưu tiên | Đầu việc cụ thể | Owner/phối hợp | Điều kiện kết thúc |
|---|---|---|---|
| P0.1 | Chọn head tích hợp; đối chiếu lại #149/#153 và review #177–#179/#154. Ghi bảng commit/dependency, phân biệt phần đã sửa và phần chưa chứng minh | Minh C01/C02; Anh completion/integration; Khoa Admin/DB; reviewer khác tác giả | Review có kết luận trên đúng head; không còn lỗi quyền/session chặn đường chat |
| P0.2 | Nối C07 vào AccountClient hiện có; callback mở DIRECT bằng userId thật, controller/history/event thật, gọi setLiveConversation với ID/mode thật; giữ factory dispatcher production | Minh; Anh hỗ trợ social/composer | Hai User gửi/nhận thật, A mở trống chỉ A thấy, B thấy sau tin đầu commit hoặc chủ động mở; bỏ phụ thuộc ID mẫu |
| P0.3 | Chạy C03–C08 cùng #103/#131: disconnect/reconnect, retry cùng clientMessageId, ACK/history/search/around/CLEAR/HIDE, block trong lúc send, logout/đổi view/callback cũ | Minh + Anh | Ca quyền và lifecycle đạt trên cùng Server/DB; gửi lại không tạo tin trùng |
| P0.4 | Chốt inbox/model và config ngoài Git; dùng dữ liệu thử để live SMTP/Gemini, ghi riêng lỗi mạng/quota/timeout và kết quả thật | Anh | Nhận và kích hoạt reset thật; provider phản hồi thật; không lưu/log secret/plaintext password. Không chọn hộ inbox/model chưa được quyết định |
| P1.1 | Hoàn tất review/tích hợp Admin M1, activity/spam và group policy/create/membership | Khoa; Minh review/network | B01–B07/G01–G04 có API/UI/evidence thật; event sau commit, quyền ở server |
| P1.2 | Group send/offline + race send/kick/leave/OWNER; sau đó E01–E04 | Khoa crypto/group; Minh chat/history; Anh session/LLM | Hai client giải mã được khi có quyền, epoch/rotation đúng, thiếu khóa không fallback, LLM tắt trong E2EE |
| P1.3 | Đồng bộ #132/#134 và Project theo bằng chứng sau khi owner xác nhận; cập nhật docs cũ bằng status mới | Minh/Khoa/Anh theo task | Code/review/board nhất quán, không đánh Done vì có PR hoặc CI xanh |
| P2.1 | Chọn một RC từ dependency đã review; build lại ba ZIP và chạy toàn bộ #135 | Anh, reviewer độc lập; Minh/Khoa xử lý lỗi thuộc miền | Hai–ba client JAR từ thư mục giải nén mới, full chat/Admin/group/E2EE; lỗi mạng/SMTP/LLM/quyền; fresh/upgrade/restore/rerun; hash cùng RC |
| P2.2 | Hoàn tất matrix, ảnh/hướng dẫn/report, Git/AI/tự đánh giá và video, đóng ZIP cuối | Anh #133/#136, Khoa #137, Minh #138 | Nội dung/ảnh khớp RC, đóng góp được ba người xác nhận, hash/tag/biên nhận lưu đúng |

P0.4 có thể chuẩn bị cùng P0.1–P0.3; group/crypto có thể tiến hành theo owner khi interface đã chốt. Không tạo thêm nhánh tích hợp để đóng gói lại cùng phạm vi đã đạt nếu chưa có thay đổi chức năng/dependency.

## Lịch dự kiến và rủi ro

- 05–06/12: chốt review/head và C01/C02/C07; xác nhận cấu hình dịch vụ ngoài. Nếu C07 chưa có đầu ra chạy thật ngày06, cần nhóm re-estimate ngay.
- 06–08/12: chat nhiều client, Admin/group/crypto và live service; cập nhật matrix theo kết quả. Đây là mục tiêu điều phối, không phải cam kết các task sẽ hoàn tất dù còn blocker.
- 09–10/12: full RC acceptance và report/demo; 11–12/12: đóng gói cuối, buffer sửa lỗi và nộp. Mốc12/12 là mục tiêu ghi trong repo, chưa xác minh hạn chính thức của môn trong lượt này.
- Critical path: C01/C02 → C07/C08; group policy/membership → group send → E2EE tích hợp → #135 → #136/#137 → #138. Mail/provider và review cũng là điều kiện vào full RC.
- Chỉ3/52 task đang Done trên board không phải tỷ lệ code hoàn thành. Nhiều task Todo đã có PR; nhiều In Review đã approved nhưng chưa merge. Không tính phần trăm tiến độ bằng trạng thái đơn thuần.

## Phạm vi lượt này và bước tiếp theo

Chỉ đọc repo/GitHub và viết kế hoạch này; không sửa code, đổi Project, post review/comment, gọi dịch vụ ngoài hoặc merge PR. Bước triển khai kế tiếp nên bắt đầu từ P0.1, sau đó P0.2; giữ WIP main nguyên vẹn và tiếp tục trên worktree riêng. Không chạy probe phiên cũ C01; kiểm tĩnh/contract và bằng chứng hợp lệ trước. Merge dev/main vẫn cần xác nhận riêng của chủ repo theo kế hoạch đã duyệt; chưa xin merge khi các điều kiện phía trên chưa đủ.

Nguồn: [Project #2](https://github.com/users/AnhPham2710apg/projects/2), [review #176](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/176), [C01 #149](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/149), [preflight #179](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/179), [CI](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/47482387102), [evidence preflight](release-preflight.md), [kế hoạch nền](implementation-plan.md).
