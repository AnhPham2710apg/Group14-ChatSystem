# Sửa phản hồi review PR78

## Các sửa đổi

1. UserWorkspace dùng root.widthProperty/root.getWidth() khi bố trí, resize và quay lại chat. Root nhúng trong gallery có chiều rộng riêng, độc lập với Scene. fitPreviewWidth giữ hành vi thu panel khi bước vào chế độ gọn và cho phép mở lại thủ công.
2. DatePicker xử lý parse sai tại converter trong đường auto-commit khi rời focus: giữ giá trị model hợp lệ trước đó, giữ chuỗi nhập và hiển thị lỗi. validInput dùng parser STRICT độc lập, ngăn gửi form với ngày sai; người dùng sửa đúng có thể lưu lại.
3. applyFilter tạm ngừng listener render trong lúc thay danh sách/selection, rồi render một lần khi hội thoại đích thực sự thay đổi. Cùng hội thoại giữ nguyên composer, caret và ngữ cảnh đang soạn.
4. README mô tả đúng 12 bảng và bỏ đường dẫn setup_project_issues.py không có trong repo.

## Kiểm tra hồi quy

ReviewRegressionCheck chạy JavaFX runtime với Stage thật qua script verify-shared-ui.ps1:
- Scene1050px, root chat dưới1040px trong gallery: panel tự thu, mở lại được và giữ lựa chọn khi resize trong cùng chế độ.
- Lọc14/N/xóa query vẫn chọn cùng hội thoại: giữ draft và caret. Chọn hội thoại khác áp dụng hành vi reset composer.
- Nhập31/02/2005, chuyển focus sang email: không có exception chưa bắt; giữ nguyên chuỗi sai và model cũ, hiện validation; submit bị chặn. Sửa16/06/2005 và rời focus: cập nhật model và lưu được.

Kết quả ReviewRegressionCheck: PASS22. Đây là kiểm tra focus/event bằng chương trình trên JavaFX, không gán thành thao tác bàn phím native của reviewer. Source compile29 với JDK21/JavaFX21.0.2. Bằng chứng đầy đủ và head được ghi trong comment re-review PR78.

Runner tích hợp trên dev698d618 ghép bản sửa: gallery101, regression22, shared32, composer21, appflow42, account16, spam7 và AdminStats PASS; hai capture bộ ảnh hoàn tất. Ảnh phát sinh từ lượt test được restore; SQL/seed giữ nguyên.
