# Ảnh commit của Anh

Hiện có anh-commits-dev.txt là bản xuất từ git log dev, không phải ảnh Git. Để đáp ứng #28, chụp màn hình lịch sử thật qua GitHub hoặc terminal; giữ mã commit, tác giả, ngày và mô tả đọc được. Dùng anh-commits-dev-1.png, anh-commits-dev-2.png… như minh/minh-commits-dev-1.png.

Từ repo chạy:

```powershell
git log origin/dev --no-merges --author='Anh' --date=short --format='%h | %ad | %an | %s'
```

Đối chiếu cả hai tên tác giả thực tế Anh Pham và AnhPham. Không lấy ảnh render lại TXT làm screenshot gốc, không xóa commit khỏi lịch sử để vừa ảnh. Sau merge PR78, cập nhật ảnh từ dev nếu muốn gồm các commit mới. Nhận diện tác giả để ghi đóng góp, không suy tất cả dòng của một merge commit là do người merge viết.
