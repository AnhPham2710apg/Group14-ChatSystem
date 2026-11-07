# Xem trước giao diện Admin cho issue #22

Đây là bản phác thảo độc lập để thảo luận, không cần cơ sở dữ liệu. Các bước sau dành cho Windows và VS Code.

## Cách mở bản xem trước trên máy thành viên

1. Cài JDK 21 và kiểm tra `java -version` và `javac -version` trong terminal VS Code.
2. Tải **JavaFX SDK 21.0.2 cho Windows x64** từ [trang OpenJFX/Gluon](https://gluonhq.com/products/javafx/) và giải nén. Chọn SDK tương ứng hệ điều hành và kiến trúc máy. SDK đầy đủ cần có thư mục `lib` và các thư viện native Windows trong `bin`.
3. Mở thư mục repo trong VS Code, chọn **Terminal → New Terminal**, sau đó chạy (thay đường dẫn ví dụ bằng vị trí đã giải nén):

   ```powershell
   $env:JAVAFX_HOME = 'C:\duong-dan\javafx-sdk-21.0.2'
   .\scripts\preview-admin-stats.bat
   ```

   `JAVAFX_HOME` trỏ đến thư mục SDK chứa `lib`, không phải chính thư mục `lib`. Lệnh đặt biến trên chỉ áp dụng cho terminal hiện tại, không thay đổi cài đặt toàn máy.

Script ưu tiên `JAVAFX_HOME`; nếu chưa đặt, script tìm `javafx-preview-deps` cùng cấp thư mục repo (cách đã dùng trên máy Khoa), rồi mới thử `lib/javafx-sdk-21.0.2/lib` trong repo. Bản SDK từ Git có thể thiếu thư viện native Windows: nếu báo `Graphics Device initialization failed` hoặc `no suitable pipeline found`, hãy dùng SDK đầy đủ như trên. Các thư viện ngoài repo không được đưa vào commit. Nếu báo không tìm thấy `java`/`javac`, kiểm tra lại JDK và PATH trong terminal.

Thanh bên chuyển giữa các bản phác thảo: nhóm, spam, đăng ký mới, hoạt động và hai biểu đồ. Tất cả số liệu là ví dụ. Nhấn tiêu đề cột có thể sắp xếp dữ liệu mẫu; bộ lọc, chọn năm và hộp chọn sắp xếp chưa xử lý dữ liệu. Chọn một nhóm rồi dùng **Xem thành viên** hoặc **Xem quản trị viên** để xem danh sách mẫu theo nhóm; OWNER được tính vào danh sách quản trị viên theo đề xuất đang chờ nhóm thống nhất. Ở cửa sổ nhỏ, kéo thanh cuộn ngang dưới bảng để xem các cột còn lại. Nút khóa không thay đổi tài khoản. Chưa có CSDL hay xử lý nghiệp vụ.

Ảnh review tại kích thước scene 900×620 và hai hộp thoại có trong `docs/v1/screenshots/khoa-admin/`. Các ảnh này là dữ liệu mẫu; bố cục và vai trò vẫn chờ nhóm review. Có thể kiểm tra trên VS Code bằng chương trình `scripts/checks/AdminStatsReviewCheck.java` sau khi thiết lập JavaFX; chương trình kiểm tra 3 trang, 2 nhóm và tạo lại ảnh. Cần thêm module `javafx.swing` để ghi ảnh.

Các tệp chính:

- `src/main/resources/com/group14/preview/khoa/admin-preview.fxml`: bố cục cửa sổ, tiêu đề và menu.
- `groups.fxml`, `reports.fxml`, `registrations.fxml`, `activity.fxml`, `chart.fxml` trong cùng thư mục: bố cục từng trang; `chart.fxml` dùng chung cho hai biểu đồ.
- `src/main/java/com/group14/preview/khoa/AdminStatsPreview.java`: nạp FXML và mở cửa sổ.
- `src/main/java/com/group14/preview/khoa/AdminPreviewController.java`: chuyển trang, tạo cột bảng và dữ liệu mẫu; các cột ngày và số giữ kiểu dữ liệu phù hợp.
- `src/main/resources/com/group14/preview/khoa/admin-preview.css`: kiểu giao diện, dùng bảng màu chung của nhóm.
- `scripts/preview-admin-stats.bat`: biên dịch và mở bản xem trước.

Cần tiếp tục: xem trực tiếp từng màn hình, xác nhận cách điều hướng, nội dung và vị trí tích hợp với nhóm. Không coi bản này là nghiệm thu cuối của #22.
