# Kế hoạch hoàn tất V2 trong ngày 08/12/2026

Theo yêu cầu chủ repo ngày 07/12: tập trung hoàn tất toàn bộ checklist V2 trong ngày mai. Tất cả giờ dưới đây là Asia/Bangkok (UTC+7). Đây là mục tiêu thực hiện, không phải cam kết đã hoàn tất hoặc cho phép bỏ điều kiện nghiệm thu.

## Phạm vi và base

- Baseline kiểm tra: #185 tại `0e65f9ad4776b9d0e87ab671703fe2fb39290e1d`; CI 3/3 xanh, nhưng còn draft và chưa vào dev/main. Ghi SHA mới cho mọi lượt kiểm sau sửa.
- 52 task gốc #87–#138; giữ nguyên #89–#91 đã đóng. 49 task còn mở được giữ một assignee chính, bổ sung reviewer, mốc giờ và target date 08/12. Không tự đánh Done hoặc đổi trạng thái triển khai khi người thực hiện chưa bắt đầu.
- Anh chốt base lúc 08:00; mỗi người tạo nhánh task riêng từ base thống nhất. Không làm lại chuỗi PR gốc song song với bản tích hợp chọn lọc. Bảo toàn nguồn Minh/Khoa và WIP; việc giao task là trách nhiệm tương lai, không thay đổi tác giả đóng góp trước đây.
- Review khác người viết, đúng head và dependency DAG; #154 là dependency cần review, #163 còn changes requested. Không auto-approve/merge hoặc đóng PR gốc chỉ vì đã có bản ghép.

## Phân công ba luồng

| Chủ trì | Phạm vi | Phối hợp và đầu ra |
|---|---|---|
| @AnhPham2710apg | Account/social/AI, base và tích hợp, acceptance matrix, RC acceptance, báo cáo | Chốt SMTP inbox/Gemini model local 08:30; review phần Minh; điều phối fix/retest và kiểm LLM guard khi E2EE |
| @NguyenTienMinh2510 | DIRECT/search/CLEAR/retry, GROUP send, role JAR, ZIP cuối | Review phần Khoa; hỗ trợ Khoa contract server/epoch/rotation, giữ nguồn chat gốc; kiểm nhiều tiến trình User JAR |
| @buikhoa130406 | Admin, group membership/history/races, E2EE và DB, video/hồ sơ | Review phần Anh; nhận WIP G06 an toàn; dùng crypto #173 hiện có để tích hợp, kiểm DB restore và tập hợp evidence từng người |

## Mốc kiểm soát ngày 08/12

| Giờ | Kết quả phải có | Chủ trì |
|---|---|---|
| 08:00–08:30 | Base/SHA, phân nhánh, inbox/model/quota/secrets local và danh sách PR cần review rõ | Anh; Minh/Khoa xác nhận phụ thuộc |
| 09:00 | Contract device/envelope/epoch/mode/rotation thống nhất; không có hai cách triển khai chồng nhau | Khoa + Minh, Anh kiểm LLM guard |
| 10:30 | Checkpoint: demo tối thiểu hai client E2EE trao khóa/gửi/đọc; live SMTP/Gemini có cấu hình; báo blocker ngay trong issue này | Cả ba |
| 12:00 | Account/Admin/chat/search/CLEAR/live service đạt checklist và có PR/evidence; hồ sơ/video làm song song | Theo assignee task |
| 15:00–15:30 | E2EE đầy đủ + migration/rotation; G06/network/multi-process kiểm xong và đã đưa vào PR | Khoa + Minh |
| 16:00 | Khóa tính năng; chỉ sửa lỗi chặn. Không đủ E2EE/live evidence thì ghi chưa đạt, đánh giá lại lịch | Anh điều phối |
| 17:00–17:30 | Review độc lập, tích hợp theo DAG; tạo RC/ZIP từ một SHA đã kiểm, JAR/config/hash đủ | Cả ba; Minh đóng gói |
| 19:30 | Fresh/upgrade/rerun/backup/restore trên ZIP RC cuối đạt | Khoa |
| 20:30 | Full acceptance từ thư mục mới, nhiều User JAR độc lập, live services và E2EE đạt | Anh, Minh/Khoa kiểm độc lập |
| 21:30–22:00 | Matrix/báo cáo/ảnh/video/Git-AI/tự đánh giá khớp RC và xác nhận từng người | Anh + Khoa; Minh cung cấp phần mình |
| 23:00 | ZIP/tag/hash/hướng dẫn cuối được ba người đối chiếu; sẵn sàng nộp, lưu biên nhận sau khi nộp thật | Minh; Anh/Khoa kiểm |

Mốc 10:30 và 16:00 là điểm phát hiện trượt kế hoạch, không phải lý do cắt giảm E2EE, bỏ review hoặc khai pass. Issue bị chặn ghi nguyên nhân, người cần hỗ trợ và thời gian dự kiến ngay dưới task; giữ mở đến khi đạt. Thay đổi code sau RC phải build lại, đổi SHA/hash và kiểm lại phần ảnh hưởng.

## Điều kiện hoàn tất chung

- Checklist gốc đạt trên bản tích hợp cuối; PR có reviewer khác tác giả, CI và kiểm nghiệp vụ liên quan đạt.
- Evidence chỉ rõ SHA, command, môi trường, kết quả và giới hạn. Mock/double không thay live; nhiều cửa sổ một JVM không thay nhiều tiến trình JAR.
- E2EE fail-closed, rotation/quyền/history đúng; giữ tin từng có quyền thấy và ẩn khoảng vắng mặt; E2EE không gửi nội dung tới LLM.
- Không có credentials/dữ liệu nhạy cảm trong issue, log hoặc ZIP.
- Hồ sơ/đóng góp/tự đánh giá do thành viên xác nhận; ZIP/tag/hash nhất quán, không bịa video hoặc biên nhận.

## Danh sách task và hạn trong ngày

Trạng thái dưới đây là snapshot trước khi giao kế hoạch; không phải xác nhận task đã xong.

| Task | Phụ trách chính | Reviewer dự kiến | Hạn 08/12 (UTC+7) | Board hiện tại |
|---|---|---|---|---|
| #87 [V2][F01] Chốt kiến trúc phân tầng, giao thức và ranh giới tích hợp | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #88 [V2][F02] JDBC connection factory, transaction và mapping dữ liệu | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #89 [V2][F03] TLS với truststore và xác minh máy chủ | @NguyenTienMinh2510 | — | Đã đóng; hồi quy RC | Done |
| #90 [V2][F04] Server ClientHandler, dispatcher và quản lý phiên | @NguyenTienMinh2510 | — | Đã đóng; hồi quy RC | Done |
| #91 [V2][F05] Client transport bất đồng bộ và xử lý sự kiện | @NguyenTienMinh2510 | — | Đã đóng; hồi quy RC | Done |
| #92 [V2][F06] Môi trường PG16, migration và CI tích hợp V2 | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #93 [V2][A01] Đăng ký tài khoản thật và BCrypt | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #94 [V2][A02] Đăng nhập, đăng xuất, session và lịch sử đăng nhập | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #95 [V2][A03] Kết nối UI đăng nhập và đăng ký với server | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #96 [V2][A04] Đọc và cập nhật hồ sơ cá nhân thật | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #97 [V2][A05] Đổi mật khẩu và xử lý phiên bị thu hồi | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #98 [V2][A06] Reset mật khẩu qua SMTP và xử lý lỗi gửi email | @AnhPham2710apg | @buikhoa130406 | 12:00 | In progress |
| #99 [V2][A07] Thu hồi phiên khi khóa, xóa hoặc đổi mật khẩu | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #100 [V2][S01] Tìm người, danh sách bạn và lời mời từ DB | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #101 [V2][S02] Gửi, chấp nhận, từ chối lời mời và hủy kết bạn | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #102 [V2][S03] Block, unblock và kiểm tra quyền chat | @AnhPham2710apg | @buikhoa130406 | 12:00 | In Review |
| #103 [V2][S04] Kết nối UI social và trạng thái online/offline | @AnhPham2710apg | @buikhoa130406 | 12:00 | In progress |
| #104 [V2][B01] Danh sách Admin thật, lọc, sắp xếp và phân trang | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #105 [V2][B02] Admin thêm, sửa, xóa mềm, khóa và mở tài khoản | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #106 [V2][B03] Lịch sử đăng nhập và danh sách bạn theo user_id | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #107 [V2][B04] Thống kê bạn trực tiếp và bạn của bạn theo quy tắc 2A | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #108 [V2][B05] Danh sách đăng ký mới và biểu đồ 12 tháng | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #109 [V2][B06] Ghi lượt mở và thống kê hoạt động thật | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | Todo |
| #110 [V2][B07] Gửi và xử lý spam theo chu kỳ mở khóa | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | Todo |
| #111 [V2][C01] Danh sách hội thoại và tạo DIRECT duy nhất | @NguyenTienMinh2510 | @AnhPham2710apg | 12:00 | Todo |
| #112 [V2][C02] Gửi tin thật, transaction và chống gửi trùng | @NguyenTienMinh2510 | @AnhPham2710apg | 12:00 | Todo |
| #113 [V2][C03] Reconnect, retry và trạng thái gửi tin | @NguyenTienMinh2510 | @buikhoa130406 | 12:00 | Todo |
| #114 [V2][C04] Lịch sử keyset, offline và ACK giao/đọc | @NguyenTienMinh2510 | @AnhPham2710apg | 12:00 | Todo |
| #115 [V2][C05] Xóa lịch sử và ẩn tin riêng từng người | @NguyenTienMinh2510 | @AnhPham2710apg | 12:00 | Todo |
| #116 [V2][C06] Tìm lịch sử và định vị đúng tin nhắn | @NguyenTienMinh2510 | @AnhPham2710apg | 12:00 | Todo |
| #117 [V2][C07] Kết nối UI chat với API và sự kiện thật | @NguyenTienMinh2510 | @buikhoa130406 | 12:00 | Todo |
| #118 [V2][C08] Kiểm thử chat nhiều client và các ca mất kết nối | @NguyenTienMinh2510 | @buikhoa130406 | 15:30 | Todo |
| #119 [V2][G01] Chốt quyền nhóm, kế nhiệm OWNER và phạm vi mã hóa | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #120 [V2][G02] Tạo nhóm nguyên tử, đổi tên và danh sách thành viên | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | In progress |
| #121 [V2][G03] Thành viên, quyền admin, rời nhóm và ranh giới lịch sử | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | Todo |
| #122 [V2][G04] Kết nối UI nhóm và Admin với sự kiện quyền thật | @buikhoa130406 | @NguyenTienMinh2510 | 12:00 | Todo |
| #123 [V2][G05] Gửi tin nhóm, broadcast, offline và kiểm membership | @NguyenTienMinh2510 | @buikhoa130406 | 12:00 | Todo |
| #124 [V2][G06] Kiểm thử đồng thời send, kick, leave và khóa OWNER | @buikhoa130406 | @NguyenTienMinh2510 | 15:30 | Todo |
| #125 [V2][E01] Thiết kế khóa nhóm, key epoch và migration mã hóa | @buikhoa130406 | @NguyenTienMinh2510 | 15:00 | In progress |
| #126 [V2][E02] AES-GCM, khóa thiết bị và phân phối wrapped key | @buikhoa130406 | @NguyenTienMinh2510 | 15:00 | Todo |
| #127 [V2][E03] Rotate khóa khi thay đổi thành viên và kiểm epoch | @buikhoa130406 | @NguyenTienMinh2510 | 15:00 | Todo |
| #128 [V2][E04] Tích hợp mã hóa vào chat và tải lịch sử | @buikhoa130406 | @NguyenTienMinh2510 | 15:00 | Todo |
| #129 [V2][L01] LLM adapter, cấu hình provider và xử lý lỗi | @AnhPham2710apg | @buikhoa130406 | 12:00 | In progress |
| #130 [V2][L02] API sửa văn phong và gợi ý phản hồi có kiểm quyền | @AnhPham2710apg | @buikhoa130406 | 12:00 | In progress |
| #131 [V2][L03] Kết nối LLM vào composer và bảo vệ bản nháp | @AnhPham2710apg | @buikhoa130406 | 12:00 | In progress |
| #132 [V2][R01] Đóng JAR Server, User, Admin và cấu hình ngoài | @NguyenTienMinh2510 | @buikhoa130406 | 17:30 | Todo |
| #133 [V2][R02] Ma trận nghiệm thu V2 và bằng chứng end-to-end | @AnhPham2710apg | @buikhoa130406 | 21:30 | In progress |
| #134 [V2][R03] Script fresh V2, migration V1 và seed demo | @buikhoa130406 | @NguyenTienMinh2510 | 19:30 | Todo |
| #135 [V2][R04] Nghiệm thu độc lập ZIP và JAR với nhiều client | @AnhPham2710apg | @buikhoa130406 | 20:30 | In progress |
| #136 [V2][R05] Tổng hợp báo cáo V2, kiến trúc và hướng dẫn có ảnh | @AnhPham2710apg | @buikhoa130406 | 21:30 | In progress |
| #137 [V2][R06] Hồ sơ Git, AI, tự đánh giá và video YouTube demo | @buikhoa130406 | @NguyenTienMinh2510 | 22:00 | Todo |
| #138 [V2][R07] Đóng ZIP cuối, xác minh hash và lưu biên nhận nộp | @NguyenTienMinh2510 | @AnhPham2710apg | 23:00 | Todo |

GitHub điều phối: https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/186
