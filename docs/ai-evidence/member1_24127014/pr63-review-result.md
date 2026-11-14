# Review độc lập PR #63 — 14/11/2026

Nguồn: Codex đọc diff và chạy kiểm tra trong worktree riêng review-pr63 tại head `3ca4b8648f584d64dfc5052c5e5aa20cde0ea13d`. Không sửa source của Minh hoặc merge PR trong lượt review này. Đây là tổng hợp kết quả thực hiện, không phải nguyên văn transcript/terminal log.

## Kiểm tra đạt

- Maven JDK21 offline clean verify: BUILD SUCCESS, 27 source. Không có test suite nghiệp vụ Maven.
- verify-shared-ui.ps1 với SDK JavaFX Windows21.0.2 đầy đủ: AnhPreviewCheck 574 assertions, SharedUiCheck 38 checks, AdminStatsReviewCheck PASS; capture C01–C08 và 22 ảnh A hoàn tất.
- Probe JavaFX mở Stage/FXML thật, dispatch KeyEvent/MouseEvent: 7 ca dương đạt (có gợi ý; Tab thường nhận gợi ý; giữ focus composer; có cell thành viên; hai click không Ctrl chọn nhiều; tick phản ánh selection; click bỏ chọn).

Đây là event dispatch trong JavaFX, không phải tự động hóa phím/chuột OS native hoặc test DPI của Anh.

## Phát hiện tái hiện được

| Tình huống | Quan sát | Nguyên nhân / hướng sửa |
|---|---|---|
| Composer “Chào”, caret cuối có gợi ý; Shift+Tab | Text bị nối gợi ý, focus vẫn ở composer | Event filter chỉ kiểm tra TAB, không loại modifier; chỉ nhận Tab không Shift/Ctrl/Alt/Meta |
| Nhập tên nhóm, click row thành viên | Selection/tick đổi nhưng focus vẫn ở TextField tên | Filter consume MOUSE_PRESSED trước behavior; requestFocus ListView và focusModel row khi xử lý PRIMARY |
| Right-click row thành viên | Tick/selection cũng đổi | Filter không giới hạn nút chuột; bỏ qua non-PRIMARY |

[Review CHANGES_REQUESTED với hai inline comments](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/63#pullrequestreview-5904693826) đăng trên đúng head 3ca4b86. Chưa approve hoặc merge #63.

## Kiểm tra sau khi Minh sửa

1. Tab thường vẫn nhận gợi ý và giữ focus; Shift+Tab không sửa text và đi focus ngược. Ctrl/Alt/Meta+Tab không được handler completion nhận.
2. Gõ tên nhóm → click thành viên → Arrow/Space thao tác danh sách, không sửa ô tên; click nhiều hàng không Ctrl vẫn giữ lựa chọn.
3. Right-click không đổi tick; preselect từ Bạn bè, validation tên + ít nhất một thành viên và Hủy vẫn đúng.
4. Chạy lại runner UI; Minh kiểm tra native Windows các thao tác trên. Nếu đạt cần re-review head mới và hỏi chủ repo trước merge.

Không dùng kết quả của head cũ hoặc CI xanh để bỏ qua các phát hiện này. Phần báo cáo C05 theo UI checkbox chỉ chốt sau khi bản sửa được review/merge.
