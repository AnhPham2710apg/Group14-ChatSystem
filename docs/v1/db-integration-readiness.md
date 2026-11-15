# Chuẩn bị tích hợp DB V1 — #47/#50/#51/#52

**Đã chốt phương án DB V1:** Anh chấp nhận schema/seed hiện tại trên PostgreSQL 16, các quyết định nghiệp vụ, review #68 và kiểm chứng từ source sạch (76 + 3 PASS). Chỉ sửa SQL khi có lỗi cụ thể; hoàn thiện báo cáo theo cùng schema. Xem [biên bản xác nhận](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/71). Những mục chờ nghiệm thu bên dưới cần đọc theo cập nhật này.

## Hiện trạng hiện hành — 15/11/2026, dev `53affb1`

Baseline đối chiếu đầy đủ: `53affb1378014dedefca9bd21755fd24e2ac12af`. #64 đã merge tại `74eab49`, #69 đã merge tại `53affb1`; #62/#65/#68/#70 cũng đã merge. #53 đã đóng không merge, DDL chung dùng kết quả #68. Không còn PR mở tại thời điểm kiểm tra; main chưa phải baseline này.

Quyết định nhóm xem [biên bản](decisions-2026-11-15.md); schema/ERD/dictionary xem [DB V1](database-v1.md). Tỷ lệ Minh 34%, Anh 33%, Khoa 33% được Anh xác nhận đã thống nhất cùng Minh/Khoa; không giả chữ ký riêng của từng người.

Kiểm tra sau tích hợp trên baseline: UI PASS (574 gallery, 32 shared, 19 composer, AdminStatsReviewCheck, 7 spam, 42 application flow, 16 account); DB PostgreSQL 16.16 PASS 76 assertions và 3 ca hai kết nối. Xem [evidence và giới hạn](baseline-verification-2026-11-15.md).

| Phần | Hiện trạng | Cửa còn lại |
|---|---|---|
| UI #19/#46 | Có ứng dụng Admin 9 đích và User auth → demo chat → social/profile → quay lại/đăng xuất; ma trận 31 ID đã cập nhật | Nhóm nghiệm thu Windows và chọn ảnh nộp theo baseline |
| DB #20/#51/#52 | DDL/seed chung 12 bảng đã merge và kiểm chứng trên dev | Đối chiếu ERD/dictionary/báo cáo; chạy từ gói giải nén sạch; ghi xác nhận theo bằng chứng |
| Báo cáo/đóng gói #27–#30 | Không được coi là hoàn tất từ việc merge UI/DB | Ghép nội dung/ảnh cuối, hồ sơ Git/AI thực tế, kiểm tra ZIP rồi chốt tag V1 riêng |

Chưa tự đổi trạng thái Project hoặc ghi nghiệm thu thủ công bản cuối thay thành viên. Việc hiện tại là đồng bộ tài liệu bước 1, chưa triển khai backend V2.

<details>
<summary>Lịch sử trước khi đồng bộ baseline — các trạng thái chờ bên dưới đã được thay bằng bảng hiện hành</summary>

## Hiện trạng ngày 15/11 sau review

Các mục ngày 14/11 bên dưới là lịch sử, không thay trạng thái mới. #65 đã merge. Các quyết định nhóm được xác nhận ngày 15/11; #68 head 5780ac0 đã được Khoa/Minh approve và merge vào dev d5a6bbb. Schema/seed đạt 76 kiểm tra PostgreSQL 16 và ba ca hai kết nối. Xem [quyết định nhóm](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/dev/docs/v1/decisions-2026-11-15.md), [schema chung](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/dev/docs/v1/database-v1.md). Kiểm chứng tích hợp sau merge và đồng bộ ERD/báo cáo/ZIP vẫn cần đối chiếu tại #52/#30; chưa đóng các cửa này chỉ từ bản nháp cũ.

#64 đã sửa request tại a523305, CI xanh, chờ Khoa/Minh re-review. #69 đã approve nhưng phụ thuộc #64. Khi chọn UI #64 cho bản cuối, kiểm tra 9 đích điều hướng Admin và các thao tác tài khoản theo dòng được chọn; không dùng số 15 trang gallery làm menu ứng dụng. UI/ảnh nộp cuối chưa chốt; tỷ lệ Minh34/Anh33/Khoa33 đã được nhóm xác nhận qua Anh.

## Mốc lịch sử trước cập nhật


14/11/2026 · nền dev `41fe4dd` sau #59/#60/#56/#61, miền A tại PR #53 `ad8ca5a`. **Tài liệu chuẩn bị review, chưa phải quyết định chung hoặc nghiệm thu schema tích hợp.** Không thay script chính khi các quyết định bên dưới còn mở; JDBC/DAO, session, email và E2EE thật thuộc V2.

## Nguồn và xác nhận đã có

- A: [PR #53](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/53), domain-a-review.md và schema-a-draft.sql trên nhánh đó. Minh phản hồi A1–A8 ngày 11/11, chạy schema/check trên PostgreSQL 16.15 sạch đạt. Chưa có review kỹ thuật cuối của Khoa; PR còn Draft.
- B: [contract B](khoa-data-contract-b.md), [DDL B](khoa-schema-b-draft.sql); #48 Done. Các đoạn ghi “chưa thông qua” trong contract vẫn cần đối chiếu quyết định #50, không suy ra Done của miền B là đã duyệt schema chung.
- C: [contract C](data-contract-c.md), [DDL C](schema-c-draft.sql); #55 đã merge, #49 còn In Review. Kết quả kiểm chứng từng miền không thay #52.
- Khoa xác nhận tại [comment #55 ngày 09/11](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/55#issuecomment-6735777738): hướng conversations chung, group_members giữ quyền, participants giữ state; cập nhật hai bảng cùng transaction; vào lại chỉ thấy từ lần vào lại; thống kê giữ lịch sử; đề xuất Anh tích hợp DDL.
- Minh xác nhận tại #45/#50/#53 ngày 11/11: Anh tích hợp, Minh cùng Khoa review; user ID INTEGER, conversation/message BIGINT; xóa mềm và giữ định danh; khóa/xóa không đăng nhập/gửi/tải tin; giữ tin cũ; ACK theo tài khoản; chọn trigger DB chung updated_at; thứ tự lock users tăng dần → chat_groups → conversations → conversation_participants.
- Phản hồi của từng thành viên là nguồn review, không tự thay biên bản cả nhóm. Chủ repo phải đồng ý trước merge.

## Điểm cần chốt trước khi sửa DDL chính

| Mã | Cần quyết định | Đề xuất để review | Người cần phản hồi |
|---|---|---|---|
| D1 | A1–A5/A8: định danh, xóa mềm, logins, friendship/block, reset | Giữ phương án #53 và phản hồi Minh; DOB tùy chọn, không nhận ngày tương lai, không tự thêm giới hạn tuổi chưa có trong đề | Anh xác nhận nội dung form; Khoa review tác động miền B |
| D2 | A6: số bạn Admin khi LOCKED/block | Phân biệt quan hệ ACCEPTED và quyền chat; loại user deleted, cần Khoa chọn LOCKED/block có làm giảm số đếm Admin không | Khoa; Anh/Minh review |
| D3 | OWNER bị khóa/xóa và nhóm bị xóa | Không tự chọn người kế nhiệm. Cần quy tắc chuyển quyền hoặc từ chối thao tác, cách xử lý không còn ADMIN; xác định trạng thái nhóm và việc giữ lịch sử | Khoa, cả nhóm |
| D4 | Spam | Chốt reason_code, cần processed_by/processed_at hay không; trạng thái chuyển khi khóa/mở khóa, quyền user khóa/xóa gửi báo cáo; phân biệt FK/CHECK với service transaction | Khoa, Anh |
| D5 | Activity và thống kê | Chốt launch_id retry, user xác thực, opened_at, timezone Asia/Ho_Chi_Minh; “số hoạt động” là lượt mở; số đối tác/nhóm DISTINCT theo tin gửi và không giảm bởi clear/hidden/xóa mềm | Khoa/Minh |
| D6 | Tìm kiếm và updated_at | Minh chọn trigger set_updated_at() chung; substring bằng pg_trgm chỉ nội dung không mã hóa. Chốt extension/permission và quy tắc escape `%`, `_`, `\` khi tìm chuỗi nguyên văn | Anh/Minh; Khoa đối chiếu triển khai |

Chú ý D3: B draft cho phép DELETE chat_groups → CASCADE group_members, trong khi C draft dùng FK conversations.group_id RESTRICT và yêu cầu giữ lịch sử. Không thể ghép nguyên hai script rồi khẳng định thao tác xóa nhóm đúng. Nhóm cần chọn giữ row nhóm/xóa mềm hoặc một quy trình archive đã thiết kế; khi chọn xóa mềm phải sửa cả trigger “đúng một OWNER” cho nhóm không hoạt động và kiểm tra tương ứng. Đây là quyết định liên miền, không dùng fixture để che điểm chưa thống nhất.

## Bản đồ tích hợp cho #51

| Miền | Bảng ứng viên | Nguồn dùng để ghép | Thay đổi cần làm |
|---|---|---|---|
| A | users, logins, friendships, user_blocks | #53 | Một users thật INTEGER; lower-unique username/email; deleted_at; directed block; logins nullable FK giữ attempted_username. Không mang users_stub vào script chính |
| B | chat_groups, group_members, spam_reports, app_open_events | DDL B | FK users thật; giữ đúng một OWNER theo trạng thái đã chọn D3; chuẩn hóa reason/status theo D4; app event UUID idempotency theo D5 |
| C | conversations, conversation_participants, messages, message_hidden | DDL C | Bỏ users_stub/chat_groups_stub; FK A/B thật; giữ CHECK DIRECT/GROUP, unique cặp và composite FK cursor cùng hội thoại |

Đây là tập 12 bảng của các bản nháp hiện có, không phải số bảng bắt buộc của đề. Chỉ thêm/bớt khi có lý do và được review.

Thứ tự triển khai sau D1–D6:

1. Nhánh riêng từ dev đã cập nhật, ghi SHA và quyết định; script tạo sạch không chứa DROP/reset/migration tự động.
2. Chọn namespace chung và kiểm tra pg_trgm đã tồn tại ở schema nào; không DROP extension đang dùng. Ghi điều kiện quyền tạo extension trong hướng dẫn chạy.
3. Tạo users → logins/friendships/blocks → chat_groups/group_members/spam/app_events → conversations → participants → messages → ALTER composite FK cursor → message_hidden.
4. Gắn trigger OWNER/lock nhóm và trigger updated_at chung; constraint deferrable đúng nguồn B, không làm mất kiểm tra khi rename schema hoặc bỏ stub. Group FK và invariant khi xóa/khóa phải khớp D3.
5. Seed theo transaction: user, nhóm + OWNER cùng transaction, DIRECT/GROUP, participants, tin, rồi cursor. Không hard-code quan hệ bằng ID giả; dùng RETURNING/lookup unique key. Hash BCrypt hợp lệ cho tài khoản demo, đánh dấu credential demo trong hướng dẫn; không lưu khóa E2EE thô.
6. Đồng bộ ERD toàn bộ, dictionary, câu query thống kê và UI/data trace; dữ liệu thử cần có khóa/xóa mềm, pending/accepted/block, OWNER/admin/member, report status, mở app nhiều lượt và tin plain/encrypted mẫu.
7. Chạy kiểm tra tích hợp trong DB dùng một lần trước khi đưa PR cho Khoa/Minh; kết quả PG17 hoặc schema có stubs không được gọi là đạt #52.

## Kế hoạch kiểm chứng #52

| Nhóm kiểm tra | Ca cần có | Bằng chứng cần lưu |
|---|---|---|
| Tạo sạch/seed | PostgreSQL SERVER 16; ON_ERROR_STOP; tạo lại DB thử mới; không âm thầm DROP dữ liệu cũ | Version, commit, lệnh và exit code; ảnh terminal thật không mật khẩu |
| A | Username/email khác casing; deleted vẫn giữ định danh; tự kết bạn/cặp đảo/requester ngoài cặp; hai chiều block; logins giữ lịch sử | Thành công/thất bại đúng constraint, rollback fixture |
| B | Tạo nhóm thiếu OWNER, hai OWNER, chuyển OWNER trong transaction, khóa/xóa owner theo D3; spam và launch retry | Khoa đối chiếu D3–D5; trigger/lock không bị mất sau ghép |
| C | DIRECT duy nhất/cặp, tin đúng participant, cursor cùng conversation, read <= delivered, plain/ciphertext tách nhau, clear/hidden từng user | Minh review schema/query; seed không giả backend đã chạy |
| Đồng thời | Hai transaction đổi OWNER/membership; tạo DIRECT trùng; serialize cấp message ID; thứ tự lock và retry deadlock | Hai kết nối độc lập, kết quả commit/rollback rõ; không gọi test một phiên là concurrency |
| Báo cáo/ZIP | ERD/dictionary/script/seed đúng một commit; giải nén và chạy lại độc lập | Khoa/Minh xác nhận đầu ra trước #30 |

Chưa tick Done #47/#49/#50/#51/#52 trong tài liệu này. D1–D6 có thể được phản hồi qua review/issue, không cần đợi có backend V2 chạy.

## Phản hồi C tại review #62 và PR #65 ngày 15/11/2026

- Minh đồng ý phần DISTINCT và giữ lịch sử ở D5; launch_id, lượt mở và các điểm phía B vẫn chờ Khoa.
- D6: Minh chọn tạo pg_trgm trong script, tìm chuỗi bằng tham số bind và escape ký tự đặc biệt; cần ghi quyền CREATE và namespace khi tích hợp. D1–D4 và các quyết định phía B chưa được coi là đã chốt.
- CHECK read <= delivered **đã có** trong schema-c-draft.sql:32 và dictionary C. Minh đã đính chính nhận xét ban đầu; PR #65 chỉ làm rõ service nâng đồng thời cả mốc đọc và mốc giao bằng GREATEST trong cùng transaction, không thêm CHECK mới. PR #65 đang review, chưa merge.
- Sau khi #50 chốt, #51 mới tích hợp DDL; không dùng approve phần C của #62 để đóng toàn bộ #50/#51.

</details>
