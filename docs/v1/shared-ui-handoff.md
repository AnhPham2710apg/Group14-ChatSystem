# Bàn giao đồng bộ JavaFX V1 theo giao diện Minh

11/11/2026. Nhánh feature/shared-javafx-ui, nền dev 3b702c3. Triển khai từ kế hoạch local docs/ui-consistency-plan (1447365). Đây là UI/mock navigation V1, không làm nghiệp vụ DB/socket/email/LLM.

## Đã triển khai

- Shared CSS base/components/dialogs và các màu rail/selection/avatar từ Minh; di chuyển avatar/control/dialog dùng lại, bỏ import toàn bộ chat CSS trong social.
- Đồng bộ form Anh, bảng/chart/Admin và social Khoa; giữ các bộ lọc/lưới, route và handler prototype. Profile mở từ avatar và quay lại chat; bạn bè mở từ rail. Chat từ social dùng username mẫu và displayName, chưa phải contract ID server.
- Admin có một menu nối 9 route tài khoản/người dùng của Anh và 6 trang Khoa; gallery độc lập vẫn dùng để xem các trạng thái mẫu. AdminApp chuyển sang shell mới; FXML admin cũ còn được giữ để tương thích nhưng không là entrypoint.
- Dialog helper giữ nguyên ButtonType để code so sánh OK/CANCEL/send vẫn đúng; đồng bộ owner, nhãn tiếng Việt và style. AI chỉnh câu vẫn có converter riêng.
- Chuyển avatar Label thành Button; focus control có viền rõ; window sizing giới hạn theo work area. Khi chat xuống dưới 1040 logical px, details tự thu một lần; nút thông tin vẫn mở lại được. Tạo nhóm từ social chọn sẵn người đã chọn trong dialog.

## Kết quả kiểm tra

- Maven clean verify với Java 21: BUILD SUCCESS, 27 source; không có JUnit nghiệp vụ.
- AnhPreviewCheck: 574 assertions đạt ở vòng kiểm tra theme; 56 page/state, 11 route, 42 layout, label/paired fields. Bộ check cuối chạy bằng verify-shared-ui.ps1; nếu cần xem CI không được hiểu Maven build tự chạy các harness JavaFX.
- SharedUiCheck: 29 kiểm tra đạt; route A/B, giữ nguyên chat/composer qua social/profile, owner và ButtonType identity; kiểm tra tạo nhóm có lựa chọn mẫu. Có kiểm tra tự thu panel khi chat hẹp và mở lại bằng nút thông tin.
- AdminStatsReviewCheck kiểm tra 3 trang ở 900×620 và dialog theo nhóm; RewriteReview/KhoaReview tạm đã kiểm tra nút AI, Hủy/Dùng, search/online/offline và các FXML.
- Đã quan sát cửa sổ User native ở work area máy hiện tại: rail/avatar/chat/composer hiển thị, panel dài cuộn. Chưa xác nhận được toàn bộ thao tác Tab/Esc native hoặc 100/125/150% DPI; không dùng snapshot phóng to thay kiểm tra DPI. Cần Minh/Khoa chạy trực tiếp khi review.

## Ảnh để đối chiếu

Ảnh này là JavaFX snapshot tự động. Các kích thước là logical scene size, không lấy ảnh 1680×1050 cũ làm chuẩn kích thước CSS.

| Phần | Ảnh / nguồn |
|---|---|
| A01–A13 | Bộ 22 ảnh docs/v1/screenshots/anh/ đã render lại |
| Dialog và 3 trang Admin Khoa | docs/v1/screenshots/khoa-admin/ đã render lại |
| Admin shell A | shared/admin-0.png đến admin-8.png |
| Admin shell B | shared/admin-9.png nhóm; 10 spam; 11 đăng ký; 12 hoạt động; 13 biểu đồ đăng ký; 14 biểu đồ hoạt động |
| Admin nhỏ | shared/admin-compact.png |
| User shell | shared/user-chat.png, user-social.png, user-profile.png |
| Social | shared/social-requests.png, social-search.png, social-spam.png, social-create-group.png |
| C01–C08 theme mới | shared/c01-person.png, c01-offline.png, c02-clear.png, c03-search.png, c04-rewrite-button.png, c04-rewrite-dialog.png, c05-create-group.png, c06-rename-group.png, c07-members.png, c08-group.png |

Các ảnh docs/screenshots/user/c01–c18 cũ giữ nguyên làm baseline của Minh. Khi merge thay đổi này, báo cáo #27 cần dùng ảnh shared tương ứng cho diện mạo cuối, không mô tả ảnh baseline là source sau đồng bộ.

## Các mục cần review trước merge

- Minh: nhận diện chat, dialog, AI sửa câu, composer/Tab và việc giữ bản nháp khi chuyển trang.
- Khoa: 6 trang Admin, social/filter/popup, danh sách thành viên và create-group preselection; bảng có cuộn ngang là chủ đích để giữ nhãn.
- Anh: form/profile và menu Admin A; các size tối thiểu và scroll; không mất nhóm mật khẩu/xác nhận/DOB/gender.
- Native bàn phím và DPI trên các máy thành viên; xác nhận cách ghép shell tại #19/#45. Không tự đóng các task nghiệm thu hoặc merge thay review khác tác giả.
- Login/register/reset vẫn có trong gallery A; UserApp khởi động preview chat như dev trước đó. Luồng auth thật/session ID và dữ liệu profile thật thuộc V2. Không coi callback preview là xác thực thành công.


## Sửa theo review Minh tại #60 — 12/11/2026

- Social dùng tên hiển thị thống nhất với danh sách chat mẫu: mở lại một người chọn hội thoại đã có, không thêm hậu tố username vào tên/avatar. Preselection tạo nhóm dùng cùng tên hiển thị. Đây là fixture V1; định danh hội thoại bằng ID thật thuộc V2, không dùng tên làm khóa dữ liệu production.
- Bỏ tài khoản đang đăng nhập Minh khỏi fixture bạn bè; thay bằng Khoa, giữ đủ trạng thái online/offline để review.
- Quyết định compact dựa trên chiều rộng Scene thay vì chiều rộng root bị ảnh hưởng bởi bố cục nội dung. Ghi trạng thái compact trước khi ẩn panel để tránh callback lồng nhau; đổi kích thước trong cùng chế độ compact không ghi đè lựa chọn mở lại của người dùng.
- `SharedUiCheck` đạt 38 kiểm tra, trong đó có Stage resize qua nhiều pulse thực: tự thu gọn, mở lại, giữ mở khi resize trong vùng hẹp và panel nằm trong Scene. Bộ `verify-shared-ui.ps1` hoàn tất, gồm 574 assertion phần A và kiểm tra Admin; Maven offline clean verify thành công 27 source. Ảnh social cập nhật theo fixture.
- Cần Minh re-review native DPI 125%/150% trên máy của Minh; kết quả tự động ở đây không thay thế xác nhận đó. Không merge khi review Changes Requested chưa được giải quyết bởi reviewer.
