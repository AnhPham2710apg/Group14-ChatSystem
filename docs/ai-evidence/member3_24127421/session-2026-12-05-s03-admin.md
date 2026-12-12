# Review S03 và kiểm Admin — 05/12/2026

Khoa đồng ý review PR #176 và kiểm phần Admin trên bản tích hợp #178. Codex desktop kiểm hai commit trong hai worktree riêng, trên JDK 21 và PostgreSQL 16 tạm.

## Review S03

- PR #176 tại `6388c3ad69282a14ef03ce62675135b758ce5137`. Codex đối chiếu thứ tự khóa theo ID, giao dịch ghi block và xóa quan hệ, quyền theo chiều block và thông báo sau commit.
- `BlockCheck` 110, `FriendshipCheck` 138, `SocialDirectoryCheck` 169 và `BlockChatCheck` 25 đạt. Bộ cuối dùng đăng nhập thật qua TLS với C01/C02 pin tại `ebdac421`. CI GitHub trên head của PR đạt 2/2. [Approve đã gửi](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/176#pullrequestreview-6200739613)
- Khi tích hợp, chạy lại bộ kiểm block/chat với đúng commit C01/C02 trong bản bàn giao.

## Admin trên bản tích hợp của Anh

- PR #178 tại `c6f8f0c9d4fccc222be4b24b589ced67ce1eb7e8`. `AdminM1Check` 21, `AdminNetworkCheck` 6, `SessionRevocationCheck` 81, `RevocationUiCheck` 38 và `CompletionUiCheck` 40 đạt. Luồng giao diện kiểm thao tác Admin làm hai cửa sổ User mất phiên cũ, mở khóa không phục hồi phiên và tài khoản hợp lệ có thể đăng nhập lại. [Bản tích hợp #178](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/178)
- `AcceptanceCheck` đạt 18 ca trên bộ xử lý của server thật, gồm đổi mật khẩu Admin làm mất hiệu lực yêu cầu đặt lại trước đó, khóa tài khoản vô hiệu hóa kết quả AI trả muộn, và xóa mềm loại tài khoản khỏi danh sách bạn bè. Bộ kiểm thay mailer và nhà cung cấp AI bằng thành phần mô phỏng.
- Log PostgreSQL/TLS và JavaFX lưu dưới `target` trong hai worktree kiểm thử. Các lượt chạy là kiểm tự động do Codex thực hiện. R04 vẫn cần kiểm các ứng dụng chạy từ ZIP/JAR trên bản bàn giao của nhóm. [R04 #135](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/135)
