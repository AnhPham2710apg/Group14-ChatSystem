# Luồng ứng dụng V1

Bản polish local: xem [thiết kế cuối và kiểm chứng](control-outlines-2026-11-15.md). Anh đã test và xác nhận UI ổn; cửa sổ User hiện mở ở 94% chiều cao vùng làm việc, Admin giữ giới hạn cũ. Khoa/Minh review bản này trước merge.


Bản dev `53affb1` sau khi merge #64/#69 tổ chức lại điều hướng để trình diễn như một ứng dụng desktop. Gallery A01–A13 vẫn giữ nguyên cho kiểm tra thiết kế; các cửa sổ Admin/User không dùng gallery làm menu.

## Chạy và kiểm tra thủ công

Dùng JDK 21 và JavaFX SDK Windows x64 đầy đủ (có thư mục `bin` chứa native DLL), hoặc cấu hình Maven của dự án.

```powershell
$env:JAVAFX_HOME = 'C:\duong-dan\javafx-sdk-21.0.2'
.\scripts\run-admin.bat
.\scripts\run-user.bat
```

1. Admin mở **Người dùng**. Chọn từng dòng rồi thử Sửa, Xóa, Khóa/mở, Đặt mật khẩu, Lịch sử đăng nhập và Danh sách bạn. Đối tượng trên trang phải đúng dòng đã chọn; Hủy/Quay lại phải về danh sách.
2. Thử thêm tài khoản với mật khẩu xác nhận sai, email sai, ngày sinh không hợp lệ; sau đó nhập hợp lệ. Danh sách trong phiên phải cập nhật. Thử trùng username/email.
3. Kiểm tra tìm kiếm, lọc trạng thái, sắp xếp và bảng không có kết quả. Mở các trang thống kê/biểu đồ của miền B qua menu chức năng.
4. User mở trang đăng nhập riêng. Thử Đăng ký, Quên mật khẩu và Hủy/Về đăng nhập. **Đăng nhập** chỉ kiểm tra form và báo giới hạn V1; **Xem thử trò chuyện** mở chat mẫu rõ ràng.
5. Trong chat, nhập bản nháp, mở avatar → hồ sơ → đổi mật khẩu → Hủy → quay lại chat. Bản nháp phải còn. Lưu hồ sơ rồi mở lại để kiểm tra thông tin trong phiên. Tại hồ sơ/bạn bè, chọn Đăng xuất trên thanh trên để về đăng nhập; mở lại chat mẫu phải là phiên mới, không còn bản nháp hoặc hồ sơ đã sửa của phiên cũ.
6. Thu/phóng cửa sổ ở độ phân giải và DPI đang dùng. Kiểm tra cuộn tới cuối form đăng ký, vị trí nhãn/lỗi, Tab/Shift+Tab, Enter, lịch chọn ngày và danh sách giới tính bằng chuột/bàn phím.

## Phạm vi dữ liệu

- Thêm/sửa/xóa/khóa và hồ sơ chỉ thay đổi dữ liệu trong bộ nhớ của cửa sổ; đóng rồi mở lại sẽ trở về dữ liệu mẫu.
- Chưa xác thực, chưa ghi PostgreSQL, chưa gửi email và chưa đổi mật khẩu thật. Thông báo trên UI thể hiện giới hạn này.
- Lịch sử, quan hệ bạn và số thống kê là fixture để kiểm tra trình bày, không phải kết quả truy vấn/thuật toán backend.
- Composer #63 và các sửa đổi tiếp theo đã nằm trong baseline `53affb1`; runner giữ cả ComposerInputCheck và ApplicationFlowCheck. Xem [ma trận 31 màn hình](screen-matrix.md).

## Kiểm tra tự động

```powershell
.\scripts\verify-shared-ui.ps1 -JavaFxSdk $env:JAVAFX_HOME
mvn clean verify
```

Kết quả chạy lại script JavaFX ngày 15/11/2026 trên dev `53affb1`: PASS 574 assertion gallery, 32 SharedUiCheck, 19 ComposerInputCheck, AdminStatsReviewCheck, 7 SpamReasonCheck, 42 ApplicationFlowCheck và 16 AdminAccountReviewCheck. Đây không phải kết quả chạy lại Maven; Maven build và kiểm tra JavaFX là hai lệnh riêng. Maven hiện chưa có JUnit test; các kiểm tra JavaFX chạy riêng qua script trên. Không thay thế kiểm tra bàn phím native, DPI, backend hoặc email.

Ảnh `screenshots/application/` được chụp trực tiếp từ JavaFX bằng ApplicationFlowCheck, không chỉnh sửa bitmap. Màn hình đăng ký dài có thanh cuộn. Ảnh gallery cũ trong `screenshots/anh/` tiếp tục phục vụ thử trạng thái thiết kế.

## Phản hồi review ngày 15/11/2026

Đã thêm callback Đăng xuất → dựng lại AuthWorkspace và phiên chat mới khi mở lại; nút nằm trên thanh trên của hồ sơ/bạn bè, không bị che bởi form cuộn. Trim địa chỉ nhất quán với họ tên/email ở cả User và Admin. ApplicationFlowCheck kiểm tra trim, vòng đăng nhập → demo → hồ sơ → đăng xuất → đăng nhập và không tái dùng bản nháp cũ.

Runner tích hợp hiện giữ cả ComposerInputCheck và ApplicationFlowCheck; không còn phụ thuộc merge #63/#64. Chưa tự coi test JavaFX là kiểm tra Tab/DPI native hoặc nghiệm thu của Khoa/Minh.

## Sửa phản hồi Admin của Khoa và Minh

Lịch sử đăng nhập được giữ bằng các sự kiện mẫu có thời điểm/kết quả riêng, không dựng lại SUCCESS/FAILED từ trạng thái khóa hiện tại. Bộ lọc thời gian dùng LocalDateTime, gồm fixture qua hai tháng. Bảng người dùng chỉ sắp xếp bằng hộp chọn có nhãn; tiêu đề không nhận thao tác sort giả. Sau sửa/khóa/quay lại, giữ chọn bằng username ổn định; nếu tài khoản không còn trong kết quả thì bỏ chọn, không tự chọn nhầm dòng đầu. Trạng thái được hiển thị Hoạt động/Đã khóa.

AdminAccountReviewCheck kiểm tra giữ lịch sử khi khóa/mở, giữ đúng người sau đổi tên làm thay thứ tự, mục tiêu thao tác Xóa tiếp theo, nhãn trạng thái và thứ tự lịch sử qua tháng. Đây là kiểm tra JavaFX, chưa phải nghiệm thu input native.

### Định danh tài khoản đã xóa

Trong phiên minh họa, xóa khỏi danh sách vẫn giữ username/email đã dùng trong tập định danh không được tái sử dụng (không phân biệt hoa thường). Nhờ vậy tạo tài khoản mới không thể nhận lịch sử cũ qua username trùng. Các tập này chỉ tồn tại trong phiên, giống dữ liệu mẫu; DB tích hợp giữ unique trên cả user đã xóa mềm. AdminAccountReviewCheck bổ sung xóa → tạo lại username/email khác casing bị từ chối và tài khoản mới hợp lệ không có login cũ (bộ cuối có 16 kiểm tra, gồm hồi quy listener bên dưới).

### Listener của bảng đã rời màn hình

Review Minh tái hiện lỗi trên runtime JDK25: bảng cũ có thể đổi selection khi danh sách users thay đổi. Listener nay chỉ ghi selectedUsername nếu trang USERS đang mở và chính table đó là activeUsersTable; chuyển sang trang khác bỏ active reference. Kiểm tra chủ động đổi selection bảng cũ cả khi trang khác đang mở và khi danh sách mới đã dựng. Kiểm tra mới fail trên bản trước sửa, PASS 16 sau sửa trên JDK21; Minh đã re-review head `5080cd8` trên runtime JDK25, AdminAccountReviewCheck PASS 3/3 lần trước merge #64. Đây là kết quả reviewer, không phải lần chạy local hiện tại. Form sửa hiện giữ username chỉ đọc; khi nối DB vẫn dùng user_id bất biến cho login.

## Baseline, ảnh và nghiệm thu tiếp theo

#64 đã merge tại `74eab49`; #69 đã merge tại `53affb1`. Ảnh ứng dụng tracked được giữ nguyên trong lần đồng bộ tài liệu này; chưa tự chốt toàn bộ là ảnh nộp cuối. Xem [ma trận](screen-matrix.md) và [evidence baseline](baseline-verification-2026-11-15.md). Bước tiếp theo là nhóm kiểm tra thủ công Windows trên commit được chọn, ghi môi trường/kết quả và chỉ thay ảnh không còn khớp UI. Không tự xem lần chạy JavaFX thành nghiệm thu native hoặc hoàn tất báo cáo/ZIP.
