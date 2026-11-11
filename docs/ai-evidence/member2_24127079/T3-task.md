# T3: Thiết kế DB miền C (#49) và xác nhận inventory C (#44)

> Spec tự đủ cho worker. Worker trong worktree mới không thấy file chưa commit.

## Bối cảnh
- **Thư mục làm việc bắt buộc: `C:\Users\Minh\Desktop\chatServer-t3`** (git worktree riêng). Việc đầu tiên: `cd` vào đó và chạy mọi lệnh ở đó. **Không đọc/sửa/commit gì trong `C:\Users\Minh\Desktop\chatServer`** (thư mục của coordinator, đang có thay đổi chưa commit).
- Repo: Chat System Nhóm 14, Java 21, JavaFX 21/FXML, Maven, TCP/TLS, PostgreSQL 16. Remote `origin` = `AnhPham2710apg/Group14-ChatSystem`.
- Đã ở sẵn nhánh `feature/db-domain-c` (tạo từ `origin/dev`). Mọi việc làm trên nhánh này. **Không push.** Không commit file `T3-spec.md`.
- Issue GitHub: #49 (thiết kế miền C), #44 (inventory C01–C08 và điểm nối). Đọc bằng `gh issue view 49` và `gh issue view 44`.
- Nhóm 3 người chia miền DB: A = Anh (users/logins/friendships/user_blocks), B = Khoa (chat_groups/group_members/spam_reports/app_open_events), C = Minh (hội thoại/tin nhắn/lịch sử). Đọc mẫu đã có trên dev để làm cùng định dạng:
  - `docs/v1/data-contract-a.md`, `docs/v1/schema-a-draft.sql`, `docs/v1/schema-a-check.sql`
  - `docs/v1/khoa-data-contract-b.md`, `docs/v1/khoa-schema-b-draft.sql`, `docs/v1/khoa-schema-b-check.sql`
  - Script chung hiện tại: `script/01_create_database_postgres.sql` (bảng `messages` dùng `receiver_id`/`group_id`).
  - Ma trận màn hình: `docs/v1/screen-matrix.md` (mục Phần C), `docs/v1/coordination-checklist.md`.
- UI chat V1 (đã nghiệm thu, không sửa): `src/main/resources/com/group14/user/views/main-chat.fxml`, `src/main/java/com/group14/user/controllers/MainChatController.java`. UI bạn bè/spam của Khoa: `src/main/resources/com/group14/user/views/social-view.fxml`, `spam-report-dialog.fxml`, `SocialPreviewController`, `SpamReportDialogController`. UI tài khoản của Anh: `src/main/resources/com/group14/preview/anh/`.

## Mục tiêu

### Phần 1: #49 thiết kế DB miền C
Viết contract, ERD, dictionary và SQL nháp cho miền C, phục vụ UI #25/#26 và nền V2 #7/#9/#15/#36. Đây là **bản nháp chờ nhóm chốt ở #50**, không phải quyết định chung.

Quyết định Minh đã chọn (viết vào contract là "đề xuất của Minh"):
1. **Mô hình hội thoại**: bảng `conversations` dùng chung cho chat 1-1 và nhóm, thay cho `receiver_id`/`group_id` trong `messages`.
   - `type` DIRECT | GROUP. DIRECT: cặp user chuẩn hóa (`user_low_id < user_high_id`), UNIQUE cặp → mỗi cặp đúng một hội thoại. GROUP: `group_id` UNIQUE, FK tới `chat_groups` của B. CHECK bảo đảm đúng một kiểu đích.
   - Viết bảng so sánh ngắn với mô hình `receiver_id`/`group_id` hiện tại (ràng buộc đích nhận, truy vấn lịch sử 1-1 hai chiều, xóa riêng trong nhóm).
2. **Trạng thái theo từng người** (bảng tên tùy chọn, ví dụ `conversation_participants`): PK (conversation_id, user_id); `last_read_message_id`, `last_delivered_message_id` (tin offline = id lớn hơn mốc đã giao), `cleared_before_message_id` (xóa toàn bộ lịch sử phía mình), `history_visible_from_message_id` hoặc mốc thời gian cho nhóm (quyền xem tin trước khi vào/sau khi rời). Ghi rõ phần nào trùng với `group_members` của B và cần phối hợp B (lịch sử rời nhóm, thống kê số người/nhóm đã chat).
3. **`messages`**: `message_id` BIGINT identity, `conversation_id`, `sender_id`, `created_at TIMESTAMPTZ`. Nội dung: văn bản thường hoặc bản mã (`ciphertext`, `key_version`) theo cờ mã hóa, CHECK đúng một dạng.
4. **Xóa một/nhiều tin phía mình**: bảng ẩn theo người, ví dụ `message_hidden(user_id, message_id)`. Không bao giờ xóa row `messages` của người khác.
5. **Phân trang ổn định**: keyset theo `message_id` (hoặc `(created_at, message_id)`), index `(conversation_id, message_id DESC)`. Định vị kết quả tìm kiếm bằng `message_id`: lấy N tin trước/sau.
6. **Tìm kiếm**: đề yêu cầu "tìm kiếm chuỗi" → chuỗi con không phân biệt hoa thường; đề xuất `pg_trgm` + GIN trên nội dung văn bản thường. Ghi rõ tin mã hóa **không** tìm được phía server; nếu cần thì tìm phía client trên dữ liệu đã giải mã (V2). Không khẳng định FTS tìm được ciphertext.
7. **TLS khác mã hóa đầu cuối**: TLS bảo vệ đường truyền client–server (#2); mã hóa đầu cuối nhóm (#15) làm server chỉ thấy bản mã. Đề xuất metadata khóa: phiên bản khóa theo nhóm, không lưu khóa rõ trong DB.
8. **UI ngoài đề** (ghim, trả lời, đính kèm, chuyển tiếp): liệt kê thành **tùy chọn cần nhóm chốt**, không đưa vào DDL bắt buộc.
9. Không dùng tên hay nội dung làm khóa; mọi khóa là ID ổn định.

### Phần 2: #44 xác nhận inventory C và điểm nối
Thêm vào `docs/v1/coordination-checklist.md` một mục "Xác nhận inventory C (Minh) — #44" gồm:
- Bảng C01–C08: file/hàm, ảnh trong `docs/screenshots/user/`, cách chạy (`scripts\run-user.bat` hoặc lớp launcher thật trong repo; kiểm tra tên lớp), giới hạn prototype và task V2 tương ứng. Giới hạn đã biết: C03 tìm trong lịch sử chỉ mở đúng hội thoại, chưa cuộn tới tin (#36); C04 phần "chỉnh" chưa gọi LLM, ảnh `c07-chinh-sua-cau.png` là "Sao chép để sửa" (#16); C07 nút thêm/gán admin/xóa chỉ mở thông báo minh họa (#15). Kiểm tra lại trong code trước khi ghi.
- Bảng điểm nối **đề xuất** (chưa ai xác nhận): đăng nhập → chat (Anh), chat → hồ sơ qua avatar ở thanh trái (Anh), chat → bạn bè/tìm người qua nút "Bạn bè" `handleOpenFriends()` (Khoa), chat → báo spam qua `handleReportSpam()` (Khoa), bạn bè → mở chat/tạo nhóm (Khoa → Minh). Mỗi dòng: view nguồn, view đích, callback/cách điều hướng dự kiến, người cần xác nhận, trạng thái "Chờ xác nhận".
- Cập nhật dòng "Inventory Minh + C03/C07 và điểm nối" trong bảng biên bản: người xác nhận "Minh (đề xuất)", nguồn = mục mới này. **Không** ghi Anh/Khoa đã đồng ý.

## Skill nên dùng
- Luôn bật: `caveman` (chat ngắn; tài liệu, SQL, commit, `results/` viết đầy đủ) và `ponytail` (ít bảng/cột nhất mà vẫn đủ yêu cầu; không cắt ràng buộc toàn vẹn).
- `superpowers:verification-before-completion` trước khi báo xong.

## Được sửa / tạo
- `docs/v1/data-contract-c.md` (mới): contract, so sánh mô hình, ERD (Mermaid `erDiagram`), dictionary, quy tắc đọc/xóa/tìm kiếm/offline, ví dụ hai user + một nhóm 3 người, FK nối A/B, câu hỏi mở cho #50.
- `docs/v1/schema-c-draft.sql` (mới): schema riêng `v1_c_draft`, có bảng stub tối thiểu `users_stub(user_id)` và `chat_groups_stub(group_id)` như bản B. Báo lỗi nếu schema đã tồn tại, không tự DROP.
- `docs/v1/schema-c-check.sql` (mới): dữ liệu thử trong transaction, `ROLLBACK` cuối. Kiểm tra ít nhất: DIRECT trùng cặp/đảo chiều bị chặn; tự chat với chính mình bị chặn; tin sai dạng mã hóa bị chặn; truy vấn lịch sử có lọc `cleared_before` + `message_hidden` + quyền xem nhóm; phân trang keyset; tìm chuỗi con không phân biệt hoa thường; định vị quanh một `message_id`; đếm tin chưa đọc; tin offline chưa giao. Ràng buộc mong đợi lỗi thì bắt bằng `DO`/`EXCEPTION` hoặc `SAVEPOINT`, in kết quả PASS rõ ràng.
- `docs/v1/coordination-checklist.md`: chỉ thêm mục #44 và sửa dòng biên bản của Minh như trên.
- `results/T3.md`.

## Không được đụng
- `script/01_create_database_postgres.sql`, `script/02_*` (người tích hợp DDL chưa chốt).
- File miền A/B: `docs/v1/*-a*`, `docs/v1/khoa-*`.
- `src/`, `docs/ai-logs/`, `docs/ai-evidence/`, `docs/screenshots/`, `docs/v1/screen-matrix.md`.

## Tiêu chí xong
- [ ] Ba file `docs/v1/*-c*` có đủ 9 quyết định ở Phần 1, mỗi cái ghi "đề xuất của Minh, chờ #50" khi là quyết định chung.
- [ ] `schema-c-draft.sql` + `schema-c-check.sql` chạy sạch trên PostgreSQL 16 với `ON_ERROR_STOP=1` (lệnh ở dưới), mọi kiểm tra in PASS.
- [ ] Mục #44 trong `coordination-checklist.md` không khẳng định ai đã xác nhận ngoài Minh.
- [ ] Commit trên `feature/db-domain-c` (không push), thông điệp tiếng Anh dạng `docs(db): ...`, **không** thêm dòng Co-Authored-By hay "Generated with".

## Cách kiểm tra
Dùng Docker image chính thức `postgres:16` (có `pg_trgm`), DB thử dùng xong bỏ:
```
docker run -d --rm --name t3-pg -e POSTGRES_PASSWORD=t3test -p 55432:5432 postgres:16
docker exec t3-pg pg_isready -U postgres   (lặp đến khi sẵn sàng)
docker exec -i t3-pg psql -X -v ON_ERROR_STOP=1 -U postgres -c "SELECT version();"
docker exec -i t3-pg psql -X -v ON_ERROR_STOP=1 -U postgres < docs/v1/schema-c-draft.sql
docker exec -i t3-pg psql -X -v ON_ERROR_STOP=1 -U postgres < docs/v1/schema-c-check.sql
docker stop t3-pg
```
Exit code khác 0 ở bước draft/check = task thất bại. Lưu output thật của hai lệnh cuối (phiên bản server + các dòng PASS) vào `results/T3.md`. Nếu Docker không chạy được, ghi rõ lỗi và đánh dấu SQL **chưa kiểm chứng**, không bịa kết quả.

## Bàn giao
Ghi `results/T3.md` gồm: đã làm gì, file đổi, lệnh kiểm tra và output thật, vấn đề còn mở cho #50, và mục **"Giải thích cho vấn đáp"** (giải thích từng bảng/ràng buộc/truy vấn chính bằng lời dễ hiểu để Minh tự trình bày). Commit, gửi `worker_done`.
