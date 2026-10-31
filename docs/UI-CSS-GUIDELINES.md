# Quy ước CSS JavaFX

## Nguồn chung

`src/main/resources/com/group14/common/styles/tokens.css` là nguồn token màu chung. JavaFX CSS có looked-up colors, không có CSS custom properties của trình duyệt; vì vậy chỉ đặt màu dùng lại trong `.root` dưới dạng `-token-name`, rồi dùng `-fx-property: -token-name`.

Palette hiện tại: ink `#142B3B`, primary `#176B67`, accent `#D77A3E`, app surface `#F3F6F5`, panel `#FFFFFF`, text `#1D2B32`, secondary text `#5C6C72`, border `#D5DFDC`, và success/warning/danger/info. Khi đổi token, kiểm tra cả hai phân hệ và contrast chữ/nền.

## Vị trí và import

- Token chung: `com/group14/common/styles/tokens.css`.
- Style riêng Admin: `com/group14/admin/styles/admin-style.css`.
- Style riêng User: `com/group14/user/styles/user-style.css`.
- Từ hai stylesheet riêng, import token bằng `@import "../../common/styles/tokens.css";`.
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
