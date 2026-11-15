# Đặc tả dữ liệu miền B — bản nháp issue #20

> Cập nhật 15/11/2026: các quyết định cuối và schema tích hợp được ghi tại [quyết định nhóm](decisions-2026-11-15.md) và [thiết kế chung](database-v1.md). Nội dung nháp bên dưới giữ để truy nguồn, không dùng các mục “chờ nhóm chốt” cũ thay quyết định mới. Script nộp là script/01_create_database_postgres.sql, không phải schema miền có namespace/stub.


Ngày 06/11/2026 · Bùi Nguyễn Đăng Khoa · **Đề xuất cá nhân, chưa được nhóm thông qua**.

Phạm vi: nhóm và quyền, báo cáo spam, dữ liệu cho đăng ký và hoạt động. Dựa trên đề Final Project trang 2–4, `script/01_create_database_postgres.sql`, trao đổi với Khoa và bản nháp miền A tại PR #37 (commit `9143b16`). Không phải hợp đồng cuối, migration hay schema dùng cho ứng dụng. Đề V1 yêu cầu giao diện và thiết kế CSDL; xử lý sự kiện, kết nối và nghiệp vụ thật thuộc V2. Codex hỗ trợ đối chiếu, soạn bản nháp và giải thích; Khoa đề xuất các quy tắc, xem xét và tự chạy thử. Nhật ký AI cá nhân và minh chứng hội thoại cần tiếp tục bổ sung theo thực tế.

## Đối chiếu và quyết định đề xuất

| Nội dung | Hiện trạng script chung | Đề xuất của Khoa / điểm còn mở |
|---|---|---|
| Nhóm | `chat_groups` có tên, người tạo, thời gian và tùy chọn mã hóa. | Có OWNER, ADMIN, MEMBER; một OWNER cho nhóm hoạt động. Bỏ `created_by` nếu nhóm chấp thuận không lưu lịch sử người tạo. Mã hóa thực tế và quản lý khóa cần nhóm thiết kế riêng; bản nháp không lưu khóa thô. |
| Thành viên | `group_members` có `role`, thời gian tham gia và cặp nhóm/người dùng duy nhất. | Khoa đề xuất lưu OWNER trong `role`, không có `owned_by`; mỗi nhóm tồn tại có đúng một OWNER. OWNER có quyền ADMIN và gán/bỏ ADMIN; khi rời chọn chuyển OWNER hoặc xóa nhóm. |
| Spam | Có người báo, người bị báo, lý do, trạng thái và thời gian tạo. | Chọn lý do có sẵn bắt buộc, mô tả thêm tùy chọn. PENDING chưa xử lý, PROCESSED khi đã khóa tài khoản bị báo, DISMISSED khi admin bỏ qua. Khóa tài khoản chuyển các báo cáo PENDING của tài khoản đó thành PROCESSED; giữ DISMISSED. Không nhận báo cáo mới khi tài khoản bị khóa/xóa. Danh mục lý do và lưu admin/thời điểm xử lý chờ nhóm. |
| Đăng ký | `users.created_at` ghi ngày tạo; script hiện có xóa dây chuyền ở nhiều FK. | Đếm tài khoản tạo trong khoảng; đề xuất xóa mềm để giữ lịch sử đăng ký. Cần miền A quyết định trạng thái xóa, username/email và chính sách ẩn/xóa thông tin cá nhân. |
| Mở app | `logins` chỉ lưu đăng nhập, chưa ghi từng lần mở app. | Bảng `app_open_events` lưu tài khoản và thời điểm cho mỗi lần mở hợp lệ đã xác định tài khoản. Đếm dòng cho lượt mở, đếm tài khoản khác nhau cho số người. Không tính lần không xác định được tài khoản; app mở từ tháng trước không tự tính là mở trong tháng này. |
| Chat | `messages` lưu người gửi, người nhận/nhóm và thời điểm gửi. | Đếm người nhận và nhóm **khác nhau** mà user đã gửi ít nhất một tin trong khoảng. Cần C chốt chính sách khi tin, user hoặc nhóm bị xóa; không tự kết luận dữ liệu hiện tại giữ được lịch sử. |

## ERD nháp miền B

`USERS` bên dưới là tham chiếu tới miền A; SQL chạy thử tạo một bảng thay thế tối thiểu, không phải bản A cuối. `MESSAGES` thuộc miền C nên không thiết kế lại ở đây. Sơ đồ thể hiện các bảng và quan hệ chính để thảo luận; không phải sơ đồ đầy đủ của toàn bộ hệ thống.

```mermaid
erDiagram
    USERS ||--o{ GROUP_MEMBERS : participates
    CHAT_GROUPS ||--o{ GROUP_MEMBERS : contains
    USERS ||--o{ SPAM_REPORTS : reports
    USERS ||--o{ SPAM_REPORTS : reported
    USERS ||--o{ APP_OPEN_EVENTS : opens
    USERS ||--o{ MESSAGES : sends
    CHAT_GROUPS o|--o{ MESSAGES : receives
    USERS {
        integer user_id PK
        timestamptz created_at
        string status
    }
    CHAT_GROUPS {
        integer group_id PK
        string group_name
        boolean is_encrypted
        timestamptz created_at
        timestamptz updated_at
    }
    GROUP_MEMBERS {
        integer group_id PK,FK
        integer user_id PK,FK
        string role
        timestamptz joined_at
    }
    SPAM_REPORTS {
        integer report_id PK
        integer reporter_id FK
        integer reported_id FK
        string reason_code
        string reason_detail
        string status
        timestamptz created_at
    }
    APP_OPEN_EVENTS {
        integer event_id PK
        integer user_id FK
        uuid launch_id
        timestamptz opened_at
    }
```

Sơ đồ chỉ thể hiện quan hệ chính; ràng buộc về số lượng OWNER và báo cáo được mô tả bên dưới. Một user có thể thuộc nhiều nhóm và một nhóm có nhiều user. Báo cáo có hai quan hệ tới user: người báo và người bị báo.

## Từ điển dữ liệu nháp

| Bảng / trường | Ý nghĩa và quy tắc đề xuất |
|---|---|
| `chat_groups.group_id` | Mã nhóm, khóa chính. |
| `group_name` | Tên bắt buộc, tối đa 100 ký tự, không chỉ khoảng trắng. |
| `is_encrypted` | Cờ tùy chọn mã hóa nhóm; **không chứng minh mã hóa đã hoạt động**. Thiết kế khóa thuộc nhóm/V2. |
| `created_at`, `updated_at` | Thời điểm tạo/cập nhật; SQL không tự cập nhật `updated_at` khi sửa. |
| `group_members.group_id`, `user_id` | Khóa chính ghép và khóa ngoại đến nhóm/user; một người chỉ có một dòng thành viên trong mỗi nhóm. Đây là thay đổi nháp so với `id` trong script cũ, cần nhóm review tương thích trước tích hợp. |
| `role` | `OWNER`, `ADMIN`, `MEMBER`. Chỉ mục ngăn hai OWNER; constraint trigger trì hoãn kiểm tra nhóm tồn tại có OWNER khi kết thúc transaction. Tạo nhóm và OWNER cùng transaction; chuyển quyền hạ OWNER cũ trước rồi nâng OWNER mới trong cùng transaction. |
| `joined_at` | Thời điểm tham gia; chưa lưu lịch sử rời nhóm, cấp quyền hay chuyển quyền. |
| `spam_reports.report_id` | Mã báo cáo. |
| `reporter_id`, `reported_id` | Người báo và người bị báo; không được là cùng tài khoản. |
| `reason_code`, `reason_detail` | Mã lý do được chọn là bắt buộc và không chỉ khoảng trắng; mô tả thêm là tùy chọn. SQL chưa giới hạn danh mục mã lý do vì danh mục còn cần nhóm duyệt. |
| `status`, `created_at` | Trạng thái PENDING/PROCESSED/DISMISSED và thời điểm báo cáo. Không suy ra `PROCESSED` từ trạng thái user trong SQL nháp. |
| `app_open_events.event_id` | Mã sự kiện. |
| `user_id`, `opened_at` | Tài khoản được xác thực và thời điểm lần khởi chạy; không ghi sự kiện ẩn danh. Quy tắc ghi khi xác thực muộn cần nhóm chốt thời điểm và nhận diện phiên. |
| `launch_id` | UUID do ứng dụng tạo cho một lần khởi chạy; UNIQUE `(user_id, launch_id)` để có thể chống ghi trùng cho cùng tài khoản/lần mở. Là cơ chế đề xuất; đổi tài khoản trong cùng lần mở cần chốt. |

Các cột `is_encrypted`/`launch_id` chỉ lưu thông tin, không tự tạo mã hóa, xác thực hay sự kiện. Khoa đề xuất báo cáo theo múi giờ Việt Nam `Asia/Ho_Chi_Minh` (UTC+7); khoảng ngày/tháng gồm đầu khoảng và không gồm đầu khoảng kế tiếp. Một lần mở được gán `launch_id` và thời điểm mở; giữ cùng ID khi gửi lại. Đăng nhập/đăng xuất lại trong cùng lượt mở không tự tạo lượt mở mới. Đề xuất này chờ nhóm review.

## Đề xuất quyền nhóm để review

| Thao tác | MEMBER | ADMIN | OWNER |
|---|---|---|---|
| Đổi tên nhóm, thêm thành viên | Có | Có | Có |
| Xóa thành viên | Không | Có | Có |
| Gán/bỏ quyền ADMIN, chuyển OWNER, xóa nhóm | Không | Không | Có |

Khoa đề xuất khi tài khoản OWNER bị admin hệ thống khóa/xóa, thông báo các nhóm liên quan và chuyển OWNER sang một ADMIN để nhóm tiếp tục; cách chọn ADMIN và trường hợp không có ADMIN khác cần nhóm quyết định. Đây là nghiệp vụ V2, SQL nháp không tự chọn OWNER hoặc kiểm tra ai thao tác. Đề xuất không lưu `created_by` hay lịch sử thay vai trò/thành viên.

## Những giới hạn cần đặc biệt review

1. Chỉ mục cùng constraint trigger đề xuất ràng buộc đúng một OWNER khi kết thúc transaction. Tạo nhóm + OWNER và chuyển quyền phải cùng transaction, hạ OWNER cũ trước khi bổ nhiệm OWNER mới; thao tác đồng thời có thể phải thử lại transaction nếu deadlock. Bản nháp chặn TRUNCATE trực tiếp bảng thành viên vì thao tác đó bỏ qua trigger xóa từng dòng. ADMIN/OWNER kiểm tra quyền tại service, không phải `CHECK` SQL đơn lẻ. Chưa kiểm thử đồng thời nhiều giao dịch.
2. Bản nháp không tự cập nhật spam khi khóa tài khoản và không tự chặn báo cáo tới user bị khóa. Hai hành động cần quy tắc nhất quán/transaction khi tích hợp; chốt trường hợp đồng thời và mở khóa cùng miền A. Tạm dùng FK `RESTRICT` trong miền B để không tự xóa lịch sử khi xóa cứng user; chính sách cuối cần nhóm quyết định.
3. `launch_id` chỉ chống lưu trùng **nếu** ứng dụng dùng lại cùng ID khi gửi lại. Đăng nhập lại trong cùng lần mở không tự tạo lượt mới; mở chưa đăng nhập rồi đăng nhập thành công được ghi một lượt. Sự kiện mở app phải do ứng dụng/server gửi; trigger DB không thể tự phát hiện người dùng mở app.
4. Bản nháp không gắn trực tiếp với `users`, `messages`, data mẫu hoặc DDL của A/C; cần đối chiếu tên, kiểu, chính sách xóa và ràng buộc trước khi một người tích hợp schema cuối. `created_at` của user chỉ giữ số đăng ký lịch sử nếu thông tin đó được giữ sau xóa mềm.
5. Các đề xuất của Khoa về bỏ lịch sử, lý do bắt buộc, quyền nhóm và chuyển OWNER khi bị khóa/xóa vẫn cần nhóm duyệt. Số liệu khi xóa tin/nhóm và định nghĩa lọc “số hoạt động” cần thống nhất cùng Minh; chính sách xóa user cần thống nhất cùng Nhựt Anh.

## Checklist câu hỏi cần nhóm thảo luận

Các nội dung sau ghi nhận đề xuất, chưa phải quyết định của nhóm:

- [ ] **OWNER:** review đề xuất của Khoa về OWNER trong `role`, bảng quyền và không lưu lịch sử/người tạo; khi OWNER bị khóa/xóa chọn ADMIN nào, và xử lý ra sao nếu không có ADMIN khác. Nhóm xác nhận chính sách chuyển quyền, xóa nhóm và điều kiện đúng một OWNER.
- [ ] **Báo cáo:** review danh mục lý do chọn sẵn bắt buộc, mô tả thêm tùy chọn; khi khóa tài khoản xử lý PENDING và giữ DISMISSED, không nhận báo cáo khi bị khóa/xóa. Khi mở khóa giữ PROCESSED cũ và cho báo cáo mới; chốt có cần lưu admin xử lý và thời điểm xử lý hay không.
- [ ] **Đăng ký và xóa tài khoản:** xác nhận xóa mềm giữ dữ liệu đủ để đếm đăng ký; tài khoản đã xóa không đăng nhập/hiện trong tìm kiếm; quy tắc đăng ký lại username/email và thông tin nào được giữ, ẩn hoặc xóa. Đồng bộ với miền A và các khóa ngoại miền B/C.
- [ ] **Mở ứng dụng:** review đề xuất ghi nhớ thời điểm khởi chạy và gắn tài khoản sau xác thực, không đếm lại khi đăng nhập trong cùng lượt mở; dùng cùng `launch_id` khi gửi lại và thống kê theo giờ Việt Nam. Không tính lượt chưa xác định tài khoản hoặc ứng dụng tiếp tục chạy từ tháng trước là lượt mở mới.
- [ ] **Thống kê chat:** xác nhận đếm người/nhóm khác nhau theo tin đã gửi; thống kê còn giữ hay thay đổi khi tin nhắn, người dùng hoặc nhóm bị xóa. Chốt bộ lọc “số lượng hoạt động” có phải là số lượt mở app hay không.
- [ ] **Tích hợp:** chốt ranh giới với bảng users và messages, chính sách xóa/mã hóa, người tích hợp DDL và người review; chạy script tổng hợp trên PostgreSQL 16 với DB sạch. Quyết định các quy tắc nghiệp vụ nào thuộc CSDL và quy tắc nào thuộc ứng dụng/server.

## Hướng dẫn kiểm tra trên Windows / VS Code

Tệp [`khoa-schema-b-draft.sql`](khoa-schema-b-draft.sql) là SQL thử trong schema riêng `v1_b_draft`, bao gồm **bảng users giả lập tối thiểu**. Không chạy trên CSDL có dữ liệu quan trọng; không chạy trên schema chung. Cần PostgreSQL 16 và `psql` để thử, và quyền tạo CSDL trên máy thử. Mật khẩu được hỏi riêng khi kết nối.

Trong VS Code, mở repo và **Terminal → New Terminal**. Sau khi cài PostgreSQL 16, dùng một DB thử mới (thay `<postgres-user>`):

```powershell
createdb -U <postgres-user> group14_b_draft_test
psql -X -v ON_ERROR_STOP=1 -U <postgres-user> -d group14_b_draft_test -f .\docs\v1\khoa-schema-b-draft.sql
psql -X -v ON_ERROR_STOP=1 -U <postgres-user> -d group14_b_draft_test -f .\docs\v1\khoa-schema-b-check.sql
```

Nếu Windows không nhận `createdb` hoặc `psql`, dùng đường dẫn đầy đủ đến thư mục `bin` PostgreSQL 16 trên máy. Script kiểm tra tự rollback dữ liệu thử; script tạo schema cố ý báo lỗi nếu `v1_b_draft` đã tồn tại, không tự xóa dữ liệu. Để thử lại, dùng DB thử mới do bạn chủ động tạo.

## Kết quả kiểm tra và phạm vi

- Ngày 06/11/2026, Khoa báo đã trực tiếp chạy thành công **phiên bản trước các thay đổi OWNER/lý do spam**; đây là kết quả do Khoa cung cấp, Codex không trực tiếp quan sát. Kết quả cũ không xác nhận phiên bản mới.
- Ngày 06/11/2026, Codex chạy lại cả hai script phiên bản mới thành công trên một PostgreSQL 16.15 thử riêng, không dùng CSDL thử của Khoa: script tạo kết thúc `COMMIT`, script kiểm tra kết thúc `ROLLBACK` và không báo lỗi. Máy chủ thử được dừng sau khi chạy. Đây là kiểm tra một phiên, chưa kiểm thử các giao dịch đồng thời hay schema tích hợp.
- Script kiểm tra được bổ sung các tình huống thiếu OWNER, xóa/hạ OWNER cuối, chuyển OWNER, xóa nhóm, lý do báo cáo trống/thiếu; vẫn kiểm tra trùng thành viên, hai OWNER, user không tồn tại, tự báo cáo, trạng thái không hợp lệ, trùng lượt mở và đếm 3 lượt/2 người. Dữ liệu kiểm tra nằm trong transaction được `ROLLBACK`; sequence ID có thể vẫn tăng, nên chỉ dùng DB thử.
- Chưa kiểm thử độc lập lại kết quả người dùng báo, schema chung sau tích hợp A/B/C, chính sách chuyển OWNER, tự cập nhật báo cáo khi khóa tài khoản, sự kiện mở app thực tế hoặc thống kê từ messages. Script không thực thi các nghiệp vụ đó.
- Nếu có, bổ sung ảnh chụp terminal thực tế và thông tin phiên chạy do Khoa xác nhận; không đưa mật khẩu vào bằng chứng. Các kết quả và điều kiện cần nhóm chấp nhận trong buổi review trước khi tích hợp.
