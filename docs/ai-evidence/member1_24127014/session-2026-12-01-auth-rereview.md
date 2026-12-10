# Evidence re-review V2 ngày 01/12/2026

Phiên/chuyên đề #016 của Anh, OpenAI Codex/ChatGPT trong Codex Desktop. Ngày theo hội thoại; không có giờ từng prompt hoặc metadata model để tự bổ sung. Đây là trích chọn yêu cầu và tổng hợp công việc, không phải full transcript.

## Prompt nguyên văn

> Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp

> ok do it

## Phần AI thực hiện

- Kiểm Project và review mới, lưu kế hoạch 01/12 local. Phân biệt 19 subtask cá nhân với issue cha và phần V1 còn mở.
- Re-review #144 cbf1d89 và #145 df9dbd6 trong checkout riêng. Maven verify, TLS 11, server 53, transport 442 đạt. Approve F04; tiếp tục request sửa F05 khi tái hiện lỗi constructor EOF.
- Probe socket đóng ngay đầu vào, 2000 lượt tạo/close transport, thấy 549 lỗi NPE writer chưa gán/RejectedExecutionException pinger đã dừng ở code cũ. Sửa bằng khởi tạo đủ writer/pinger trước khi start reader/writer. Probe sau sửa không lỗi.
- Ghép F05 mới vào #147, giải quyết ba conflict ClientConnection/Dispatcher/SessionRegistry. Giữ version/SessionCheck/fieldErrors/SQL mapping và lấy release permit trước send cùng queue/pending/stale write của Minh. Cập nhật ba constructor call site từ 4 lên 6 tham số.
- Sửa LOGIN proof sai sau bind bằng unbind, giữ INVALID_CREDENTIALS và không phát SESSION.REVOKED. Thêm audit trigger test-only thay role trong auth transaction để tạo stale proof có thể tái hiện cố định.
- Logout offline không mở socket mới. Thêm AccountClientLifecycleCheck cho offline logout, 2000 EOF sớm và khóa đối nghịch AccountClient/transport. Code AccountClient cũ tái hiện deadlock khi callback hoàn tất future đồng thời request chờ transport lock; overlay bytecode cũ làm check fail. Sửa không giữ monitor AccountClient khi gọi transport request/newSession/close. Đóng TLS chờ writer chạy nền.
- Hai lượt ClientTransportCheck trên checkout tích hợp timeout ở burst 400 request với deadline chung 400 ms. Tách ca timeout sang transport riêng vẫn 400 ms; ca correlation dùng 5 giây. Chạy lại đạt 442, không loại kiểm timeout/backpressure.
- Kiểm riêng PR #140 ec93eec trong worktree JDBC: Maven verify đạt, PostgreSQL16 mới nạp V1 schema/seed, JdbcFoundationCheck 23 đạt. Đưa ready và chuyển #88 In Review, request Khoa theo phạm vi đã phân công.
- Bổ sung reason SESSION.REVOKED tại #139 e1fe090 theo góp ý Minh; reason không cấp quyền hoặc là mã lỗi LOGIN. Đề nghị Minh xác nhận tài liệu cuối.
- Review hồ sơ #148/#150. #148 phù hợp diff/evidence. #150 có nhầm 78caa03 là nền #142; thực tế đó là merge F05 vào nhánh C01, nền xác thực chung là d19c183, đã comment để Minh sửa.
- Phát hiện #152 F06 có migration auth_version khác đường dẫn với #147. Đồng bộ #147 sang cùng file `script/v2-migrations/001_auth_version.sql` của Khoa tại 7017da3, bỏ bản trùng, đổi runner/CI/docs và chạy lại PG16/account/network/UI đều đạt các số ở bảng dưới. Chỉ dùng một migration có ledger, không giữ hai bản cùng thêm cột.
- Review source C01 #149, request recheck actor ACTIVE/deleted trong transaction sau lockPair vì guard dispatcher trước transaction không bao phủ actor bị khóa khi chờ khóa hàng. Chưa nhận đã tự chạy ConversationCheck 47.
- Anh chọn thông báo "Không thể trò chuyện với người dùng này" (FORBIDDEN), giữ lịch sử cũ theo quyền; phía B chỉ thấy hội thoại khi A gửi thành công tin đầu tiên. Đã comment lựa chọn lên #149, không xác nhận thay ý kiến riêng của Minh/Khoa.

## Kết quả trợ lý kiểm

JDK21/JavaFX21.0.2/PG16 Windows, cùng nguồn tích hợp sau sửa

| Bộ kiểm | Kết quả |
|---|---|
| JdbcFoundationCheck | 23 |
| RegistrationCheck | 97 |
| AuthenticationCheck | 86 |
| AccountClientLifecycleCheck | 8 |
| AccountNetworkCheck | 171 |
| AccountUiCheck | 25 |
| TlsCheck | 11 |
| ServerNetworkCheck | 53 |
| ClientTransportCheck | 442 |
| ApplicationFlowCheck | 40 |
| SharedUiCheck | 32 |

Maven verify và SDK compile 51 Java source đạt, log AccountUiCheck không có CSS warning/error.

Runner nạp schema/seed V1, migration auth_version hai lần, dùng cụm PG riêng và dừng trong finally. Test trigger/payload/password đều là fixture kiểm trong cụm tạm. Các trigger kiểm không cài vào ServerMain hoặc script DB phát hành.

Log local tại `temp/v2-task-creation/*2026-12-01*`, evidence cụm tại `target/jdbc-check-*`. CI kiểm riêng sau push, không suy CI pass từ local. Worktree V1/main/dev và các file local cũ được giữ nguyên.

## Cập nhật kiểm CI sau đồng bộ F05

Khi đồng bộ F05 606c400/dev e93ced3, backend checks đều đạt tới ClientTransportCheck, nhưng fixture peer chậm trên Linux không kịp đọc hết frame 900 KB trước deadline của request kiểm sau, thấy danh sách wire rỗng. Đã thay sleep 1500 ms bằng latch giữ peer, quan sát writer bắt đầu ghi, đợi timeout/đổi phiên rồi mới cho đọc; tăng cửa sổ nhận ở pha drain và chỉ gửi sentinel sau frame đầu đã đọc xong. Local ClientTransportCheck 445 đạt. Overlay bỏ kiểm future.isDone làm test fail đúng với wire `[TEST.BIG, TEST.TIMEDOUT, TEST.AFTER]`, nên vẫn bắt lỗi gửi frame hết hạn. Không sửa runtime timeout để che lỗi. Healthcheck PostgreSQL dùng đúng user/DB, tránh log role root không tồn tại gây nhiễu chẩn đoán CI.

## Phần Anh tự thực hiện

Anh yêu cầu lập kế hoạch, đồng ý triển khai và lựa chọn hai hành vi DIRECT ở trên. Không có xác nhận Anh đã tự test tay bản mới, tự chạy lệnh, tự viết source hoặc tự đánh giá kiến thức trong lượt này. Những hoạt động kỹ thuật trên là Codex thực hiện, cần Minh/Khoa review độc lập; vẫn hỏi Anh trước merge.
