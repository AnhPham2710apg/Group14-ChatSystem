# Đặc tả dữ liệu miền A của phiên bản V1

**Phụ trách:** Phạm Nhựt Anh — 24127014. **Phạm vi:** tài khoản, lịch sử đăng nhập, bạn bè và chặn. Đặc tả thống nhất với schema tích hợp PostgreSQL 16 tại `script/01_create_database_postgres.sql`, dữ liệu mẫu tại `script/02_dummy_data_postgres.sql` và quyết định nhóm ngày 15/11/2026. Đây là nguồn miền A dùng cho báo cáo V1.

## 1. Tài khoản

| Thuộc tính | Kiểu và quy tắc |
|---|---|
| user_id | INTEGER identity, khóa chính ổn định |
| username | VARCHAR(50), bắt buộc, không rỗng, trim; UNIQUE theo lower(username) |
| password_hash | VARCHAR(255), bắt buộc, không rỗng; lưu giá trị hash |
| full_name | VARCHAR(100), bắt buộc, không chỉ có khoảng trắng |
| email | VARCHAR(100), bắt buộc, không rỗng, trim; UNIQUE theo lower(email) |
| address / dob | VARCHAR(255) / DATE, tùy chọn; trigger kiểm ngày sinh không ở tương lai |
| gender | MALE/FEMALE/OTHER, mặc định OTHER |
| status / role | ACTIVE/LOCKED và USER/ADMIN, mặc định ACTIVE/USER |
| created_at / updated_at | TIMESTAMPTZ, thời điểm tạo và cập nhật; trigger cập nhật updated_at |
| deleted_at / last_unlocked_at | TIMESTAMPTZ tùy chọn, ghi xóa mềm và lần chuyển LOCKED → ACTIVE |

Username và email vẫn được giữ duy nhất sau xóa mềm. user_id là định danh dùng liên kết giữa các miền; thay đổi thông tin hiển thị không thay user_id. Đăng ký cấp vai trò USER; vai trò quản trị được quản lý theo phân quyền của hệ thống. Ngày sinh tùy chọn, không áp giới hạn tuổi bổ sung.

## 2. Lịch sử đăng nhập

| Thuộc tính | Kiểu và quy tắc |
|---|---|
| login_id | INTEGER identity, khóa chính |
| user_id | INTEGER, FK users ON DELETE SET NULL, cho phép NULL |
| attempted_username | VARCHAR(50), bắt buộc; tên được nhập tại thời điểm thử đăng nhập |
| login_time | TIMESTAMPTZ, mặc định thời gian hệ thống |
| ip_address | VARCHAR(45), tùy chọn |
| status | SUCCESS hoặc FAILED |

Một tài khoản có nhiều lần thử đăng nhập. Một lần thử có thể không gắn với tài khoản, ví dụ nhập tên không tồn tại. Xóa mềm giữ liên kết và lịch sử; SET NULL bảo vệ bản ghi khi áp dụng quy trình xóa cứng riêng. Kết quả đăng nhập phản ánh lần thử, độc lập với trạng thái khóa/mở hiện tại. Chỉ mục hỗ trợ truy xuất theo tài khoản và thời gian.

## 3. Bạn bè và lời mời

friendships lưu id (identity PK), user_id1, user_id2, requested_by, status, created_at và updated_at. Ba ID tham chiếu users theo ON DELETE RESTRICT. Cặp được chuẩn hóa user_id1 < user_id2 và UNIQUE; requested_by thuộc một trong hai đầu cặp. status là PENDING hoặc ACCEPTED.

Ví dụ user10 gửi user20: lưu (10,20), requested_by=10, status=PENDING. Khi người nhận chấp nhận, chuyển ACCEPTED. Hủy, từ chối hoặc hủy kết bạn bỏ quan hệ tương ứng. Việc kiểm tra người đang thao tác thuộc tầng nghiệp vụ; ràng buộc DB kiểm cấu trúc dữ liệu.

## 4. Chặn tài khoản

user_blocks có PK ghép (blocker_id, blocked_id), hai FK users ON DELETE RESTRICT, created_at và CHECK blocker_id khác blocked_id. Chặn có hướng: (10,20) và (20,10) là hai dòng độc lập.

Hàm block_user khóa hai user theo ID tăng dần, xóa friendship của cặp và thêm chiều chặn trong cùng transaction. Bỏ chặn xóa chiều chặn tương ứng, không tự tạo lại quan hệ bạn bè. Kiểm tra quyền người thao tác nằm ở tầng nghiệp vụ; không dùng cờ BLOCKED chung trong friendships.

## 5. Thống kê bạn bè

friend_edges lấy quan hệ ACCEPTED, loại tài khoản xóa mềm và cặp có chiều chặn. Tài khoản LOCKED vẫn được tính. friend_statistics cung cấp direct_friends và friends_with_two_hops:
- direct_friends là số bạn trực tiếp.
- friends_with_two_hops là số DISTINCT tài khoản đạt được qua một hoặc hai bước; loại chính mình, tài khoản xóa mềm và người có quan hệ chặn với tài khoản đang xem.
- Một tài khoản đi qua nhiều đường chỉ được tính một lần; tài khoản LOCKED có thể là bước trung gian.

## 6. Reset và tác động liên miền

Quy tắc nhận diện reset dùng cặp username + email; mật khẩu ngẫu nhiên được gửi tới email đã lưu theo thiết kế nghiệp vụ. Phản hồi dùng thông báo chung và kiểm soát tần suất ở tầng dịch vụ. V1 trình bày form nhập và kết quả mô phỏng.

change_account_state thực hiện khóa/mở/xóa mềm. Quy tắc miền B xử lý kế nhiệm OWNER, đóng nhóm khi hết thành viên hợp lệ và kết thúc báo cáo spam theo chu kỳ. Miền C giữ lịch sử tin nhắn cùng quyền truy cập tương ứng. Thứ tự khóa chung: users → chat_groups → conversations → conversation_participants.

## 7. ERD miền A

```mermaid
erDiagram
 USERS o|--o{ LOGINS : attempted_account
 USERS ||--o{ FRIENDSHIPS : endpoint_1
 USERS ||--o{ FRIENDSHIPS : endpoint_2
 USERS ||--o{ FRIENDSHIPS : requested_by
 USERS ||--o{ USER_BLOCKS : blocker
 USERS ||--o{ USER_BLOCKS : blocked
```

## 8. Bàn giao và kiểm chứng

Schema miền A nằm trong DDL tích hợp 12 bảng của nhóm, PR #68. Bộ schema/seed được chạy từ source sạch trên PostgreSQL 16; kết quả 76 kiểm tra SQL và 3 ca hai kết nối được ghi tại [kiểm chứng](db-verification-2026-11-15.md) và PR #71. Giao diện A01–A13 sử dụng các view chung trong preview/anh và các shell điều hướng Admin/User. Dữ liệu UI được quản lý trong phiên minh họa, phù hợp phạm vi giao diện và thiết kế DB của V1.

[Thiết kế chung](database-v1.md) · [Quyết định nhóm](decisions-2026-11-15.md) · [Bản ghi phân tích ban đầu](data-contract-a-history-2026-11-05.md).
