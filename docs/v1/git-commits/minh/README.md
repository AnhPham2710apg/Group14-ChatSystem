# Ảnh lịch sử commit của Nguyễn Tiến Minh

Ngày 20/11/2026, theo yêu cầu của Minh, trợ lý AI (Claude Code qua Orca, bot `chatServer`) gõ lệnh trong Windows Terminal trên máy Minh, tại thư mục `C:\Users\Minh\Desktop\chatServer`, rồi chụp màn hình. Ảnh được sao chép nguyên file, không chỉnh sửa. Cách làm này khác với Anh và Khoa, hai bạn tự chụp ảnh của mình.

[minh-commits-dev-1.png](minh-commits-dev-1.png) và [minh-commits-dev-2.png](minh-commits-dev-2.png) hiển thị đủ 42 commit có tác giả `NguyenTienMinh2510`, không tính merge, tại mốc `dev` `5d4f179`:

- Ảnh 1 chứa 21 dòng đầu, từ `86e2c96` đến `f100206`, lệnh nối thêm `| Select-Object -First 21`.
- Ảnh 2 chứa 21 dòng sau, từ `f22fa0a` đến `cbc9d6f`, lệnh nối thêm `| Select-Object -Skip 21`.

Đã đối chiếu mã commit, ngày, tác giả và thông điệp của từng dòng với `git log` tại mốc này. [Bản văn đối chiếu](minh-commits-dev.txt) giữ cùng thứ tự. Trong ảnh, dòng lệnh bị cắt ở mép phải, và thông điệp dài của `3ca4b86` và `dff410e` cũng bị cắt. Bản văn có đủ nội dung.

```powershell
git --no-pager log 5d4f179 --no-merges --author=NguyenTienMinh2510 --date=short --format="%h | %ad | %an | %s"
```

Ảnh bao gồm các commit từ `cbc9d6f` (04/11/2026) đến `86e2c96` (20/11/2026). Commit bổ sung hồ sơ này được tạo sau mốc ảnh. Ảnh GitHub cũ (thêm ở `93b0691`, PR #77, mốc `8228b13`, 32 commit) đã được thay bằng hai ảnh terminal này. Khi đóng gói, ảnh nằm tại `git/minh/` theo #82.
