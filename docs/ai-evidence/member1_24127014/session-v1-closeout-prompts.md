# Bổ sung evidence chốt V1 — ghi nhận 16/11/2026

Nguồn: hội thoại Codex hiện tại. Đây là trích chọn yêu cầu và tổng hợp kết quả, không phải transcript đầy đủ. Không gán giờ hoặc model cho các lượt cũ chưa có dữ kiện. Công cụ: OpenAI Codex, Codex Desktop.

## Prompt trích nguyên văn
- “Chuyển tất cả các bảng thành border radius về 0”
- “roll back lại code trước đó đi, tui chỉ yêu cầu chỉnh các button đúng phần danh sách bạn bè thôi không phải tất cả”
- “Đồng ý dùng bộ schema/seed hiện tại làm DB V1 trên PostgreSQL 16; giữ các quyết định nghiệp vụ đã thống nhất. Chấp nhận kết quả review và kiểm chứng source sạch, hoàn thiện báo cáo theo cùng schema. Chỉ sửa DB V1 khi phát hiện lỗi cụ thể.”
- “check và merge nếu đều approve”
- “à bạn hãy bổ sung nhật ký AI cho phần của tôi đi”

## AI hỗ trợ và kết quả
- Đồng bộ UI Admin/User: nền/viền primary, header bảng solid căn trái, góc bảng vuông, đường ngang giữa hàng, padding input/sidebar, dropdown, lịch và hover avatar. Thu phạm vi nút trắng về danh sách bạn bè theo phản hồi Anh. Chiều cao User khoảng 94% vùng màn hình khả dụng. Xem docs/v1/control-outlines-2026-11-15.md và PR #72.
- Tổng hợp ma trận 31 màn hình và luồng ứng dụng V1; dữ liệu minh họa được phân biệt với backend thật. Xem docs/v1/screen-matrix.md và application-flow.md.
- Rà tài liệu ERD/schema/seed và quyết định liên miền; ghi nhận chấp nhận PostgreSQL 16 hiện tại, không mở rộng SQL sang V2. Xem docs/v1/db-meeting-closeout-2026-11-15.md, database-v1.md, db-verification-2026-11-15.md và PR #71.
- Kiểm tra approval Khoa/Minh đúng head và CI trước khi merge #71/#72 theo yêu cầu Anh. Dev sau merge: 3bea9e099aa88c3e632663cdc494f716a9ec9961. CI run 43703300584 đạt cả Java 21 và PostgreSQL 16.
- Ngày 16/11 kiểm tra repo: #73 sửa C05 và #74 AI log Minh đang chờ Anh review; CI xanh, mergeable. Mốc kiểm tra này đã được thay bằng kết quả: cả hai được review/approve và merge trong ngày 16/11; #73 compile 29 source, composer 21/shared 32/appflow 42 PASS.

## Kiểm chứng và phần sinh viên xác nhận
- Tài liệu UI ghi kết quả gallery 574, shared UI 32, composer 19, application flow 42, account 16, spam 7 và AdminStatsReviewCheck; Maven verify đạt. Thay đổi kích thước cuối được compile và chạy ApplicationFlowCheck 42. Các kết quả thuộc từng mốc ghi trong tài liệu, không khẳng định mọi bộ kiểm tra chạy lại sau mỗi sửa đổi.
- Source sạch PostgreSQL 16 đạt schema/seed, 76 kiểm tra SQL và 3 kiểm tra đồng thời theo tài liệu DB; reviewer có kiểm chứng độc lập trong #71. Đây không phải chứng nhận backend V2 hoàn thiện.
- Anh trực tiếp phản hồi “ok tôi test ổn” về UI và yêu cầu chỉnh qua ảnh. Trong câu trả lời trước, Anh xác nhận đọc controller, CSS, SQL miền A; tự mở/chuyển trang, kiểm tra mật khẩu/xác nhận, resize, nhập dữ liệu/lưu/hủy/trạng thái mẫu và luồng chat–bạn bè/hồ sơ–quay lại. Không quy các bộ kiểm tra tự động của trợ lý thành thao tác Anh tự chạy.
- Không dựng lịch sử Gemini #001/#002, không viết thêm tự đánh giá thay Anh. Báo cáo cuối, ZIP và kiểm tra native đầy đủ cần đối chiếu riêng.

## Nguồn đối chiếu
- https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/71
- https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/72
- https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/43703300584

### Kiến thức Anh đã xác nhận trong hội thoại
Khi được đưa lựa chọn L1–L5, Anh xác nhận đã hiểu thêm: vai trò FXML/controller/CSS; nhóm trường và bố cục khi resize; phân biệt JDK, JavaFX SDK/JAR/native DLL và Maven; khóa/ràng buộc DB, xóa mềm và quan hệ bạn bè/chặn; quy trình branch/PR/review và kiểm chứng trước merge. Đây là ghi nhận lựa chọn trực tiếp của Anh, không phải kết quả vấn đáp hoặc khẳng định đã thành thạo toàn bộ mã nguồn.

## Đính chính công cụ của hai mục cũ
Prompt xác nhận cuối của Anh: “à tôi có dùng nhưng mà dùng codex chatgpt mà sao lại thành gemini rồi nhỉ”
Hai mục TLS/PostgreSQL #001/#002 dùng Codex/ChatGPT theo xác nhận của Anh. Tên Gemini trước đó là ghi nhầm, chưa xác định nguồn phát sinh. Chưa có lịch sử gốc để xác minh giờ, model, prompt nguyên văn hoặc từng thao tác tự làm; không khôi phục các khẳng định đó. Những ghi chú về Gemini trong evidence lịch sử phản ánh trạng thái trước đính chính này.
## Yêu cầu hoàn thiện hồ sơ
Prompt: “clean và tổng hợp lại để tạo PR bổ sung nhật ký AI đi, sau đó review PR của Minh luôn, và merge nếu approve”
AI dọn các ghi chú trung gian thành đính chính cuối nhất quán, cập nhật README/nhật ký/chỉ mục. Việc review #73/#74 được thực hiện riêng; trạng thái trong mục kiểm tra repo phía trên là mốc trước review.

## Bổ sung 17/11/2026 — báo cáo và PR hợp nhất
Prompt người dùng yêu cầu đồng bộ cách đặt tên, viết lại nội dung chèn báo cáo, xử lý các mục chưa chốt khi đã đủ dữ kiện và tạo PR cuối.
Codex soạn report/anh-report-content.md, ánh xạ ảnh DOCX theo SHA256, sửa request changes #75 và tổng hợp gallery vào bản bàn giao. Những phần thiếu thật sự (ảnh Git Anh/Khoa, ghép báo cáo cuối, ZIP) được nêu tách khỏi nội dung để dán, không ghi giả hoàn thành. git log của Anh được xuất thành txt để đối chiếu; không phải ảnh chụp Git.

## Điều chỉnh tổ chức source và báo cáo theo yêu cầu
Prompt: “sửa lại và sửa PR 78 giúp tôi”. Codex chuyển AdminUsersView từ admin sang preview/anh; sửa import/kiểm tra/tài liệu và tạo lại DOCX phần Anh theo nguồn mới. Không đổi logic nghiệp vụ hoặc nhân bản view. Compile độc lập vào output trống và kiểm bytecode để loại ảnh hưởng class cũ trong bin; kết quả kiểm tra được cập nhật trong PR.
