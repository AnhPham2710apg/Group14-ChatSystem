# Evidence đăng ký V2 ngày 29/11/2026

Phiên/chuyên đề tổng hợp #013 của Anh. Công cụ OpenAI Codex trong Codex Desktop, gpt-6.1-sol theo ngữ cảnh runtime hiện tại. Ngày lấy từ hội thoại hiện tại; không có nguồn giờ từng prompt. Nội dung dưới là trích chọn và kết quả tổng hợp.

## Prompt trích chọn nguyên văn

> Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp

> ok làm đi

## Phần AI thực hiện

- Đọc trạng thái GitHub ngày 29/11. #139 và #140 vẫn mở, chưa có review của thành viên khác, dev còn ở 04c2664.
- Tạo worktree/nhánh feature/v2-account-registration từ JDBC #140 để triển khai #93 độc lập với thay đổi local cũ. Chuyển task #93 sang In progress.
- Viết RegistrationRequest/RegistrationException/RegistrationService phía server và UserDao. Service chuẩn hóa và kiểm dữ liệu, BCrypt cost12 trước transaction, DAO INSERT qua PreparedStatement, cố định USER/ACTIVE và trả user_id.
- Ánh xạ đúng hai index định danh trùng thành CONFLICT, giữ lỗi SQL bất ngờ cho handler. Có giới hạn 72 byte UTF-8, giữ khoảng trắng mật khẩu, che nội dung khi toString request/dữ liệu DAO.
- Tái sử dụng runner PG16 của #88, thêm mode Registration và các ca kiểm DB/Unicode/BCrypt/đăng ký đồng thời. Thêm tài liệu điểm tích hợp AUTH.REGISTER.
- Nhắc Khoa/Minh review điểm nối ở #139, không ghi thay rằng nhóm đã đồng ý contract.

## Kiểm chứng do Codex chạy

- Runner PG16 mới rỗng nạp schema và seed chung thành công.
- JdbcFoundationCheck đạt 23 checks.
- RegistrationCheck đạt 97 checks, gồm user seed/schema thật, lưu và đọc lại account, BCrypt/salt, ngày sinh tùy chọn, định danh trùng kể cả xóa mềm, từ chối input sai, giới hạn Unicode theo VARCHAR, khác múi giờ JDBC, lỗi DB bất ngờ và hai đăng ký trùng đồng thời.
- Runner dừng server tạm và xóa file mật khẩu sau kiểm. Maven verify toàn bộ project bằng JDK21 đạt BUILD SUCCESS.

## Phần sinh viên xác nhận và phạm vi bàn giao

Anh yêu cầu cập nhật kế hoạch rồi đồng ý thực hiện. Hội thoại này chưa có xác nhận Anh tự đọc/giải thích code đăng ký hoặc tự chạy kiểm chứng. Code, lệnh và kết quả ở trên do Codex thực hiện.

Phần hiện tại là service/DAO cho #93 trên nhánh phụ thuộc #140. Minh cung cấp handler/transport, #94/#95 nối endpoint và giao diện. Các task được nghiệm thu theo đầu vào và ca tích hợp thật; không suy từ kiểm service rằng UI đã đăng ký được.

Nguồn [#93](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/93), [contract #139](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/139), [JDBC #140](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/140), [tài liệu đăng ký](../../v2/account-registration.md).
