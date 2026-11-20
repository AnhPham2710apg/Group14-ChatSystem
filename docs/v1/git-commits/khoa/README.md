# Ảnh lịch sử commit của Bùi Nguyễn Đăng Khoa

Khoa cung cấp ảnh terminal ngày 20/11/2026. Ảnh được sao chép nguyên file và đối chiếu SHA256 với bản gốc.

[khoa-commits-dev-1.png](khoa-commits-dev-1.png) hiển thị đủ 7 commit có tác giả `buikhoa130406`, không tính merge, tại mốc `dev` `cf0dc76`. Đối chiếu theo mã commit, ngày, tác giả và thông điệp với `git log` tại mốc này. [Bản văn đối chiếu](khoa-commits-dev.txt) lưu cùng thứ tự.

```powershell
git --no-pager log cf0dc76 --no-merges --author=buikhoa130406 --date=short --format="%h | %ad | %an | %s"
```

Phạm vi ảnh từ `898be7b` đến `447bd45`. Commit bổ sung hồ sơ này được tạo sau mốc ảnh. Khi đóng gói, kiểm tra ảnh có tại `git/khoa/` theo #81 và #82.
