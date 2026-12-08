# Bảng, AI thu gọn và control — 08/12/2026

Yêu cầu tiếp nối PR #208: chỉnh tỷ lệ cột và cuộn ngang, AI mặc định chỉ hiện icon, phân biệt nút/ô nhập/dropdown; ưu tiên rules của Thầy. Nhánh `fix/v2-ui-usability-20261208`, base `85333a1`. Không đổi backend, schema hoặc giá trị protocol.

## Đối chiếu rules trước khi sửa

| Nguồn đã đọc | Nội dung có liên quan | Phạm vi kết luận |
|---|---|---|
| Final Project.pdf, trang 2–5, đặc biệt trang 4 | V1: giao diện/DB, trọng số 20%; V2: toàn hệ thống chạy được, trọng số 80%; đủ các chức năng hai phân hệ, mã nguồn/JAR/config/script/báo cáo | 20%/80% là điểm, không phải tỷ lệ được đổi UI. Không thấy điều khoản giữ từng pixel V1 hoặc giới hạn phần trăm sửa giao diện trong đề này |
| Thông báo được lưu ở QUY ĐỊNH SỬ DỤNG AI.txt | Phải đọc hiểu, chịu trách nhiệm và khai báo dùng AI/kiến thức trong README của ZIP; thông báo dẫn tới guideline từ môn Tư duy tính toán | Cập nhật prompt/log và kết quả thật; không điền thay việc sinh viên đã hiểu hoặc tự kiểm |
| AI Usage Guidelines.pdf và Quy định sử dụng AI.pdf | Header là Computational Thinking/CS10014 | Ghi đúng nguồn; không biến hai tài liệu này thành quy định về tỷ lệ đổi UI Java |
| docs/UI-CSS-GUIDELINES.md và V1 control-outlines | Palette, shell, kiểu viền/spacing là quyết định thiết kế nội bộ và nghiệm thu trước của người dùng | Giữ palette/shell; yêu cầu mới cho phép tinh chỉnh control. Không gọi lựa chọn cũ của nhóm là lệnh của Thầy |

Đã hỏi thêm người dùng về yêu cầu riêng của Thầy. Người dùng trả lời nguyên văn: **“Không có yêu cầu riêng khác mà tôi biết”**. Đây không phải xác nhận trực tiếp từ giảng viên; kết luận giới hạn theo các tài liệu hiện có.

Không đưa nguyên bộ tài liệu học phần lên GitHub. Metadata ghi tên/hash tài liệu đã đọc; prompt trích chọn được lưu trong thư mục evidence của lượt này.

## Thiết kế và hành vi

- Giữ teal, rail xanh đậm, panel trắng, Segoe UI và điều hướng V1. Không làm lại nhận diện hoặc bỏ chức năng để hợp ảnh preview.
- `TableSizing` dùng độ rộng theo vai trò dữ liệu và đo tiêu đề có padding: ID gọn, tên/email/thời gian có chỗ đọc; cột có giới hạn hợp lý và vẫn kéo chỉnh được. Khi bảng không đủ chỗ, dùng policy không ép cột để TableView tự có thanh cuộn ngang; khi đủ chỗ, phân phối lại trong min/max. Cell dài có tooltip đầy đủ. Áp dụng Users, Logins, Friends, Registrations và M2 Activity/Spam/Groups/Members, kể cả cột mã hóa tự tạo.
- AI mặc định chỉ có icon có tooltip/accessible text. Panel ẩn cả `visible` và `managed`, nên không giữ khoảng trống. Mở icon không lấy context/gọi LLM; generate vẫn cần chọn chức năng và xác nhận nội dung. Thu gọn giữ nguyên nháp, đóng consent và vô hiệu hóa kết quả cũ bằng revision. Cuộc gọi đã được gửi có thể vẫn chạy ở server; không nhận thu gọn là hủy được chi phí provider. E2EE/không có hội thoại/đóng phiên vẫn khóa AI.
- Nút phụ dùng nền nhạt/viền teal, nút chính teal đặc, thao tác nguy hiểm có nhãn và viền đỏ. Ô nhập nền trắng/viền trung tính; dropdown nền dịu và vùng mũi tên riêng. Có hover/focus/disabled; dialog dùng cùng phân biệt. Giữ nhận diện riêng của icon, rail, tab và nút gửi.

Các ảnh V1 lịch sử không bị ghi đè. Đây là cải thiện khả năng sử dụng trên thiết kế V1 theo yêu cầu mới, không phải tuyên bố Thầy đã duyệt mẫu mới.

## Kiểm và bằng chứng

Lượt đầu: CompletionUi45 và CodeAUi66 PASS trên PostgreSQL16/TLS/JavaFX thật, provider double. Có kiểm icon ban đầu thu gọn, mở không gọi provider, đóng consent không generate, nháp/late response, E2EE guard, thanh cuộn hiện khi bảng rộng và kéo tới cột cuối. Ảnh lượt đầu được giữ riêng trong log; không cộng số kiểm giữa các lượt thành số ca độc lập.

Lượt mở rộng kiểm đủ các bảng Admin bằng tiêu đề render thật và chụp từng trang; regression UI chung kiểm auth/profile/chat/DIRECT/GROUP/nhóm/spam/AI/fault. Số kiểm và kết quả cuối xem `run-metadata.json` và log cuối, không suy ra từ Maven compile. Không gọi SMTP/Gemini thật trong các regression này.

Các file ảnh/log/hash được lưu tại [evidence](../ai-evidence/member1_24127014/ui-usability-2026-12-08/). Lượt này không chứng nhận full RC/E2EE hoặc hoàn tất #202/#205. Không merge dev/main hay tự approve. Bản thử đang mở và DB của người dùng được giữ; cửa sổ build mới có thể dùng cùng Server/DB để so sánh mà không ghi đè nháp ở cửa sổ cũ.

## Ghi nhận AI và việc sinh viên cần tự kiểm

AI hỗ trợ đọc/đối chiếu tài liệu, đề xuất sửa các file UI, viết helper chia cột, chỉnh CSS và chạy kiểm tự động. Không gọi các thao tác đó là sinh viên tự tay làm. Trước nghiệm thu/nộp, thành viên cần review và giải thích được: constrained/unconstrained resize policy; visible khác managed; revision chặn callback cũ; icon mở UI khác consent gửi nội dung; thứ tự ưu tiên CSS và cách giữ focus rõ. Chưa tự đánh dấu phần hiểu bài hoặc nghiệm thu tay thay người dùng.

## Kết quả cuối

Quét secret cục bộ: 2.275 Git blobs, 725 working files và 738 archive members; không khớp hai secret đang cấu hình, không có Google-key pattern candidate, không bỏ qua file trong phạm vi đã chọn. Giới hạn được ghi rõ trong `secret-audit-results.json`; không chứng nhận mọi object trên GitHub/mọi file trên máy hoặc chính sách cloud key.

User/Admin role JAR mới khớp byte với build release và đã mở tới màn hình đăng nhập trên desktop. Packaged client PING qua TLS tới Server demo hiện có PASS. Giữ Server/DB/tài khoản hiện tại, không reset dữ liệu; người dùng tự đăng nhập để nghiệm thu tay. Lượt này không gửi email hoặc gọi Gemini thật.

Production `98b360015c7c973207246753527b04c368bb60fb`. UI chung259 PASS; tables/AI111 PASS; AI collapse46 PASS sau sửa trạng thái chờ cũ khi mở lại. Các lượt có ca trùng; không cộng tổng. Maven release BUILD SUCCESS; Architecture5184 + negative fixtures và ba role JAR PASS. Regression chung chạy trước bản sửa nhãn trạng thái idle cuối, được kiểm bổ sung bằng targeted46/111. Không có sửa server/protocol/schema/LiveDirectPane hoặc gọi provider thật.

![Bảng người dùng và control](../ai-evidence/member1_24127014/ui-usability-2026-12-08/screenshots/admin-controls-and-columns.png)

![Kéo ngang tới cột cuối](../ai-evidence/member1_24127014/ui-usability-2026-12-08/screenshots/admin-table-scroll-right.png)

![AI mặc định thu gọn](../ai-evidence/member1_24127014/ui-usability-2026-12-08/screenshots/chat-ai-collapsed.png)

![AI khi bật icon](../ai-evidence/member1_24127014/ui-usability-2026-12-08/screenshots/chat-ai-expanded.png)
