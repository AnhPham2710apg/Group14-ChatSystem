# Các chỗ sửa trong báo cáo V2 (phiên #031)

Bản gốc: `Bao-cao-V2-Nhom-14.docx` của Anh trên Drive (sửa lần cuối 12/12/2026). Đối chiếu với `dev` `6a4995a`. Claude Code sửa XML của file docx; Minh đọc lại bản đã sửa.

| Mục | Trước | Sau | Căn cứ trong repo |
|---|---|---|---|
| Chương 1, 6.1 | bản dựng `0b69e74` | gói `a618065` | bản phát hành `v2-source-a618065`, comment của Anh ở #138 |
| 3.1 sơ đồ | Account / Social / Chat / Llm / GroupClient | Account/Profile/Password/Social/Spam/Chat/Group/Key/Llm | `src/main/java/com/group14/user/services/` có 9 lớp `*Client` |
| 3.1 sơ đồ | ClientHandler | ClientConnection | không có lớp `ClientHandler`; có `server/network/ClientConnection.java` |
| Bảng 4.2 | `state (ACTIVE/LOCKED)` | `status (ACTIVE/LOCKED)` | cột `status` trong `script/01_create_database_postgres.sql` |
| Bảng 4.2 | ẩn tin (HIDE/CLEAR) | MESSAGES.HIDE / MESSAGES.CLEAR | `message_hidden` chỉ có `user_id, message_id`; hai action ở `MessageHandlers.java` |
| Bảng 1.2 | issue Minh đến #206 | thêm #232 | `gh issue list --assignee NguyenTienMinh2510` |
| 5.1 | `db.url=...chat_system_group14` | thêm `?characterEncoding=UTF-8`, thêm câu dẫn tới `README-RUN.md` | `release/config.properties`, gốc ZIP code |
| 5.2 | thanh trái (Chat, Bạn bè, Cài đặt/Hồ sơ); "Mở Cài đặt ... bấm Lưu" | Tin nhắn, Bạn bè, Nhóm, ảnh đại diện mở Hồ sơ; "bấm Lưu thông tin", "bấm Đổi mật khẩu" | `main-chat.fxml` (tooltip Tin nhắn, Bạn bè), `UserApp.java` nút `Nhóm`, `AccountFormController.java` ("Lưu thông tin", "Đổi mật khẩu"); không có chữ "Cài đặt" trong `src/main` |
| 5.2 trợ lý | "Chọn áp dụng" | "Bấm Dùng gợi ý" | `LlmComposer.java` |
| 6.1 | dịch vụ mô phỏng | ghi thêm "chưa gọi lại dịch vụ thật" | comment của Anh ở #138 |
| 6.2 | cây thư mục ZIP | thêm `README.md`, `README-RUN.md`, `SHA256SUMS.txt`, `docs/`; `script/` ghi thêm `v2-db.ps1`, `checks/` | nội dung hai ZIP `a618065` |
| Phụ lục | dòng Minh: phiên #029, PR #228 | phiên #030, PR #235 | `docs/ai-logs/member2_24127079_minh-ai-log.md` |
| Phụ lục | chỉ có P.1 (Anh) | thêm P.2 (Minh) | nội dung theo lựa chọn của Minh ngày 14/12 |

Định dạng: 13 ảnh minh họa thu về 85% để bỏ các trang trống, mục lục cập nhật bằng Word, bản cuối 16 trang.

Mười ba hình 5.1–5.13 đã được xem từng ảnh. Nội dung ảnh khớp chú thích, nhãn nút trong ảnh có trong code (`Cập nhật mật khẩu`, `Ẩn tin đã chọn`, `Xóa lịch sử phía tôi`, `Dấu vân tay thiết bị`, `Cấp khóa nhóm`, `Khóa tài khoản`, `Bỏ qua báo cáo`, `Tải / lọc`, `Áp dụng`, `Mọi hội thoại`, `Sửa văn phong`). Hình 5.4 chỉ chụp một cửa sổ UserApp dù chú thích nói hai tiến trình.
