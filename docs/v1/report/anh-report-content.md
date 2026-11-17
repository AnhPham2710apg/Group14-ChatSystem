# Nội dung phần Phạm Nhựt Anh — báo cáo V1

Bản soạn để dán vào báo cáo nhóm. Đối chiếu source dev 8228b13 và bản đồng bộ gallery trong PR bàn giao; giao diện sử dụng dữ liệu minh họa. Các phần B/C do thành viên phụ trách giữ nguyên.

## 1. Thông tin nhóm — dòng Phạm Nhựt Anh
Email: 24127014@student.hcmus.edu.vn
GitHub: https://github.com/AnhPham2710apg

## 2. Danh sách công việc — thêm vào cột mô tả/PR

#19 — Tổng hợp phạm vi V1, đối chiếu yêu cầu và lập ma trận màn hình A01–A13, B01–B10, C01–C08; phối hợp xác định người phụ trách và các điểm nối giữa hai phân hệ. PR #37, #59, #62, #72.

#20 — Anh: Xây dựng contract và mô hình dữ liệu miền A cho tài khoản, lịch sử đăng nhập, quan hệ bạn bè và chặn; tham gia chốt quy tắc liên miền, tích hợp và kiểm chứng schema PostgreSQL 16 toàn hệ thống. PR #53 (bản nháp, đóng không merge), #68, #71.

#21 — Thiết kế giao diện quản trị người dùng A01–A08: danh sách, thêm/sửa, xóa, khóa/mở, đặt mật khẩu, lịch sử đăng nhập và thống kê quan hệ. Tích hợp thao tác theo người dùng được chọn vào giao diện Admin, dùng dữ liệu minh họa. PR #37, #60, #64, #72.

#23 — Thiết kế các màn hình tài khoản A09–A13: đăng nhập, đăng ký, hồ sơ, đổi mật khẩu và yêu cầu đặt lại mật khẩu; dùng form JavaFX chung và kết nối điều hướng với giao diện User. PR #37, #60, #64, #72.

#27 — Anh: Đối chiếu ma trận màn hình và nguồn ảnh, tổng hợp dữ kiện phần A, phối hợp chốt nội dung cơ sở dữ liệu và chuẩn bị nội dung báo cáo. PR #59, #62, #71, #72.

#28 — Anh: Cung cấp hai ảnh chụp lịch sử Git, đối chiếu đủ 53 commit không merge trên dev 8228b13; lưu tại docs/v1/git-commits/anh/.

#29 — Anh: Tổng hợp việc sử dụng Codex/ChatGPT, prompt trích chọn, kết quả và giới hạn kiểm chứng trong nhật ký cá nhân; bổ sung đính chính tên công cụ cũ tại PR #78 (thay thế #75).

#30 — Anh: Review và kiểm chứng cấu trúc gói nộp, đường dẫn trong ZIP và khả năng từ chối khi thiếu hồ sơ; phối hợp chuẩn bị bằng chứng V1. PR #58, #56.

## 4. Các lựa chọn thiết kế đã chốt — thay dòng “Miền A (Phạm Nhựt Anh bổ sung)”

Miền A (Phạm Nhựt Anh)

Tài khoản và định danh. Bảng users dùng user_id làm khóa chính ổn định để các bảng liên quan tham chiếu. Tên đăng nhập và email được kiểm tra duy nhất không phân biệt chữ hoa, chữ thường và vẫn được giữ sau khi tài khoản xóa mềm; ngày sinh là thông tin tùy chọn và không được ở tương lai. Trạng thái tài khoản và thời điểm xóa được lưu riêng, giúp giữ các liên kết lịch sử theo thiết kế của nhóm.

Lịch sử đăng nhập. Bảng logins lưu tên đã nhập, thời điểm và kết quả. user_id có thể rỗng để ghi nhận trường hợp tên đăng nhập không tương ứng tài khoản hoặc liên kết tài khoản không còn; thiết kế vẫn giữ được thông tin lần thử.

Bạn bè và chặn. Bảng friendships chuẩn hóa mỗi cặp theo thứ tự user_id1 < user_id2 để tránh tạo hai quan hệ đảo chiều; requested_by ghi nhận người gửi lời mời. Bảng user_blocks lưu quan hệ chặn có hướng. Hàm block_user xóa quan hệ bạn bè và ghi nhận chiều chặn trong cùng thao tác. Thống kê đếm DISTINCT bạn trực tiếp và hợp các tài khoản đạt được trong một hoặc hai bước, loại chính mình, tài khoản xóa và quan hệ chặn; tài khoản LOCKED vẫn được tính. Việc xác minh người thực hiện thao tác thuộc tầng nghiệp vụ V2.

Đặt lại mật khẩu. Phương án nhóm thống nhất dùng tên đăng nhập và email để nhận diện yêu cầu. Màn hình V1 chỉ minh họa luồng và thông báo, chưa chứng minh việc xác thực, tạo mật khẩu hoặc gửi email thực tế.

## 5. Mô tả màn hình A — thay từng ô Mô tả

A01 — Hiển thị danh sách tài khoản cùng tên đăng nhập, họ tên, email, trạng thái và ngày tạo. Admin có thể tìm theo tên hoặc tên đăng nhập, lọc trạng thái, sắp xếp và chọn tài khoản để mở các thao tác quản lý.

A02 — Form thêm/sửa nhóm thông tin tài khoản và thông tin cá nhân, với các trường nhập được sắp xếp theo nội dung liên quan. Khi lưu hợp lệ, danh sách được cập nhật trong phiên minh họa; thao tác hủy đưa người dùng về danh sách.

A03 — Trang xác nhận hiển thị tài khoản được chọn trước khi thực hiện xóa. Admin có thể xác nhận hoặc hủy; kết quả chỉ thay đổi danh sách dữ liệu mẫu trong phiên.

A04 — Hiển thị tài khoản được chọn và trạng thái hiện tại để Admin xác nhận khóa hoặc mở khóa. Sau xác nhận, trạng thái của dòng dữ liệu mẫu được cập nhật trong phiên.

A05 — Form cho Admin nhập và xác nhận mật khẩu mới của tài khoản được chọn. Giao diện minh họa thao tác; mật khẩu thực tế không thay đổi.

A06 — Hiển thị thời gian, tên đăng nhập, họ tên và kết quả đăng nhập từ dữ liệu mẫu. Admin có thể xem toàn bộ hoặc một tài khoản và thay đổi thứ tự thời gian.

A07 — Hiển thị danh sách bạn minh họa của tài khoản được chọn, gồm tên đăng nhập, họ tên và trạng thái. Nút quay lại đưa Admin về danh sách người dùng.

A08 — Hiển thị số bạn trực tiếp và số tính cả bạn của bạn cùng ngày tạo tài khoản. Admin có thể lọc họ tên, so sánh số bạn trực tiếp với ngưỡng và sắp xếp; số liệu là dữ liệu minh họa.

A09 — Form đăng nhập gồm tên đăng nhập và mật khẩu, kèm lối tới tạo tài khoản và quên mật khẩu. Bản V1 kiểm tra form và cung cấp lối xem thử trò chuyện; chưa xác thực với máy chủ.

A10 — Form đăng ký thu thập thông tin đăng nhập và thông tin cá nhân, trong đó mật khẩu và xác nhận được đặt cùng nhóm. Giao diện hiển thị thông báo theo dữ liệu nhập và cho phép quay lại đăng nhập; chưa tạo tài khoản trên DB thật.

A11 — Hiển thị hồ sơ mẫu và các trường thông tin cá nhân để chỉnh sửa. Người dùng có thể lưu hoặc hủy trong giao diện minh họa, đồng thời mở màn hình đổi mật khẩu.

A12 — Form gồm mật khẩu hiện tại, mật khẩu mới và xác nhận mật khẩu mới. Người dùng có thể gửi hoặc hủy thao tác; kết quả chỉ minh họa, chưa cập nhật mật khẩu trên máy chủ.

A13 — Form nhận tên đăng nhập và email cho yêu cầu đặt lại mật khẩu và hiển thị thông báo kết quả mẫu. Bản V1 chưa gửi email hoặc thay đổi mật khẩu thực tế.

## 5. Cột file nguồn A — thay theo nhóm màn hình

A01, A03, A04, A06, A07, A08:
src/main/java/com/group14/preview/anh/AdminUsersView.java

A02, A05: file AdminUsersView ở trên, thêm:
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/resources/com/group14/preview/anh/account-form.fxml

A09, A10, A13:
src/main/java/com/group14/user/AuthWorkspace.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/resources/com/group14/preview/anh/account-form.fxml

A11, A12:
src/main/java/com/group14/user/UserWorkspace.java
src/main/java/com/group14/preview/anh/AccountFormController.java
src/main/resources/com/group14/preview/anh/account-form.fxml

Các file trên là nguồn triển khai màn hình. Điểm vào gallery dùng chung các view này là src/main/resources/com/group14/preview/anh/preview.fxml và src/main/java/com/group14/preview/anh/AnhPreviewController.java.

## Phụ lục A — cột Phạm Nhựt Anh

Tuyên bố: B — Có sử dụng AI.

1. Công cụ, phiên bản, nền tảng: OpenAI Codex/ChatGPT trên môi trường desktop. Model và phiên bản của các lượt cũ chưa đủ dữ kiện để xác minh.

2. Thời gian: Nhật ký tổng hợp các nhóm công việc V1 được ghi nhận từ 31/10 đến 17/11/2026; hai chuyên đề TLS/PostgreSQL cũ chưa xác minh ngày truy cập. Mốc ngày của từng nhóm phiên được dẫn tại nhật ký; các lượt thiếu giờ/phút được ghi rõ.

3. Prompt: Yêu cầu tiêu biểu gồm đọc repo và phân công V1, xây dựng và điều chỉnh JavaFX, đồng bộ UI, rà thiết kế DB, review PR và kiểm chứng trước merge. Prompt trích chọn được lưu trong docs/ai-evidence/member1_24127014/; không trình bày là toàn bộ transcript.

4. Mục đích: Hỗ trợ hiểu cấu trúc dự án, triển khai giao diện tài khoản và quản trị, phân tích schema miền A, phối hợp tích hợp DB và rà soát tài liệu V1.

5. Nội dung AI tạo: Bản nháp Java/FXML/CSS và tài liệu thiết kế, script/check hỗ trợ kiểm chứng, ma trận màn hình, evidence và đề xuất review. Các thay đổi được ghi theo từng giai đoạn trong nhật ký và PR liên quan.

6. Nội dung tự thực hiện và kiểm chứng: Anh xem giao diện, phản hồi bố cục qua ảnh và yêu cầu điều chỉnh; trực tiếp mở/chuyển màn hình, thử nhập liệu, lưu/hủy, thay đổi kích thước và luồng chat–bạn bè/hồ sơ. Anh đọc controller, CSS và thiết kế/SQL miền A, tham gia chốt DB và quyết định review/merge. Các lệnh kiểm chứng tự động do trợ lý chạy được ghi riêng trong evidence; không nhận là lệnh Anh tự chạy.

7. Lịch sử tương ứng: docs/ai-logs/member1_24127014_anh-ai-log.md và docs/ai-evidence/member1_24127014/. Nhật ký tổ chức theo các nhóm phiên #001–#011 và có chỉ mục evidence tương ứng; đây là trích chọn/tổng hợp hồi cứu, không phải export toàn bộ hội thoại. Chi tiết gốc hai mục TLS/PostgreSQL cũ chưa được đối chiếu.

Kiến thức đã xác nhận: vai trò FXML/controller/CSS; bố cục và resize; JDK, JavaFX SDK/JAR/native DLL và Maven; ràng buộc DB, xóa mềm, quan hệ bạn bè/chặn; quy trình branch, PR và review.

