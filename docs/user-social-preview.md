# Prototype V1 — bạn bè, lời mời, tìm người và báo spam (#24)

Đây là bản đầu để Khoa và nhóm xem, không phải màn hình đã tích hợp vào ứng dụng chat. Giao diện User hiện tại của Minh trên dev có nút Bạn bè và Báo cáo spam nhưng hai nút còn hiển thị thông báo mẫu. Prototype này không sửa file chat của Minh.

## Mở bằng VS Code trên Windows

Mở thư mục repo trong VS Code, chọn **Terminal → New Terminal** và chạy:

```powershell
.\scripts\preview-user-social.bat
```

Cần JDK 21 và JavaFX 21.0.2 cho Windows. Trên máy Khoa, script có thể dùng thư mục `D:\Java\javafx-preview-deps` đã chuẩn bị. Máy khác nên tải JavaFX SDK Windows đầy đủ từ https://gluonhq.com/products/javafx/, giải nén, rồi đặt đường dẫn cho terminal đang dùng trước khi chạy:

```powershell
$env:JAVAFX_HOME = 'C:\duong-dan\javafx-sdk-21.0.2'
.\scripts\preview-user-social.bat
```

Biến này chỉ áp dụng cho terminal hiện tại. Nếu không có `JAVAFX_HOME`, script tìm bộ thư viện `javafx-preview-deps` bên cạnh repo, rồi thử SDK trong `lib/`; bản trong Git có thể thiếu thư viện native Windows. Nếu gặp `Graphics Device initialization failed`, dùng SDK đầy đủ.

## Những gì có trong bản xem trước

- Chọn Bạn bè, Lời mời hoặc Tìm người. Trong Bạn bè, dùng bộ lọc Tất cả / Trực tuyến / Ngoại tuyến cùng ô lọc tên. Có thể thử đồng ý/từ chối lời mời, hủy/chặn và gửi lời mời mẫu; thay đổi chỉ nằm trong phiên và mất khi đóng ứng dụng.
- Nút Chat/Tạo nhóm chỉ thông báo vị trí tích hợp; chưa mở chat/tạo nhóm thật. Lựa chọn Tin nhắn ở thanh bên chỉ là khung minh họa, không thay thế giao diện chat của Minh.
- Để xem dialog báo spam, chọn **Tin nhắn → Báo cáo spam · Minh họa**. Dialog có người được báo cáo và lý do, nhưng không gửi dữ liệu. Lý do là đề xuất giao diện, cần nhóm xác nhận.
- Không kết nối server/CSDL, không gửi lời mời hoặc báo cáo, không thực thi quy tắc chặn thật.

## Các điểm cần thống nhất trong cuộc họp

1. Khi chọn Bạn bè, ứng dụng thay vùng nội dung nào; cách giữ và khôi phục hội thoại, nội dung đang soạn và trạng thái chat.
2. Ai sửa khung `main-chat.fxml` và controller của Minh; callback/luồng điều hướng khi mở chat hoặc tạo nhóm, dữ liệu nhận diện người dùng truyền giữa các view.
3. Nút báo spam trong chat sẽ gọi dialog thế nào, người bị báo cáo được truyền bằng mã ổn định nào; chốt yêu cầu trường lý do và các trạng thái.
4. Chốt layout, trạng thái rỗng, hiển thị online/offline, vị trí các hành động; test trên kích thước cửa sổ tối thiểu và kiểm tra CSS khi ghép chung.
5. Thống nhất cách chạy, vị trí file chính thức và hợp nhất với công việc của các thành viên; prototype không tự động hoàn tất #24.

View FXML `src/main/resources/com/group14/user/views/social-view.fxml` và `spam-report-dialog.fxml` tách khỏi khung preview tại `com.group14.preview.khoa`. Controller/CSS tương ứng được lưu theo phân hệ User. Tên và ranh giới file cuối cùng cần nhóm review.
