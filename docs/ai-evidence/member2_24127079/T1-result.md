# Kết quả T1: Review chéo UI chat User (#25, #26)

- Worker: Codex qua Orca.
- Thời gian bắt đầu / kết thúc (giờ VN): 2026-11-04 21:48:00 / 2026-11-04 21:48:18 +07:00.
- Nhánh / commit: `main` / `ed975bf` (các thay đổi được review chưa commit).

## Đã làm

Đã đọc diff bốn file được giao, đối chiếu controller, FXML và quy ước nhóm. Dữ liệu V1 chỉ cần tồn tại trong phiên; các phát hiện dưới đây đánh giá hành vi giao diện theo phạm vi đó.

| File:dòng | Mức | Vấn đề | Đề xuất sửa |
|---|---|---|---|
| `src/main/java/com/group14/user/controllers/MainChatController.java:371` | Cao | Hộp thoại đổi tên bỏ qua kết quả `showAndWait()`. Nhập tên mới và xác nhận không thay đổi tên nhóm, trái yêu cầu #26. | Nhận tên hợp lệ, cập nhật danh sách và chuyển dữ liệu của nhóm sang khóa mới trong phiên. |
| `src/main/java/com/group14/user/controllers/MainChatController.java:362` | Cao | Thành viên được chọn khi tạo nhóm chỉ dùng để kiểm tra hợp lệ rồi bị bỏ; `handleMembers` luôn hiển thị cùng ba người ở dòng 374. Các nút thêm, gán admin, xóa ở dòng 377 chỉ hiện thông báo V2. Do đó không thể thực hiện các thao tác giao diện #26 ngay cả với dữ liệu mẫu. | Lưu danh sách thành viên và vai trò theo từng nhóm trong phiên, rồi cho các nút cập nhật danh sách đó. |
| `src/main/java/com/group14/user/controllers/MainChatController.java:318` | Trung | Khi bộ lọc không có kết quả, chỉ xóa tin và đổi hai nhãn; thông tin chi tiết, trạng thái mã hóa, ghim, avatar và nút thao tác của hội thoại trước vẫn còn. Người dùng thấy thông tin nhóm cũ dù không còn hội thoại được chọn. | Xóa hoặc ẩn toàn bộ trạng thái chi tiết và vô hiệu thao tác khi `current()` là null; khôi phục khi chọn hội thoại. |
| `src/main/java/com/group14/user/controllers/MainChatController.java:349` | Trung | Xóa một hoặc nhiều tin chỉ gọi `renderMessages()`, không refresh danh sách hội thoại; xóa toàn bộ ở dòng 357 cũng vậy. Nếu xóa tin cuối, bản xem trước bên trái vẫn có thể hiển thị tin đã xóa đến khi danh sách được refresh. | Gọi `conversationListView.refresh()` sau khi xóa thành công. |
| `src/main/java/com/group14/user/controllers/MainChatController.java:142` | Trung | Mọi nhóm đều hiện “3 thành viên · 2 đang trực tuyến” và “Tạo bởi Phạm Nhựt Anh · 3 thành viên”, kể cả nhóm vừa tạo chỉ chọn một thành viên; nhóm mới còn không có danh sách thành viên ở dòng 155. | Hiển thị thông tin theo dữ liệu mẫu thực tế của từng nhóm. |
| `src/main/java/com/group14/user/controllers/MainChatController.java:158` | Trung | Đổi hội thoại xóa trạng thái trả lời và tệp đính kèm nhưng giữ nguyên `messageInput`. Nội dung đang soạn ở A xuất hiện ở B và có thể bị gửi nhầm sang B. | Giữ bản nháp theo hội thoại hoặc xóa ô soạn khi chuyển hội thoại, theo hành vi nhóm thống nhất. |
| `src/main/java/com/group14/user/controllers/MainChatController.java:282` | Thấp | `editMessage` nhận `index` và đọc tin, nhưng không sửa tin đó; nó chỉ chép nội dung vào ô soạn. Nhãn “Chỉnh sửa câu” dễ khiến người dùng tưởng tin cũ được sửa, và đây không phải chức năng AI chỉnh nội dung ô soạn. | Đặt tên rõ là sao chép nội dung vào ô soạn hoặc thực hiện chỉnh nội dung dự thảo theo #25; bỏ tham số/code không cần nếu không sửa tin cũ. |

Không thấy màu inline trong controller ở phần đã review. CSS có màu cụ thể riêng màn hình; không đề nghị sửa token chung khi chưa phối hợp nhóm. Không khẳng định selector CSS hoặc FXML đã hoạt động lúc chạy vì chưa mở ứng dụng.

## File đổi

- `results/T1.md`: báo cáo review; không sửa code.

## Kiểm tra (lệnh thật + kết quả thật)

```powershell
$outDir = Join-Path $env:TEMP ('chatserver-t1-' + [guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $outDir | Out-Null
$sources = @(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName })
& javac --module-path lib/javafx-sdk-21.0.2/lib --add-modules javafx.controls,javafx.fxml -cp lib/postgresql-42.7.2.jar -d $outDir $sources
$LASTEXITCODE
# 0; output: C:\Users\Minh\AppData\Local\Temp\chatserver-t1-428f44f0-84be-4674-b072-ad8b160d6987
```

Lệnh PowerShell tương đương lệnh trong spec, biên dịch toàn bộ file Java vào thư mục tạm ngoài repo. `git status --short` cho thấy worktree đã có thay đổi trước review; không thay đổi các file đó.

## Vấn đề còn lại

- Cần sửa các phát hiện và kiểm tra lại bằng giao diện JavaFX; `javac` không kiểm chứng FXML, CSS hoặc nghiệp vụ.
- Chưa chạy ứng dụng hay kiểm tra thủ công các thao tác; nhận định dựa trên đọc mã.

## Giải thích cho vấn đáp

Danh sách hội thoại và tin nhắn dùng bộ nhớ trong phiên, nên thao tác V1 vẫn có thể cập nhật giao diện mà chưa cần server hay database. Khi đổi nhóm, cần cập nhật đồng bộ tên dùng làm khóa và dữ liệu liên quan; khi xóa tin, phải làm mới cả vùng tin nhắn lẫn phần xem trước để tránh thông tin cũ. Quản lý nhóm cần giữ thành viên và vai trò theo từng nhóm để các nút trên hộp thoại phản ánh đúng thao tác người dùng.
