# T4: Nút "AI chỉnh câu" cho ô soạn tin (đề mục 11h)

> Spec tự đủ cho worker. Worker trong worktree mới không thấy file chưa commit.

## Bối cảnh
- **Thư mục làm việc bắt buộc: `C:\Users\Minh\Desktop\chatServer-t4`** (git worktree riêng, đã ở nhánh `feature/ai-rewrite-ui` tạo từ `origin/dev`). Việc đầu tiên: `cd` vào đó, chạy mọi lệnh ở đó. **Không đọc/sửa/commit gì trong `C:\Users\Minh\Desktop\chatServer`** và các thư mục `chatServer-t*` khác. **Không push.** Không commit file `T4-spec.md`.
- Repo: Chat System Nhóm 14, Java 21, JavaFX 21/FXML, Maven. V1 chỉ cần giao diện, chưa cần xử lý nghiệp vụ thật (đề trang 4).
- Đề, phân hệ User mục 11h: "Gọi LLM để chỉnh hoặc gợi ý chat cho người dùng." Phần **gợi ý** đã có (chữ mờ nội tuyến, nhấn Tab, `updateSuggestion()` trong `MainChatController`). Phần **chỉnh** chưa có: menu "Sao chép để sửa" (`editMessage()`) chỉ chép tin vào ô soạn, không phải AI.
- Minh đã yêu cầu: gợi ý AI phải nội tuyến, **không** có nút "gợi ý cả câu". Nút mới chỉ làm việc **chỉnh câu đang soạn**, không thay cơ chế gợi ý.
- File UI: `src/main/resources/com/group14/user/views/main-chat.fxml`, `src/main/java/com/group14/user/controllers/MainChatController.java`, `src/main/resources/com/group14/user/styles/user-style.css` (dùng token trong `common/styles/tokens.css`: `-brand-primary`, `-text-secondary`, `-surface-subtle`...). Dialog trong app luôn đi qua helper `styled()` của controller (CSS chung, nút tiếng Việt, căn giữa cửa sổ).

## Mục tiêu
1. Thêm một nút icon nhỏ "AI chỉnh câu" trong `composer-box` (giữa ô nhập và nút gửi), dùng `SVGPath` giống các icon hiện có (ví dụ hình ngôi sao lấp lánh), có `Tooltip` "AI chỉnh câu (minh họa)" và `accessibleText`. Nút **chỉ hiện** (`visible` + `managed`) khi ô soạn có chữ (sau `trim()`).
2. Bấm nút mở dialog (qua `styled()`) gồm: bản gốc (chỉ đọc), 2–3 lựa chọn giọng văn bằng `ToggleButton`/`RadioButton` (ví dụ "Lịch sự", "Ngắn gọn", "Sửa chính tả"), ô kết quả AI (đổi theo lựa chọn, dữ liệu mẫu tạo cục bộ, ghi rõ "minh họa, chưa gọi LLM"), nút "Dùng bản này" và "Hủy". "Dùng bản này" thay nội dung ô soạn và đặt con trỏ cuối; "Hủy" giữ nguyên.
3. Ít code nhất: kết quả mẫu là biến đổi chuỗi đơn giản (ví dụ thêm lời chào lịch sự, cắt ngắn, viết hoa chữ đầu + thêm dấu câu). Không gọi mạng, không thêm thư viện.
4. Không đổi hành vi khác (gợi ý Tab, gửi tin, menu tin nhắn).
5. Chụp 2 ảnh mới vào `docs/screenshots/user/`: `c17-ai-chinh-cau-nut.png` (ô soạn có chữ, thấy nút) và `c18-ai-chinh-cau-dialog.png` (dialog mở). Kích thước cửa sổ như ảnh cũ (xem `UserApp`). Dùng chương trình chụp tạm đặt **ngoài repo** (thư mục `%TEMP%`), `Scene.snapshot` hoặc `Node.snapshot` rồi `ImageIO`/`SwingFXUtils` hoặc `PixelReader` ghi PNG. JavaFX bản có DLL native: `%USERPROFILE%\.m2\repository\org\openjfx\javafx-{base,controls,fxml,graphics}\21.0.2\*-21.0.2-win.jar` (SDK trong `lib/` **thiếu** DLL native, không render được). Nếu môi trường không render được, ghi rõ lỗi trong kết quả và **không** tạo ảnh giả.

## Skill nên dùng
- Luôn bật: `caveman` (chat ngắn; code, commit, `results/` viết đầy đủ) và `ponytail` (ít code nhất; không cắt xử lý chuỗi rỗng/null).
- UI: giữ nguyên ngôn ngữ thiết kế hiện có (teal + xám, icon SVG nét mảnh); không thêm màu hex mới nếu đã có token.
- `superpowers:verification-before-completion` trước khi báo xong.

## Được sửa
- `src/main/resources/com/group14/user/views/main-chat.fxml`
- `src/main/java/com/group14/user/controllers/MainChatController.java`
- `src/main/resources/com/group14/user/styles/user-style.css`
- Thêm 2 ảnh `docs/screenshots/user/c17-*.png`, `c18-*.png`
- `results/T4.md` (tạo mới, **không commit**; để ở thư mục worktree)

## Không được đụng
- `src/main/java/com/group14/common/`, `src/main/resources/com/group14/common/`, file của Anh/Khoa (`preview/`, `social-*`, `spam-*`, `admin/`), `docs/` ngoài 2 ảnh mới, ảnh cũ `c01`–`c16`, `script/`.

## Tiêu chí xong
- [ ] Nút ẩn khi ô soạn trống/toàn khoảng trắng, hiện khi có chữ; bấm mở dialog; "Dùng bản này" thay ô soạn; "Hủy" không đổi.
- [ ] `scripts\compile.bat` exit 0 (hoặc `mvn --batch-mode --no-transfer-progress clean verify` nếu có Maven). Exit khác 0 = task thất bại.
- [ ] Có 2 ảnh thật c17, c18 hoặc ghi rõ vì sao không chụp được.
- [ ] Commit trên `feature/ai-rewrite-ui` (không push), message tiếng Anh dạng `feat(user-ui): ...`, **không** có dòng Co-Authored-By hay "Generated with". `results/T4.md` không nằm trong commit.

## Cách kiểm tra
`scripts\compile.bat`; chạy chương trình chụp tạm để mở `main-chat.fxml`, gõ chữ vào `messageInput`, kiểm tra nút hiện, mở dialog, chụp ảnh. Ghi lệnh và output thật vào `results/T4.md`.

## Bàn giao
Ghi `results/T4.md`: đã làm gì, file đổi, lệnh kiểm tra + output thật, vấn đề còn lại, và mục **"Giải thích cho vấn đáp"** (giải thích từng đoạn code mới bằng lời dễ hiểu để Minh tự trình bày). Commit, gửi `worker_done`.
