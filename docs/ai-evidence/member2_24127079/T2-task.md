# T2: Sửa các phát hiện review T1 trong MainChatController

> Spec tự đủ. Báo cáo review gốc: `results/T1.md`.

## Bối cảnh
- Repo: Chat System Nhóm 14, Java 21, JavaFX 21/FXML. Thư mục làm việc: `C:\Users\Minh\Desktop\chatServer` (worktree hiện tại trên `main`, có thay đổi CHƯA commit của Minh).
- V1 chỉ cần giao diện với dữ liệu mẫu trong phiên chạy; quyền/thành viên thật thuộc V2.
- Controller: `src/main/java/com/group14/user/controllers/MainChatController.java`. Dữ liệu mẫu nằm trong các field `conversations`, `messages`, `encryptedGroups`, `online`, `lastTimes`, `unread`, `pinnedMessages`. Mọi dialog phải đi qua helper `styled(...)` có sẵn.

## Mục tiêu: sửa đúng 6 mục (theo số trong `results/T1.md`)
1. **Đổi tên nhóm** (`handleRenameGroup`): lấy kết quả dialog. Tên mới không rỗng và chưa trùng thì đổi trong phiên. Đổi phần tử trong `conversations`, chuyển dữ liệu của khóa cũ sang khóa mới trong `messages`, `encryptedGroups`, `pinnedMessages`, `lastTimes`/`unread` nếu có, và cả map số thành viên ở mục 5. Tên nhóm vẫn bắt đầu bằng `"Nhóm "` (vì `isGroup()` dựa vào tiền tố này). Chọn lại nhóm sau khi đổi tên.
3. **Bộ lọc không có kết quả** (`applyFilter`, nhánh danh sách rỗng): ẩn panel thông tin (`detailsPane`), ẩn `encryptionChip`, `pinnedBar`, `chatStatusDot`, đặt avatar header thành trống. Khi chọn lại hội thoại, `showConversation` khôi phục bình thường. Panel phải theo trạng thái `detailsToggle`.
4. **Xóa tin** (`handleSelectMessages`, `handleClearHistory`): gọi `conversationListView.refresh()` sau khi xóa thành công.
5. **Số thành viên nhóm**: thêm một `Map<String, Integer>` số thành viên (nhóm mẫu "Nhóm Đồ Án Nhóm 14" = 3). Khi tạo nhóm, lưu số = số người được chọn + 1 (chính mình). `statusLabel` và `detailDescription` của nhóm hiển thị theo số này. Bỏ cụm "2 đang trực tuyến" nếu không tính được. `memberPreview` vẫn chỉ hiện cho nhóm mẫu như hiện tại.
6. **Ô soạn khi chuyển hội thoại** (`showConversation`): xóa `messageInput` và gợi ý nội tuyến (`clearSuggestion()`).
7. **Menu tin nhắn**: đổi nhãn "Chỉnh sửa câu" thành "Sao chép để sửa". Đổi tiêu đề/header dialog cho khớp. Bỏ tham số hoặc code không dùng nếu có.

KHÔNG làm mục 2 (lưu thành viên/vai trò, nút thêm/gán admin/xóa): để V2.

## Skill nên dùng
- Luôn bật: `caveman`, `ponytail` (sửa ít code nhất; không thêm class/abstraction mới).
- `andrej-karpathy-skills:karpathy-guidelines` (sửa đúng chỗ), `superpowers:verification-before-completion`.

## Được sửa
- `src/main/java/com/group14/user/controllers/MainChatController.java`
- Tạo `results/T2.md`

## Không được đụng
- FXML, CSS, mọi file khác. Không đổi format, không đổi tên field/method không liên quan.
- Không `git add`/`commit`/`stash`/`checkout`/`push`. Minh sẽ commit sau khi review.

## Tiêu chí xong
- [ ] 6 mục trên được sửa, mỗi mục chỉ ra dòng thay đổi trong `results/T2.md`.
- [ ] Biên dịch exit code 0:
  `javac --module-path lib/javafx-sdk-21.0.2/lib --add-modules javafx.controls,javafx.fxml -cp lib/postgresql-42.7.2.jar -d <thư mục tạm ngoài repo> <mọi file .java trong src/main/java>`
- [ ] `git diff --check -- src` không báo lỗi.

## Bàn giao
Ghi `results/T2.md` theo `results/_TEMPLATE.md`, có mục "Giải thích cho vấn đáp". Ghi lệnh và kết quả thật. Gửi `worker_done`.
