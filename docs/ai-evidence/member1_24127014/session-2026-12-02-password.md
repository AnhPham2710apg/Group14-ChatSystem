# 02/12/2026 — A05 đổi mật khẩu (#97)

Evidence tóm tắt theo hội thoại Codex Desktop, OpenAI Codex/ChatGPT. Ngày theo Asia/Bangkok; không suy model/giờ prompt từ commit.

## Prompt trích chọn nguyên văn

“Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp” và “ok do it”. Kế hoạch đã duyệt gồm sửa auth, đồng bộ profile rồi làm #97. Anh yêu cầu được hỏi trước khi merge dev/main.

## Trợ lý thực hiện

Tách nhánh feature/v2-account-password từ nền #161, giữ PR #161 chỉ phần hồ sơ. Thêm request/service/handler/DAO cho ACCOUNT.CHANGE_PASSWORD, kiểm current password và version dưới khóa cuối, commit rồi revokeAll. Nối PasswordClient và form JavaFX bằng account FXML dùng chung; giữ API cũ của Submission bằng constructor tương thích. Thêm PasswordChangeCheck, mở rộng AccountUiCheck/runner/CI, tài liệu API và ma trận nghiệm thu A05.

## Kết quả đã kiểm

- PG16 tạm + TLS + JavaFX Windows thật, JDK21: JDBC23/Registration97/Authentication100/Lifecycle13/Network171/Profile75/PasswordChange50/AccountUi52 PASS.
- PasswordChange50 gồm validation/72byte, mật khẩu có khoảng trắng, BCrypt12, cũ sai/mới đúng, hai lần đổi tranh khóa, tài khoản bị khóa khi đổi đang chờ, JSON giả quyền, hai socket và lỗi commit rollback không revoke.
- UI52 gồm mở/hủy form, confirm sai, current sai, clear các ô mật khẩu, pending, event đưa về login và đăng nhập lại bằng mật khẩu mới.
- Bộ kiểm cố ý tạo lỗi deferred commit SQLState42501 để xác nhận rollback. Không dùng dữ liệu DB cá nhân.
- Maven verify, SDK compile63 source, ApplicationFlow40 và SharedUi32 PASS; ảnh regression sinh trong target riêng.

Đây là công việc và kiểm tự động của trợ lý. Anh duyệt kế hoạch; không tự gán rằng Anh đã đọc/tự viết các lớp mới, đã test tay hoặc đã tự đánh giá kiến thức. Kiểm tay bàn phím/resize/hai cửa sổ ở docs/v2/account-password.md để Anh xác nhận. Chưa merge dev/main. Các việc #98/#99 đầy đủ/social/LLM tiếp tục theo issue, không tính là hoàn thành trong phiên A05.
