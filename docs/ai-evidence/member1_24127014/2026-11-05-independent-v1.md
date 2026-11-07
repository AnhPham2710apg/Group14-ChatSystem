# Nhật ký thao tác trợ lý — 05/11/2026

Liên quan #19/#20/#21/#23; không phải lời tự đánh giá hay xác nhận sinh viên đã tự làm/đã hiểu.

- Yêu cầu người dùng: “làm những việc nào có thể làm độc lập trước và theo đúng task của tuần này”.
- Đầu vào: phân công/ma trận, DDL hiện tại và User.java; checkpoint 08/11 yêu cầu wireframe/prototype và ERD/DDL nháp.
- Trợ lý Codex tổng hợp contract/ERD A, SQL nháp riêng trong docs/v1, viết gallery JavaFX độc lập và script build/chạy. Không đổi code khung Admin/chat hoặc schema/model chung.
- Tham khảo skill UI/UX Pro Max: query forms validation labels / JavaFX; áp dụng Label.labelFor, nhãn trường rõ, lỗi gần trường, chia phần form. Palette bám token chung, không thiết kế lại sản phẩm.
- Native JavaFX SDK trong repo thiếu DLL. Tải các artifact Windows JavaFX 21.0.2 từ Maven Central vào thư mục tạm ngoài repo để kiểm tra runtime/render; không coi đây là thay đổi dependency dự án.
- Ảnh screenshots/anh là snapshot JavaFX tạo tự động. Không phải ảnh thao tác kiểm tra tay của Anh.
- Bản SQL chưa chạy DB, chưa tích hợp dữ liệu mẫu hiện tại; các quyết định liên nhóm vẫn chờ xác nhận.
- Anh cần tự bổ sung: ảnh hội thoại thật, phần đã đọc/chỉnh/kiểm chứng và bài học thực tế. Không tự tạo minh chứng hoặc điền kết luận cá nhân thay Anh.

## Bổ sung cấu hình JavaFX theo yêu cầu người dùng

- Đối chiếu dev 6724f6d với phần preview: cùng JDK21/JavaFX21.0.2, Launcher/Application/FXMLLoader, non-modular và token CSS chung.
- Thêm javafx-maven-plugin và ba profile; scripts/javafx.ps1 biên dịch toàn bộ source; .bat build/chạy dùng helper, preview không còn trỏ runtime tạm. SDK local hiện tại đã có bin/native DLL.
- Build Maven và SDK thành công; bản ghép dev + phần Anh kiểm tra tải/render chat/Admin/preview thành công bằng SDK và plugin Maven. Không sửa controller/FXML chat của Minh hoặc nối nghiệp vụ V2.
- Thay đổi còn local; chưa commit/push. Chi tiết lệnh và giới hạn tại docs/JAVAFX-SETUP.md.

## Tiếp tục sau phản biện local

- Đổi routing số nguyên sang enum PreviewPage; giữ class CSS label cho feedback/Hủy.
- Runtime check tự động: 159 assertion qua, gồm render trạng thái, Button.fire điều hướng và phản hồi; không giả làm test tay hoặc keyboard OS.
- Khởi tạo PostgreSQL 17.7 thử riêng trong LTUDJ/temp, chạy schema A và test constraint/directed block/login history; rollback test data và tắt server. Không dùng DB dự án; chưa kiểm chứng PostgreSQL 16 hoặc migration.
- Kết quả/giới hạn cụ thể tại docs/v1/anh-review-followup.md. Chưa sửa kết luận cá nhân, ảnh Git hoặc tỷ lệ đóng góp thay người dùng.

## Sửa sau code review

- Theo yêu cầu người dùng, Codex sửa nút phụ trống ở màn đổi mật khẩu và style phản hồi Hủy; cập nhật tài liệu bàn giao theo source/commit thực tế.
- Kiểm tra hồi quy mở rộng đạt 318 assertion; ảnh prototype được render lại. Ảnh hội thoại/Git thật và phần tự đánh giá cá nhân vẫn cần Anh bổ sung.
