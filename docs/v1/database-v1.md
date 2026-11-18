# Thiết kế cơ sở dữ liệu tích hợp V1

DDL nộp: script/01_create_database_postgres.sql. Dữ liệu mẫu: script/02_dummy_data_postgres.sql. Quyết định: [biên bản 15/11](decisions-2026-11-15.md). Các file schema-a/b/c-draft lưu các bước thiết kế ban đầu. Đặc tả miền A hiện hành tại [data-contract-a.md](data-contract-a.md); script nộp dùng DDL và seed tích hợp. Bản tích hợp #68 đã được merge vào dev tại d5a6bbb; #53 đóng không merge vì được thay bằng bản tích hợp. Baseline dev đối chiếu là 53affb1; các thay đổi UI local không sửa DDL/seed.

## ERD

Chốt DB V1: Anh đã chấp nhận bộ schema/seed hiện tại, PostgreSQL 16 và kết quả review/kiểm chứng source sạch ngày 15/11/2026. Chỉ sửa schema/seed khi phát hiện lỗi cụ thể; báo cáo theo cùng bản này. Xem [xác nhận chốt DB](db-meeting-closeout-2026-11-15.md).

```mermaid
erDiagram
 USERS o|--o{ LOGINS : attempts
 USERS ||--o{ FRIENDSHIPS : endpoints_requester
 USERS ||--o{ USER_BLOCKS : blocker_target
 USERS ||--o{ GROUP_MEMBERS : membership
 CHAT_GROUPS ||--o{ GROUP_MEMBERS : members
 USERS ||--o{ SPAM_REPORTS : reporter_target
 USERS ||--o{ APP_OPEN_EVENTS : launches
 USERS o|--o{ CONVERSATIONS : direct_endpoints
 CHAT_GROUPS o|--o| CONVERSATIONS : group_chat
 CONVERSATIONS ||--o{ CONVERSATION_PARTICIPANTS : state
 USERS ||--o{ CONVERSATION_PARTICIPANTS : participant
 CONVERSATIONS ||--o{ MESSAGES : history
 CONVERSATION_PARTICIPANTS ||--o{ MESSAGES : sender_in_conversation
 USERS ||--o{ MESSAGE_HIDDEN : personal_hiding
 MESSAGES ||--o{ MESSAGE_HIDDEN : hidden_message
```

Sơ đồ biểu diễn quan hệ khái quát; mỗi endpoint DIRECT có thể NULL tùy type. Ba FK cursor của participant trỏ cặp (conversation_id,message_id), tạo quan hệ vòng có chủ đích: tạo participant trước, tin sau, rồi cập nhật cursor. Đúng một OWNER hợp lệ của nhóm mở được kiểm tra trì hoãn cuối transaction; không thể diễn đạt chỉ bằng một CHECK hàng đơn lẻ.

## Từ điển dữ liệu

| Bảng | Cột và kiểu dữ liệu | Khóa và quy tắc |
|---|---|---|
| users | user_id INTEGER identity; username VARCHAR(50); password_hash VARCHAR(255); full_name VARCHAR(100); email VARCHAR(100); address VARCHAR(255); dob DATE; gender VARCHAR(10); status/role VARCHAR(20); created_at/updated_at/deleted_at/last_unlocked_at TIMESTAMPTZ | PK user_id; lower-unique username/email kể cả deleted. address/dob/deleted_at/last_unlocked_at nullable; các trường còn lại NOT NULL. gender MALE/FEMALE/OTHER; ACTIVE/LOCKED; USER/ADMIN. Trigger chống ngày sinh tương lai và cập nhật updated_at. password_hash không phải mật khẩu thô. |
| logins | login_id INTEGER identity; user_id INTEGER nullable; attempted_username VARCHAR(50); login_time TIMESTAMPTZ; ip_address VARCHAR(45) nullable; status VARCHAR(20) | PK login_id; FK users SET NULL phòng vệ cho quy trình purge riêng. SUCCESS/FAILED, giữ attempted_username kể cả không tìm thấy user; xóa mềm không làm mất FK. |
| friendships | id INTEGER identity; user_id1/user_id2/requested_by INTEGER; status VARCHAR(20); created_at/updated_at TIMESTAMPTZ | PK id; UNIQUE cặp; user_id1 < user_id2; requester thuộc cặp; ba FK users RESTRICT. PENDING/ACCEPTED. Hủy/từ chối bỏ row, lịch sử lời mời chưa được lưu riêng. |
| user_blocks | blocker_id/blocked_id INTEGER; created_at TIMESTAMPTZ | PK cặp có hướng; hai FK users RESTRICT; khác nhau. Hàm block_user hủy friendship và thêm block cùng transaction. |
| chat_groups | group_id INTEGER identity; group_name VARCHAR(100); is_encrypted BOOLEAN; closed_at TIMESTAMPTZ nullable; created_at/updated_at TIMESTAMPTZ | PK group_id; tên không rỗng. closed_at NULL = mở, khác NULL = đóng giữ lịch sử. Không lưu khóa mã hóa rõ hoặc thêm bảng archive. |
| group_members | group_id/user_id INTEGER; role VARCHAR(10); joined_at TIMESTAMPTZ | PK cặp, FK nhóm/user RESTRICT; OWNER/ADMIN/MEMBER. Unique partial tối đa một OWNER; trigger deferred yêu cầu nhóm mở có OWNER ACTIVE chưa deleted. Khóa thay đổi membership theo nhóm; vào lại cập nhật joined_at hiện tại. |
| spam_reports | report_id INTEGER identity; reporter_id/reported_id INTEGER; reason_code VARCHAR(50); reason_detail TEXT nullable; status VARCHAR(20); created_at TIMESTAMPTZ; processed_at TIMESTAMPTZ nullable | PK report_id; FK users RESTRICT; không tự báo cáo. Mã cố định và OTHER cần chi tiết; PENDING/PROCESSED/DISMISSED, processed_at nhất quán status. Không có processed_by. View pending_spam_current_cycle loại báo cáo trước last_unlocked_at. |
| app_open_events | event_id BIGINT identity; user_id INTEGER; launch_id UUID; opened_at TIMESTAMPTZ | PK event_id, FK users RESTRICT; UNIQUE(user_id,launch_id), retry giữ ID dùng ON CONFLICT DO NOTHING. opened_at không tự dùng thời điểm retry. |
| conversations | conversation_id BIGINT identity; type VARCHAR(6); user_low_id/user_high_id/group_id INTEGER nullable | PK conversation_id; DIRECT có low < high, không group; GROUP chỉ có group. UNIQUE cặp DIRECT và group_id. Các FK users/group RESTRICT. |
| conversation_participants | conversation_id BIGINT; user_id INTEGER; last_read_message_id/last_delivered_message_id/cleared_before_message_id BIGINT nullable; history_visible_from_message_id BIGINT bắt buộc ghi rõ; history_visible_through_message_id BIGINT nullable | PK cặp, FK conversation/user RESTRICT; ba composite FK cursor tới messages cùng conversation. COALESCE(read,0) <= COALESCE(delivered,0). from > 0, through >= 0. Giữ row khi rời để giữ FK lịch sử; quyền gửi dựa trên membership hiện tại. |
| messages | message_id BIGINT identity; conversation_id BIGINT; sender_id INTEGER; created_at TIMESTAMPTZ; is_encrypted BOOLEAN; content TEXT/ciphertext BYTEA/key_version INTEGER nullable theo loại | PK message_id, UNIQUE(conversation_id,message_id); FK sender tới participant cùng conversation. Tin thường: content không rỗng, cipher/version NULL. Tin mã hóa: content NULL, ciphertext không rỗng, version > 0. Không lưu khóa rõ. |
| message_hidden | user_id INTEGER; message_id BIGINT | PK cặp, FK users/messages RESTRICT. Quyền ẩn tin thuộc participant phải được service kiểm tra; biết ID không tự có quyền đọc/ẩn. |

Các cột không ghi nullable là NOT NULL trừ các cột điều kiện đã chỉ rõ ở conversations/messages. Xem DDL để biết default và constraint chính xác; không dùng từ điển này thay schema thực thi.

## Hàm, view và ranh giới xử lý

- resolve_group_owner: chọn tay hoặc kế nhiệm, đóng nếu hết người hợp lệ, giữ participant/tin cũ khi rời. change_account_state: khóa/xóa mềm, xử lý OWNER cùng transaction, kết thúc báo cáo pending và ghi mốc mở khóa. Không tự trả OWNER khi mở khóa.
- submit_spam: khóa cặp user, chỉ nhận hai user đủ điều kiện và có tin DIRECT từ người bị báo. Chưa có API xác thực hoặc rate-limit. block_user giữ block và hủy friendship nguyên tử; V2 phải chặn lời mời/kết bạn đang bị block với cùng thứ tự khóa.
- eligible_senders mô tả điều kiện tài khoản/membership/nhóm mở; chưa phải trigger gửi tin hoặc kiểm tra quyền phiên. Tin DIRECT còn phải được service kiểm tra người nhận và block theo contract trước INSERT. Không coi view là cơ chế bảo mật.
- friend_statistics tính 2A; activity_statistics(from,until) cung cấp ba cột và lọc theo open_count; monthly_statistics(year) trả đủ 12 tháng. Lịch sử thông kê không giảm bởi clear/hidden/xóa mềm.
- Quyền người gọi, JOIN/LEAVE đồng thời B/C, giới hạn report/reset, ACK thật, E2EE, BCrypt verification và connection JDBC vẫn thuộc V2. SQL tham chiếu không chứng minh những chức năng Java đó đã chạy.

## Chạy và kiểm tra

Dùng PostgreSQL **server 16**, một DB mới rỗng. Chủ DB cần quyền CREATE và quyền tạo pg_trgm; script dùng extension tại public và báo lỗi nếu extension có sẵn ở schema khác. Không DROP hoặc tự di chuyển extension đang dùng. Script cố ý báo lỗi khi chạy lại trên DB đã có bảng, không âm thầm reset dữ liệu.

```powershell
psql -X -v ON_ERROR_STOP=1 -d chat_system_group14 -f script/01_create_database_postgres.sql
psql -X -v ON_ERROR_STOP=1 -d chat_system_group14 -f script/02_dummy_data_postgres.sql
powershell -NoProfile -File scripts/verify-v1-schema.ps1 -PostgresBin 'C:\duong-dan\PostgreSQL\16\bin'
```

Runner tạo cluster tạm với mật khẩu ngẫu nhiên/port riêng, kiểm tra schema/seed/constraint và các kiểm tra hai kết nối đồng thời, rồi dừng server. Không dùng DB đang làm việc. Các tài khoản mẫu dùng email example.test và BCrypt của mật khẩu công khai DemoV1!2026; không dùng cấu hình demo khi triển khai thật. Ciphertext mẫu chỉ để kiểm tra hình thức dữ liệu, không phải kết quả mã hóa hợp lệ.

Docker Compose chỉ init script khi volume mới rỗng; không cập nhật hoặc xóa volume đang có bằng script này. Nếu chuyển từ schema khung cũ, cần migration riêng và sao lưu, không chạy chồng DDL mới.

## Bổ sung sau review Minh và Khoa

Mốc lịch sử không còn DEFAULT: mọi INSERT participant phải ghi rõ; nhóm thêm/vào lại phải lấy max ID + 1 dưới khóa conversation, DIRECT ban đầu có thể ghi 1. NOT NULL chỉ chặn bỏ sót, không tự chứng minh giá trị service chọn là đúng. Có index participant theo user. Nhóm đóng chặn INSERT/UPDATE/DELETE membership dưới khóa nhóm; OWNER cuối rời được xóa membership khi nhóm còn mở rồi đặt closed_at cùng transaction.

Danh sách hoạt động gồm user có lượt mở hoặc đã gửi tin trong khoảng chọn; người chỉ chat có open_count=0 và vẫn lọc theo số lượt mở (4A). message_hidden và INSERT messages vẫn cần kiểm tra quyền phiên ở service; eligible_senders không tự cấm INSERT SQL trực tiếp. Chưa triển khai API send/join hay chứng minh serialize cấp message_id bằng code backend.
