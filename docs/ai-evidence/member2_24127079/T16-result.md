# T16 · Review #217, #218, #220

scripts/package-release.ps1:31 P2: Trên filesystem phân biệt hoa thường, `-notcontains` chấp nhận file khác hoa thường với tên trong allowlist. Script vẫn giữ file đó bên cạnh hai store chuẩn. Dùng so sánh phân biệt hoa thường cho cả hai lượt kiểm inventory. [PowerShell comparison operators](https://learn.microsoft.com/powershell/module/microsoft.powershell.core/about/about_comparison_operators?view=powershell-7#common-features)

scripts/package-release.ps1:55 P2: Khi dùng lại `OutDir`, script xóa toàn bộ `lib/` cũ, kể cả file người dùng thêm vào, trước khi biết bản sao mới có thành công hay không. Đóng gói vào thư mục staging mới hoặc từ chối thư mục đích có `lib/` chưa được xác nhận là đầu ra do script quản lý.

scripts/package-release.ps1:60 P2: Kiểm tra reparse point chỉ áp dụng cho thư mục, nên một store trong allowlist có thể là symlink. Trên Windows PowerShell 5.1, thao tác chép đè đi theo symlink đích và có thể ghi đè dữ liệu ngoài `OutDir`. Kiểm tra file đích trước khi ghi và yêu cầu hai store đầu ra là file thường. [Microsoft Win32 CopyFile](https://learn.microsoft.com/en-us/windows/win32/fileio/symbolic-link-effects-on-file-systems-functions#copyfile-and-copyfiletransacted)

## #217 và #218

- **#217.** `GROUP_KEYS.MINE` yêu cầu người gọi đang là thành viên và chỉ đọc envelope khớp cả user lẫn thiết bị trong snapshot. Thành viên mới và người vào lại sau thời gian vắng không có snapshot ở epoch tương ứng. Recipient bị thu hồi bị lọc, còn `PENDING` bị loại theo trạng thái. `PUBLISH` lưu envelope và kích hoạt epoch trong cùng giao dịch.
- **#218.** Kiểm tra session, membership, participant, nhóm đóng và chủ nhóm khả dụng diễn ra trước khi tra nonce. Truy vấn theo người gửi và nonce, rồi `duplicate()` từ chối nếu khác hội thoại. Truy vấn nonce là `SELECT` thường, nên thứ tự khóa hàng khi ghi tin vẫn là `users` → `chat_groups FOR SHARE` → `conversations` → `group_key_epochs` → `messages`.

## Kiểm chứng

- `a7c4220`: `E2eeDeviceCheck` chạy qua TLS và PostgreSQL 16.16, đạt 57 kiểm tra. Giữ test mới và dùng riêng `GroupEpochDao` của commit cha thì exit 1 tại assertion rejoin, dòng 173.
- `e6d21bd`: `E2eeSendCheck` chạy qua cùng loại môi trường, đạt 46 kiểm tra. Giữ test mới và dùng riêng `SendMessageService` của commit cha thì exit 1 tại lượt gửi lại tin mã hóa sau khi tắt mã hóa, dòng 192. Lần chạy đối chứng dừng tại đó nên ca gửi lại tin thường chỉ được chạy trên commit đã sửa.
- `f63f3a3`: smoke test Windows với `-SkipBuild` trong thư mục tạm cho đúng hai store với checksum khớp nguồn. File lạ thông thường trong `certs/` bị từ chối trước khi ghi đầu ra và được giữ nguyên. Ba finding trên dựa vào đọc mã, kiểm tra toán tử PowerShell và xác nhận chuỗi gọi `Copy-Item` trên Windows PowerShell 5.1. Các tình huống lỗi đóng gói chưa được chạy end-to-end.
