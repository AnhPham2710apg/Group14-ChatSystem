# Minh chứng sử dụng AI — Phạm Nhựt Anh, 24127014

Ngày 14/11/2026, người dùng xác nhận evidence văn bản được chấp nhận và yêu cầu lưu tương tự Minh. Markdown là văn bản đọc được trên GitHub; ảnh chat không phải điều kiện bắt buộc. Đây không phải trích dẫn thông báo riêng của giảng viên.

| File | Nội dung | Nguồn / giới hạn |
|---|---|---|
| [conversation-prompts-undated.md](conversation-prompts-undated.md) | 27 prompt nguyên văn được trích chọn | Hội thoại đang có; thiếu timestamp, không tự gán ngày giờ hoặc gọi là toàn bộ transcript |
| [session-2026-11-14-prompts.md](session-2026-11-14-prompts.md) | Prompt 14/11 và phạm vi xác nhận | Có ngày theo ứng dụng, không có giờ/phút từng tin |
| [V1-task.md](V1-task.md) | Tổng hợp yêu cầu công việc | Codex tổng hợp từ prompt, không phải nguyên văn spec gốc |
| [V1-result.md](V1-result.md) | Kết quả, commit/PR, kiểm chứng | Tách Codex thực hiện, Minh báo kết quả, người dùng quyết định |
| [pr63-review-result.md](pr63-review-result.md) | Review độc lập sửa chat của Minh | Build/runner đạt nhưng Shift+Tab và focus thành viên còn lỗi; request changes trên head 3ca4b86 |
| [2026-11-05-independent-v1.md](2026-11-05-independent-v1.md) | Ghi chép thao tác trợ lý checkpoint cũ | Tài liệu lịch sử, giữ giới hạn tại thời điểm ghi |

Nhật ký tổng hợp: [member1_24127014_anh-ai-log.md](../../ai-logs/member1_24127014_anh-ai-log.md). README gốc liên kết các tài liệu này để đi kèm ZIP.

## Quy ước đọc và bổ sung

- Ghi nhãn nguyên văn/trích chọn/tóm tắt. File prompt không chứa toàn bộ phản hồi/tool output; không giả là export đầy đủ.
- Không lấy giờ commit làm giờ chat; không khẳng định model chưa xác minh; không chép mã đăng nhập/thông tin xác thực.
- Test có phạm vi/commit và người thực hiện; snapshot UI hoặc fixture TEST ONLY không phải ảnh hội thoại gốc hay gói nộp cuối.
- Anh đọc và bổ sung phần tự học/tự chỉnh/kiểm chứng đúng thực tế; trợ lý không xác nhận thay trải nghiệm hoặc tỷ lệ đóng góp.

## Các phiên cũ còn cần đối chiếu

Gemini #001/#002 trong nhật ký là ghi chép cũ, chưa có lịch sử gốc để đối chiếu trong phiên này; hai ảnh dự kiến screenshot-001-tls-setup.png và screenshot-002-postgres-schema.png không có trong repo. Có thể bổ sung transcript văn bản thật nếu còn; không cần dựng ảnh. Prompt Codex V1 ở trên không thay lịch sử Gemini thiếu.

Ảnh lịch sử commit #28 vẫn lưu ở docs/v1/git-commits/anh; đó là loại minh chứng riêng.
