# Báo cáo V2 — bản nháp kỹ thuật

Cập nhật giao diện07/12: [đồng bộ User/Admin V2 theo thiết kế V1](ui-unification.md), dùng lại token, nav rail, bubble và shell quản trị; các chức năng vẫn đi qua API thật. Ảnh và phạm vi kiểm tự động được ghi riêng, không thay nghiệm thu RC hoặc tự đánh giá thành viên.

Ngày đối chiếu: 05/12/2026. Tài liệu phục vụ #136, chưa phải báo cáo nghiệm thu cuối hoặc tự đánh giá của sinh viên.

Cập nhật07/12 trên nhánh tích hợp riêng: [GROUP thường và quyền lịch sử nhiều khoảng](group-send-and-history.md). Người dùng đã chọn giữ tin từng có quyền thấy, giấu tin trong thời gian vắng. Đây là source mới có migration005, chưa phải RC đã review hoặc nghiệm thu E2EE. Log hồi quy ghi rõ cả lượt faultUI timeout và lượt riêng đạt.

Cập nhật06/12: [M2 trong một workspace](m2-workspace-integration.md) đã ghép quản lý nhóm/activity/spam, kèm ảnh và kiểm từ JAR/restore. Bản này vẫn là nhánh draft riêng; không suy ra G05/G06 hoặc E2EE đã nghiệm thu.

Cập nhật nhánh tích hợp DIRECT: [luồng C07 và kiểm thực tế](live-direct-integration.md) thay phần chat preview trong UserApp authenticated. Đây là nhánh draft riêng, chưa merge dev/main hoặc chứng nhận group/E2EE. Ảnh preflight cũ bên dưới vẫn phản ánh đúng bản trước ghép chat; ảnh DIRECT mới nằm trong evidence được dẫn ở tài liệu tích hợp.

## Kiến trúc và phạm vi đã ghép

User/Admin dùng AccountClient trên TLS tới dispatcher production của Server; session identity và quyền do server xác định. Dispatcher ghép account, pending reset, Admin, friendship/block, presence và LLM. JdbcDatabase/PostgreSQL lưu dữ liệu và migration ledger; session registry đẩy revocation theo auth version. UI giữ request/subscription lifecycle; social chuyển callback người dùng sang điểm nối chat thật. Composer yêu cầu consent/context và không cho LLM trên hội thoại E2EE.

[Integration acceptance](integration-acceptance.md) ghi chính xác source, xung đột, factory và kết quả local trước preflight. [Release preflight](release-preflight.md) mô tả đóng gói, DB, API/UI từ ZIP và giới hạn của kiểm tự động. [Completion](anh-completion-status.md) ghi riêng phần reset/social/LLM. Các kết quả double mail/provider không phải nghiệm thu dịch vụ thật.

## Hướng dẫn chạy bản preflight

1. Build/kiểm bằng lệnh trong release-preflight.md. Chọn ZIP đúng Server, User hoặc Admin; giữ lib và certs cùng JAR.
2. Server cần PostgreSQL và schema/migration001–004 theo [release database](release-database.md); sửa config.properties ngoài JAR cho DB/host/port. Chạy run-server.bat bằng JDK21.
3. User/Admin sửa host/port và truststore ngoài JAR để trỏ cùng Server; chạy batch tương ứng. Không đưa cấu hình DB/khóa riêng server vào client.
4. Trong thử nghiệm tự động, User đăng nhập và mở danh sách bạn bè thật; Admin đăng nhập và tải users từ DB. Các tài khoản ví dụ trong runner chỉ thuộc DB tạm, không phải tài khoản triển khai.

## Ảnh preflight tự động

Ảnh dưới lấy từ JAR/lib đã giải nén; không phải RC cuối hoặc thao tác tay của thành viên. Log và giới hạn xem release-preflight.md.

![User đăng nhập và danh sách bạn thật](../ai-evidence/member1_24127014/release-preflight-2026-12-05/User.png)

![Admin đăng nhập và bảng user từ DB](../ai-evidence/member1_24127014/release-preflight-2026-12-05/Admin.png)

## Nội dung cần hoàn thành trước nộp

- Gắn ảnh theo RC đã chốt, ghi rõ nguồn là kiểm tự động hay thao tác tay.
- C07 và group/E2EE cần tích hợp/kiểm trên đúng dependency đã review; chưa mô tả chat preview là chức năng nhắn tin thật.
- Chốt inbox/model và cấu hình local trước live SMTP/Gemini; không đưa credentials vào báo cáo.
- Review độc lập và acceptance nhiều client trên cùng RC; #135 chưa hoàn tất.
- Mỗi thành viên tự xác nhận đóng góp, tỷ lệ, phần học được và hạn chế; trợ lý không tự điền thay.

#136 đang là bản nháp In progress, không Done. Tên tác giả, phần tự đánh giá và kết luận nghiệm thu cuối còn chờ người thực hiện xác nhận bằng bằng chứng.

## Giao diện V2 sau đồng bộ theo V1 — kiểm source tự động

Ảnh sau dùng API thật với fixture/local TLS/PG16. Đây là ảnh source UI mới, khác ảnh packaged preflight cũ ở trên; chưa phải nghiệm thu RC hoặc thao tác tay. Xem [phạm vi và các lượt chưa đạt](ui-unification.md).

![User chat theo thiết kế V1](../ai-evidence/member1_24127014/ui-unification-2026-12-07/direct-chat-user-b.png)

![Admin theo thiết kế V1](../ai-evidence/member1_24127014/ui-unification-2026-12-07/admin-users-unified.png)
