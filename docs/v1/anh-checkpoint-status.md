# Bàn giao nháp phần A — checkpoint 08/11

Thực hiện 05/11/2026 theo yêu cầu làm các phần độc lập của tuần này. **Đầu ra checkpoint để review; chưa nghiệm thu cuối V1 hoặc thay đổi trạng thái Project.**

## Đầu ra đã tạo

| Issue | Đầu ra local | Mức hoàn thành |
|---|---|---|
| #19 | screen-matrix.md + coordination-checklist.md | Draft bao phủ đề; chờ nhóm chốt ownership và điểm nối |
| #20 phần A | data-contract-a.md có dictionary, ERD Mermaid, khoảng trống schema hiện tại, ví dụ trạng thái; schema-a-draft.sql | Draft độc lập; đã kiểm tra trên PostgreSQL 17.7 riêng, chưa xác nhận PostgreSQL 16/schema chung |
| #21 | Gallery A01–A08: user, thêm/sửa, xóa, khóa/mở, mật khẩu Admin, login toàn bộ/theo user, bạn và thống kê bạn | Wireframe JavaFX, dữ liệu mẫu; chưa tích hợp khung Admin |
| #23 | Gallery A09–A13: login, register, profile, change/reset password; trạng thái lỗi/thành công mẫu | Wireframe JavaFX; chưa đổi UserApp hoặc nối chat |
| #27 phần A | Ảnh trong screenshots/anh/ + mô tả tại đây | Ảnh runtime render tự động của prototype, không phải ảnh người dùng kiểm tra tay |
| #28/#29 | Nhật ký trợ lý tại ../ai-evidence/member1_24127014/2026-11-05-independent-v1.md; commit checkpoint `2de1291` | Cần Anh tự chụp lịch sử commit/hội thoại và xác nhận bài học |

## Source và cách mở

Cập nhật kích thước theo phản hồi desktop: cửa sổ mặc định tối đa 1000×660 (phần scene), tự giới hạn 88% chiều rộng và 86% chiều cao vùng màn hình khả dụng; tối thiểu tối đa 860×540 tùy màn hình. Menu trái 230px, nội dung có thanh cuộn. Bộ 22 ảnh trong `screenshots/anh/` được render lại từ phiên bản FXML hiện tại; ảnh a22 kiểm tra layout ở 860×540.

- `src/main/java/com/group14/preview/anh/`: AnhPreviewLauncher, AnhPreviewApp, AnhPreviewController và enum PreviewPage.
- `src/main/resources/com/group14/preview/anh/preview.fxml` + preview.css là shell gallery; các form đăng nhập/đăng ký/hồ sơ/đổi-đặt lại mật khẩu/tạo-sửa người dùng nằm trong `account-form.fxml` để chỉnh bố cục bằng Scene Builder. Tất cả 13 mục A được lắp thành 14 trang (thêm/sửa là hai trang), không tạo 14 FXML riêng. Bảng, thống kê, khóa/mở và xác nhận xóa vẫn là JavaFX Controls tạo từ controller.
- Chạy từ root repo bằng PowerShell: `./scripts/preview-anh.ps1`.
- Cần JDK 21 và JavaFX Windows 21.0.2 đầy đủ. Script hiện dùng cấu hình chung scripts/javafx.ps1, đọc SDK repo hoặc JAVAFX_HOME; không còn phụ thuộc thư mục runtime tạm. Xem ../JAVAFX-SETUP.md.
- Máy khác: `./scripts/preview-anh.ps1 -JavaFxSdk 'C:/duong-dan/javafx-sdk-21.0.2'` (đường dẫn SDK, không phải lib).
- Chỉ build: thêm `-CompileOnly`. Preview không yêu cầu DB/server; không sửa launchers/model/token/schema chung. Các script build/chạy được cập nhật theo JAVAFX-SETUP.md.
- Chọn trang bên trái; chọn “Có dữ liệu / Rỗng / Lỗi / Thành công” để xem bố cục. Rỗng áp dụng cho bảng; không phải mô phỏng mọi biến thể của form. Các bộ lọc là control wireframe, chưa lọc dữ liệu. Nút thao tác chỉ chuyển trang hoặc phản hồi mẫu, không ghi hệ thống.
- Giá trị người dùng nhập không được persist, có thể mất khi chuyển trang/trạng thái. Đây là gallery kiểm tra layout, chưa phải ứng dụng nghiệp vụ.

## Ảnh và kiểm tra

- PASS: toàn bộ source Java trong src/main/java biên dịch bằng JDK 21; gallery độc lập cũng biên dịch thành công.
- PASS: FXMLLoader tải shell và khởi tạo controller; 14 trang × 4 trạng thái được dựng/applyCss/layout không có exception. Đây là kiểm tra render tự động, không phải kiểm thử tay mọi nút/bàn phím.
- Xuất 22 PNG bằng JavaFX snapshot: 14 trang chuẩn, 2 biến thể khóa/login theo user, 5 trạng thái lỗi/rỗng/thành công và 1 ảnh kích thước nhỏ. Đã xem trực quan ảnh danh sách user, đăng ký ở 1000×660 và reset thành công; không tuyên bố đã kiểm tra tay toàn bộ ảnh.
- Kiểm tra dùng module JavaFX 21.0.2 Windows từ Maven Central ở thư mục tạm; cache native được chuyển vào temp/anh-javafx-cache trong workspace. Không có kết nối DB/email/server trong quá trình kiểm tra.

- Mỗi ảnh `a01`–`a18` theo ma trận: danh sách user, thêm, sửa, xóa, khóa, mở, Admin password, login toàn bộ/theo user, bạn, thống kê, login/lỗi login, register, profile, change password, reset/yêu cầu và thông báo kết quả.
- Bổ sung a19 users rỗng, a20 register lỗi, a21 password lỗi, a22 register ở 860×540.
- Bộ ảnh có navigation/nhãn prototype để không nhầm với chức năng thật; có thể dùng làm preview họp nhóm. Ảnh cuối báo cáo phải cập nhật nếu bố cục thay đổi sau review.
- Cập nhật sau review: SQL nháp đã qua kiểm tra PostgreSQL 17.7 riêng; UI đã qua kiểm tra route/nút mẫu. Xem [anh-review-followup.md](anh-review-followup.md). Chưa có bằng chứng PostgreSQL 16 hoặc kiểm tra bàn phím/Tab qua hệ điều hành.

## Anh cần làm thủ công

1. Mở gallery, chuyển trang và dùng bàn phím Tab; xác nhận nhãn, luồng dự kiến và trường form phù hợp. Đặc biệt xác nhận reset username+email và cách đếm bạn.
2. Gửi Khoa/Minh các điểm ownership/điểm nối trong coordination-checklist.md; chọn một người tích hợp DDL cuối.
3. Nhóm review tách bảng chặn, chuẩn hóa cặp bạn và chính sách giữ login khi xóa user. SQL nháp khác schema hiện tại, không phải migration và không dùng để thay script chung trước khi chốt.
4. Sau khi chốt, tích hợp view vào Admin/User và kiểm tra runtime ứng dụng thật; hoàn thiện DDL trên DB sạch. Đây là phần sau checkpoint draft.
5. Commit phần mình xác nhận bằng tài khoản cá nhân, chụp ảnh Git/hội thoại thật, tự ghi phần học được và gửi nội dung/ảnh cho Minh ghép báo cáo. Không coi ảnh render UI là minh chứng hội thoại AI hoặc commit.

## Cập nhật bố cục 07/11

Đã tổ chức lại các nhóm trường, căn lưới bằng nhau, tách thao tác chính/chuyển trang và rà 14 trang. Kiểm tra mới đạt 574 assertion, gồm 42 bố cục ở ba mức rộng. Chi tiết và giới hạn tại [anh-layout-review.md](anh-layout-review.md); 22 ảnh hiện tại đã render lại.
