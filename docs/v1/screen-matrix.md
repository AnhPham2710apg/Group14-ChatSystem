# Ma trận màn hình V1 — Nhóm 14

Cập nhật 15/11/2026 cho #19/#46. Baseline đối chiếu: `dev` tại `53affb1378014dedefca9bd21755fd24e2ac12af`. Đây là kiểm kê source/ảnh; nghiệm thu thủ công bản cuối và xác nhận ma trận chung còn ở bước tiếp theo.

## Mốc source và phạm vi

- #64 đã merge tại `74eab49`; #69 đã merge tại `53affb1`. Admin/User dùng luồng ứng dụng, không dùng danh sách mã gallery làm menu.
- DB #68 đã merge tại `d5a6bbb`; #53 đã đóng không merge, phần tích hợp thay bằng #68. #62 đã merge tại `a186a99`.
- Mã A01–A13, B01–B10, C01–C08 giữ trace Final Project.pdf tr.2 Admin 1–9 và tr.3 User 1–12. Một ID có thể gồm nhiều trạng thái hoặc dùng chung form.
- `AV` = `src/main/java/com/group14/preview/anh/AdminUsersView.java`; shell Admin = `src/main/java/com/group14/admin/AdminWorkspace.java`. `AF` = AccountFormController + `src/main/resources/com/group14/preview/anh/account-form.fxml`.
- `BC` = AdminPreviewController; `BP` = `src/main/resources/com/group14/preview/khoa/`; `US` = `src/main/resources/com/group14/user/views/`; `MC` = MainChatController; `SC` = SocialPreviewController. AuthWorkspace/UserWorkspace/UserApp nằm trong `src/main/java/com/group14/user/`.
- Ảnh `screenshots/application/` do ApplicationFlowCheck chụp shell ứng dụng; ảnh `screenshots/shared/` phục vụ chat/social và các trạng thái shared. Ảnh gallery `screenshots/anh/` là bằng chứng phụ, không đại diện menu ứng dụng. Tên PNG không phải mã yêu cầu: ví dụ A09 dùng `a12-login.png`.
- Bước đồng bộ tài liệu ban đầu giữ ảnh tracked. Sau yêu cầu làm rõ khung điều khiển, ảnh được chụp lại trên nhánh local `fix/v1-control-outlines` sau baseline; xem [thay đổi UI và kiểm chứng](control-outlines-2026-11-15.md). Nhóm vẫn cần chọn ảnh nộp sau nghiệm thu. UI dùng dữ liệu mẫu, chưa chứng minh backend, DB, email hay AI thật.

## Inventory theo luồng ứng dụng

| ID | Đề / task | Màn hình | Source và route thực tế | Ảnh / bằng chứng | Phụ trách / nghiệm thu còn cần |
|---|---|---|---|---|---|
| A01 | tr.2 Admin 1a / #21 | Danh sách user | Admin → Người dùng; AV.showUsers() | [ứng dụng](screenshots/application/a01-users.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A02 | tr.2 Admin 1b / #21 | Thêm/sửa user, dùng chung form | Admin → Người dùng → Thêm người dùng / chọn dòng → Sửa; AV.showForm() + AF | [ứng dụng](screenshots/application/a02-create-user.png); [trạng thái phụ](screenshots/application/a03-edit-user.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A03 | tr.2 Admin 1b / #21 | Xác nhận xóa user | Admin → Người dùng → chọn dòng → Xóa; AV.confirmDelete() | [ứng dụng](screenshots/application/a04-delete-user.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A04 | tr.2 Admin 1c / #21 | Khóa/mở user | Admin → Người dùng → chọn dòng → Khóa / mở; AV.confirmLock() | [ứng dụng](screenshots/application/a05-lock-user.png); [trạng thái phụ](screenshots/application/a06-unlock-user.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A05 | tr.2 Admin 1d / #21 | Admin cập nhật mật khẩu user | Admin → Người dùng → chọn dòng → Đặt mật khẩu; AV.showForm() + AF | [ứng dụng](screenshots/application/a07-admin-password.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A06 | tr.2 Admin 1e và 2 / #21 | Lịch sử đăng nhập | Admin → Lịch sử đăng nhập hoặc Người dùng → chọn dòng → Lịch sử đăng nhập; AV.showLogins() | [ứng dụng](screenshots/application/a08-login-history.png); [trạng thái phụ](screenshots/application/a09-user-logins.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A07 | tr.2 Admin 1f / #21 | Danh sách bạn của user | Admin → Người dùng → chọn dòng → Danh sách bạn; AV.showFriends() | [ứng dụng](screenshots/application/a10-user-friends.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A08 | tr.2 Admin 7a–c / #21 | Thống kê bạn/bạn của bạn | Admin → Thống kê bạn bè; AV.showStatistics() | [ứng dụng](screenshots/application/a11-friend-statistics.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A09 | tr.3 User 5 / #23 | Đăng nhập | UserApp → AuthWorkspace mặc định LOGIN; AF | [ứng dụng](screenshots/application/a12-login.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A10 | tr.3 User 1 / #23 | Đăng ký | Đăng nhập → Tạo tài khoản; AuthWorkspace REGISTER + AF | [ứng dụng](screenshots/application/a14-register.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A11 | tr.3 User 2 / #23 | Hồ sơ/cập nhật | Chat → avatar → hồ sơ; UserWorkspace.showAccount(PROFILE) + AF | [ứng dụng](screenshots/application/a15-profile.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A12 | tr.3 User 4 / #23 | User đổi mật khẩu | Hồ sơ → Đổi mật khẩu; UserWorkspace.showAccount(CHANGE_PASSWORD) + AF | [ứng dụng](screenshots/application/a16-change-password.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| A13 | tr.3 User 3 / #23 | Yêu cầu đặt lại mật khẩu | Đăng nhập → Quên mật khẩu; AuthWorkspace RESET_PASSWORD + AF | [ứng dụng](screenshots/application/a17-reset-request.png); [trạng thái phụ](screenshots/application/a18-reset-result.png) | Anh: đối chiếu A và nghiệm thu bản cuối |
| B01 | tr.2 Admin 3 / #22 | Danh sách nhóm; lọc tên, sắp xếp tên/thời gian, chi tiết thành viên và admin | Admin → Nhóm chat; BC.showPage(0), BP/groups.fxml | [ứng dụng sau #69 và sửa viền](screenshots/application/admin-b-0.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B02 | tr.2 Admin 4 / #22 | Spam; lọc thời gian/username, sắp xếp thời gian/username, khóa tài khoản | Admin → Báo cáo spam; BC.showPage(1), BP/reports.fxml | [ứng dụng sau #69 và sửa viền](screenshots/application/admin-b-1.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B03 | tr.2 Admin 5 / #22 | Đăng ký mới; khoảng thời gian, lọc tên, sắp xếp | Admin → Đăng ký mới; BC.showPage(2), BP/registrations.fxml | [ứng dụng sau #69 và sửa viền](screenshots/application/admin-b-2.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B04 | tr.2 Admin 6 / #22 | Biểu đồ đăng ký; chọn năm, tháng 1–12, số lượng | Admin → Biểu đồ đăng ký; BC.showPage(4), BP/chart.fxml | [ứng dụng sau #69 và sửa viền](screenshots/application/admin-b-4.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B05 | tr.2 Admin 8 / #22 | Hoạt động; khoảng thời gian, số lần mở app/người/nhóm đã chat; lọc tên, số hoạt động (=,<,> số nhập), sắp xếp tên/ngày tạo | Admin → Hoạt động; BC.showPage(3), BP/activity.fxml | [ứng dụng sau #69 và sửa viền](screenshots/application/admin-b-3.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B06 | tr.2 Admin 9 / #22 | Biểu đồ hoạt động; năm, tháng 1–12, số người mở app | Admin → Biểu đồ hoạt động; BC.showPage(5), BP/chart.fxml | [ứng dụng sau #69 và sửa viền](screenshots/application/admin-b-5.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B07 | tr.3 User 6 và 8 / #24 | Bạn bè và bộ lọc online; lọc tên, trạng thái, hủy kết bạn/chặn, lối chat/tạo nhóm | Chat → rail Bạn bè → tab Bạn bè; UserWorkspace + US/social-view.fxml + SC | [shared](screenshots/shared/user-social.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B08 | tr.3 User 6b và 9 / #24 | Tìm người theo tên/username; yêu cầu kết bạn/chat/tạo nhóm; kết quả/rỗng | Chat → rail Bạn bè → tab Tìm người; US/social-view.fxml + SC | [shared](screenshots/shared/social-search.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B09 | tr.3 User 7 / #24 | Lời mời kết bạn; lọc tên, đồng ý/từ chối, rỗng | Chat → rail Bạn bè → tab Lời mời; US/social-view.fxml + SC | [shared](screenshots/shared/social-requests.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| B10 | tr.3 User 10 / #24 | Dialog báo spam từ chat; người bị báo, xác nhận/hủy, kết quả mẫu | Chat cá nhân → chi tiết hội thoại → báo spam; US/spam-report-dialog.fxml + SpamReportDialogController | [shared](screenshots/shared/social-spam.png) | Khoa: đối chiếu B và nghiệm thu bản cuối |
| C01 | tr.3 User 11a–c / #25 | Chat cá nhân, online/offline, lịch sử; hình thức gửi/nhận | Đăng nhập → Xem thử trò chuyện → chọn hội thoại cá nhân trong danh sách; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c02-chat-ca-nhan-truc-tuyen.png); [shared](screenshots/shared/c01-person.png), [shared phụ](screenshots/shared/c01-offline.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C02 | tr.3 User 11d–e / #25 | Xóa toàn bộ và chọn một/nhiều tin; xác nhận/hủy | Đăng nhập → Xem thử trò chuyện → chi tiết hội thoại → Xóa tin đã chọn / Xóa toàn bộ lịch sử; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c11-xoa-tin-da-chon.png); [shared](screenshots/shared/c02-clear.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C03 | tr.3 User 11f–g / #25 | Tìm trong một/tất cả hội thoại; kết quả/rỗng; thể hiện vị trí đoạn khớp | Đăng nhập → Xem thử trò chuyện → Tìm trong cuộc trò chuyện / Tìm trong lịch sử, hoặc ô tìm kiếm danh sách hội thoại; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c10-tim-trong-lich-su.png); [shared](screenshots/shared/c03-search.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C04 | tr.3 User 11h / #25 | AI chỉnh/gợi ý tin nhắn | Đăng nhập → Xem thử trò chuyện → nhập bản nháp → nút AI chỉnh câu (minh họa); US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c17-ai-chinh-cau-nut.png); [shared](screenshots/shared/c04-rewrite-button.png), [shared phụ](screenshots/shared/c04-rewrite-dialog.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C05 | tr.3 User 12a / #26 | Tạo nhóm; chọn ít nhất một người, tên nhóm, tùy chọn mã hóa | Đăng nhập → Xem thử trò chuyện → nút Tạo nhóm ở đầu danh sách hội thoại; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c13-tao-nhom.png); [shared](screenshots/shared/c05-create-group.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C06 | tr.3 User 12b / #26 | Đổi tên nhóm | Đăng nhập → Xem thử trò chuyện → chọn nhóm → chi tiết → Đổi tên nhóm; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c15-doi-ten-nhom.png); [shared](screenshots/shared/c06-rename-group.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C07 | tr.3 User 12c–e / #26 | Thành viên, thêm, gán admin, xóa, quyền admin minh họa | Đăng nhập → Xem thử trò chuyện → chọn nhóm → chi tiết → Quản lý thành viên; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c14-quan-ly-thanh-vien.png); [shared](screenshots/shared/c07-members.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |
| C08 | tr.3 User 12f–g / #26 | Chat nhóm và lựa chọn/nhãn mã hóa | Đăng nhập → Xem thử trò chuyện → chọn hội thoại nhóm → xem chat và nhãn mã hóa; US/main-chat.fxml + MC | [ảnh lịch sử](../screenshots/user/c01-chat-nhom-ma-hoa.png); [shared](screenshots/shared/c08-group.png) | Minh: C đã được review tại #62; nghiệm thu ma trận chung bản cuối |

## Cách mở và các điểm nối

- Chạy `scripts/run-admin.bat`: mở Người dùng; 9 mục menu gồm Người dùng, Lịch sử đăng nhập, Thống kê bạn bè, Nhóm chat, Báo cáo spam, Đăng ký mới, Hoạt động, Biểu đồ đăng ký, Biểu đồ hoạt động. Thêm/sửa/xóa/khóa/mật khẩu/bạn của một user là thao tác theo dòng, không thêm thành mục menu gallery.
- Chạy `scripts/run-user.bat`: mở đăng nhập; Đăng ký/Quên mật khẩu/Hủy quay lại đúng ngữ cảnh. Đăng nhập chỉ kiểm tra form; **Xem thử trò chuyện** mở chat mẫu rõ ràng.
- Chat → rail Bạn bè/ảnh tài khoản → social/hồ sơ; quay lại chat giữ composer. Đổi mật khẩu → Hủy về hồ sơ. Đăng xuất trên thanh trên của hồ sơ/bạn bè → đăng nhập; mở demo lại dựng phiên mới.
- Gallery riêng: `scripts/run-anh-preview.bat` cho A01–A13, trạng thái lỗi/rỗng/thành công; `scripts/preview-admin-stats.bat` cho B. Không dùng ảnh gallery để mô tả điều hướng ứng dụng.
- Dùng JDK 21 và SDK JavaFX Windows x64 đầy đủ qua JAVAFX_HOME, hoặc Maven. Bộ JAR tracked không đủ native DLL Windows. Xem [luồng ứng dụng](application-flow.md).

## Giới hạn V1 và nguồn ảnh

- **Ảnh Admin B đã chụp lại trên nhánh sửa viền:** `application/admin-b-0.png` đến `admin-b-5.png` phản ánh bố cục sau #69 và CSS mới. Ảnh thay thế được tạo bằng ApplicationFlowCheck; nhóm còn đối chiếu dialog và lựa chọn ảnh nộp sau nghiệm thu Windows. Bộ shared cũ không mặc định thay ảnh ứng dụng.
- Thêm/sửa/xóa/khóa/hồ sơ là dữ liệu phiên minh họa; đóng ứng dụng sẽ trở về fixture. Filter/thống kê không chứng minh truy vấn DB thật.
- C03 có tìm nội dung mẫu nhưng chưa định vị/cuộn đến tin; xử lý thật #36. C07 là quyền/thao tác mẫu; nghiệp vụ thật #15. C04 AI là dữ liệu mẫu #16. C08 không chứng minh mã hóa E2EE thật.
- ApplicationFlowCheck chụp các ảnh ứng dụng A và 6 trang B. Ảnh shared được tạo bởi các check/capture tương ứng trong `scripts/checks/`; ảnh của một trạng thái không thay nghiệm thu toàn bộ luồng.
- [Bằng chứng baseline](baseline-verification-2026-11-15.md) ghi các check đã chạy và giới hạn; không tự ghi cả nhóm đã xác nhận ảnh nộp.

## Cửa hoàn thành #19/#46

- [x] Giữ đủ 31 ID và trace yêu cầu, cập nhật route ứng dụng sau #64/#69.
- [x] Có link ảnh tracked; phân biệt ứng dụng, shared và gallery/lịch sử.
- [x] Ghi ranh giới V1/V2 và ngữ cảnh quay lại/đăng xuất.
- [ ] Anh/Khoa/Minh đối chiếu phần mình và xác nhận ma trận chung tại #46; đối chiếu #42–#45 theo bằng chứng đã có, không mở lại task V1 chỉ vì chưa làm backend V2.
- [ ] Nghiệm thu bản cuối trên Windows: đúng đối tượng, Tab/Enter, DPI, cửa sổ hẹp, cuộn form.
- [ ] Chọn ảnh nộp, đồng bộ báo cáo và dashboard theo commit được chốt. Chưa tự tick Done từ việc merge PR.

Trước merge mới cần ý kiến chủ repo. Chốt tag/ZIP V1 riêng trước khi tiếp tục V2.

## Cập nhật gallery phần A
Gallery được đổi sang dùng trực tiếp các view ứng dụng; xem [nguồn, trạng thái và giới hạn](anh-gallery-current.md). Nguồn A trong bảng trên vẫn áp dụng; AnhPreviewController chỉ điều phối menu tra cứu, không còn dựng bản sao bảng/form.
