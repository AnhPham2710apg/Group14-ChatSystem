# Ma trận màn hình V1 — Nhóm 14

Ngày lập: 05/11/2026. Liên quan [#19](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/19). **Bản nháp chờ nhóm xác nhận**, chưa phải biên bản chốt phạm vi.

## Nguồn và cách đọc

- Đối chiếu trực tiếp `Final Project.pdf`: trang 2 (Admin 1–9), trang 3 (User 1–12), trang 4 (nộp V1). PDF nằm ở thư mục LTUDJ bên ngoài repo.
- Issues #19–26 đọc ngày 05/11; phân công từ `docs/TEAM-ROLES-V1.md`; checkpoint từ `docs/HOP-NHOM-CHUAN-BI-NOP-LAN-1.md`.
- Kiểm kê source/ảnh trên `origin/dev` tại `6724f6d4be5d3bc54e3a0d0dbd9becc0502822d2`. Checkout main local chưa đồng bộ dev; không lấy file local cũ làm hiện trạng của Minh.
- A = AnhPham2710apg; B = buikhoa130406; C = NguyenTienMinh2510. Owner cụm theo phân công đã có; tên file mới và cách chia file bên dưới là **đề xuất**.
- `AD/` = `src/main/resources/com/group14/admin/views/`; `US/` = `src/main/resources/com/group14/user/views/`; `SC/` = `docs/screenshots/user/`.
- D = mới lập danh mục, chưa có file/ảnh trên dev; K = có khung source, cần bổ sung/kiểm kê; P = prototype/ảnh của Minh trên dev; T = một phần giao diện; P-local = wireframe A đã dựng/render local ngày 05/11, chưa push/tích hợp. Không dùng các ký hiệu này để khẳng định đạt toàn bộ issue.
- Ảnh A đã có trong `docs/v1/screenshots/anh/`; ảnh B vẫn là đề xuất chưa có. Kiểm kê dev ở SHA trên là mốc trước khi thêm gallery A local.

### Cập nhật phần A local cho checkpoint 08/11

Các tên AD/US trong bảng là phương án tách file khi tích hợp, **chưa được tạo**. Bản wireframe độc lập đã làm bằng `src/main/resources/com/group14/preview/anh/preview.fxml`, `preview.css` và `src/main/java/com/group14/preview/anh/AnhPreviewController.java`; 13 mục A tương ứng 14 trang (thêm/sửa tách trang), chọn theo mã A01–A13. Không sửa khung/controller dùng chung. Chạy bằng `scripts/preview-anh.ps1`; xem kết quả kiểm chứng và giới hạn tại [anh-checkpoint-status.md](anh-checkpoint-status.md).

## Đối chiếu GitHub Project #2 ngày 05/11/2026

Nguồn trực tiếp: [Project #2](https://github.com/users/AnhPham2710apg/projects/2). Cột trạng thái dưới đây là trạng thái trên dashboard; ký hiệu D/K/P/T trong ma trận là kết quả kiểm kê tài liệu/source, không thay thế trạng thái dashboard.

| Issue | Assignee trên Project | Status | Target date | Phạm vi trong tài liệu |
|---|---|---|---|---|
| [#19](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/19) | A | Todo | 08/11 | Ma trận và chốt phân công |
| [#20](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/20) | A/B/C | Todo | 08/11 | Schema/ERD chung, chia miền theo tài liệu vai trò |
| [#21](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/21) | A | Todo | 08/11 | A01–A08 |
| [#22](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/22) | B | Todo | 08/11 | B01–B06 |
| [#23](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/23) | A | Todo | 08/11 | A09–A13 |
| [#24](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/24) | B | Todo | 08/11 | B07–B10 |
| [#25](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/25) | C | Done | 08/11 | C01–C04; CLOSED, checklist V1 đã tick theo xác nhận nhóm trưởng |
| [#26](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/26) | C | Done | 08/11 | C05–C08; CLOSED, checklist V1 đã tick theo xác nhận nhóm trưởng |
| [#27](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/27) | A/B/C | Todo | 08/11 | Báo cáo và ảnh |
| [#28](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/28) | A/B/C | Todo | 08/11 | Minh chứng Git cá nhân |
| [#29](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/29) | A/B/C | Todo | 08/11 | Quy định AI và minh chứng thật |
| [#30](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/30) | A/B/C | Todo | 08/11 | Kiểm tra/đóng gói V1 |
| [#31](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/31) | C | Done | 08/11 | CI build; không phải màn hình |

Target date 08/11 là checkpoint theo bình luận issue/kế hoạch họp; dashboard không có nghĩa mọi đầu ra cuối của issue chung phải hoàn tất ngày đó. Các issue V2 #1–18 đang Todo, target 12/12, chưa có assignee trên Project; phân công V2 trong tài liệu vai trò là định hướng, chưa phải assignee chính thức.

Phân công các đầu ra ngoài màn hình dưới đây lấy từ TEAM-ROLES-V1.md; Project chỉ gán chung cả ba, không có các vai trò con này trong field assignee:

| Issue | Anh (A) | Khoa (B) | Minh (C) |
|---|---|---|---|
| #20 | users/logins/friendships, lời mời/chặn | nhóm/quyền, spam/activity | messages/history/search; người tích hợp SQL cuối chưa chốt |
| #27 | Thông tin nhóm, việc theo commit, ảnh/mô tả A | ERD/data dictionary, ảnh/mô tả B | Khung báo cáo, ghép nội dung/ảnh, phần C |
| #28 | Commit và ảnh của A | Commit và ảnh của B | Commit và ảnh của C |
| #29 | Log/minh chứng thật của A | Log/minh chứng thật của B | Log/minh chứng thật của C; nhóm cùng xác nhận quy định áp dụng |
| #30 | Kiểm tra cấu trúc/đường dẫn | Giải nén kiểm tra script/báo cáo/ảnh | Tạo ZIP và lưu bản nộp; cả ba xác nhận cuối |

## Phần A — Anh phụ trách

| ID | Đề / issue | Màn hình hoặc dialog | Thành phần và trạng thái V1 cần thể hiện | File đề xuất / dùng lại | Hiện trạng | Ảnh dự kiến / còn thiếu |
|---|---|---|---|---|---|---|
| A01 | tr.2 Admin 1a / #21 | Danh sách user | Tên/username/trạng thái; sắp xếp tên/ngày tạo; nút quản lý; có dữ liệu/rỗng | AD/admin-dashboard.fxml (khung hiện có; cần chốt owner) | P-local | a01-users.png; chưa xác nhận đủ bộ lọc/cột |
| A02 | tr.2 Admin 1b / #21 | Thêm/sửa user, dùng chung form | Username, họ tên, địa chỉ, ngày sinh, giới tính, email; lưu/hủy; thêm/sửa/lỗi/thành công mẫu | AD/user-form.fxml | P-local | a02-create-user.png, a03-edit-user.png |
| A03 | tr.2 Admin 1b / #21 | Xác nhận xóa user | Người bị tác động, cảnh báo, xác nhận/hủy | Dialog dùng chung trong controller quản lý user phía Admin | P-local | a04-delete-user.png |
| A04 | tr.2 Admin 1c / #21 | Khóa/mở user | Người bị tác động, trạng thái trước/sau mẫu, xác nhận/hủy | Dùng lại dialog xác nhận | P-local | a05-lock-user.png, a06-unlock-user.png |
| A05 | tr.2 Admin 1d / #21 | Admin cập nhật mật khẩu user | Tài khoản đích, mật khẩu mới/xác nhận có che, lưu/hủy, lỗi/thành công mẫu | AD/user-password-dialog.fxml | P-local | a07-admin-password.png |
| A06 | tr.2 Admin 1e và 2 / #21 | Lịch sử đăng nhập | Thời gian, username, họ tên; thứ tự thời gian; xem toàn bộ hoặc theo user; rỗng | AD/login-history.fxml dùng lại với ngữ cảnh toàn bộ/theo user | P-local | a08-login-history.png, a09-user-logins.png |
| A07 | tr.2 Admin 1f / #21 | Danh sách bạn của user | Tài khoản đang xem, danh sách bạn, đóng/quay lại, rỗng | AD/user-friends.fxml | P-local | a10-user-friends.png |
| A08 | tr.2 Admin 7a–c / #21 | Thống kê bạn/bạn của bạn | Hai cột số bạn (trực tiếp, tính cả bạn của bạn); lọc tên; số bạn trực tiếp (=,<,> số nhập); sắp xếp tên/ngày tạo; rỗng | AD/friend-statistics.fxml | P-local | a11-friend-statistics.png; thuộc A theo issue #21 |
| A09 | tr.3 User 5 / #23 | Đăng nhập | Username, password che, đăng nhập; lối sang đăng ký/reset; lỗi/thành công mẫu | US/login.fxml | P-local | a12-login.png, a13-login-error.png |
| A10 | tr.3 User 1 / #23 | Đăng ký | Trường tài khoản/hồ sơ thống nhất schema; mật khẩu/xác nhận; đăng ký/hủy; lỗi/thành công mẫu | US/register.fxml | P-local | a14-register.png |
| A11 | tr.3 User 2 / #23 | Hồ sơ/cập nhật | Họ tên, địa chỉ, ngày sinh, giới tính, email; thể hiện trường được sửa; lưu/hủy; lỗi/thành công mẫu | US/profile.fxml | P-local | a15-profile.png |
| A12 | tr.3 User 4 / #23 | User đổi mật khẩu | Mật khẩu hiện tại/mới/xác nhận có che; lưu/hủy; lỗi/thành công mẫu | US/change-password.fxml | P-local | a16-change-password.png |
| A13 | tr.3 User 3 / #23 | Yêu cầu đặt lại mật khẩu | Nhận diện tài khoản/email theo contract nhóm; yêu cầu/hủy; thông báo mật khẩu ngẫu nhiên gửi qua email; lỗi/thành công mẫu | US/reset-password.fxml và dialog kết quả dùng chung | P-local | a17-reset-request.png, a18-reset-result.png |

Ảnh lỗi/thành công là trạng thái minh họa, không khẳng định đã xác thực, ghi DB hoặc gửi email. Checkpoint 08/11 cần inventory + wireframe/prototype + preview + danh sách phần thiếu; V1 cuối cần mã nguồn giao diện mở được.

## Phần B — Khoa phụ trách (inventory từ issue, chờ Khoa xác nhận file/ảnh)

| ID | Đề / issue | Màn hình/dialog và thành phần chính | File đề xuất | Hiện trạng / ảnh |
|---|---|---|---|---|
| B01 | tr.2 Admin 3 / #22 | Danh sách nhóm; lọc tên, sắp xếp tên/thời gian, chi tiết thành viên và admin | AD/group-list.fxml; group-detail.fxml hoặc dialog dùng lại | D; chờ preview B01 |
| B02 | tr.2 Admin 4 / #22 | Spam; lọc thời gian/username, sắp xếp thời gian/username, khóa tài khoản | AD/spam-reports.fxml; dùng lại xác nhận khóa của A nếu nhóm chốt | D; chờ preview B02 |
| B03 | tr.2 Admin 5 / #22 | Đăng ký mới; khoảng thời gian, lọc tên, sắp xếp | AD/new-users.fxml | D; chờ preview B03 |
| B04 | tr.2 Admin 6 / #22 | Biểu đồ đăng ký; chọn năm, tháng 1–12, số lượng | AD/registration-chart.fxml | D; chờ preview B04 |
| B05 | tr.2 Admin 8 / #22 | Hoạt động; khoảng thời gian, số lần mở app/người/nhóm đã chat; lọc tên, số hoạt động (=,<,> số nhập), sắp xếp tên/ngày tạo | AD/user-activity.fxml | D; chờ preview B05 |
| B06 | tr.2 Admin 9 / #22 | Biểu đồ hoạt động; năm, tháng 1–12, số người mở app | AD/activity-chart.fxml | D; chờ preview B06 |
| B07 | tr.3 User 6 và 8 / #24 | Bạn bè và bộ lọc online; lọc tên, trạng thái, hủy kết bạn/chặn, lối chat/tạo nhóm | US/friends.fxml; xác nhận hủy/chặn dùng lại | D; chờ preview B07 |
| B08 | tr.3 User 6b và 9 / #24 | Tìm người theo tên/username; yêu cầu kết bạn/chat/tạo nhóm; kết quả/rỗng | US/people-search.fxml | D; chờ preview B08 |
| B09 | tr.3 User 7 / #24 | Lời mời kết bạn; lọc tên, đồng ý/từ chối, rỗng | US/friend-requests.fxml | D; chờ preview B09 |
| B10 | tr.3 User 10 / #24 | Dialog báo spam từ chat; người bị báo, xác nhận/hủy, kết quả mẫu | US/spam-report-dialog.fxml | D; chờ preview B10 và điểm mở từ C |

## Phần C — Minh phụ trách (source/ảnh có trên dev)

Các dialog hiện được tạo bằng Java trong `src/main/java/com/group14/user/controllers/MainChatController.java`, không yêu cầu tách thành FXML chỉ để khớp ma trận.

| ID | Đề / issue | Màn hình/trạng thái | File/cách thể hiện | Hiện trạng và ảnh trong SC/ |
|---|---|---|---|---|
| C01 | tr.3 User 11a–c / #25 | Chat cá nhân, online/offline, lịch sử; hình thức gửi/nhận | US/main-chat.fxml + controller | P; c02-chat-ca-nhan-truc-tuyen.png, c03-chat-ca-nhan-ngoai-tuyen.png; realtime/offline thật thuộc V2 |
| C02 | tr.3 User 11d–e / #25 | Xóa toàn bộ và chọn một/nhiều tin; xác nhận/hủy | handleClearHistory, handleSelectMessages | P; c11-xoa-tin-da-chon.png, c12-xoa-toan-bo-lich-su.png |
| C03 | tr.3 User 11f–g / #25 | Tìm trong một/tất cả hội thoại; kết quả/rỗng; thể hiện vị trí đoạn khớp | handleSearchHistory | T; c10-tim-trong-lich-su.png; cần Minh xác nhận preview vị trí kết quả. c08-tim-hoi-thoai.png là tìm tên hội thoại, không thay thế tìm nội dung |
| C04 | tr.3 User 11h / #25 | AI chỉnh/gợi ý tin nhắn | Composer gợi ý và dialog chỉnh mẫu | P; c04-goi-y-ai-noi-tuyen.png, c07-chinh-sua-cau.png; không xác nhận API thật |
| C05 | tr.3 User 12a / #26 | Tạo nhóm; chọn ít nhất một người, tên nhóm, tùy chọn mã hóa | handleCreateGroup | P; c13-tao-nhom.png |
| C06 | tr.3 User 12b / #26 | Đổi tên nhóm | handleRenameGroup | P; c15-doi-ten-nhom.png |
| C07 | tr.3 User 12c–e / #26 | Thành viên, thêm, gán admin, xóa, quyền admin minh họa | handleMembers | T; c14-quan-ly-thanh-vien.png có danh sách/nút; chưa có form thêm/gán và xác nhận xóa riêng, nút mở previewNotice |
| C08 | tr.3 User 12f–g / #26 | Chat nhóm và lựa chọn/nhãn mã hóa | US/main-chat.fxml + handleCreateGroup | P; c01-chat-nhom-ma-hoa.png, c13-tao-nhom.png; mã hóa thật thuộc V2 |

Ngày 05/11 nhóm trưởng xác nhận #25/#26 hoàn thành phạm vi giao diện/prototype V1; checklist đã tick và Project giữ Done. Ghi nhận T ở C03/C07 mô tả giới hạn xử lý của source prototype, không dùng để mở lại nghiệm thu V1 đã được nhóm trưởng xác nhận. Xử lý tìm kiếm/định vị/xóa lịch sử thật theo dõi ở [#36](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/36) (V2, Minh, Todo, target 12/12); quản lý nhóm/quyền thật ở #15 đã bổ sung checklist. Các phần realtime, lịch sử/offline và AI lần lượt ở #7/#9/#16. Ảnh đã kiểm kê sự tồn tại, chưa tái kiểm tra trực quan mọi ảnh ở bước lập danh mục này.

## Ranh giới V1/V2 và tiêu chí bàn giao

- V1: thể hiện đủ thành phần/trạng thái giao diện, có mã nguồn view mở được, thiết kế/schema DB, ảnh và hồ sơ. Không yêu cầu xử lý sự kiện nghiệp vụ theo trang 4 đề.
- Điều hướng preview là cách kiểm tra các view, không biến yêu cầu thành bắt buộc backend. Form/dialog có thể dùng lại; không cần một FXML cho từng trạng thái.
- V2: DB connection/DAO, xác thực thật, email thật, realtime/offline, tìm kiếm dữ liệu thật, API AI, kiểm soát quyền/mã hóa thật. Với tìm kiếm/quản lý nhóm, thiết kế vị trí kết quả và trạng thái quyền vẫn cần được ghi trong inventory V1.
- Trước 08/11: mỗi owner xác nhận danh sách, wireframe/prototype, preview và phần thiếu. Trước 22/11: review UI, DDL DB sạch, báo cáo/ảnh/ZIP đủ. Chốt tag/ZIP V1 riêng trước khi tích hợp V2.

## Điều kiện đóng #19

- [x] Có inventory Admin 1–9 và User 1–12 đối chiếu trang 2–3 đề.
- [x] Có owner cụm từ issue và đề xuất vị trí file/ảnh; A01–A13 có trạng thái chi tiết.
- [ ] Khoa xác nhận B01–B10; Minh xác nhận C01–C08 và phần còn thiếu.
- [ ] Nhóm thống nhất owner file khung, điểm nối và người tích hợp DDL trong coordination-checklist.md.
- [ ] Cả ba xác nhận ma trận trước khi dùng làm scope cuối/báo cáo; gắn PR/commit tài liệu để theo dõi.

Các dấu tick trên chỉ thể hiện đầu ra của tài liệu; chưa sửa checkbox hoặc trạng thái issue GitHub. Bản nháp này do Codex hỗ trợ tổng hợp từ đề/source/issue; các quyết định cá nhân, ảnh và nghiệm thu phải được người thực hiện xác nhận thật.


## Cập nhật C04 ngày 11/11/2026
PR #57 đã merge: MainChatController.handleRewriteMessage và nút AI composer thể hiện chỉnh câu cục bộ với Dùng/Hủy; ảnh docs/screenshots/user/c17-ai-chinh-cau-nut.png và c18-ai-chinh-cau-dialog.png. Dùng hai ảnh này cho phần chỉnh câu trong báo cáo. c07 là sao chép để sửa, không thay thế ảnh AI chỉnh câu. Tất cả vẫn là prototype V1, API LLM thật thuộc #16. Inventory C bổ sung của Minh ở coordination-checklist.md đã vào dev qua #55; bảng kiểm kê ngày 05/11 phía trên là mốc lịch sử.

