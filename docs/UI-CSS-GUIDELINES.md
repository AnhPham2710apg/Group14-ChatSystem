# Quy ước CSS JavaFX

## Nguồn chung

`src/main/resources/com/group14/common/styles/tokens.css` là nguồn token màu chung. JavaFX CSS có looked-up colors, không có CSS custom properties của trình duyệt; vì vậy chỉ đặt màu dùng lại trong `.root` dưới dạng `-token-name`, rồi dùng `-fx-property: -token-name`.

Palette hiện tại: ink `#142B3B`, primary `#176B67`, accent `#D77A3E`, app surface `#F3F6F5`, panel `#FFFFFF`, text `#1D2B32`, secondary text `#5C6C72`, border `#D5DFDC`, và success/warning/danger/info. Khi đổi token, kiểm tra cả hai phân hệ và contrast chữ/nền.

## Vị trí và import

- Token chung: `com/group14/common/styles/tokens.css`.
- Style riêng Admin: `com/group14/admin/styles/admin-style.css`.
- Style riêng User: `com/group14/user/styles/user-style.css`.
- Từ stylesheet của các scene, import `@import "../../common/styles/components.css";`; components nạp base/token/dialog dùng chung.
- FXML tham chiếu stylesheet bằng đường dẫn tương đối với chính file FXML, ví dụ `@../styles/admin-style.css`.

## Quy ước viết

- Token màu đặt tên theo vai trò (`-brand-primary`, `-surface-panel`, `-text-secondary`, `-state-danger`), không đặt theo màn hình hoặc giá trị màu.
- Selector dùng `styleClass` rõ nghĩa như `.sidebar`, `.chat-header`, `.bubble-sent`; tránh selector quá rộng hoặc phụ thuộc cấu trúc node sâu.
- Màu, trạng thái hover/focus/disabled, khoảng đệm và bo góc phải nhất quán. Giữ kích thước chữ/khoảng cách ở các giá trị cụ thể trong stylesheet thành phần; JavaFX CSS lookup không phải biến đa kiểu.
- Không để controller đặt màu inline nếu đó là quy tắc dùng chung; thêm class CSS hoặc token thay thế.
- Không tạo token riêng nếu chỉ dùng một lần. Thay token chung cần kiểm tra Admin và User.

## Trạng thái giao diện

Nút hành động chính dùng class `primary`. Trạng thái dữ liệu nên dùng class có ngữ nghĩa (`status-online`, `status-offline`, `status-warning`, `status-error`) và luôn có chữ/biểu tượng bên cạnh màu để không dựa riêng vào màu sắc. Focus phải nhìn thấy được; kiểm tra chữ trên nền đạt độ tương phản dễ đọc.

## Khi thêm màn hình

1. Chọn palette và component hiện có trước.
2. Đặt FXML/CSS theo phân hệ, dùng relative resource path.
3. Dùng `styleClass` để tái sử dụng style; thêm lookup color vào token chung khi ít nhất hai màn hình cần cùng vai trò màu.
4. Mở màn hình để kiểm tra FXML load CSS, font, trạng thái và kích thước thực tế.

## Theme và shell dùng chung — 11/11/2026

- Import `common/styles/components.css` tại stylesheet của scene; file này nạp base/token và dialog. Social không import toàn bộ CSS chat.
- `tokens.css` chỉ giữ màu ngữ nghĩa, bao gồm rail/selection/avatar teal của Minh; font và default ở base.css, control/avatar/table/chart ở components.css, app-dialog ở dialogs.css. Không dùng lookup color làm biến font hoặc kích thước.
- User dùng `.user-conversation-sidebar`, Admin dùng `.admin-sidebar` hoặc `.admin-shell-rail`; không thêm rule `.sidebar` chung.
- Control: `.button.primary`, `.button.danger`, `.button.danger-button`; hành động phụ nền trung tính; focus có viền accent rõ. Nút `.detail-button.danger` trong panel chat là biến thể chữ đỏ/nền trong, không áp nền đỏ đặc.
- Nút avatar dùng `.button.avatar` với padding 0 để không che chữ; không áp padding nút thường vào avatar/icon nhỏ.
- Dialog: gọi `AppDialogs.prepare(dialog, owner)` sau khi thêm ButtonType, trước showAndWait. Helper đổi chữ trên Button, giữ nguyên identity/ButtonData và result converter. Khi cần style riêng như rewrite-dialog, scene/controller vẫn chịu trách nhiệm gắn class đó.
- `AdminApp` nạp `AdminWorkspace` (15 route A/B, một menu); FXML admin-dashboard cũ giữ để tương thích source, không là entrypoint hiện tại. `UserApp` nạp UserWorkspace, dùng lại cây chat/social để giữ bản nháp và mock state khi quay lại. Avatar tài khoản là Button hỗ trợ bàn phím.
- Profile/account vẫn dùng form A với dữ liệu mẫu; đây chưa phải session xác thực. Account loader được công khai để dùng lại; không công khai cấu hình controller hoặc sửa model DB.
- `WindowSizing.fit` giới hạn cửa sổ theo visual bounds; giữ size desktop khi màn hình đủ chỗ, giảm minimum nếu màn hình nhỏ hơn để không vượt work area. Các bảng lớn có scrollbar riêng; form dài cuộn dọc.
- Kiểm chứng/recreate ảnh: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-shared-ui.ps1 -JavaFxSdk <SDK21.0.2>`. Script compile và chạy check rồi tái tạo ảnh, có sửa file ảnh đang track. Không phải test backend hoặc kiểm tra native DPI tự động.
- Ảnh giao diện hiện tại bổ sung tại docs/v1/screenshots/shared/; xem docs/v1/shared-ui-handoff.md trước dùng ảnh cũ của Minh trong báo cáo.

## Tinh chỉnh control theo phản hồi 08/12/2026

Lượt rà bổ sung cùng ngày: nút phụ dùng nền trắng `-surface-panel`, hover `-surface-app`; giữ primary teal và danger outline đỏ. Admin dùng chung viewport dọc, bảng tối thiểu 180px và cuộn ngang riêng; các trang dùng padding 24px. Nhãn enum được dịch ở lớp trình bày, không đổi payload. [Báo cáo rà bổ sung](v2/ui-consistency-followup-2026-12-08.md).

Yêu cầu mới của người dùng bổ sung phân biệt control: secondary button nền nhạt/viền teal, primary teal đặc, danger outline đỏ; input trắng/viền trung tính; dropdown có vùng mũi tên riêng. Giữ token/shell V1, focus/disabled rõ. Đây là lựa chọn thiết kế nhóm theo phản hồi mới, không phải điều khoản của Thầy. Bảng live dùng TableSizing để giữ cột đọc được và tự cuộn ngang; AI chỉ mở panel khi bấm icon, vẫn yêu cầu consent trước generate. Chi tiết rules và kiểm: [UI usability](v2/ui-usability-2026-12-08.md).
