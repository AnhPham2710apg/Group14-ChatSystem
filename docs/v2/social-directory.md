# S01 — Tìm người, danh sách bạn và lời mời từ DB (#100)

## Phạm vi và kiến trúc

ServerMain đăng ký SocialDirectoryHandlers. Handler lấy actor/authVersion từ socket, kiểm hình dạng JSON và cung cấp snapshot version các phiên. SocialDirectoryService kiểm lại tài khoản ACTIVE/chưa xóa/version trong transaction có FOR SHARE; SocialDirectoryDao thực hiện truy vấn PreparedStatement. SocialDirectory chứa record dữ liệu công khai, không phụ thuộc UI/JDBC. Service không tham chiếu SessionRegistry/network.

Nhánh bắt đầu từ #169 (`8db8235`), không ghép Admin #154 và không chờ #99. PR S01 chỉ làm phần đọc; thay đổi quan hệ thuộc #101/#102, client service/UI và event presence thuộc #103. Không sửa schema/seed V1 hoặc thêm migration.

## API

| Action | Payload được phép | Kết quả |
|---|---|---|
| USERS.SEARCH | query?, cursor?, pageSize? | Người dùng khác nhìn thấy được và trạng thái quan hệ |
| FRIENDS.LIST | query?, onlineOnly?, cursor?, pageSize? | Các quan hệ ACCEPTED của actor |
| FRIEND_REQUESTS.LIST | query?, cursor?, pageSize? | PENDING gửi đến actor; không gồm lời mời actor gửi hoặc cặp người khác |

Kết quả `{items, hasMore, nextCursor}`. Mỗi item chỉ gồm `userId`, `username`, `fullName`, `friendshipId` nullable, `relationship` và `online`. `relationship` là NONE/FRIEND/PENDING_IN/PENDING_OUT, tương đối với actor. Không trả email, địa chỉ, ngày sinh, hash, authVersion hay role. ID lấy từ DB, không dùng username làm định danh quan hệ.

Không nhận actorId/userId/targetUserId/role/authVersion trong payload. Trường dư hoặc sai kiểu trả VALIDATION_ERROR; chưa login trả UNAUTHENTICATED. Guard hoặc service phát hiện phiên hết hiệu lực trả SESSION_REVOKED; SQLException đi qua ánh xạ lỗi DB chung của Dispatcher, không trả câu SQL cho client.

## Quy tắc truy vấn

- Tự loại actor, tài khoản xóa mềm và cặp có block ở bất kỳ chiều nào, áp dụng cho cả ba API. Không dựa riêng vào việc block_user đã xóa friendship; vẫn an toàn với dữ liệu quan hệ cũ còn sót.
- Tài khoản LOCKED còn trong danh sách bạn và kết quả tìm kiếm nếu không có điều kiện loại khác; `online=false`. Phù hợp quy tắc thống kê bạn đã chốt. Khóa không tự xóa quan hệ.
- Tìm theo substring username hoặc full_name, dùng `lower` của PostgreSQL và PreparedStatement. `%`/`_` là ký tự literal; không tự bỏ dấu. Query được strip, tối đa100 code point, không NUL/surrogate lẻ; null/rỗng là không lọc. Case folding theo collation của DB hiện hành.
- Sort cố định `user_id ASC`, cursor keyset; mặc định50, tối đa100. Lấy thêm một dòng xác định hasMore, không COUNT toàn bộ. Predicate quyền/bộ lọc/online áp dụng trước LIMIT.
- Cursor Base64URL mang version định dạng, actor, loại danh sách, query, onlineOnly và ID cuối. Sai scope/định dạng/độ dài bị từ chối. Cursor không phải token quyền và không ký mật mã: kể cả sửa được ID cuối, mọi request vẫn kiểm session và mọi dòng vẫn qua predicate quyền.
- Theo quyết định Anh ngày04/12/2026, chỉ quan hệ FRIEND/ACCEPTED được thấy online. Người lạ và lời mời PENDING_IN/PENDING_OUT luôn nhận online=false, kể cả đang có socket hợp lệ. Sau hủy bạn, presence bị ẩn ở lượt đọc tiếp theo.
- Online còn cần ít nhất một socket đang mở mang authVersion khớp DB và tài khoản ACTIVE. Nhiều socket không tạo dòng trùng; logout một socket vẫn online nếu socket khác còn hợp lệ. Registry không được dùng riêng để coi proof cũ là online sau khi role/password/state đã đổi.
- Kết quả là dữ liệu sống tại lượt đọc; presence có thể đổi ngay sau response. Khi đổi bộ lọc hoặc cần làm mới online, client bỏ cursor và tải từ đầu; không hứa một snapshot cố định xuyên nhiều request.

## Kiểm chứng

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check SocialDirectory
java scripts/checks/ArchitectureCheck.java target/classes --self-test
```

Runner dùng PG16 tạm và TLS thật, nạp schema/seed + migration001 hai lần, dừng trong finally. SocialDirectoryCheck kiểm scope, block cả hai chiều, quan hệ/pending, LOCKED/deleted, literal/Unicode, cursor/keyset, wire DTO, payload giả quyền, phiên cũ, nhiều socket và race khóa actor. CI bổ sung check vào job backend không có JavaFX.

Không cần Anh test UI ở bước S01. Khi #103 nối UI, Anh kiểm tìm/lọc/phân trang, Tab/focus/resize và trạng thái cập nhật giữa nhiều cửa sổ. Test tự động do trợ lý thực hiện không thay cho nghiệm thu thủ công đó.

## Kết quả 03/12/2026

Code `1417e37`, JDK21/PostgreSQL16 Windows: JDBC23, Registration97, Authentication100, Lifecycle13, AccountNetwork183, Profile75 và SocialDirectory157 đều PASS; PG tạm dừng bình thường. Maven verify68 source, ArchitectureCheck2356 cạnh và negative fixture đều PASS trên source cuối.

PR [#171](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/171), CI run47051208304 đạt Build và PostgreSQL16/network (2/2). Đây là nghiệm thu backend S01 trên nhánh riêng; không nhận #101–#103 hoặc toàn V2 đã hoàn thành. Retarget và kiểm tích hợp sau khi nền #169 vào dev; hỏi Anh trước merge.
