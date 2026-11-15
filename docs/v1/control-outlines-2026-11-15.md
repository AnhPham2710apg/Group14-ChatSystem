# Hoàn thiện UI V1 theo nghiệm thu của Anh

Nhánh `fix/v1-ui-final-polish`, nền dev `53affb1`. Anh đã trực tiếp thử UI và xác nhận ổn trong hội thoại; Khoa/Minh cần review phần liên quan trên PR này. Chưa merge dev/main.

## Thiết kế cuối

- Admin/User dùng canvas xám xanh nhạt, panel trắng và viền input/nút phụ primary #176b67.
- Bảng góc vuông, header primary solid/chữ trắng/căn trái; hàng trắng, đường ngang mảnh, không có đường dọc. Padding ngang 16px; độ rộng cột tính thêm khoảng đệm, cuộn ngang khi thiếu chỗ.
- Tìm kiếm bo tròn, segmented dùng nền nhạt và mục chọn trắng. Chỉ nút Chat/Tạo nhóm/Khác trong danh sách bạn bè đổi nền trắng; các phần khác giữ màu chức năng.
- Avatar hover teal đậm; dropdown có inset 4px và mục bo góc để nền chọn không tràn khung.
- Lịch có nền liền, ngày trong tháng teal/ngoài tháng xám; nhấn ngày hiện tại và ngày chọn; bốn nút tháng/năm 28x28.
- User mở ở 94% chiều cao vùng làm việc, chiều rộng như trước; Admin giữ giới hạn cũ. Không coi kích thước ảnh snapshot của check là kích thước mở native.

## Kiểm chứng

- Runner đầy đủ tại fd3b85f PASS: 574 gallery, 32 shared, 19 composer, AdminStatsReviewCheck, 7 spam, 42 application flow, 16 account. Log local: temp/v1-step12-latest-check.log trong workspace cha.
- Sau thay đổi cuối về chiều cao User/WindowSizing tại 8459a08: compile 29 source và ApplicationFlowCheck PASS 42. Kích thước 4 nút lịch đã kiểm tra runtime 28x28 bằng helper local.
- Ma trận 31 ID, không có link ảnh thiếu ở lần kiểm tra. Ảnh tracked mô tả các trạng thái UI; không có ảnh calendar popup hoặc bằng chứng đầy đủ mọi mức DPI. Một số ảnh giữ kích thước scene của check, không phải ảnh cửa sổ mở 94%.
- DDL/seed không thay đổi; tài liệu chốt DB tách sang [PR #71](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/71).

<details>
<summary>Lịch sử các vòng chỉnh UI — thiết kế cuối ở trên thay các mô tả cũ</summary>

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
- Tăng khoảng đệm ngang: input/mật khẩu/editor lịch, giá trị ComboBox và dòng dropdown 16px; tìm kiếm 18px (40px bên có kính lúp); menu Admin và chữ trong bảng 16px. Dialog/list/context menu dùng cùng khoảng đệm; dòng focus trừ phần viền để chữ không nhảy. Không tăng chiều cao hàng bảng; giữ các điểm nối và hành vi bàn phím.
- Tăng khoảng dự phòng độ rộng cột theo padding mới. B dùng cơ chế chuyển sang cuộn ngang đã có; A đo tiêu đề và chuyển sang cuộn ngang khi tổng độ rộng tối thiểu không vừa, thay vì ép cột làm cắt nhãn. AdminStatsReviewCheck từng phát hiện tiêu đề spam bị cắt sau tăng padding; đã sửa độ rộng tương ứng, không bỏ kiểm tra lỗi.
- Avatar trên rail dùng nền teal primary khi hover, giữ chữ trắng dễ đọc thay vì nền sáng gần trắng.
- Chụp lại ảnh tracked qua runner JavaFX; ảnh là dữ liệu mẫu, không phải kết quả nghiệm thu native của nhóm.

Kiểm chứng: runner `verify-shared-ui.ps1` trên JDK 21 / JavaFX 21.0.2 PASS: 574 assertions gallery, 32 shared, 19 composer, AdminStatsReviewCheck, 7 spam, 42 application flow và 16 account. Sau chỉnh viền nút nguy hiểm trong panel chat, chạy lại ChatThemeCapture và SharedUiCheck để đối chiếu phần bị ảnh hưởng. Log runner local: `../temp/v1-control-outlines-check.log` tính từ repo.

Đã mở ảnh render Người dùng, Nhóm chat, Bạn bè và Chat cá nhân để kiểm tra trực quan. Cần người dùng tiếp tục xem trên Windows/DPI thực tế và xác nhận độ rõ của viền, focus, bảng hẹp và dialog. Chưa tick Done nghiệm thu hoặc tự merge.

</details>
