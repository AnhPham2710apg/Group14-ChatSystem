# Đặc tả miền A và ERD nháp — #20

07/11/2026 · AnhPham · **Bản nháp #47, chưa được nhóm thông qua**.
Nguồn: Final Project.pdf tr.2–4, script/01_create_database_postgres.sql, User.java.
Không sửa model/DDL chung; bản SQL minh họa riêng ở schema-a-draft.sql. JDBC/DAO và nghiệp vụ thật thuộc V2.

Quyết định đề xuất, bảng đối chiếu UI, contract liên miền và giới hạn kiểm tra: [domain-a-review.md](domain-a-review.md). Các thay đổi SQL ngày 07/11 hiện thực phương án để review, chưa phải xác nhận nhóm đã chọn.

## Hiện trạng và khoảng trống

| Miền | Script chung hiện có | Điểm cần chốt / đề xuất |
|---|---|---|
| users | PK user_id; username/email UNIQUE; họ tên, hash, địa chỉ, dob; status/role/gender có DEFAULT | DEFAULT chưa giới hạn giá trị/NULL; đề xuất CHECK/NOT NULL cho enum. Username/email phân biệt hoa thường hiện chưa thống nhất. Không đổi ID để tránh vỡ FK miền B/C |
| logins | FK user_id NOT NULL, ON DELETE CASCADE; thời gian, IP, status | Không lưu được login sai username không tồn tại; đề xuất nullable user_id + attempted_username. Chốt giữ lịch sử khi xóa user: SET NULL thay CASCADE trong bản nháp |
| friendships | Hai FK user_id1/2, status PENDING/ACCEPTED/BLOCKED, action_user_id; UNIQUE(user_id1,user_id2) | Chưa chống tự kết bạn, cặp đảo chiều, action nằm ngoài cặp; một trạng thái BLOCKED không diễn đạt hai bên cùng chặn. Đề xuất cặp chuẩn hóa + bảng chặn có hướng riêng |
| User.java | Có các thuộc tính cơ bản nhưng chưa có address/role/updated_at | Preview dùng control/data cục bộ, không đổi constructor/model chung. Bàn giao nhu cầu dữ liệu này cho nhóm trước V2 |

## Dictionary đề xuất

| Bảng / trường | Kiểu và quy tắc | UI / ý nghĩa |
|---|---|---|
| users.user_id | INTEGER identity PK | Khóa nội bộ bất biến, không dùng tên làm khóa |
| username | VARCHAR(50), NOT NULL; không rỗng, không khoảng trắng hai đầu; UNIQUE lower(username) | Giữ cách viết để hiển thị, nhận diện không phân biệt hoa thường; chưa xử lý tương đương Unicode/không dấu |
| password_hash | VARCHAR(255), NOT NULL; không lưu password thô | Không đưa vào bảng UI; hashing thực hiện ở V2 #4 |
| full_name / email | VARCHAR(100), NOT NULL; email UNIQUE lower(email), không khoảng trắng hai đầu | Email không phân biệt hoa thường là chính sách đề xuất của ứng dụng; không tự suy ra mọi nhà cung cấp email xử lý giống nhau. Định dạng thuộc ứng dụng |
| address / dob | VARCHAR(255) / DATE, nullable | Trường địa chỉ/ngày sinh; tính bắt buộc và kiểm tra ngày tương lai chờ nhóm chốt |
| gender | VARCHAR(10), MALE/FEMALE/OTHER, NOT NULL mặc định OTHER | Nhãn UI Nam/Nữ/Khác; quy tắc không cung cấp cần thống nhất |
| status / role | ACTIVE/LOCKED và USER/ADMIN; NOT NULL | Trạng thái khóa và phân hệ; role không cho user tự chọn lúc đăng ký |
| created_at / updated_at | TIMESTAMPTZ NOT NULL | Thứ tự ngày tạo; bản SQL không tự tạo trigger updated_at, tầng ghi phải cập nhật |
| deleted_at | TIMESTAMPTZ nullable | NULL = chưa xóa mềm; xóa mềm giữ ID/FK, không đăng nhập/tìm kiếm. Username/email vẫn được giữ duy nhất kể cả sau xóa |
| logins.login_id / user_id | identity PK / nullable FK users, SET NULL | Một user có 0..n lần login; một dòng có 0..1 user để lưu cả username không tồn tại |
| attempted_username | VARCHAR(50), NOT NULL | Dữ liệu nhận diện tại lúc thử login; không ghi mật khẩu/token |
| login_time / ip_address / status | TIMESTAMPTZ, VARCHAR(45) nullable, SUCCESS/FAILED | username và họ tên hiển thị từ user nếu còn tồn tại; giữ username đã thử khi user bị xóa. Nếu cần họ tên lịch sử bất biến phải chốt thêm snapshot |
| friendships.id | identity PK | ID quan hệ |
| user_id1 / user_id2 | FK users RESTRICT, NOT NULL; user_id1 < user_id2; UNIQUE cặp | Cặp không hướng chuẩn hóa min/max; quan hệ bạn bè là hai chiều; ưu tiên xóa mềm user |
| requested_by | FK users RESTRICT, phải thuộc cặp | Người gửi lời mời; giữ hướng khi status=PENDING |
| status | PENDING/ACCEPTED, NOT NULL | Từ chối/hủy/xóa quan hệ: đề xuất xóa row trong V2; lịch sử yêu cầu nếu cần phải thiết kế thêm |
| user_blocks.blocker_id / blocked_id | PK ghép, FK users RESTRICT; khác nhau | A chặn B và B chặn A là hai row độc lập; không dùng một cờ BLOCKED cho cả cặp |

## ERD đề xuất (khác script hiện tại ở bảng chặn và login)

```mermaid
erDiagram
    USERS ||--o{ FRIENDSHIPS : endpoint_1
    USERS ||--o{ FRIENDSHIPS : endpoint_2
    USERS ||--o{ FRIENDSHIPS : requested_by
    USERS o|--o{ LOGINS : attempted_account
    USERS ||--o{ USER_BLOCKS : blocker
    USERS ||--o{ USER_BLOCKS : blocked
    USERS {
        int user_id PK
        string username UK
        string email UK
        string password_hash
        string full_name
        string address
        date dob
        string gender
        string status
        string role
        datetime deleted_at
    }
    LOGINS {
        int login_id PK
        int user_id FK
        string attempted_username
        datetime login_time
        string status
    }
    FRIENDSHIPS {
        int id PK
        int user_id1 FK
        int user_id2 FK
        int requested_by FK
        string status
    }
    USER_BLOCKS {
        int blocker_id PK,FK
        int blocked_id PK,FK
    }
```

## Ví dụ kiểm tra mô hình và quy tắc V2 chờ chốt

1. A=10 gửi B=20: cặp (10,20), requested_by=10, PENDING. B gửi trước thì requested_by=20, cặp vẫn (10,20); không thêm cặp (20,10).
2. B chấp nhận: chỉ người nhận lời mời được chấp nhận; chuyển ACCEPTED. CHECK SQL không tự kiểm tra người đang đăng nhập.
3. A chặn B: thêm user_blocks(10,20) và bỏ friendship trong cùng transaction V2; B không gửi lời mời lại A hoặc tìm A theo quy tắc đề. Nếu B cũng chặn A, thêm (20,10). Bỏ chặn một phía không tự kết bạn lại hoặc xóa row chặn phía còn lại.
4. Không cho pending/accepted tồn tại đồng thời với chặn theo chính sách nhóm; đây là quy tắc liên bảng cần service/transaction hoặc trigger sau khi thống nhất, chưa được SQL nháp bảo đảm.
5. Đếm bạn trực tiếp: tập DISTINCT hàng xóm ACCEPTED. Đề xuất cột “tính cả bạn của bạn” là DISTINCT hợp hàng xóm 1/2 bước, loại chính mình và trùng lặp, không phải tổng degree. Cần nhóm xác nhận có loại blocked và có tính trực tiếp trong cột thứ hai hay không.
6. Login FAILED username lạ: user_id=NULL; attempted_username vẫn có. Lúc tạo SUCCESS phải xác định được user hợp lệ ở tầng service; sau khi xóa user, SET NULL cũng có thể áp dụng lên lịch sử SUCCESS cũ. Vì vậy không dùng CHECK cấm mọi SUCCESS có user_id=NULL. UI có thể hiện “không xác định” thay họ tên.

## Phụ thuộc cần nhóm quyết định

- [ ] B/C xác nhận tách user_blocks và cách chuẩn hóa cặp; nếu giữ schema cũ thì không áp SQL đề xuất. Dữ liệu mẫu BLOCKED/action_user_id phải có kế hoạch chuyển đổi riêng, không chạy trực tiếp vào schema nháp.
- [ ] Chốt chính sách user bị xóa với nhóm/tin nhắn/spam và lưu lịch sử login; bản nháp miền A không quyết định FK miền B/C.
- [ ] Chốt case sensitivity username/email, trường bắt buộc của hồ sơ, reset bằng username+email và định nghĩa đếm bạn.
- [ ] Chốt một người tích hợp DDL cuối, hai người review trên DB sạch; lưu bằng chứng sau khi chạy thật.

**Kiểm chứng bản cũ:** đã chạy SQL miền A trên PostgreSQL 17.7 riêng ngày 05/11, dữ liệu thử rollback và server đã tắt. Nguồn lịch sử tại [PR #37](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/37). Kết quả phiên bản #47 ghi trong domain-a-review.md; chưa xác nhận PostgreSQL 16 hoặc toàn schema nhóm. Không đánh Done #20 từ bản nháp miền A.
