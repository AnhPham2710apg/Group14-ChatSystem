# Ảnh commit thật cho gói V1

Mỗi thành viên tự chụp lịch sử commit thật, thể hiện tài khoản, mã commit và phần việc:

- Phạm Nhựt Anh: `docs/v1/git-commits/anh/`.
- Nguyễn Tiến Minh: `docs/v1/git-commits/minh/`.
- Bùi Nguyễn Đăng Khoa: `docs/v1/git-commits/khoa/`.

Tự tạo thư mục của mình khi thêm ảnh. Dùng PNG, JPG/JPEG, GIF, BMP hoặc WebP; có thể dùng thư mục con. Không tạo hoặc chỉnh ảnh để giả bằng chứng. Script chỉ kiểm tra file và cấu trúc, cả nhóm phải đối chiếu ảnh với lịch sử Git thật (#28).

Từ gốc repo, chạy `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -DryRun` để kiểm kê. Đóng gói thật: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\package-v1.ps1 -Report C:\duong-dan\BaoCao-V1.pdf`. README khai báo AI được chép từ README.md gốc repo vào gốc ZIP; nhóm phải hoàn thiện nội dung trước khi nộp.
