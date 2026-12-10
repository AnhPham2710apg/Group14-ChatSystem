# Đối chiếu hoàn thành V2 — 07/12/2026

Phạm vi: Group14-ChatSystem. Đây là báo cáo kiểm tra hiện trạng, không phải xác nhận hoàn tất hay cho phép merge/nộp bài. Không thay đổi board, code nghiệp vụ hoặc gửi review trong lượt audit này.

## Kết luận

V2 chưa đủ điều kiện đánh dấu hoàn tất. Nhiều chức năng và UI đã có trên nhánh tích hợp, nhưng chưa vào dev/main, E2EE chưa ghép đầu cuối, SMTP/Gemini chưa nghiệm thu thật và bộ phát hành cuối chưa được xác nhận.

## Snapshot và nguồn bằng chứng

- Nhánh tích hợp #185: `0e65f9ad4776b9d0e87ab671703fe2fb39290e1d`, draft, CI 3/3 SUCCESS trên đúng head. Chưa có review độc lập cho cả nhánh tích hợp.
- Remote dev: `0abb5ee36c1eb70032f34a0f7982c98e55a206b5`; remote main: `ed975bf4a74d747fedcc751fb3ea31ea9c4734d1`.
- Project V2 gồm 52 issue #87–#138: Done 3, In Review 11, In progress 17, Todo 21. Board không phản ánh đủ source hiện tại; không quy đổi thành phần trăm hoàn thành.
- Nguồn: Project board hiện tại, docs/v2/acceptance-matrix.md, implementation-plan.md, source #185, PR/checks hiện tại và log đã lưu. Không chạy lại toàn bộ suite trong lượt audit đọc này.
- Log #185: Jdbc 23; Account UI 54; DIRECT UI 37; GROUP UI 26; M2 UI 22; M2 workspace 34; Completion UI 40; DIRECT failure UI 40. Các UI check dùng AUTH/TLS/PG16 thật; SMTP và LLM dùng double.
- UI đa cửa sổ trong cùng JVM không thay thế nghiệm thu nhiều tiến trình User JAR độc lập. Packaged preflight #184 có kiểm tra release/DB/network, nhưng có trước thay đổi UI #185.
- Evidence chính: docs/ai-evidence/member1_24127014/ui-unification-2026-12-07/acceptance-release-source.log; docs/v2/group-send-and-history.md.

## Các khoảng thiếu cụ thể

1. E2EE: GroupService từ chối tạo nhóm encrypted; SendMessageService chặn gửi encrypted; UI fail closed. Draft #173 có crypto/Tink nhưng chưa tích hợp. Không được đánh dấu E02–E04 xong chỉ vì có schema E01.
2. Admin B2: ADMIN.LOGINS.LIST hiện không có from/until hoặc lọc tên; AdminDao chỉ lọc user_id tùy chọn. Chưa đạt đầy đủ lọc thời gian/tên theo matrix.
3. Search toàn bộ: LiveDirectPane.around chỉ mở hội thoại đã nằm trong danh sách đang tải. Hit ngoài danh sách chưa mở trực tiếp được.
4. CLEAR: watermark dùng tin cuối đang hiển thị. Cần kiểm chứng rõ khi mở AROUND hoặc trang cũ có đúng yêu cầu xóa toàn bộ lịch sử; hiện chưa kết luận đây là bug khi chưa chốt semantics.
5. G06: 39 race checks nằm ở worktree WIP riêng, không thuộc #185. Không cộng vào mức hoàn thành của nhánh tích hợp.
6. SMTP/Gemini: chưa chọn inbox/model và chưa có nghiệm thu thật được xác minh. Không cần gửi credentials trong chat.
7. Review/merge: #177–#185 còn draft; Admin #154 và crypto #173 chưa nghiệm thu độc lập. #163 còn CHANGES_REQUESTED trên head 1ceae99. PR gốc chat đã được approve không tự động chứng nhận tích hợp.
8. Phát hành: cần bộ RC từ một commit, chạy ZIP ở thư mục mới/DB mới, nhiều tiến trình client, hoàn thiện report/video/tự đánh giá/hash và biên nhận.

## Đối chiếu 52 task

Quy ước: **Nền/Done** = board Done và nền đã tích hợp; **Có code + bằng chứng cục bộ** không có nghĩa đã nghiệm thu cuối; **Một phần** = còn khoảng thiếu; **Chờ live** = phụ thuộc dịch vụ thật; **Chưa tích hợp E2EE** = chưa có hành vi đầu cuối trong #185; **Chờ RC/hồ sơ** = chưa chốt phát hành. Trạng thái board giữ nguyên theo snapshot.

| Issue | Task | Người phụ trách | Board | Đánh giá hiện tại | Bằng chứng / phần còn thiếu |
|---|---|---|---|---|---|
| [#87](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/87) | [V2][F01] Chốt kiến trúc phân tầng, giao thức và ranh giới tích hợp | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Kiến trúc/protocol có code và kiểm tra boundary; chờ review/tích hợp cuối. |
| [#88](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/88) | [V2][F02] JDBC connection factory, transaction và mapping dữ liệu | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | JDBC, transaction và migration có kiểm tra cục bộ; chưa phải chứng nhận toàn hệ thống. |
| [#89](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/89) | [V2][F03] TLS với truststore và xác minh máy chủ | NguyenTienMinh2510 | Done | Nền/Done | Nền TLS đã vào nhánh chính; board Done. |
| [#90](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/90) | [V2][F04] Server ClientHandler, dispatcher và quản lý phiên | NguyenTienMinh2510 | Done | Nền/Done | Dispatcher/server nền đã vào nhánh chính; board Done. |
| [#91](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/91) | [V2][F05] Client transport bất đồng bộ và xử lý sự kiện | NguyenTienMinh2510 | Done | Nền/Done | Transport nền đã vào nhánh chính; board Done. |
| [#92](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/92) | [V2][F06] Môi trường PG16, migration và CI tích hợp V2 | buikhoa130406 | In progress | Có code + bằng chứng cục bộ | PG16/CI chạy xanh trên #185; cần chốt bộ phát hành. |
| [#93](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/93) | [V2][A01] Đăng ký tài khoản thật và BCrypt | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#94](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/94) | [V2][A02] Đăng nhập, đăng xuất, session và lịch sử đăng nhập | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#95](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/95) | [V2][A03] Kết nối UI đăng nhập và đăng ký với server | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#96](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/96) | [V2][A04] Đọc và cập nhật hồ sơ cá nhân thật | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#97](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/97) | [V2][A05] Đổi mật khẩu và xử lý phiên bị thu hồi | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#98](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/98) | [V2][A06] Reset mật khẩu qua SMTP và xử lý lỗi gửi email | AnhPham2710apg | In progress | Chờ live | Reset có kiểm tra bằng mail double; chưa nghiệm thu inbox SMTP thật. |
| [#99](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/99) | [V2][A07] Thu hồi phiên khi khóa, xóa hoặc đổi mật khẩu | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#100](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/100) | [V2][S01] Tìm người, danh sách bạn và lời mời từ DB | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#101](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/101) | [V2][S02] Gửi, chấp nhận, từ chối lời mời và hủy kết bạn | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#102](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/102) | [V2][S03] Block, unblock và kiểm tra quyền chat | AnhPham2710apg | In Review | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#103](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/103) | [V2][S04] Kết nối UI social và trạng thái online/offline | AnhPham2710apg | In progress | Có code + bằng chứng cục bộ | UI social/presence đã tích hợp; cần nghiệm thu trên bộ JAR cuối. |
| [#104](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/104) | [V2][B01] Danh sách Admin thật, lọc, sắp xếp và phân trang | buikhoa130406 | In progress | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#105](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/105) | [V2][B02] Admin thêm, sửa, xóa mềm, khóa và mở tài khoản | buikhoa130406 | In progress | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#106](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/106) | [V2][B03] Lịch sử đăng nhập và danh sách bạn theo user_id | buikhoa130406 | In progress | Một phần | Thiếu lọc lịch sử đăng nhập theo thời gian/tên; API hiện chỉ targetUserId/order/cursor/pageSize. |
| [#107](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/107) | [V2][B04] Thống kê bạn trực tiếp và bạn của bạn theo quy tắc 2A | buikhoa130406 | In progress | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#108](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/108) | [V2][B05] Danh sách đăng ký mới và biểu đồ 12 tháng | buikhoa130406 | In progress | Có code + bằng chứng cục bộ | Có triển khai và kiểm tra cục bộ trong chuỗi tích hợp; chờ review độc lập và nghiệm thu bộ phát hành cuối. |
| [#109](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/109) | [V2][B06] Ghi lượt mở và thống kê hoạt động thật | buikhoa130406 | Todo | Có code + bằng chứng cục bộ | Activity/M2 có code và kiểm tra cục bộ; chưa độc lập review/nghiệm thu RC. |
| [#110](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/110) | [V2][B07] Gửi và xử lý spam theo chu kỳ mở khóa | buikhoa130406 | Todo | Có code + bằng chứng cục bộ | Spam/M2 có code và kiểm tra cục bộ; chưa độc lập review/nghiệm thu RC. |
| [#111](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/111) | [V2][C01] Danh sách hội thoại và tạo DIRECT duy nhất | NguyenTienMinh2510 | Todo | Có code + bằng chứng cục bộ | Hội thoại DIRECT/GROUP có tích hợp; approval PR gốc không thay thế nghiệm thu nhánh tích hợp. |
| [#112](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/112) | [V2][C02] Gửi tin thật, transaction và chống gửi trùng | NguyenTienMinh2510 | Todo | Có code + bằng chứng cục bộ | Gửi DIRECT/GROUP thường có bằng chứng AUTH/TLS/PG16; không bao gồm gửi E2EE. |
| [#113](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/113) | [V2][C03] Reconnect, retry và trạng thái gửi tin | NguyenTienMinh2510 | Todo | Có code + bằng chứng cục bộ | Retry/trạng thái có DirectFailureUiCheck 40; không suy rộng thành chứng nhận mọi lỗi mạng. |
| [#114](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/114) | [V2][C04] Lịch sử keyset, offline và ACK giao/đọc | NguyenTienMinh2510 | Todo | Có code + bằng chứng cục bộ | History/offline/ACK có API và kiểm tra; cần lượt nghiệm thu cuối từ ZIP. |
| [#115](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/115) | [V2][C05] Xóa lịch sử và ẩn tin riêng từng người | NguyenTienMinh2510 | Todo | Một phần | CLEAR/HIDE có code. CLEAR lấy rows.lastKey() đang hiển thị; cần kiểm ca AROUND/trang cũ so với yêu cầu xóa toàn bộ. |
| [#116](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/116) | [V2][C06] Tìm lịch sử và định vị đúng tin nhắn | NguyenTienMinh2510 | Todo | Một phần | Tìm toàn bộ có API, nhưng mở hit thuộc hội thoại chưa tải hiện yêu cầu tải hội thoại trước; chưa đạt trọn luồng search→locate. |
| [#117](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/117) | [V2][C07] Kết nối UI chat với API và sự kiện thật | NguyenTienMinh2510 | Todo | Có code + bằng chứng cục bộ | UI chat đã đồng bộ V1 trên #185, có kiểm tra source UI; chưa nghiệm thu JAR cuối. |
| [#118](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/118) | [V2][C08] Kiểm thử chat nhiều client và các ca mất kết nối | NguyenTienMinh2510 | Todo | Một phần | Có đa cửa sổ và fault checks; thiếu lượt UI cuối với nhiều tiến trình User JAR độc lập. |
| [#119](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/119) | [V2][G01] Chốt quyền nhóm, kế nhiệm OWNER và phạm vi mã hóa | buikhoa130406 | In progress | Một phần | Policy/owner và chặn encrypted có code; không đồng nghĩa E2EE hoạt động. |
| [#120](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/120) | [V2][G02] Tạo nhóm nguyên tử, đổi tên và danh sách thành viên | buikhoa130406 | In progress | Có code + bằng chứng cục bộ | Tạo/đổi tên nhóm có UI/API và kiểm tra cục bộ. |
| [#121](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/121) | [V2][G03] Thành viên, quyền admin, rời nhóm và ranh giới lịch sử | buikhoa130406 | Todo | Có code + bằng chứng cục bộ | Migration 005 giữ các khoảng từng có quyền thấy, ẩn thời gian vắng mặt; không khôi phục được khoảng đã mất trước migration. |
| [#122](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/122) | [V2][G04] Kết nối UI nhóm và Admin với sự kiện quyền thật | buikhoa130406 | Todo | Có code + bằng chứng cục bộ | User/Admin group UI có trong #185; chờ review và nghiệm thu RC. |
| [#123](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/123) | [V2][G05] Gửi tin nhóm, broadcast, offline và kiểm membership | NguyenTienMinh2510 | Todo | Có code + bằng chứng cục bộ | GROUP thường có GroupSendUiCheck 26 và packaged checks ở #184; encrypted vẫn chặn. |
| [#124](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/124) | [V2][G06] Kiểm thử đồng thời send, kick, leave và khóa OWNER | buikhoa130406 | Todo | Một phần | GroupRaceCheck 39 PASS ở worktree v2-fault-g06 còn WIP, chưa nằm trong head #185. |
| [#125](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/125) | [V2][E01] Thiết kế khóa nhóm, key epoch và migration mã hóa | buikhoa130406 | In progress | Một phần | Có schema/contract epochs; runtime E2EE và rotation chưa hoàn tất trong #185. |
| [#126](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/126) | [V2][E02] AES-GCM, khóa thiết bị và phân phối wrapped key | buikhoa130406 | Todo | Chưa tích hợp E2EE | Crypto/Tink có trong draft #173, chưa ghép vào #185; chưa nghiệm thu thiết bị/envelope đầu cuối. |
| [#127](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/127) | [V2][E03] Rotate khóa khi thay đổi thành viên và kiểm epoch | buikhoa130406 | Todo | Chưa tích hợp E2EE | Rotation chưa có nghiệm thu đầu cuối trong nhánh tích hợp. |
| [#128](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/128) | [V2][E04] Tích hợp mã hóa vào chat và tải lịch sử | buikhoa130406 | Todo | Chưa tích hợp E2EE | Encrypted chat/history chưa hoạt động đầu cuối; server/UI đang fail closed. |
| [#129](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/129) | [V2][L01] LLM adapter, cấu hình provider và xử lý lỗi | AnhPham2710apg | In progress | Chờ live | Provider abstraction có code; chưa nghiệm thu Gemini thật/model đã chốt. |
| [#130](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/130) | [V2][L02] API sửa văn phong và gợi ý phản hồi có kiểm quyền | AnhPham2710apg | In progress | Chờ live | Rewrite/suggest có kiểm tra bằng double; chưa nghiệm thu provider thật. |
| [#131](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/131) | [V2][L03] Kết nối LLM vào composer và bảo vệ bản nháp | AnhPham2710apg | In progress | Có code + bằng chứng cục bộ | Composer/draft có kiểm tra UI; kết quả provider thật còn phụ thuộc L01/L02. |
| [#132](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/132) | [V2][R01] Đóng JAR Server, User, Admin và cấu hình ngoài | NguyenTienMinh2510 | Todo | Một phần | Role JAR/config có build và boundary checks trong tích hợp; PR gốc #163 còn CHANGES_REQUESTED. |
| [#133](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/133) | [V2][R02] Ma trận nghiệm thu V2 và bằng chứng end-to-end | AnhPham2710apg | In progress | Một phần | Có matrix/evidence nhưng matrix lịch sử chưa phản ánh đầy đủ head hiện tại; cần chốt mapping RC. |
| [#134](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/134) | [V2][R03] Script fresh V2, migration V1 và seed demo | buikhoa130406 | Todo | Chờ RC/hồ sơ | Fresh/upgrade/rerun/backup/restore có bằng chứng packaged #184; cần chạy lại trên RC sau #185/E2EE. |
| [#135](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/135) | [V2][R04] Nghiệm thu độc lập ZIP và JAR với nhiều client | AnhPham2710apg | In progress | Chờ RC/hồ sơ | Chưa có nghiệm thu đầy đủ từ ZIP cuối, nhiều User JAR độc lập và dịch vụ ngoài thật. |
| [#136](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/136) | [V2][R05] Tổng hợp báo cáo V2, kiến trúc và hướng dẫn có ảnh | AnhPham2710apg | In progress | Chờ RC/hồ sơ | Có báo cáo nháp/ảnh/tài liệu kiến trúc; chưa xác nhận báo cáo cuối và đóng góp của cả nhóm. |
| [#137](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/137) | [V2][R06] Hồ sơ Git, AI, tự đánh giá và video YouTube demo | buikhoa130406 | Todo | Chờ RC/hồ sơ | Có Git/AI evidence; chưa xác minh đủ video, tự đánh giá và xác nhận thành viên cuối. |
| [#138](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/138) | [V2][R07] Đóng ZIP cuối, xác minh hash và lưu biên nhận nộp | NguyenTienMinh2510 | Todo | Chờ RC/hồ sơ | Chưa có ZIP cuối được nghiệm thu/tag/hash và biên nhận nộp đã xác minh. |

## Thứ tự xử lý đề xuất

1. Đóng các khoảng thiếu nghiệp vụ đã xác định: Admin B2, mở search hit ngoài danh sách, xác minh CLEAR ở AROUND/trang cũ. Cập nhật acceptance matrix theo bằng chứng.
2. Hoàn thiện G06 từ WIP; tích hợp/review E2EE thiết bị→envelope→rotation→gửi/đọc lịch sử. Nghiệm thu SMTP/Gemini sau khi nhóm chốt cấu hình thật.
3. Review độc lập từng phần và xác định dependency DAG trước merge; đặc biệt #170 mang dependency Admin #154 chưa được nghiệm thu. Tránh merge trùng nguồn chat đã chọn vào tích hợp.
4. Chốt một commit RC; build ZIP và chạy toàn bộ smoke/DB/network/UI từ thư mục mới với client JAR độc lập. Ghi rõ pass/fail và giới hạn.
5. Hoàn tất báo cáo, ảnh, video, tự đánh giá/đóng góp có xác nhận thành viên; chốt tag/hash/ZIP và lưu biên nhận nộp.

Các bước trên là kế hoạch tiếp theo của audit; chưa được thực hiện tự động trong lượt kiểm tra này.
