# Ảnh commit cho thư mục git của Final V2

Ảnh xuất trực tiếp từ trường tác giả, ngày, mã và tiêu đề của Git. Ba ảnh gốc hiển thị mỗi ảnh tám commit thường gần nhất của tác giả tại mốc ef2f2ad, không phải ảnh giao diện GitHub. Không sửa nội dung commit hoặc dùng số commit để suy ra tỉ lệ đóng góp.

| Người thực hiện | Tác giả Git | Ảnh |
|---|---|---|
| Phạm Nhựt Anh | AnhPham | [anh-v2.png](anh-v2.png) |
| Nguyễn Tiến Minh | NguyenTienMinh2510 | [minh-v2.png](minh-v2.png) |
| Bùi Nguyễn Đăng Khoa | buikhoa130406 | [khoa-v2.png](khoa-v2.png) |

[Danh sách 150 commit](commits.tsv) được nhóm theo tác giả từ kết quả lệnh sau. Các commit mới chỉ bổ sung hồ sơ sau mốc này được theo dõi riêng.

```sh
git log ef2f2adde3f450d24c0932337240eb00fc4f1c5d --no-merges --since=2026-11-27T00:00:00+07:00 --format="%H%x09%aI%x09%an%x09%s"
```

## Bổ sung cho lần kiểm #232

[Ảnh từ Git](review-232.png) và [dữ liệu](review-232.tsv) gồm sáu commit của `git log ef2f2ad..9b6bd79` (gồm merge #233 vào nhánh #234) cùng một commit riêng `60e38f9` của Minh trên #228. Các commit này thuộc nhánh review, không cộng vào thống kê dev tại ef2f2ad.
