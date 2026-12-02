# 02/12/2026 — Sửa phản hồi review xác thực

Evidence văn bản tóm tắt trong Codex Desktop, OpenAI Codex/ChatGPT. Ngày theo hội thoại Asia/Bangkok; không có metadata giờ/phút từng prompt hoặc model cụ thể.

## Prompt trích chọn nguyên văn

- “Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp”
- “ok do it”

## Yêu cầu và công việc trợ lý

Anh duyệt kế hoạch sửa #142/#147, đồng bộ #161 rồi triển khai #97. Hỏi Anh trước merge dev/main. Trợ lý đọc review Khoa/Minh; bổ sung so sánh username trong transaction đang giữ khóa hàng bằng PostgreSQL `lower`, cùng quy tắc với lookup ban đầu. Giữ userId của audit khi tên cũ không còn hợp lệ, trả lỗi credential chung.

## Kiểm chứng đã chạy

`scripts/verify-jdbc.ps1 -PostgresBin <PostgreSQL16/bin> -Check Authentication` trên cụm PG16 tạm, JDK21: JDBC23, Registration97, Authentication100 PASS. Ca mới giữ khóa hàng bằng kết nối thứ hai rồi đổi username: tên cũ FAILED, tên mới đăng nhập được; đổi chữ hoa/thường vẫn SUCCESS. Các ca đổi hash/trạng thái và audit commit failure tiếp tục đạt.

Đây là kiểm tra tự động do trợ lý chạy, không xác nhận Anh đã tự test hoặc tự viết source. Phần đăng nhập timeout/profile được cập nhật ở các PR phụ thuộc; kết quả tại đây dành cho #142. Chưa merge dev/main.

## Bổ sung #147 — login timeout

AccountClient bỏ kết nối/generation của AUTH.LOGIN khi lỗi không phải RemoteError. Callback của generation cũ không được reset kết nối mới; RemoteError giữ nguyên để sửa dữ liệu và thử lại. Đóng socket chạy ngoài JavaFX thread.

AccountClientLifecycleCheck đạt 13 kiểm tra, gồm timeout login, đóng socket cũ, phản hồi muộn và đăng nhập lại trên kết nối mới; lỗi credential từ server tái sử dụng kết nối mới. Biên dịch/chạy cùng check với AccountClient cũ a0a76e0 thất bại do socket timeout không đóng (mutation đạt mục đích). Bộ kiểm cũng giữ EOF, logout offline và phát hiện đảo thứ tự khóa.

## Bổ sung #161 — profile lifecycle

Tuần tự hóa GET/UPDATE theo workspace; request xếp hàng giữ phiên lúc tạo để không chạy với actor mới sau logout. Save lỗi không phải RemoteError tải lại DB và ghi rõ lần lưu chưa xác nhận. Snapshot sau timeout không chứng minh server sẽ không commit muộn; không báo giả rollback hoặc success.

Runner Profile -WithUi trên PG16/JavaFX Windows: JDBC23, Registration97, Authentication100, Lifecycle13, AccountNetwork171, Profile75, AccountUi40 PASS. Ca mới delay handler TLS để kiểm GET chờ UPDATE và hủy phiên không mở socket cho actor khác. Chưa nhận là Anh đã test tay.
## Ổn định assertion mạng sau CI Linux của #166

CI run46804408096 đạt Profile75/PasswordChange50 nhưng đỏ ở ServerNetworkCheck do giả định response HOLD phải đến trước LOGOUT. Dispatcher nhả khóa sau handler và trước enqueue response, nên response có thể đảo thứ tự dù actor được bảo vệ đúng. Sửa fixture để đợi LOGOUT thực sự xếp hàng trên session lock, rồi đối chiếu hai response theo requestId và giữ assertion actor before/after. Không đổi runtime giao thức.

ServerNetworkCheck54 PASS trên Windows. Mutation thay sessionLock dùng chung bằng lock riêng mỗi request FAIL tại barrier LOGOUT chờ HOLD, xác nhận không bỏ kiểm loại lỗi mất bảo vệ actor. Đưa sửa vào #147 rồi đồng bộ các nhánh con để CI dùng cùng fixture.
