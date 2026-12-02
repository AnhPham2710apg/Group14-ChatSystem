# Evidence hồ sơ cá nhân — 01/12/2026

Chuyên đề #017 của Anh, OpenAI Codex/ChatGPT trong Codex Desktop. Ngày theo hội thoại; không có giờ từng prompt hoặc mã model cụ thể để tự điền. Đây là prompt trích chọn và kết quả tổng hợp, không phải toàn bộ transcript.

## Prompt nguyên văn

> Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp

> ok do it

## Phần AI thực hiện

- Re-review #145 head 606c400 trong checkout riêng, Maven/JDK21 và TLS/server/client 11/53/443 đạt, 2000 EOF sớm không lỗi; approve đúng head. Đồng bộ dev e93ced3 và F05 mới vào #147, giữ source auth riêng với profile.
- Đọc lại #149 dbc9398, chạy Windows PostgreSQL16 runner thật đạt JdbcFoundation23 và Conversation55. Actor race đã sửa; vẫn request sửa quy tắc người nhận chưa thấy DIRECT trước tin đầu, theo lựa chọn Anh đã có.
- Tạo nhánh `feature/v2-account-profile` từ auth tích hợp, task #96 chuyển In progress khi bắt đầu. Thêm ProfileSnapshot/DAO khóa đọc/ghi không tải hash, ProfileService, ProfileHandlers, ProfileClient, ProfilePane và reuse FXML form.
- Lấy actor/version từ socket, whitelist payload, row lock và recheck trong transaction, email conflict map fieldErrors. Commit xong mới trả profile; readonly username/role/status/password/version. Không đổi schema/seed V1 hoặc thêm migration cho profile.
- Nối GET/UPDATE thật vào ServerMain/UserApp, loading/error/save/cancel, giữ draft và bảo vệ callback cũ khi đổi workspace/phiên. Nút đổi password preview bị vô hiệu, phần thật thuộc #97.
- Thêm ProfileCheck, mở rộng AccountUiCheck/runner/CI, tài liệu và log. Thay fixture chờ lock ban đầu theo pg_stat_activity không bắt được thời điểm chờ bằng pg_locks/pg_blocking_pids, rồi kiểm race đạt.
- CI #147 khi sync nền lộ fixture peer chậm ở Linux có deadline cố định, ghi nhận và sửa tại PR cha bằng latch/write signal/drain phase. Local transport445 đạt, mutation bỏ future.isDone fail đúng với frame hết hạn trên wire. CI cha đạt lại 2/2; source fixture này được ghép vào nhánh profile. Không bỏ kiểm timeout hoặc tự merge dev/main.

## Kiểm chứng do Codex chạy

JDK21/JavaFX21.0.2 Windows, PG16 riêng từ V1 schema/seed, migration canonical 001 và rerun

| Bộ kiểm | Kết quả |
|---|---|
| JdbcFoundation | 23 |
| Registration | 97 |
| Authentication | 86 |
| AccountClientLifecycle | 8 |
| AccountNetwork | 171 |
| ProfileCheck | 68 |
| AccountUiCheck (UserApp + TLS/DB thật) | 40, không CSS warning/error |
| Maven verify / SDK compile | đạt, 57 source Java |
| ApplicationFlow / SharedUi | 40 / 32 |

ProfileCheck có rollback lỗi commit qua deferred test trigger, tranh email giữa hai user, ID/role/username giả, duplicate email không phân biệt hoa thường, code point/Unicode không hợp lệ, nullable DOB, stale authVersion và actor bị khóa khi đã qua guard nhưng đang chờ row lock. UI kiểm save/cancel/conflict/loading, name/DOB, mở lại và logout/login còn dữ liệu, bản nháp giữ nguyên.

Log local `temp/v2-task-creation/profile-*`, PostgreSQL evidence dưới `target/jdbc-check-*` của worktree. Test fixture chỉ chạy trong cụm tạm, runner đã dừng cụm. CI được kiểm riêng sau publish, không suy từ Maven compile.

## Phần Anh tự thực hiện

Anh yêu cầu kế hoạch và đồng ý triển khai. Các lựa chọn DIRECT trước đó tiếp tục được giữ, không dùng im lặng để thay lựa chọn Anh. Không có xác nhận Anh tự chạy lệnh, tự viết code hoặc tự test tay UI mới ở lượt này; không ghi kiến thức/tự đánh giá mới thay Anh. Minh/Khoa review độc lập và Anh xác nhận trước merge.
