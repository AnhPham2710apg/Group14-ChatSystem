# T3 — Miền C (#49) và inventory (#44)

## Kế hoạch và tiến độ

Theo điều phối (msg_a92452f9fac8), kế hoạch/tiến độ lưu trong file này để giữ allowlist, không tạo ba file planning riêng.

1. Đã đọc issue #44/#49, quy ước dự án, contract/DDL/check A/B, ma trận, code UI và launcher. Worktree `C:\Users\Minh\Desktop\chatServer-t3`, nhánh `feature/db-domain-c`; ban đầu chỉ có `T3-spec.md` untracked, giữ nguyên.
2. Đang soạn contract/DDL/check độc lập và xác nhận inventory bằng source. Không sửa Java, schema chung hay file A/B.
3. Đã chạy PostgreSQL 16 Docker đúng image postgres:16: draft/check exit 0, tám nhóm check PASS, fixture rollback. Guard schema tồn tại exit 3 đúng dự kiến; hai container thử đã dừng. Đang review diff/commit, không push.

## Phát hiện

- Không có `AGENTS.md`, `results/_TEMPLATE.md`, `_ref/Quy-dinh-su-dung-AI.md` trong worktree; dùng nội dung AGENTS/spec được cung cấp và `docs/AI_RULES.md`. Không đọc thư mục coordinator.
- `rg` không có trong PATH; dùng `Select-String`/`Get-ChildItem`.
- `UserLauncher` gọi `UserApp`; app nạp `main-chat.fxml`; `scripts/run-user.bat` qua `javafx.ps1` chạy đúng launcher này.
- C03 chọn hội thoại bằng tên mẫu; không giữ message_id và không cuộn đến kết quả. C04 `editMessage()` chỉ sao chép nội dung vào composer. C07 nút quản lý gọi `previewNotice()`.
- B chưa lưu lịch sử rời/tham gia lại. Cần chốt cùng B trước khi tích hợp quyền xem và thống kê.

### Tiến độ soạn thảo

- Đã tạo contract với so sánh mô hình, ERD, dictionary, ví dụ và câu hỏi #50; DDL bốn bảng miền C và hai stub; check có dữ liệu kiểm thử riêng, không phải dữ liệu nghiệp vụ.
- Đã thêm inventory C01–C08 và năm điểm nối dự kiến, giữ trạng thái “Chờ xác nhận”; chỉ sửa dòng biên bản Minh.
- Docker engine hoạt động, image `postgres:16` đang tải lần đầu. Chưa có kết quả chạy SQL.

## Giải thích cho vấn đáp

- **conversations:** coi hội thoại là một “phòng” có ID cố định. DIRECT lưu hai ID theo thứ tự nhỏ/lớn để A–B và B–A không tạo hai phòng. GROUP giữ một group_id duy nhất. CHECK buộc chọn đúng một kiểu, không nhận cả user pair và group hoặc thiếu đích.
- **conversation_participants:** một user có một state trong mỗi phòng. `last_read` là mốc đã đọc, `last_delivered` là mốc client đã ACK, `cleared_before` là mốc xóa lịch sử riêng. NULL nghĩa chưa có mốc; mốc clear ẩn cả tin bằng ID đó. Hai cận from/through giữ quyền xem nhóm, bao gồm hai đầu; NULL through là chưa đóng khoảng. B giữ role nhóm, C không tự thêm role khác.
- **messages:** lưu tin gốc đúng một lần, sender phải có participant row. `message_id` identity BIGINT là khóa duy nhất; `created_at` là thời gian server. Tin thường có content, không có ciphertext/key_version; tin mã hóa làm ngược lại, key_version phải dương. CHECK không xác minh thuật toán hay khóa; bytea fixture chỉ kiểm tra hình dạng dữ liệu, không phải bằng chứng E2EE.
- **message_hidden:** một dòng giống tờ giấy ghi “user này không muốn thấy tin này”. Xóa ở giao diện là thêm dòng ẩn, không xóa tin gốc; người khác vẫn đọc được. Xóa nhiều là thêm nhiều dòng trong một transaction; PK tránh ghi trùng.
- **Stub/FK:** hai stub chỉ có ID để chạy độc lập. Khi ghép cần thay bằng users của A và chat_groups của B. FK ghép `(conversation_id,message_id)` ngăn trỏ cursor sang phòng khác; FK sender ngăn người chưa có state gửi tin, nhưng quyền thành viên hiện tại vẫn cần service kiểm tra. RESTRICT bảo vệ lịch sử khỏi xóa dây chuyền; chính sách xóa chung chưa chốt.
- **Truy vấn lịch sử:** join participant của user đăng nhập, lọc from/through, clear và NOT EXISTS hidden. Áp cùng điều kiện cho mọi đường đọc để tìm kiếm/offline không làm lộ tin đã ẩn hoặc ngoài quyền. View trong check là view tạm để thử, không phải view production hoặc cơ chế phân quyền DB.
- **Keyset:** lấy ID nhỏ hơn tin cũ nhất trang trước, ORDER BY ID DESC LIMIT N. Tin trùng thời gian vẫn phân biệt bằng ID, khoảng trống do xóa ẩn không làm lệch OFFSET. Index conversation/ID giúp tìm đúng phòng và đoạn tin.
- **Định vị kết quả:** xác nhận ID đích còn nhìn thấy, lấy N tin trước và N tin sau bằng cùng bộ lọc, rồi ghép theo thứ tự tăng. Không chỉ mở tên phòng như prototype C03.
- **Tìm chuỗi:** ILIKE với ký tự % ở hai đầu tìm chuỗi con không phân biệt hoa/thường; escape %/_/backslash trong input và bind tham số. GIN pg_trgm hỗ trợ nội dung thường; không tìm được bản mã E2EE. Tìm tin E2EE cần client có dữ liệu đã giải mã và đủ quyền.
- **Chưa đọc/offline:** đếm/lấy tin nhìn thấy do người khác gửi và ID lớn hơn mốc đọc/giao. Dùng COUNT thay phép trừ ID vì ID có thể khuyết. Giao offline chỉ nâng mốc sau ACK liên tục; gửi lại trước ACK có thể trùng nên client khử trùng theo ID.
- **Đồng thời:** identity không đảm bảo thứ tự commit. Server phải khóa phòng trước khi cấp ID và giữ tới commit; nếu không, tin ID nhỏ commit muộn có thể bị cursor bỏ sót. Quy ước này chưa được thử với nhiều transaction trong T3.
- **Giới hạn nhóm:** một state chỉ biểu diễn một khoảng liên tục. Vào lại theo đề xuất đặt from mới, không mở lại từ from cũ để lộ tin lúc vắng mặt. Muốn giữ nhiều lần vào/rời phải chốt cùng B và thêm thiết kế khoảng tham gia.
- **TLS/E2EE:** TLS bảo vệ đường truyền tới server; E2EE làm server chỉ giữ bản mã. key_version cho biết dùng phiên bản khóa nào, không phải chính khóa. Không lưu khóa rõ hoặc index plaintext để tìm kiếm E2EE.

## Những vấn đề còn mở cho #50

Chọn mô hình hội thoại và người tích hợp; chính sách xóa user/nhóm/retention; B đồng bộ lịch sử vào/rời/vào lại và thống kê người/nhóm đã gửi; quyền DIRECT đúng hai người; ACK theo tài khoản/thiết bị và serialize ID; kho metadata/envelope/rotation khóa; collation, giới hạn tìm kiếm và các tiện ích ghim/reply/attachment/forward. Anh/Khoa chưa xác nhận năm điểm nối User.

### Kiểm tra tĩnh inventory và phạm vi

Đã chạy kiểm tra đường dẫn ảnh bằng regex `c\d\d-[a-z-]+\.png` trên mục mới, `Test-Path` từng ảnh; kiểm tra 14 tên hàm được tài liệu nhắc tới trong MC; kiểm tra view đích/launcher và `git diff --check`.

```text
PASS: all 12 inventory screenshot paths exist
PASS: all 14 documented chat method names exist
PASS: navigation target files and launcher exist
```

`git diff --check` exit 0; chỉ có cảnh báo Git sẽ chuyển LF thành CRLF ở file checklist, không có lỗi whitespace. Diff checklist chỉ sửa dòng Minh và thêm mục #44. Không chạy Java/Maven hoặc nghiệm thu UI trong T3 vì chỉ đổi tài liệu/SQL; đường chạy UI được đối chiếu source, không tuyên bố ứng dụng đã chạy.

## Chạy sơ bộ trên image có sẵn postgres:16-alpine

Image postgres:16 vẫn đang tải; chạy sơ bộ trên image official đã cache để tìm lỗi SQL. Không thay thế lần chạy postgres:16 yêu cầu trong spec.

Version exit 0; draft exit 0; check exit 0.

```text
                                         version
------------------------------------------------------------------------------------------
 PostgreSQL 16.15 on x86_64-pc-linux-musl, compiled by gcc (Alpine 15.2.0) 15.2.0, 64-bit
(1 row)

BEGIN
CREATE SCHEMA
CREATE EXTENSION
CREATE TABLE
CREATE TABLE
CREATE TABLE
CREATE TABLE
CREATE TABLE
CREATE INDEX
CREATE INDEX
ALTER TABLE
CREATE TABLE
COMMIT
                             result
-----------------------------------------------------------------
 PASS: schema C created in v1_c_draft; no shared tables changed.
(1 row)

BEGIN
SET
INSERT 0 4
INSERT 0 1
INSERT 0 2
 setval
--------
   1000
(1 row)

DO
cmd.exe : NOTICE:  PASS: direct duplicate/reverse/self and target constraints
At line:5 char:8
+ $check=cmd.exe /d /c 'docker exec -i t3-pg-smoke psql -X -v ON_ERROR_ ...
+        ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
    + CategoryInfo          : NotSpecified: (NOTICE:  PASS: ...get constraints:String) [], RemoteException
    + FullyQualifiedErrorId : NativeCommandError

INSERT 0 5
INSERT 0 12
INSERT 0 1
 setval
--------
   1000
(1 row)

DO
NOTICE:  PASS: encryption forms, sender membership and cursor integrity
UPDATE 1
UPDATE 1
INSERT 0 2
CREATE VIEW
NOTICE:  PASS: clear + hide + group join/leave boundaries; other users unchanged
NOTICE:  PASS: keyset pages with equal timestamps and hidden gaps
NOTICE:  PASS: case-insensitive substring respects visibility; ciphertext excluded
NOTICE:  PASS: locate message_id with one visible message before and after
NOTICE:  PASS: unread count and offline undelivered IDs exclude own/hidden/cleared messages
DO
ROLLBACK
NOTICE:  PASS: test data rolled back (identity sequences may advance)
DO
```


Lần sơ bộ: version/draft/check đều exit 0, có tám thông báo PASS trong check. PowerShell 5 định dạng NOTICE trên stderr thành `NativeCommandError` trong output đã ghi, nhưng `psql` không thất bại; lần nghiệm thu dùng chuyển stderr vào stdout bên trong cmd để giữ output rõ ràng. Container sơ bộ đã dừng bằng `docker stop t3-pg-smoke` (exit 0), `--rm` tự bỏ DB thử.

## Nghiệm thu đúng image postgres:16 theo spec

```powershell
docker run -d --rm --name t3-pg -e POSTGRES_PASSWORD=<test-only> -p 55432:5432 postgres:16
docker exec t3-pg pg_isready -U postgres
cmd.exe /d /c 'docker exec -i t3-pg psql -X -v ON_ERROR_STOP=1 -U postgres -c "SELECT version();" 2>&1'
cmd.exe /d /c 'docker exec -i t3-pg psql -X -v ON_ERROR_STOP=1 -U postgres < docs\v1\schema-c-draft.sql 2>&1'
cmd.exe /d /c 'docker exec -i t3-pg psql -X -v ON_ERROR_STOP=1 -U postgres < docs\v1\schema-c-check.sql 2>&1'
```

Version exit 0; draft exit 0; check exit 0. Output thật bên dưới (stderr đã gộp vào stdout):

```text
                                                       version
----------------------------------------------------------------------------------------------------------------------
 PostgreSQL 16.15 (Debian 16.15-1.pgdg13+2) on x86_64-pc-linux-gnu, compiled by gcc (Debian 14.2.0-19) 14.2.0, 64-bit
(1 row)

BEGIN
CREATE SCHEMA
CREATE EXTENSION
CREATE TABLE
CREATE TABLE
CREATE TABLE
CREATE TABLE
CREATE TABLE
CREATE INDEX
CREATE INDEX
ALTER TABLE
CREATE TABLE
COMMIT
                             result
-----------------------------------------------------------------
 PASS: schema C created in v1_c_draft; no shared tables changed.
(1 row)

BEGIN
SET
INSERT 0 4
INSERT 0 1
INSERT 0 2
 setval
--------
   1000
(1 row)

NOTICE:  PASS: direct duplicate/reverse/self and target constraints
DO
INSERT 0 5
INSERT 0 12
INSERT 0 1
 setval
--------
   1000
(1 row)

DO
NOTICE:  PASS: encryption forms, sender membership and cursor integrity
UPDATE 1
UPDATE 1
INSERT 0 2
CREATE VIEW
NOTICE:  PASS: clear + hide + group join/leave boundaries; other users unchanged
NOTICE:  PASS: keyset pages with equal timestamps and hidden gaps
NOTICE:  PASS: case-insensitive substring respects visibility; ciphertext excluded
NOTICE:  PASS: locate message_id with one visible message before and after
NOTICE:  PASS: unread count and offline undelivered IDs exclude own/hidden/cleared messages
DO
ROLLBACK
NOTICE:  PASS: test data rolled back (identity sequences may advance)
DO
```


### Guard schema tồn tại và dọn DB thử

Chạy lại chính draft bằng lệnh psql trên cùng DB: mong đợi lỗi để bảo vệ schema đã có, không phải lần chạy nghiệm thu đầu tiên.

```text
BEGIN
ERROR:  schema "v1_c_draft" already exists
Expected guard exit: 3
```

`docker stop t3-pg` exit 0, output: t3-pg. Container dùng --rm nên DB thử được bỏ sau khi dừng.


## File thay đổi và kết luận kiểm chứng

- `docs/v1/data-contract-c.md`: contract/ERD/dictionary, quy tắc dữ liệu và câu hỏi #50.
- `docs/v1/schema-c-draft.sql`: schema độc lập, không DROP và không sửa schema chung.
- `docs/v1/schema-c-check.sql`: tám nhóm kiểm tra có assertion/expected exception, fixture rollback.
- `docs/v1/coordination-checklist.md`: thêm inventory và điểm nối #44, sửa đúng một dòng biên bản Minh.
- `results/T3.md`: kế hoạch, phát hiện, lệnh/output thật và giải thích vấn đáp.

Đúng image `postgres:16`, digest `sha256:f9a7b9ebf6f56201f949db745e47bc423c0f0f8294bafe991cc10bf74b029657`, máy chủ PostgreSQL 16.15 Debian: version/draft/check đều exit 0, mỗi nhóm check in PASS. Tái chạy draft trên schema đã có bị chặn exit 3 đúng dự kiến. Đã dừng cả `t3-pg-smoke` và `t3-pg`; không dùng CSDL dữ liệu thật, không chạy script DROP chung.

**Chưa kiểm tra:** Java/Maven/UI runtime, nội dung trực quan từng ảnh, schema tích hợp A/B/C, dữ liệu lớn, giao dịch đồng thời, DAO/Socket/ACK thật và mật mã thật. DDL chưa tự thực thi quyền DIRECT đúng hai người/quyền nhóm hiện tại; server phải kiểm tra như contract, chờ #50 chốt vị trí enforcement. Không có lời xác nhận của Anh/Khoa; không đóng issue, không push. Worker không sửa nhật ký/bằng chứng AI theo spec; điều phối ghi lại phiên và bằng chứng thật ở bước tích hợp.

Output terminal ở trên đã cắt khoảng trắng cuối dòng khi đưa vào Markdown; nội dung phiên bản/PASS/lỗi/exit code giữ nguyên. Lần kiểm tra staged đầu phát hiện khoảng trắng căn cột của psql trong report; đã dọn chúng và chạy lại diff check trước commit.
