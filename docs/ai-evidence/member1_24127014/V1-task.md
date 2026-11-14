# Công việc Anh giao Codex trong giai đoạn V1

Đây là **bản tổng hợp yêu cầu**, được soạn ngày 14/11/2026 từ hai file prompt đi kèm; không phải nguyên văn một prompt hoặc spec từng gửi cho worker. Các câu nguyên văn nằm tại [prompt chưa xác định ngày](conversation-prompts-undated.md) và [prompt 14/11](session-2026-11-14-prompts.md).

| Cụm công việc | Yêu cầu của người dùng | Đầu ra cần có / giới hạn |
|---|---|---|
| Repo và kế hoạch | Đọc README/đề, đối chiếu task Anh và task chung, review PR/comment/Project | Phân biệt V1 và V2, cập nhật đúng bằng chứng và phân công, không coi draft là nghiệm thu |
| UI phần A | JavaFX tương thích dev, cửa sổ hợp desktop, căn chỉnh mọi form và nhóm mật khẩu/xác nhận | Source/FXML/CSS, kiểm tra bố cục, preview để người dùng xem; báo rõ phần cần test tay |
| Review | Kiểm tra kỹ code và tài liệu, tham chiếu Final Project; có yêu cầu review bởi subagent giảng viên | Nhận xét dựa source/đề, không coi nhận xét trợ lý là điểm chấm chính thức |
| DB | Chia nhỏ #20 cho ba người, làm #47, chuẩn bị tích hợp toàn hệ thống | Contract/DDL/check miền A; chốt quyết định liên miền trước sửa script chính #51; PG16 sạch và review #52 |
| Theme chung | Đọc UI Minh và Khoa, đồng bộ ba cụm và sửa lỗi review | Shared CSS/dialog/shell, giữ composer, sizing thích ứng; không trộn backend V2 |
| Hồ sơ V1 | Ma trận màn hình, báo cáo, evidence, công cụ ZIP | Đúng source/ảnh/commit, không dựng báo cáo/ảnh Git hoặc tự đánh giá thay thành viên |
| GitHub | Comment/request/assign khi cần; merge những PR đạt sau khi hỏi | Ngày 14/11 người dùng đồng ý riêng #59/#60/#56/#61 → dev; #53/#62/main tiếp tục chờ |
| Evidence văn bản | Làm như Minh, dùng file văn bản được người dùng xác nhận chấp nhận | Prompt có nguồn, task/result tách rõ, không bịa timestamp hoặc lịch sử Gemini thiếu |

Không thực hiện DAO/socket/email/LLM/E2EE thật như điều kiện hoàn tất V1. Bản nộp V1 phải giữ tag/ZIP riêng trước tích hợp V2.
