# Ma trận màn hình V1 — Nhóm 14

Cập nhật 14/11/2026 cho #19/#46. **Bản tổng hợp để review, chưa phải ma trận được cả ba xác nhận.**

## Mốc source và phạm vi

- `dev` tại `3b702c3`: đã merge #37–#41/#54/#55/#57. UI #21–26 đều Done trên Project #2; không mở lại nghiệm thu V1 của #25/#26.
- #59 tại `b662e1b`: đồng bộ dữ kiện C04 và phần Anh, đã được Minh approve nhưng chưa merge dev. PR tài liệu này được xếp trên nhánh #59 để tránh hai bản sửa chồng nhau.
- #60 tại `7e1f94b`: đồng bộ theme/shell, 22 ảnh A, 5 ảnh Admin B và 33 ảnh shared; Minh approve sau native DPI 125%/150%. **Chưa merge**. Ảnh shared dưới đây dùng URL nhánh đó để không tạo link relative hỏng trên dev hiện tại; sau merge phải cố định ảnh theo commit release.
- Mã yêu cầu giữ từ đối chiếu Final Project.pdf tr.2 Admin 1–9 và tr.3 User 1–12. Các nhóm màn hình có thể dùng lại một form/controller; số ID không phải số file FXML.
- `AP` = `src/main/resources/com/group14/preview/anh/`; `BP` = `src/main/resources/com/group14/preview/khoa/`; `US` = `src/main/resources/com/group14/user/views/`. `MC` = MainChatController; controller A = AnhPreviewController/AccountFormController; B Admin = AdminPreviewController, B social = SocialPreviewController/SpamReportDialogController.
- Các source/ảnh dưới đây là dữ kiện kiểm kê, không thay chữ ký xác nhận cá nhân, xử lý server, DB, email hoặc AI thật. V1 giao diện; nghiệp vụ thật tiếp tục theo V2.

## Inventory theo source thực tế

| ID | Đề / task | Màn hình | Source và route thực tế | Ảnh / bằng chứng | Xác nhận còn cần |
|---|---|---|---|---|---|
| A01 | tr.2 Admin 1a / #21 | Danh sách user | AP/preview.fxml + AnhPreviewController; A01 | [ảnh](screenshots/anh/a01-users.png) | Anh xác nhận inventory #42; review chéo #46 |
| A02 | tr.2 Admin 1b / #21 | Thêm/sửa user, dùng chung form | AP/preview.fxml + AnhPreviewController; A02; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a02-create-user.png) | Anh xác nhận inventory #42; review chéo #46 |
| A03 | tr.2 Admin 1b / #21 | Xác nhận xóa user | AP/preview.fxml + AnhPreviewController; A03 | [ảnh](screenshots/anh/a04-delete-user.png) | Anh xác nhận inventory #42; review chéo #46 |
| A04 | tr.2 Admin 1c / #21 | Khóa/mở user | AP/preview.fxml + AnhPreviewController; A04 | [ảnh](screenshots/anh/a05-lock-user.png) | Anh xác nhận inventory #42; review chéo #46 |
| A05 | tr.2 Admin 1d / #21 | Admin cập nhật mật khẩu user | AP/preview.fxml + AnhPreviewController; A05; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a07-admin-password.png) | Anh xác nhận inventory #42; review chéo #46 |
| A06 | tr.2 Admin 1e và 2 / #21 | Lịch sử đăng nhập | AP/preview.fxml + AnhPreviewController; A06 | [ảnh](screenshots/anh/a08-login-history.png) | Anh xác nhận inventory #42; review chéo #46 |
| A07 | tr.2 Admin 1f / #21 | Danh sách bạn của user | AP/preview.fxml + AnhPreviewController; A07 | [ảnh](screenshots/anh/a10-user-friends.png) | Anh xác nhận inventory #42; review chéo #46 |
| A08 | tr.2 Admin 7a–c / #21 | Thống kê bạn/bạn của bạn | AP/preview.fxml + AnhPreviewController; A08 | [ảnh](screenshots/anh/a11-friend-statistics.png) | Anh xác nhận inventory #42; review chéo #46 |
| A09 | tr.3 User 5 / #23 | Đăng nhập | AP/preview.fxml + AnhPreviewController; A09; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a12-login.png) | Anh xác nhận inventory #42; review chéo #46 |
| A10 | tr.3 User 1 / #23 | Đăng ký | AP/preview.fxml + AnhPreviewController; A10; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a14-register.png) | Anh xác nhận inventory #42; review chéo #46 |
| A11 | tr.3 User 2 / #23 | Hồ sơ/cập nhật | AP/preview.fxml + AnhPreviewController; A11; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a15-profile.png) | Anh xác nhận inventory #42; review chéo #46 |
| A12 | tr.3 User 4 / #23 | User đổi mật khẩu | AP/preview.fxml + AnhPreviewController; A12; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a16-change-password.png) | Anh xác nhận inventory #42; review chéo #46 |
| A13 | tr.3 User 3 / #23 | Yêu cầu đặt lại mật khẩu | AP/preview.fxml + AnhPreviewController; A13; AP/account-form.fxml + AccountFormController | [ảnh](screenshots/anh/a17-reset-request.png) | Anh xác nhận inventory #42; review chéo #46 |
| B01 | tr.2 Admin 3 / #22 | Danh sách nhóm; lọc tên, sắp xếp tên/thời gian, chi tiết thành viên và admin | BP/groups.fxml + AdminPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/admin-9.png); [baseline](screenshots/khoa-admin/b01-members.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B02 | tr.2 Admin 4 / #22 | Spam; lọc thời gian/username, sắp xếp thời gian/username, khóa tài khoản | BP/reports.fxml + AdminPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/admin-10.png); [baseline](screenshots/khoa-admin/b02-spam-900x620.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B03 | tr.2 Admin 5 / #22 | Đăng ký mới; khoảng thời gian, lọc tên, sắp xếp | BP/registrations.fxml + AdminPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/admin-11.png); [baseline](screenshots/khoa-admin/b03-registrations-900x620.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B04 | tr.2 Admin 6 / #22 | Biểu đồ đăng ký; chọn năm, tháng 1–12, số lượng | BP/chart.fxml + AdminPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/admin-13.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B05 | tr.2 Admin 8 / #22 | Hoạt động; khoảng thời gian, số lần mở app/người/nhóm đã chat; lọc tên, số hoạt động (=,<,> số nhập), sắp xếp tên/ngày tạo | BP/activity.fxml + AdminPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/admin-12.png); [baseline](screenshots/khoa-admin/b05-activity-900x620.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B06 | tr.2 Admin 9 / #22 | Biểu đồ hoạt động; năm, tháng 1–12, số người mở app | BP/chart.fxml + AdminPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/admin-14.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B07 | tr.3 User 6 và 8 / #24 | Bạn bè và bộ lọc online; lọc tên, trạng thái, hủy kết bạn/chặn, lối chat/tạo nhóm | US/social-view.fxml + SocialPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/user-social.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B08 | tr.3 User 6b và 9 / #24 | Tìm người theo tên/username; yêu cầu kết bạn/chat/tạo nhóm; kết quả/rỗng | US/social-view.fxml + SocialPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/social-search.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B09 | tr.3 User 7 / #24 | Lời mời kết bạn; lọc tên, đồng ý/từ chối, rỗng | US/social-view.fxml + SocialPreviewController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/social-requests.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| B10 | tr.3 User 10 / #24 | Dialog báo spam từ chat; người bị báo, xác nhận/hủy, kết quả mẫu | US/spam-report-dialog.fxml + SpamReportDialogController | [theme mới #60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/feature/shared-javafx-ui/docs/v1/screenshots/shared/social-spam.png) | Khoa xác nhận nội dung/ảnh/route #43 và #60 |
| C01 | tr.3 User 11a–c / #25 | Chat cá nhân, online/offline, lịch sử; hình thức gửi/nhận | US/main-chat.fxml + MC | [baseline](../screenshots/user/c02-chat-ca-nhan-truc-tuyen.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C02 | tr.3 User 11d–e / #25 | Xóa toàn bộ và chọn một/nhiều tin; xác nhận/hủy | US/main-chat.fxml + MC | [baseline](../screenshots/user/c11-xoa-tin-da-chon.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C03 | tr.3 User 11f–g / #25 | Tìm trong một/tất cả hội thoại; kết quả/rỗng; thể hiện vị trí đoạn khớp | US/main-chat.fxml + MC | [baseline](../screenshots/user/c10-tim-trong-lich-su.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C04 | tr.3 User 11h / #25 | AI chỉnh/gợi ý tin nhắn | US/main-chat.fxml + MC: updateSuggestion(), handleRewriteMessage() (nút/dialog #57) | [baseline](../screenshots/user/c17-ai-chinh-cau-nut.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C05 | tr.3 User 12a / #26 | Tạo nhóm; chọn ít nhất một người, tên nhóm, tùy chọn mã hóa | US/main-chat.fxml + MC | [baseline](../screenshots/user/c13-tao-nhom.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C06 | tr.3 User 12b / #26 | Đổi tên nhóm | US/main-chat.fxml + MC | [baseline](../screenshots/user/c15-doi-ten-nhom.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C07 | tr.3 User 12c–e / #26 | Thành viên, thêm, gán admin, xóa, quyền admin minh họa | US/main-chat.fxml + MC | [baseline](../screenshots/user/c14-quan-ly-thanh-vien.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |
| C08 | tr.3 User 12f–g / #26 | Chat nhóm và lựa chọn/nhãn mã hóa | US/main-chat.fxml + MC | [baseline](../screenshots/user/c01-chat-nhom-ma-hoa.png) | Minh đã xác nhận inventory #44, approve #60; chờ xác nhận ma trận chung #46 |

## Cách mở và giới hạn

- Phần A: `scripts/run-anh-preview.bat`, chọn mã A01–A13; A02 có thêm/sửa tách trang, tổng 14 trang. Form có lỗi/thành công/rỗng và ảnh phụ trong screenshots/anh. Dùng JDK 21 và SDK Windows JavaFX 21.0.2 đầy đủ qua JAVAFX_HOME; Maven profile anh-preview là đường thay thế. JAR SDK tracked không có đủ native DLL Windows.
- Admin B: `scripts/preview-admin-stats.bat`; sau #60, `scripts/run-admin.bat` có shell chung A/B. Các biểu đồ đăng ký/hoạt động dùng chung chart.fxml, khác ngữ cảnh dữ liệu.
- C/social: `scripts/run-user.bat`; sau #60, rail Bạn bè/ảnh tài khoản mở social/profile, Tin nhắn quay lại chat giữ composer. Spam từ chi tiết hội thoại cá nhân; tạo nhóm có người chọn sẵn. Đây là callback preview, không xác thực/session thật.
- C03 tìm nội dung mẫu nhưng chưa định vị/cuộn đến tin; xử lý thật #36. C07 có danh sách/nút quản trị mẫu; quyền/thao tác thật #15. C04 AI là dữ liệu mẫu #16. Không coi c07 baseline là minh chứng AI chỉnh câu; dùng c17/c18 hoặc ảnh shared tương ứng.
- B04/B06–B10 đã có ảnh shared ở #60; khung báo cáo #56 còn ghi “chưa có ảnh” cần thay sau khi chốt #60. Ảnh tự động không thay nghiệm thu của Khoa.

## Cửa hoàn thành #19/#46

- [x] Có 31 ID A/B/C, giữ trace Admin 1–9 và User 1–12, ghi source thực thay tên file dự kiến cũ.
- [x] Phân biệt source đã ở dev với shared UI chờ merge; giữ ranh giới V1/V2.
- [ ] Anh xác nhận #42; Khoa xác nhận #43; chốt điểm nối/ownership tại #45.
- [ ] Cả ba review ma trận này; ghi nguồn và commit được xác nhận tại #46.
- [ ] Đồng bộ ảnh/báo cáo theo commit UI cuối và cập nhật dashboard theo bằng chứng.

Merge phải được chủ repo đồng ý trước (yêu cầu 14/11); approve CI/review không tự thay quyền merge. Chốt tag/ZIP V1 riêng trước nghiệp vụ V2.
