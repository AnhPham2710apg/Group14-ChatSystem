# Phiên #021 — Thu hồi phiên Admin/User (#99)

- Ngày: 02/12/2026. Công cụ: Codex/ChatGPT trong Codex Desktop. Không khai giờ từng prompt hoặc model khi không có nguồn.
- Prompt trích nguyên văn: “Please implement the plan.”; lượt tiếp: “tiếp tục”. Phạm vi kế hoạch: đọc lý thuyết, phân tầng và hoàn thiện V2 theo task từng người; hỏi Anh trước merge dev/main.

## Trợ lý thực hiện

Tạo worktree/nhánh riêng từ #169, ghép Admin M1 #154 làm nền kiểm thử; không sửa nhánh của Khoa. Service/DAO trả version đã commit, handler thu hồi các bằng chứng cũ sau commit; giữ đăng nhập mới xen trước notification, chuẩn hóa reason, xử lý no-op/xóa lặp và guard khi mất event. Thêm kiểm PG16/TLS nhiều socket và JavaFX một Admin/hai UserApp; kiểm bản nháp theo userId khi đổi tài khoản. Dialog Admin có owner/style chung, Connector truyền vào phục vụ kiểm thật qua TLS.

Hai lỗi trong bước chuẩn bị kiểm được sửa: AdminNetworkCheck dùng constructor transport cũ; AdminM1Check giả định cả DB chỉ có một tài khoản xóa mềm dù bộ đăng ký đã tạo thêm fixture. Ca surrogate ban đầu gửi qua UTF-8 làm đổi input trước server, nên chuyển kiểm trực tiếp service; không nhận kết quả sai đó là lỗi production.

## Phần của Anh và giới hạn

Anh xác nhận triển khai kế hoạch và các lựa chọn nghiệp vụ trước đó. Kiểm tự động là việc của trợ lý; không nhận là Anh đã trực tiếp chạy lệnh/test tay hoặc tự viết các source. Anh nghiệm thu thao tác bàn phím, focus, resize/DPI trên máy dùng thật và cho phép merge riêng. Phần social/chat đang phát triển theo các issue/PR khác; #99 không tự tính toàn V2 hoàn thành.

Nguồn và cách chạy: [account-session-revocation.md](../../v2/account-session-revocation.md).

## Kết quả thực chạy

Source `ac0f23d`, JDK21/PostgreSQL16/JavaFX Windows: Maven verify67 source PASS; ArchitectureCheck2538 cạnh và negative fixture PASS. Runner: JDBC23/Registration97/AdminM1 21/Authentication100/Lifecycle13/AccountNetwork171/Profile75/PasswordChange50/AdminNetwork6/SessionRevocation81/AccountUi52/RevocationUi38 đều PASS. Cụm DB tạm dừng bình thường. Log ở target hoặc file *.log bị ignore, không ghi dữ liệu thử vào schema V1.

PR170, CI run46905881496: Build và PostgreSQL16/network đều PASS. PR nền169 được Minh approve đúng head8db8235; Admin154 vẫn draft. Không tự nhận các PR nền đã merge hoặc toàn hệ thống V2 đã nghiệm thu. Bổ sung hai góp ý tài liệu của Minh ở169: task113 trong matrix và handler phát event sau commit.
