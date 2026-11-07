# Bàn giao thiết kế miền A — #47

07/11/2026. Nền `dev` tại `f2e9a14`, kế thừa bản miền A của PR #37 (`f5f420b`). Đây là phương án review; Khoa/Minh chưa xác nhận, #47/#20 chưa nghiệm thu. Không sửa DDL chính, model chung hoặc code nghiệp vụ V2.

## Đối chiếu dữ liệu với UI và đề

| Yêu cầu / UI | Dữ liệu và ràng buộc miền A | Điểm nối / giới hạn |
|---|---|---|
| Admin danh sách/thêm/sửa user, A01/A02; User đăng ký/hồ sơ, A10/A11 | users: ID bất biến, username/email, full_name, address, dob, gender, created_at | User.java trên dev còn thiếu address/role/updated_at/deleted_at; cập nhật model thuộc bước tích hợp/V2, không giả định constructor đã tương thích |
| Admin xóa/khóa user, A03/A04 | deleted_at tách khỏi status ACTIVE/LOCKED | Khóa không xóa quan hệ hoặc login; OWNER/spam/messages phải phối hợp B/C |
| Admin/User đổi mật khẩu, A05/A12 | password_hash; không trả hash qua DTO/UI | Kiểm tra mật khẩu hiện tại, BCrypt và quyền thuộc #4/V2 |
| Login/lịch sử, A06/A09 | logins nullable user_id, attempted_username, thời gian/IP/kết quả | Username không tồn tại vẫn ghi FAILED; SUCCESS phải có user lúc ghi ở service; SET NULL chỉ là phòng vệ khi purge |
| Reset mật khẩu, A13 | Tìm tài khoản bằng username + email chuẩn hóa theo A1; thay password_hash khi quy trình hoàn tất | Không cần lưu mật khẩu ngẫu nhiên rõ. Cơ chế gửi email/thất bại/hết hạn và session revocation chờ thiết kế V2; không thêm bảng token nếu chưa chọn reset bằng token |
| Danh sách bạn/thống kê, A07/A08 | friendships cặp min/max; PENDING/ACCEPTED; requested_by trong cặp | Sắp xếp theo users.full_name/created_at; tập DISTINCT một/hai bước, loại bản thân |
| Bạn bè/lời mời/tìm người, B07–B09 | friendships + user_blocks hai hướng độc lập | Hai chiều chặn loại khỏi kết quả/tạo lời mời theo contract; CSS/UI không chứng minh quy tắc đã chạy |
| Nhóm, spam, mở app, chat | users.user_id INTEGER giữ nguyên; timestamps TIMESTAMPTZ | B/C dùng FK tới users thật; không trỏ users_stub hoặc username; tên/ID mới phải được #50 duyệt |

Không đưa phone, avatar upload, attachment, ghim hoặc reply vào yêu cầu bắt buộc của miền A chỉ vì có hình thức minh họa trong UI.

## Các phương án cần nhóm xác nhận (#50)

| Mã | Phương án đề xuất | SQL nháp đã thể hiện / phần ngoài SQL | Cần phản hồi |
|---|---|---|---|
| A1 | Username và email nhận diện không phân biệt hoa thường, trim trước khi ghi; giữ nguyên casing để hiển thị | UNIQUE lower(...), CHECK chặn khoảng trắng hai đầu. Không gộp dấu/Unicode, không dùng strip dấu cho định danh; query lookup phải cùng lower(...) | Khoa/Minh xác nhận; đây là chính sách ứng dụng, không suy ra email ngoài hệ thống đều không phân biệt hoa thường |
| A2 | username/password_hash/full_name/email bắt buộc; address/dob tùy chọn, gender OTHER gồm không cung cấp | NOT NULL/CHECK; độ dài như schema cũ. Định dạng email, DOB tương lai và chuẩn hóa input do ứng dụng kiểm tra | Anh xác nhận nội dung form; nhóm chốt giới hạn DOB |
| A3 | Xóa mềm bằng deleted_at; ACTIVE/LOCKED vẫn là trạng thái khóa riêng; chưa tái sử dụng username/email sau xóa | deleted_at + unique toàn bộ user; FK quan hệ RESTRICT. Service không cho tài khoản deleted đăng nhập/tìm kiếm/thực hiện thao tác | B/C xác nhận thống kê, hiển thị và FK; purge dữ liệu cá nhân là quy trình riêng cần thiết kế, không khẳng định giữ vĩnh viễn |
| A4 | Giữ lịch sử login; tên hiển thị hiện tại được join, không giả là tên bất biến lúc login | user_id nullable SET NULL, attempted_username lưu nguyên dữ liệu đã thử trong giới hạn cột | Cần snapshot full_name nếu báo cáo yêu cầu tên lịch sử; xử lý attempt dài quá 50 ký tự cần service thống nhất |
| A5 | Một cặp friendship min/max, PENDING/ACCEPTED; từ chối/hủy/hủy kết bạn xóa quan hệ; chặn có hướng riêng | SQL chặn tự kết bạn, cặp đảo, requester ngoài cặp. Quyền chấp nhận và quan hệ-block liên bảng thuộc transaction/service | B/C xác nhận không cần lịch sử lời mời bị từ chối; giữ hai hướng block độc lập |
| A6 | Đếm direct = hàng xóm ACCEPTED; extended = hợp direct và 2 bước DISTINCT, loại bản thân | Check SQL minh họa graph thô. Đề xuất loại user deleted; trạng thái LOCKED và block trong thống kê Admin phải chốt riêng, không tự thay yêu cầu đề | Khoa/Minh xác nhận chính sách lọc; không cộng degree và không tính PENDING |
| A7 | updated_at được bên ghi cập nhật trong cùng transaction | DEFAULT chỉ tạo giá trị đầu; DDL không tự cập nhật timestamp hoặc kiểm tra người đang đăng nhập | Nhóm chọn service hay trigger chung trước #51; không trộn hai cách tùy từng bảng |
| A8 | Reset nhận diện username + email; thông báo chung tránh tiết lộ tài khoản; không lưu password rõ | Chưa có service/email/session reset; UI chỉ minh họa. Nếu chọn token phải thiết kế token hash/hết hạn/dùng một lần bổ sung | Anh/Minh thống nhất giao thức, quy tắc reset #4/#5; nhóm xác nhận cách đáp ứng mật khẩu ngẫu nhiên theo đề |

Các giá trị lower(...) sử dụng quy tắc locale/collation của DB được triển khai; kiểm tra case test hiện chỉ bao phủ định danh ASCII. Không khẳng định đã xử lý mọi trường hợp Unicode.

## Transaction và quyền khi triển khai V2

Đây là protocol đề xuất để B/C review; SQL nháp chưa cưỡng chế quy tắc liên bảng và không kiểm tra session.

1. Mọi luồng tác động cùng cặp (gửi/chấp nhận lời mời, hủy, chặn/bỏ chặn) khóa hai row users theo thứ tự user_id tăng dần trong cùng transaction. Kiểm tra lại tài khoản/deleted/block sau khi lấy khóa. Tất cả writer phải theo cùng protocol; một writer bỏ qua vẫn có thể tạo trạng thái sai.
2. Gửi lời mời: không tự gửi; không có block một trong hai chiều; chỉ có một cặp chuẩn hóa. Hai lời mời chéo cùng lúc không tự coi là ACCEPTED nếu người nhận chưa đồng ý.
3. Chấp nhận: người đang đăng nhập phải là đầu còn lại của PENDING, không phải requested_by; kiểm tra lại block và tình trạng tài khoản trước UPDATE.
4. Chặn: thêm row hướng blocker → blocked và bỏ friendship/PENDING trong cùng transaction. Bỏ chặn chỉ xóa hướng của người thao tác, không phục hồi friendship và không xóa block phía kia.
5. Xóa mềm: giữ ID và dữ liệu tham chiếu. Chính sách chuyển OWNER/spam và khóa phiên đang hoạt động cần #50, không làm bằng CASCADE. Nếu transaction chạm nhiều user/nhóm phải thống nhất thứ tự khóa với miền B; deadlock cần rollback/retry ở V2.

PK/UNIQUE/FK/CHECK bảo đảm dữ liệu từng bảng; quyền người thao tác, gửi email và protocol trên cần service/transaction. Không dùng CHECK đọc bảng khác để giả định cưỡng chế quan hệ-block.

## Ghép với B/C và chuyển dữ liệu

- B hiện dùng users_stub trong schema riêng và ON DELETE RESTRICT. Phương án A giữ user khi xóa mềm nên tương thích về hướng thiết kế; chưa phải bằng chứng FK/schema đã ghép.
- `logins ON DELETE SET NULL` là giữ dấu vết sau purge; friendship/block RESTRICT ngăn purge ngầm khi còn quan hệ. Các FK messages/groups/spam/app_open_events phải được B/C thống nhất trước #51.
- Miền C cần xác nhận kiểu user_id và quyền tài khoản deleted/locked khi tải lịch sử hoặc nhận tin; mọi tin dùng ID, không tên hiển thị.
- Schema cũ có friendships.BLOCKED/action_user_id: phải xác minh action_user_id thuộc cặp rồi chuyển thành user_blocks theo hướng đó; cặp PENDING/ACCEPTED chuẩn hóa min/max và giữ người gửi đã xác minh. Cặp ngược/trùng hoặc hướng không rõ phải báo để xử lý, không đoán. Đây là kế hoạch, chưa có migration.
- Kiểm tra trùng lower(username/email) và khoảng trắng trước chuyển đổi. Không tự ghi đè hoặc ghép hai user khi trùng. Seed tích hợp phải thay password mẫu bằng BCrypt hợp lệ; placeholder trong check chỉ kiểm tra ràng buộc, không dùng đăng nhập.

## Kiểm chứng và nghiệm thu

- `schema-a-check.sql` kiểm tra định danh trùng/case/khoảng trắng, enum, cặp bạn/requester/FK, tập bạn hai bước, hai hướng block, xóa mềm/giữ định danh, RESTRICT và giữ login sau purge tường minh. Không khẳng định kiểm tra quyền service hoặc concurrency.
- 07/11/2026: bản #47 đã chạy trên PostgreSQL 17.7 thử riêng: DDL COMMIT, check ROLLBACK, server thử đã dừng. Chưa kiểm tra concurrency hoặc quyền service. Phiên bản đích PostgreSQL 16; kiểm tra 17 không thay thế kiểm chứng tích hợp #52.
- Chạy với psql `-X -v ON_ERROR_STOP=1`, schema riêng trên DB thử; không chạy vào DB dùng chung. DDL CREATE SCHEMA cố ý lỗi nếu schema đã tồn tại. Test rollback dữ liệu nhưng identity sequence có thể tăng.

Lệnh tái hiện trên DB thử mới do người chạy chủ động tạo:

```powershell
psql -X -v ON_ERROR_STOP=1 -U <postgres-user> -d <db-thu-moi> -f .\docs\v1\schema-a-draft.sql -f .\docs\v1\schema-a-check.sql
```

Không đưa password vào lệnh hoặc bằng chứng. Các placeholder `<...>` phải thay bằng thông tin máy thử; PostgreSQL hỏi mật khẩu riêng nếu cấu hình yêu cầu.
- [x] Có bản đối chiếu UI và đề xuất contract/ERD/DDL miền A.
- [ ] Anh xác nhận lựa chọn nghiệp vụ và các trường hợp biên.
- [ ] Khoa/Minh phản hồi A1–A8; các quyết định cấu trúc được chốt trong #50.
- [ ] Đồng bộ kết quả xác nhận vào miền A trước bàn giao #51; chỉ đánh Done #47 sau khi có phản hồi và tài liệu nhất quán.

Nhật ký hỗ trợ AI và kết quả kiểm tra được ghi theo thao tác thực tế; không tạo xác nhận hoặc phần tự đánh giá thay sinh viên.
