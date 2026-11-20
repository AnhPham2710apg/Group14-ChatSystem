# Kiểm thử tương tác native PR #78 — 17/11/2026

## Kết luận

Đã thao tác qua cửa sổ JavaFX thật trên Windows, head `a94e536363cbdda4b736108804be02a2383dc5ae` (xác nhận lại sau khi test, vẫn OPEN/không đổi). Các luồng gallery/form được thử hoạt động đúng, nhưng phát hiện một lỗi runtime ở ngày sinh: nhập ngày không tồn tại rồi rời ô gây exception chưa bắt trên JavaFX thread. Đây là lỗi baseline, AccountFormController không thay đổi trong #78. Chưa thấy regression mới riêng của #78; không khẳng định toàn bộ kiểm thử đều PASS hoặc đã nghiệm thu mọi DPI/JDK.

## Môi trường và cách thao tác

- Source/compiled classes ở `%TEMP%/chatserver-review-78-a94e536`, không sửa source dự án.
- JDK25.0.4, compile --release21 từ lượt review trước; JavaFX21.0.2, Windows native DLL từ Maven artifact đã có; software rendering.
- Dùng computer-use/cua_repl để bấm tọa độ trên screenshot, gõ, Tab/Shift+Tab, Escape, cuộn và thay kích thước qua Windows system menu. Không thay thao tác native bằng Button.fire trong lượt này.
- Bằng chứng hình ảnh và accessibility tree nằm trong tool trace của phiên này. Báo cáo này là tổng hợp; không tạo ảnh giả hoặc nhận là Minh tự chạy.
- Thực hiện trên dữ liệu trong bộ nhớ của prototype; không kết nối DB/email/server, không thay thông tin tài khoản thật.
- Cửa sổ ban đầu quan sát khoảng 1202×798 pixel, thu hẹp/thấp đến khoảng 847×534 pixel trong ảnh công cụ, sau đó maximize khoảng 1536×816. Đây là kích thước ảnh quan sát, không suy ra kích thước logical hoặc tỷ lệ DPI.

## Kết quả từng luồng

| Luồng | Quan sát thực tế | Kết quả |
|---|---|---|
| A01 → Thêm người dùng bằng nút ứng dụng | Mở form, menu gallery chuyển sang A02 | Đạt |
| Tab qua form tạo user | Username → password → confirm → full name → email → address; dữ liệu gõ vào đúng trường | Đạt trong các trường đã thử |
| Password/confirm khác nhau | Không tạo user, hiển thị “Xác nhận mật khẩu chưa trùng khớp” | Đạt |
| Email invalid-email | Không lưu, hiển thị “Vui lòng nhập email hợp lệ” | Đạt |
| Ngày 31/02/2005 | Không lưu, hiện lỗi ngày sinh; nhưng log có exception uncaught khi mất focus | Có lỗi runtime, xem dưới |
| Sửa ngày thành 15/06/2005, email và thông tin hợp lệ | Tạo user native78_test; thấy đúng tên/email/dòng mới và thông báo lưu trong phiên | Đạt |
| Chọn dòng mới → Sửa | Form hiển thị đúng tài khoản native78_test, dữ liệu/ngày sinh đã nhập | Đạt |
| Sửa họ tên rồi Hủy | Quay lại danh sách, vẫn Native PR78 Test, không lưu SHOULD NOT SAVE | Đạt |
| Login submit trống | Hiện yêu cầu tên đăng nhập, không mở chat | Đạt |
| Login nhập dữ liệu hợp lệ | Hiện rõ chưa thực hiện đăng nhập thật; không giả thành công auth | Đạt |
| Login → Tạo tài khoản → Hủy | Menu A10 rồi quay về A09/login | Đạt |
| Tab/Shift+Tab ở login | Gõ username, Tab gõ vào password, Shift+Tab trở về username và thay đúng username | Đạt |
| Escape với dropdown trạng thái gallery | Dropdown đang mở đóng lại, giữ trang | Đạt |
| Resize đến cửa sổ nhỏ | Form có scroll; cuộn tới cuối thấy Đăng ký/Hủy/Về đăng nhập và bấm Hủy được | Đạt tại kích thước đã quan sát |
| Xem thử trò chuyện | Mở chat, bỏ chọn trang account và disable scenario picker | Đạt |
| Dialog Tạo nhóm | Mở được, tên nhóm là ô nhập đầu, nút Tạo nhóm disabled khi chưa đủ dữ liệu; bấm Hủy đóng dialog | Đạt phần mở/hủy bằng chuột |
| Chat → hồ sơ → đổi mật khẩu → Hủy → quay lại chat | Menu A11/A12 đi theo trang; trở lại chat còn nguyên native78 draft keep, scenario picker disable | Đạt |
| A13 reset với username/email hợp lệ | Hiện “Đã xem trước yêu cầu đặt lại mật khẩu; chưa gửi email” | Đạt phạm vi minh họa |
| Đóng app | Cửa sổ biến mất khỏi inventory, tiến trình test exit0 | Đạt |

## Phát hiện mới qua test native: ngày sinh gây exception khi mất focus

Mức độ P2; source: `src/main/java/com/group14/preview/anh/AccountFormController.java:72–74`, liên quan validate submit dòng 229–236. Có từ dev, không phải regression của #78.

Tái hiện trên form Thêm người dùng:
1. Điền các trường bắt buộc hợp lệ.
2. Gõ 31/02/2005 vào Ngày sinh.
3. Bấm Tạo người dùng (ô ngày sinh mất focus trước action submit).

UI hiện thông báo ngày sinh không hợp lệ và không lưu dữ liệu; ứng dụng tiếp tục dùng được. Tuy nhiên stdout/stderr của tiến trình native (exec session 52454) có đoạn trích thực tế:

```text
Exception in thread "JavaFX Application Thread" java.time.format.DateTimeParseException: Text '31/02/2005' could not be parsed: Invalid date 'FEBRUARY 31'
    at javafx.controls@21.0.2/javafx.scene.control.DatePicker.commitValue(DatePicker.java:445)
    at javafx.controls@21.0.2/javafx.scene.control.DatePicker.lambda$new$2(DatePicker.java:150)
```

Nguyên nhân: converter STRICT ném lỗi trong đường DatePicker tự commit khi mất focus; try/catch trong validInput chỉ bảo vệ lần parse lúc submit, không bao quanh listener commit nội bộ. Các runner gọi action trực tiếp có thể không đi qua đường focus native này.

Đề nghị sửa riêng: xử lý parse/commit ngày sai ngay tại converter/editor theo cách giữ nguyên chuỗi người dùng và phản hồi lỗi, không để exception thoát event thread; không chỉ bọc thêm submit. Cần check nhập ngày không tồn tại rồi đổi focus/Tab, khẳng định không lưu và không có uncaught exception. Chưa sửa trong lượt test.

## Giới hạn, trục trặc công cụ và phần chưa kết luận

- Chưa đổi Windows DPI 125%/150% hoặc thử đa màn hình; resize không thay thế kiểm tra DPI.
- Runtime native là JDK25; Maven/JDK21 và các runner đã pass ở lượt trước, không nhận lượt native này là JDK21.
- Chưa xác nhận Escape đóng dialog Tạo nhóm: gửi key qua binding cửa sổ cha không thao tác đúng dialog trong một lần thử; không tính kết quả này là bug ứng dụng hoặc PASS. Sau đó đã hủy bằng nút trên screenshot riêng của dialog.
- Accessibility tree/focus đôi lúc cập nhật chậm hơn ảnh sau hành động; đối chiếu screenshot trước khi kết luận. Click theo index từng báo thiếu geometry; chuyển sang tọa độ trên ảnh mới. Một lần launch Hidden không có cửa sổ quan sát, đã dừng đúng process thử đó và mở lại bằng foreground shell command.
- Không sửa code, không chạy DB, không gửi email, không approve/merge/push. App thử đã đóng; dữ liệu mẫu chỉ tồn tại trong phiên đã kết thúc.
- Không có JDK21-native/DPI mới hoặc chứng cứ cho mọi phím trên mọi trang. Không dùng kết quả này để xác nhận backend/auth thật hoạt động.

Phần sinh viên tự thực hiện/kiến thức tự xác nhận (Minh điền ngày 20/11/2026 qua hộp câu hỏi; ý kiến thức chọn từ danh sách AI gợi ý, Minh xác nhận giải thích lại được khi vấn đáp.)

- Tự thực hiện: đọc bảng kết quả từng luồng và phần giới hạn; tự mở app xem và thao tác một số luồng; tự nhập lại 31/02/2005 ở DatePicker để thấy lỗi ngày sinh; đề nghị Codex kiểm tra bằng lệnh/terminal thay vì computer-use (prompt 23:04–23:05).
- Kiến thức: DatePicker tự commit khi mất focus, converter STRICT ném `DateTimeParseException` ngoài try/catch của bước submit; thu nhỏ cửa sổ không thay được kiểm tra DPI 125%/150%; lượt native chạy JDK25 (`--release 21`) không thay cho JDK21 thật; prototype chưa nối DB/email/server nên login/đặt lại mật khẩu không chứng minh backend.

### Bổ sung 17/11/2026 — head mới đã kiểm tra
Các lỗi draft/DOB/README ở snapshot a94e536 đã được kiểm tra lại trên dff35db. JDK21 và Robot ở scale1.25/1.50 PASS; Escape dialog đã xác nhận. Xem [báo cáo bổ sung](PR78-JDK21-SCALE-2026-11-17.md); giữ nội dung cũ làm lịch sử đúng snapshot.