# Evidence review dự án ngày 17/11/2026

Hình thức: tổng hợp kết quả thực tế, không phải transcript đầy đủ hoặc ảnh người dùng tự chụp.

Prompt nguyên văn của Minh: “Đọc lại toàn bộ project và review cho tôi”.

Công cụ: Codex qua Orca/Windows, shell PowerShell; JavaFX được chạy bằng JDK25 --release21, Maven bằng container JDK21, PG16 bằng container riêng.

Báo cáo và giới hạn: [REVIEW-PROJECT-2026-11-17.md](PR78-REVIEW-PROJECT-2026-11-17.md).

Source đã kiểm tra: a94e536363cbdda4b736108804be02a2383dc5ae; baseline dev 8228b13735b2a6e696df142df9d507c48b8ca2fc. Kết quả có thể không đại diện cho các head sau đó.

Lệnh Maven exit0/BUILD SUCCESS; 7 UI runner PASS; SQL 76 assertions PASS; 3 tình huống concurrency PASS; probe giữ cùng hội thoại nhưng draft bị xóa. Package DryRun exit0 có cảnh báo thiếu ảnh Khoa/báo cáo, không xác nhận ZIP cuối.

Không ghi nhận lệnh kiểm tra tự động là Minh tự chạy. Phần sinh viên tự thực hiện (Minh điền ngày 20/11/2026 qua hộp câu hỏi; ý kiến thức chọn từ danh sách AI gợi ý, Minh xác nhận giải thích lại được khi vấn đáp.) Minh tự đọc báo cáo review; tự đối chiếu ít nhất một phát hiện với source/app; tự quyết định gửi kết quả review cho Anh; tự quyết định chưa merge/approve #78 khi còn lỗi.

## Bổ sung kiểm thử tương tác native
Theo prompt “test giúp tôi PR#78 luôn đi”, đã mở app thật và thao tác qua computer-use trên head a94e536. Kết quả chi tiết và trích log thực tế: [PR78-NATIVE-TEST-2026-11-17.md](PR78-NATIVE-TEST-2026-11-17.md). Có lỗi DateTimeParseException khi DatePicker mất focus với 31/02/2005; các luồng form/gallery được liệt kê riêng, không nhận tất cả đều pass. Ảnh/AX gốc nằm trong tool trace; không giả ảnh hoặc timestamp từng hành động. Runtime native JDK25, chưa đổi DPI; Escape dropdown đã kiểm tra, Escape dialog chưa kết luận do binding công cụ.

## Bổ sung head dff35db — 23:14 +07
JDK21 compile và 5 runner + NativeRobotCheck ở forced scale1.25/1.50 PASS. [Báo cáo](PR78-JDK21-SCALE-2026-11-17.md), [raw artifacts](pr78-jdk21-scale-2026-11-17/). Hai attempt lỗi harness được giữ riêng; lần cuối exit0 cả hai scale. Không nhận forced scale là thay DPI Windows.