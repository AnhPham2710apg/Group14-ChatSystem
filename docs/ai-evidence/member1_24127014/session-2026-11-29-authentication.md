# Evidence xác thực V2 ngày 29/11/2026

Mục tổng hợp #014 của Anh. Công cụ OpenAI Codex trong Codex Desktop, gpt-6.1-sol theo runtime hiện tại. Ngày lấy từ hội thoại; không có nguồn giờ từng prompt. Đây là trích chọn và kết quả tổng hợp, không phải toàn bộ transcript.

## Prompt nguyên văn trích chọn

> Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp

> ok làm đi

## Phần AI thực hiện

- Rà PR #139/#140/#141, chưa có review mới; đọc task #94 và cập nhật nó sang In progress.
- Tạo nhánh feature/v2-account-authentication từ nhánh đăng ký của Anh, giữ phần xác thực tách khỏi các thay đổi local cũ.
- Đối chiếu lại trigger validate_birth_date, xác nhận trigger đã chuyển clock_timestamp sang Asia/Ho_Chi_Minh. Bỏ SET LOCAL TIME ZONE dư trong UserDao và sửa tài liệu ở nhánh đăng ký, commit 49a6459. Ghi đính chính tại PR #141, giữ test múi giờ làm regression cho quy tắc đã có.
- Thêm AuthenticationService/LoginDao, LoginRequest/AuthenticationException và AccountIdentity không có hash. Bổ sung truy vấn credentials và recheck có khóa trong UserDao.
- Chạy BCrypt ngoài transaction, sau đó kiểm lại password hash/trạng thái/xóa mềm dưới FOR SHARE. Ghi logins rồi trả identity sau commit. Trường hợp auth thất bại hợp lệ có audit FAILED, user không tồn tại có user_id NULL.
- Chuẩn bị contract tích hợp session/logout trong tài liệu, giữ socket/registry ở phần Minh sở hữu.
- Mở rộng runner PG16 với mode Authentication, kiểm hồi quy JDBC/đăng ký và các ca auth/race/audit.

## Kiểm chứng do trợ lý chạy

- Cụm PostgreSQL16 mới rỗng, nạp schema/seed chung, dùng mật khẩu thử ngẫu nhiên.
- JdbcFoundationCheck đạt 23 checks.
- RegistrationCheck đạt 97 checks, gồm ca khác múi giờ sau khi bỏ SET LOCAL dư.
- AuthenticationCheck đạt 86 checks. Có kiểm seed cost10, account cost12, wrong/unknown/LOCKED/deleted, hash hỏng, input sai, IP IPv4/IPv6, lỗi commit audit và hai kết nối thay password/status khi auth chờ khóa.
- Maven clean verify toàn project bằng JDK21 đạt BUILD SUCCESS.
- Runner dừng server và xóa file mật khẩu thử. Bằng chứng console được tổng hợp trong PR bàn giao, log local trong temp/v2-task-creation.

## Phần sinh viên xác nhận và phạm vi

Anh đồng ý thực hiện kế hoạch sau khi xem tiến độ và thứ tự task. Lượt này chưa có xác nhận Anh tự chạy check, đọc/giải thích mã xác thực hoặc tự test socket/logout. Các lệnh và sản phẩm ở trên do Codex thực hiện.

Service/DAO bàn giao cho #94, identity trả về là snapshot sau commit audit. Session binding, logout, thu hồi nhiều phiên và kiểm request sau logout phải được tích hợp/test cùng #90/#99. Task #94 tiếp tục In progress cho tới khi có bằng chứng phần tích hợp đó.

Nguồn [#94](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/94), [#141](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/141), [tài liệu xác thực](../../v2/account-authentication.md).
