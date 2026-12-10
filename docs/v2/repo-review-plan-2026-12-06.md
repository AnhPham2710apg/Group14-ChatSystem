# Rà soát repo và kế hoạch V2 — 06/12/2026

## Kết luận và bằng chứng

Đã fetch origin, đọc lại Project #2, open PR/head/review và CI #180. Source/worktree triển khai tại3b72cc703f13afb9aff066bf99d437906adeba65 sạch trước khi thêm bản kế hoạch này. Main worktree còn WIP cũ, không sửa/stash/reset; remote dev vẫn0abb5ee. Lượt này không chạy lại test, không sửa code, không đổi Project, không gửi review/comment hoặc merge PR.

- #180 đã có DIRECT thật: social callback, authenticated AccountClient, dispatcher production, message/event/history/ACK/search/hide/clear, draft và pending nonce theo account/conversation. Không tiếp tục dùng kế hoạch cũ “bắt đầu nối C07” như thể chưa có code.
- [CI #180](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/47521276072) success3/3 trên đúng head3b72cc7. PR vẫn draft, chưa có review/comment mới.
- Evidence ngày05/12: DirectChat32, DirectChatUi34, AccountUi52, Architecture4153 + negative fixtures, BlockChat25; packaged sender6/peer3 trong hai JVM riêng; DB fresh/upgrade/rollback/restore và đổi cấu hình ngoài JAR. Đây là kết quả đã lưu, không phải test mới ngày06/12. [Phạm vi/lỗi/giới hạn](live-direct-integration.md).
- #176 APPROVED tại6388c3a. #177/#178/#179/#180 vẫn draft, không lấy CI xanh thay review. #149 CHANGES_REQUESTED tại11bd85b; #153 và #157–#159 chưa có reviewDecision.
- #154 Admin, #165 M2, #168 DB và #173 crypto vẫn draft. Có code không đồng nghĩa đã nghiệm thu/merge.
- Nhánh M2 có LiveConversationPane/ConversationClient riêng, còn #180 dùng LiveDirectPane/ChatClient; source đã đối chiếu phần đầu của các lớp này. Cần quyết định một workspace điều phối, thống nhất DTO/cursor/event, thêm group/spam vào luồng hiện tại và tránh hai màn chat cùng quản trạng thái. Chưa kết luận nhánh M2 đã tương thích chỉ từ việc đọc tên lớp.
- Phiên test thủ công ngày05/12 không còn các process Server/User đã ghi nhận. Postmaster PID file vẫn còn nhưng PID không tồn tại; không coi file này là DB đang chạy. Không tự bật lại hoặc xóa dữ liệu thử trong lượt rà soát. Chưa có phản hồi test tay của người dùng, nên chưa thể ghi “Anh đã nghiệm thu giao diện”.

## Trạng thái và cách hiểu backlog

Project có98 item; phần V2 gồm52 task #87–#138: **Done3, In Review11, In progress17, Todo21**.

| Owner | Tổng | Done | In Review | In progress | Todo | Chưa Done, target trước06/12 |
|---|---:|---:|---:|---:|---:|---:|
| Anh |19|0|11|8|0|15|
| Khoa |19|0|0|9|10|13|
| Minh |14|3|0|0|11|8|
| Tổng |52|3|11|17|21|36|

36 task đã qua target ghi trên board, không phải kết luận trễ hạn chính thức của môn. Chưa xác minh hạn trên hệ thống môn học;12/12 là mốc repo đang dùng. Không tự dời target để che dependency hoặc lấy3/52 làm phần trăm code hoàn thành.

Các lệch cần đối chiếu với owner: #111–#118 còn Todo trong khi đã có server PR và nhánh tích hợp #180; #132 Todo dù có #163/#179; #134 Todo dù có #168 và preflight chọn lọc. Cập nhật trạng thái theo source/review/phạm vi còn thiếu; không chuyển Done hàng loạt.

## Kế hoạch thực hiện tiếp theo

| Ưu tiên | Việc và đầu ra cụ thể | Chủ trì/phụ thuộc | Điều kiện kết thúc |
|---|---|---|---|
| P0.1 | Chốt bảng head/dependency và reviewer cho #177–#180; re-review #149/#153, đối chiếu phần đã sửa. Chọn một head tích hợp, không tạo thêm bản đóng gói cùng phạm vi | Anh điều phối; Minh chat; Khoa Admin/DB; reviewer khác tác giả | Mỗi PR có kết luận trên đúng head; các dependency draft được ghi rõ. Không tự đổi review/merge |
| P0.2 | Hoàn tất #113/#118: kiểm mất response sau commit, disconnect lúc đang gửi, đăng nhập lại và manual retry cùng nonce; queue/pending timeout, đóng socket, actor khác không nhận draft, server restart/offline catch-up | Minh; Anh hỗ trợ session/composer; từ #180 | Mỗi nonce chỉ một row, không nhân event; không mất/ghi đè draft khác; báo trạng thái lỗi rõ. Không chạy stale-session probe C01 |
| P0.3 | Kiểm tay UI thật ở hai–ba cửa sổ JAR: bàn phím/resize/focus, tên/avatar thật, đọc tin/unread, đổi chat trong lúc search/send, confirmation khi logout. Ghi bug có bước tái hiện, sửa theo mức ảnh hưởng | Anh và Minh; cần người thực hiện xác nhận thao tác tay | Không gửi nhầm người, không lẫn dữ liệu/phiên; ảnh/log gắn đúng source. Không tự ghi có bug chỉ vì có hạng mục cần kiểm |
| P0.4 | Chốt test inbox/model rồi cấu hình ngoài Git; nghiệm thu SMTP reset và Gemini với dữ liệu giả, tách failure double khỏi dịch vụ thật | Anh; inbox/model hiện chưa chốt | Email đến và kích hoạt đúng, timeout/lỗi gửi không phá password; provider phản hồi thật, consent và E2EE guard đúng; không log secret |
| P1.1 | Review/tích hợp #154 và #165: Admin B01–B07, APP.OPEN/spam; đưa group/spam vào cùng workspace của #180. Lập mapping ConversationClient/ChatClient và DTO ID/cursor/event trước khi sửa file chung | Khoa; Minh chat/network; Anh account/social | Một luồng chat điều phối, không ghi đè ServerMain/AccountClient/UserApp mới bằng bản cũ; regression account/social/DIRECT còn đạt |
| P1.2 | Chốt #119–#122, nối #123 và kiểm #124: create/rename/member/role/leave/OWNER, lịch sử và broadcast/offline. Quyền trong transaction, event sau commit | Khoa group; Minh group send; phụ thuộc P1.1 | Hai–ba client thấy state đúng; send/kick/leave/khóa OWNER có ca đồng thời và không lộ lịch sử ngoài quyền |
| P1.3 | Review E01/E02 và hoàn tất E03/E04: kho khóa, envelope/AAD/epoch, rotation, history và fail-closed từ client. Giữ LLM tắt trong E2EE | Khoa crypto; Minh chat/history; Anh LLM/session; phụ thuộc group contract | Hai thiết bị/client hợp lệ giải mã đúng; thiếu/sai khóa không fallback; thành viên bị loại không nhận epoch mới. Migration tồn tại không thay bằng chứng crypto |
| P1.4 | Đồng bộ Project và docs với owner: phân biệt code/draft/review/accepted; cập nhật matrix #133 theo từng API/UI/test trên head được chọn | Mỗi owner task, Anh tổng hợp | Backlog thể hiện đúng việc còn lại; không tự gán đóng góp/đánh Done cho người khác |
| P2.1 | Chọn RC từ dependency đã review; đóng lại #132/#134/#135, chạy đầy đủ từ ZIP mới giải nén: account/Admin/chat/group/E2EE/live service/failure/DB restore | Anh acceptance; Minh packaging; Khoa DB/crypto; reviewer độc lập | Một commit/tag/hash, lỗi chặn được sửa và re-test. Preflight DIRECT hiện có chỉ là một phần |
| P2.2 | Hoàn tất #136/#137/#138: report/ảnh/hướng dẫn, Git/AI/tự đánh giá, video, ZIP cuối và biên nhận | Anh report, Khoa hồ sơ/video, Minh đóng/nộp | Nội dung khớp RC, ba người xác nhận phần mình, link xem được, lưu hash và biên nhận |

Thứ tự bắt đầu đề xuất: P0.1 và ma trận lỗi P0.2, đồng thời P0.4 khi có cấu hình. P1.1 phải thống nhất workspace trước khi ghép UI nhóm. Không viết lại DIRECT đã đạt để né việc review/tích hợp.

## Lịch mục tiêu và điều kiện điều chỉnh

- 06–07/12: review/head, network-failure acceptance, test tay UI và mapping workspace; chốt live-service config. Nếu thiếu đầu ra thì báo lại ước lượng, không nhận đã đạt.
- 07–08/12: Admin/group/crypto theo owner và contract đã thống nhất; cập nhật evidence từng phần. Đây là phần rủi ro lớn nhất, có nhiều draft/Todo; không cam kết hoàn tất chỉ dựa vào ngày trên board.
- 09–10/12: full RC acceptance và báo cáo/demo;11–12/12: sửa lỗi dự phòng, đóng ZIP/nộp nếu các điều kiện đã đủ. Xác minh hạn chính thức trước khi chốt lịch nộp.
- Critical path: review/head → một workspace → group membership/send → crypto integration → full #135 → report/video → ZIP cuối. Chat mất mạng và dịch vụ ngoài là các nhánh song song nhưng vẫn là điều kiện vào RC.

## Danh sách52 task

Phần dưới là snapshot Project đọc ngày06/12/2026. “Todo” không được diễn giải là chưa có source. Danh sách này không thay trạng thái task trên GitHub.

| Issue | Task | Owner | Project | Target |
|---|---|---|---|---|
| [#87](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/87) | [V2][F01] Chốt kiến trúc phân tầng, giao thức và ranh giới tích hợp | AnhPham2710apg | In Review | 2026-11-28 |
| [#88](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/88) | [V2][F02] JDBC connection factory, transaction và mapping dữ liệu | AnhPham2710apg | In Review | 2026-11-28 |
| [#89](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/89) | [V2][F03] TLS với truststore và xác minh máy chủ | NguyenTienMinh2510 | Done | 2026-11-28 |
| [#90](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/90) | [V2][F04] Server ClientHandler, dispatcher và quản lý phiên | NguyenTienMinh2510 | Done | 2026-11-28 |
| [#91](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/91) | [V2][F05] Client transport bất đồng bộ và xử lý sự kiện | NguyenTienMinh2510 | Done | 2026-11-28 |
| [#92](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/92) | [V2][F06] Môi trường PG16, migration và CI tích hợp V2 | buikhoa130406 | In progress | 2026-11-28 |
| [#93](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/93) | [V2][A01] Đăng ký tài khoản thật và BCrypt | AnhPham2710apg | In Review | 2026-12-01 |
| [#94](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/94) | [V2][A02] Đăng nhập, đăng xuất, session và lịch sử đăng nhập | AnhPham2710apg | In Review | 2026-12-01 |
| [#95](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/95) | [V2][A03] Kết nối UI đăng nhập và đăng ký với server | AnhPham2710apg | In Review | 2026-12-01 |
| [#96](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/96) | [V2][A04] Đọc và cập nhật hồ sơ cá nhân thật | AnhPham2710apg | In Review | 2026-12-01 |
| [#97](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/97) | [V2][A05] Đổi mật khẩu và xử lý phiên bị thu hồi | AnhPham2710apg | In Review | 2026-12-01 |
| [#98](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/98) | [V2][A06] Reset mật khẩu qua SMTP và xử lý lỗi gửi email | AnhPham2710apg | In progress | 2026-12-05 |
| [#99](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/99) | [V2][A07] Thu hồi phiên khi khóa, xóa hoặc đổi mật khẩu | AnhPham2710apg | In Review | 2026-12-05 |
| [#100](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/100) | [V2][S01] Tìm người, danh sách bạn và lời mời từ DB | AnhPham2710apg | In Review | 2026-12-01 |
| [#101](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/101) | [V2][S02] Gửi, chấp nhận, từ chối lời mời và hủy kết bạn | AnhPham2710apg | In Review | 2026-12-01 |
| [#102](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/102) | [V2][S03] Block, unblock và kiểm tra quyền chat | AnhPham2710apg | In Review | 2026-12-01 |
| [#103](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/103) | [V2][S04] Kết nối UI social và trạng thái online/offline | AnhPham2710apg | In progress | 2026-12-05 |
| [#104](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/104) | [V2][B01] Danh sách Admin thật, lọc, sắp xếp và phân trang | buikhoa130406 | In progress | 2026-12-01 |
| [#105](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/105) | [V2][B02] Admin thêm, sửa, xóa mềm, khóa và mở tài khoản | buikhoa130406 | In progress | 2026-12-01 |
| [#106](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/106) | [V2][B03] Lịch sử đăng nhập và danh sách bạn theo user_id | buikhoa130406 | In progress | 2026-12-01 |
| [#107](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/107) | [V2][B04] Thống kê bạn trực tiếp và bạn của bạn theo quy tắc 2A | buikhoa130406 | In progress | 2026-12-01 |
| [#108](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/108) | [V2][B05] Danh sách đăng ký mới và biểu đồ 12 tháng | buikhoa130406 | In progress | 2026-12-01 |
| [#109](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/109) | [V2][B06] Ghi lượt mở và thống kê hoạt động thật | buikhoa130406 | Todo | 2026-12-05 |
| [#110](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/110) | [V2][B07] Gửi và xử lý spam theo chu kỳ mở khóa | buikhoa130406 | Todo | 2026-12-05 |
| [#111](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/111) | [V2][C01] Danh sách hội thoại và tạo DIRECT duy nhất | NguyenTienMinh2510 | Todo | 2026-12-01 |
| [#112](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/112) | [V2][C02] Gửi tin thật, transaction và chống gửi trùng | NguyenTienMinh2510 | Todo | 2026-12-01 |
| [#113](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/113) | [V2][C03] Reconnect, retry và trạng thái gửi tin | NguyenTienMinh2510 | Todo | 2026-12-05 |
| [#114](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/114) | [V2][C04] Lịch sử keyset, offline và ACK giao/đọc | NguyenTienMinh2510 | Todo | 2026-12-05 |
| [#115](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/115) | [V2][C05] Xóa lịch sử và ẩn tin riêng từng người | NguyenTienMinh2510 | Todo | 2026-12-05 |
| [#116](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/116) | [V2][C06] Tìm lịch sử và định vị đúng tin nhắn | NguyenTienMinh2510 | Todo | 2026-12-05 |
| [#117](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/117) | [V2][C07] Kết nối UI chat với API và sự kiện thật | NguyenTienMinh2510 | Todo | 2026-12-05 |
| [#118](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/118) | [V2][C08] Kiểm thử chat nhiều client và các ca mất kết nối | NguyenTienMinh2510 | Todo | 2026-12-08 |
| [#119](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/119) | [V2][G01] Chốt quyền nhóm, kế nhiệm OWNER và phạm vi mã hóa | buikhoa130406 | In progress | 2026-11-28 |
| [#120](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/120) | [V2][G02] Tạo nhóm nguyên tử, đổi tên và danh sách thành viên | buikhoa130406 | In progress | 2026-12-01 |
| [#121](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/121) | [V2][G03] Thành viên, quyền admin, rời nhóm và ranh giới lịch sử | buikhoa130406 | Todo | 2026-12-05 |
| [#122](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/122) | [V2][G04] Kết nối UI nhóm và Admin với sự kiện quyền thật | buikhoa130406 | Todo | 2026-12-05 |
| [#123](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/123) | [V2][G05] Gửi tin nhóm, broadcast, offline và kiểm membership | NguyenTienMinh2510 | Todo | 2026-12-05 |
| [#124](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/124) | [V2][G06] Kiểm thử đồng thời send, kick, leave và khóa OWNER | buikhoa130406 | Todo | 2026-12-08 |
| [#125](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/125) | [V2][E01] Thiết kế khóa nhóm, key epoch và migration mã hóa | buikhoa130406 | In progress | 2026-12-01 |
| [#126](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/126) | [V2][E02] AES-GCM, khóa thiết bị và phân phối wrapped key | buikhoa130406 | Todo | 2026-12-08 |
| [#127](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/127) | [V2][E03] Rotate khóa khi thay đổi thành viên và kiểm epoch | buikhoa130406 | Todo | 2026-12-08 |
| [#128](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/128) | [V2][E04] Tích hợp mã hóa vào chat và tải lịch sử | buikhoa130406 | Todo | 2026-12-08 |
| [#129](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/129) | [V2][L01] LLM adapter, cấu hình provider và xử lý lỗi | AnhPham2710apg | In progress | 2026-11-28 |
| [#130](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/130) | [V2][L02] API sửa văn phong và gợi ý phản hồi có kiểm quyền | AnhPham2710apg | In progress | 2026-12-05 |
| [#131](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/131) | [V2][L03] Kết nối LLM vào composer và bảo vệ bản nháp | AnhPham2710apg | In progress | 2026-12-08 |
| [#132](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/132) | [V2][R01] Đóng JAR Server, User, Admin và cấu hình ngoài | NguyenTienMinh2510 | Todo | 2026-12-08 |
| [#133](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/133) | [V2][R02] Ma trận nghiệm thu V2 và bằng chứng end-to-end | AnhPham2710apg | In progress | 2026-12-08 |
| [#134](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/134) | [V2][R03] Script fresh V2, migration V1 và seed demo | buikhoa130406 | Todo | 2026-12-08 |
| [#135](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/135) | [V2][R04] Nghiệm thu độc lập ZIP và JAR với nhiều client | AnhPham2710apg | In progress | 2026-12-10 |
| [#136](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/136) | [V2][R05] Tổng hợp báo cáo V2, kiến trúc và hướng dẫn có ảnh | AnhPham2710apg | In progress | 2026-12-10 |
| [#137](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/137) | [V2][R06] Hồ sơ Git, AI, tự đánh giá và video YouTube demo | buikhoa130406 | Todo | 2026-12-10 |
| [#138](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/138) | [V2][R07] Đóng ZIP cuối, xác minh hash và lưu biên nhận nộp | NguyenTienMinh2510 | Todo | 2026-12-12 |

Nguồn: [Project #2](https://github.com/users/AnhPham2710apg/projects/2), [PR #180](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/180), [kế hoạch05/12](repo-review-plan-2026-12-05.md), [evidence DIRECT](live-direct-integration.md).
