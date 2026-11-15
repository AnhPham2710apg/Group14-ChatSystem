# Căn tiêu đề bảng và làm rõ khung điều khiển

Thay đổi trên nhánh `fix/v1-control-outlines`, tiếp nối tài liệu baseline dev `53affb1`. Đây là thay đổi local sau baseline, chưa merge dev/main.

- Tiêu đề mọi TableView dùng CSS chung căn trái, padding 12px; theo yêu cầu cuối, bỏ đường phân cách dọc giữa các tiêu đề, chỉ giữ đường ngang dưới header. Áp dụng cả Admin A/B và bảng trong dialog.
- Bổ sung đường kẻ ngang 1px dưới mỗi hàng có dữ liệu; dùng màu border-default chung, không kẻ ở các hàng trống. Giảm padding dưới 1px tương ứng để giữ chiều cao/nội dung hàng ổn định. Cập nhật ảnh ứng dụng, gallery và dialog bảng; chạy lại ApplicationFlowCheck PASS 42 và AdminStatsReviewCheck PASS, xem trực tiếp ảnh Lịch sử đăng nhập.
- Thêm token `-border-control` dùng cho ô nhập, mật khẩu, ComboBox, DatePicker, TextArea, ô tìm chat và nút phụ. Nền điều khiển sáng, viền giữ nguyên độ dày khi focus để tránh xô bố cục.
- DatePicker chỉ có một khung ngoài; editor không vẽ thêm khung con. Ô soạn chat có khung ở composer-box thay vì bao riêng text field.
- Nút chính/nguy hiểm giữ màu chức năng; nút biểu tượng, rail và liên kết giữ thiết kế gọn. Nút nguy hiểm trong panel chi tiết có viền đỏ. Dialog được đồng bộ viền, vẫn có focus bàn phím.
- Đồng bộ Admin theo User: bỏ nền/khung ScrollPane mặc định Modena, dùng canvas surface-app ở trang Admin, bảng nền trắng với đường ngang thay nền xen kẽ, rail Admin cũ chuyển về cùng rail-background teal. Không đổi token màu hoặc làm nhạt các viền điều khiển đã được yêu cầu.
- Theo mẫu người dùng cung cấp: chuẩn hóa ô tìm kiếm bo tròn và thanh chọn chế độ trong CSS chung. Chat và Bạn bè/Lời mời/Tìm người dùng cùng nền nhạt, mục chọn nền trắng chữ teal, bóng nhẹ và focus riêng; bỏ viền từng nút tab khi không focus. Ô tìm social có biểu tượng không chặn chuột; ô tìm Admin A/B dùng cùng khung bo tròn. Không áp dụng hình capsule cho trường tài khoản, ngày/số hoặc mọi nút thao tác. Form và bảng vẫn giữ các yêu cầu trước.
- Yêu cầu màu viền cuối: border-control tham chiếu brand-primary (#176b67), áp dụng cho input, tìm kiếm, composer và nút phụ nền trắng ở Admin/User/dialog. Tab đang chọn nền trắng cũng dùng viền primary; tab chưa chọn vẫn nền trong. Input focus có quầng teal nhạt để phân biệt với viền thường; nút giữ viền focus accent. Viền bảng/panel vẫn dùng border-default, thao tác nguy hiểm giữ màu đỏ.
- Cập nhật màu bảng theo yêu cầu tiếp theo: khung ngoài và header dùng primary solid, nhãn header trắng; hàng dữ liệu trắng, hàng chọn teal nhạt, giữ đường ngang và không có đường dọc. Panel vẫn giữ viền trung tính. Ghi đè nền gradient mặc định của skin JavaFX ở cột biểu đồ, thanh cuộn và phần header lịch bằng một màu đặc; các trạng thái hover/focus vẫn riêng biệt.
- Chụp lại ảnh tracked qua runner JavaFX; ảnh là dữ liệu mẫu, không phải kết quả nghiệm thu native của nhóm.

Kiểm chứng: runner `verify-shared-ui.ps1` trên JDK 21 / JavaFX 21.0.2 PASS: 574 assertions gallery, 32 shared, 19 composer, AdminStatsReviewCheck, 7 spam, 42 application flow và 16 account. Sau chỉnh viền nút nguy hiểm trong panel chat, chạy lại ChatThemeCapture và SharedUiCheck để đối chiếu phần bị ảnh hưởng. Log runner local: `../temp/v1-control-outlines-check.log` tính từ repo.

Đã mở ảnh render Người dùng, Nhóm chat, Bạn bè và Chat cá nhân để kiểm tra trực quan. Cần người dùng tiếp tục xem trên Windows/DPI thực tế và xác nhận độ rõ của viền, focus, bảng hẹp và dialog. Chưa tick Done nghiệm thu hoặc tự merge.
