# T1: Review chéo UI chat User (#25, #26) do Claude viết lại

> Spec tự đủ. Việc REVIEW, không sửa code.

## Bối cảnh
- Repo: Chat System Nhóm 14, Java 21, JavaFX 21/FXML, Maven. Thư mục làm việc: `C:\Users\Minh\Desktop\chatServer` (worktree hiện tại, thay đổi CHƯA commit).
- V1 chỉ yêu cầu giao diện với dữ liệu mẫu; realtime, lưu trữ, gọi API LLM thuộc V2.
- Issue #25: chat cá nhân, trạng thái online/offline, xóa lịch sử (toàn bộ / một hoặc nhiều dòng), tìm kiếm trong một hội thoại và trên tất cả hội thoại, AI chỉnh/gợi ý tin nhắn. AI là gợi ý NỘI TUYẾN (chữ mờ phía sau, Tab để nhận), không phải nút gợi ý cả câu.
- Issue #26: tạo nhóm (chọn ít nhất 1 thành viên), đổi tên, thêm thành viên, gán admin, xóa thành viên, chat nhóm, nhãn trạng thái mã hóa.
- Quy ước nhóm: `docs/UI-CSS-GUIDELINES.md`, `docs/NAMING_CONVENTIONS.md`. Token màu chung: `src/main/resources/com/group14/common/styles/tokens.css`.

## Phạm vi review (xem bằng `git diff` cho các file này)
- `src/main/java/com/group14/user/controllers/MainChatController.java`
- `src/main/java/com/group14/user/UserApp.java`
- `src/main/resources/com/group14/user/views/main-chat.fxml`
- `src/main/resources/com/group14/user/styles/user-style.css`

## Cần tìm
1. Lỗi đúng/sai: NPE, sai chỉ số, listener lặp, trạng thái lệch khi đổi hội thoại/lọc/tìm kiếm, fx:id hoặc onAction trong FXML không khớp controller, selector CSS JavaFX không hợp lệ hoặc không có tác dụng.
2. Thiếu so với #25/#26 ở mức giao diện.
3. Vi phạm quy ước nhóm (đặt tên, màu inline trong controller, token).
4. Code thừa có thể bỏ (ponytail-review). Không đề xuất thêm abstraction.

## Skill nên dùng
- Luôn bật: `caveman` (chat ngắn; `results/` viết đầy đủ) và `ponytail`.
- `superpowers:requesting-code-review` hoặc `ponytail-review`; `graphify` nếu cần hiểu luồng.

## Được sửa
- Chỉ tạo `results/T1.md`.

## Không được đụng
- Mọi file khác. Không commit, không push, không chạy `git add`/`git stash`/`git checkout`.

## Cách kiểm tra
- Biên dịch (không ghi vào `bin/`):
  `javac --module-path lib/javafx-sdk-21.0.2/lib --add-modules javafx.controls,javafx.fxml -cp lib/postgresql-42.7.2.jar -d <thư mục tạm ngoài repo> $(find src/main/java -name '*.java')`
- Exit code khác 0 thì ghi là phát hiện mức cao. Review vẫn là đầu ra chính.

## Bàn giao
Ghi `results/T1.md` theo `results/_TEMPLATE.md`. Mục "Đã làm" thay bằng bảng phát hiện: `file:dòng | mức (cao/trung/thấp) | vấn đề | đề xuất sửa`. Ghi rõ lệnh biên dịch đã chạy và kết quả thật. Gửi `worker_done`.
