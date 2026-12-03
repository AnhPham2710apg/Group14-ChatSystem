# G01 — Quyền nhóm, kế nhiệm OWNER và phạm vi mã hóa

Refs #119, #87, #105, #120, #125. Bản cập nhật phản hồi ngày 03/12/2026 trên nền thiết kế V1 ngày 15/11 và contract F01 PR #139. Minh đồng ý bổ sung đóng nhóm và đã đề xuất cách xử lý lịch sử, sự kiện và gửi tin. Anh đã xác nhận phạm vi mã hóa để Khoa triển khai. Bảng quyền và các điểm nối vẫn chờ review chung. [Phản hồi của Minh](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/151#issuecomment-7316002698) · [Phản hồi của Anh](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/151#issuecomment-7337504530)

## 1. Phân biệt quyền hệ thống và quyền trong nhóm

Mọi lệnh lấy actor từ phiên đã xác thực, kiểm tài khoản ACTIVE và chưa xóa mềm. `users.role=ADMIN` là quản trị hệ thống, không tự động là OWNER/ADMIN của nhóm. Vai trò nhóm lấy từ `group_members` trong transaction; client chỉ ẩn/hiện nút, không quyết định quyền.

| Thao tác | MEMBER | ADMIN nhóm | OWNER | Admin hệ thống (không là thành viên) |
|---|---|---|---|---|
| Xem nhóm, thành viên, vai trò | Có | Có | Có | Chỉ metadata qua `ADMIN.GROUPS.*` |
| Đổi tên, thêm thành viên hợp lệ | Có | Có | Có | Không |
| Loại MEMBER khác | Không | Có | Có | Không |
| Loại ADMIN nhóm khác | Không | Không | Có | Không |
| Loại OWNER trực tiếp | Không | Không | Không | Không |
| Gán/bỏ ADMIN của người khác | Không | Không | Có | Không |
| Tự rời nhóm | Có | Có | Có, kèm kế nhiệm | Không |
| Đóng nhóm chủ động, giữ lịch sử | Không | Không | Có (đề xuất) | Không |
| Bật/tắt mã hóa cho tin mới | Không | Không | Có | Không |
| Khóa/xóa tài khoản ở cấp hệ thống | Không | Không | Không | Có; thực hiện kế nhiệm OWNER nếu cần |

Đổi tên/thêm thành viên bởi MEMBER giữ đúng đề xuất B ở V1. Không dùng lệnh loại thành viên để tự rời. Không gán OWNER qua SET_ROLE; chỉ chuyển OWNER trong luồng kế nhiệm. Việc đóng nhóm không xóa dữ liệu; nhóm đã đóng không gửi tin, đổi tên, thay đổi thành viên hay bật/tắt mã hóa. Đề xuất này không thêm quyền đọc nội dung nhóm cho quản trị hệ thống.

## 2. Contract action đề xuất

Giữ envelope, kiểu ID, mã lỗi và action trong F01 PR #139. Không gửi actorId/role của client như bằng chứng quyền; nhận `targetUserId` chỉ với action có mục tiêu.

| Action | Payload | Kết quả thành công / điều kiện |
|---|---|---|
| `GROUPS.CREATE` | name, memberUserIds, encrypted | group, conversationId; actor là OWNER và ít nhất một thành viên khác hợp lệ. Tạo nhóm, membership và participant trong một transaction. |
| `GROUPS.LIST` | query?, sort?, cursor?, pageSize? | Danh sách nhóm actor là thành viên, có closedAt và isEncrypted. |
| `GROUPS.GET` | groupId | group, members, roles; actor là thành viên hiện tại. |
| `GROUPS.RENAME` | groupId, name | group; tên trim, không rỗng, tối đa 100 ký tự. |
| `GROUPS.ADD_MEMBERS` | groupId, memberUserIds | membership cuối; tối đa 100 ID theo F01, không tạo trùng; chỉ tài khoản ACTIVE, chưa xóa. Vào lại là lượt mới, không cấp lại lịch sử đã mất quyền. |
| `GROUPS.REMOVE_MEMBER` | groupId, targetUserId | membership cuối; kiểm bảng quyền, chốt ranh giới lịch sử cùng transaction. |
| `GROUPS.SET_ROLE` | groupId, targetUserId, role | membership cuối; chỉ ADMIN/MEMBER, không áp dụng lên OWNER hoặc chính actor. |
| `GROUPS.LEAVE` | groupId, successorUserId? | trạng thái cuối, ownerId nếu còn hoạt động; tùy chọn kế nhiệm chỉ dành cho OWNER. |
| `GROUPS.CLOSE` | groupId | closedAt; action bổ sung đề xuất, chỉ triển khai sau khi F01 được cập nhật/duyệt. |
| `GROUPS.SET_ENCRYPTION` | groupId, encrypted | trạng thái mã hóa cho tin kế tiếp; action bổ sung đề xuất, E01–E04 chốt metadata trước triển khai. |
| `ADMIN.GROUPS.LIST/GET` | các trường theo F01 | metadata nhóm, thành viên, role, closedAt; không trả nội dung tin hoặc khóa. |

`VALIDATION_ERROR` cho payload không hợp lệ (bao gồm tự chọn chính mình làm kế nhiệm), `FORBIDDEN` cho thiếu quyền, `NOT_FOUND` khi tài nguyên không thấy được, `CONFLICT` cho nhóm đã đóng hoặc trạng thái đã thay đổi. Thao tác retry trả trạng thái cuối hợp lệ, không lặp side effect. Sau commit phát `GROUP.CHANGED` đúng người nhận; người bị loại chỉ nhận thông báo mất quyền. Không phát event nếu rollback.

Theo phản hồi của Minh, `GROUPS.CLOSE` cần trả cùng `closedAt` khi OWNER gửi lại yêu cầu và chỉ phát `GROUP.CHANGED` ở lần đóng đầu tiên sau commit. Thành viên còn lại được đọc lịch sử theo quyền hiện có. `CONVERSATIONS.LIST` trả `closedAt` cho hội thoại nhóm để client khóa ô soạn. G05 kiểm `closed_at` trong cùng giao dịch lưu tin để lượt gửi chờ khóa bị từ chối nếu đóng nhóm đã commit trước. Cần phản ánh các trường này vào contract chat khi hai phần được ghép.

## 3. Kế nhiệm OWNER và lịch sử

Theo quyết định 15/11:

- Nhóm hoạt động có đúng một OWNER ACTIVE chưa xóa mềm. OWNER tự rời có thể chỉ định thành viên khác hợp lệ; nếu không chọn, ưu tiên ADMIN hợp lệ có `joined_at` sớm nhất, sau đó MEMBER hợp lệ sớm nhất; hòa chọn `user_id` tăng dần. Nếu chỉ định sai, giữ nguyên nhóm và trả lỗi, không tự thay bằng ứng viên khác.
- Admin hệ thống khóa/xóa OWNER thì tự kế nhiệm theo thứ tự trên trong cùng transaction với trạng thái tài khoản; không được cản trở khóa tài khoản chỉ vì không có ứng viên. Mở khóa không tự lấy lại OWNER.
- Không có người hợp lệ: đóng nhóm bằng `closed_at`, giữ nhóm/hội thoại/tin cũ. Nhóm đóng có tối đa một row OWNER nhưng không bắt buộc còn OWNER hợp lệ; không xóa cứng.
- Thứ tự khóa liên miền: users tăng dần ID → chat_groups → conversations → conversation_participants. Dùng các hàm schema V1 `resolve_group_owner` và `change_account_state` theo contract, không tạo một đường kế nhiệm thứ hai. Giữ kiểm quyền và thay đổi membership trong một transaction; nếu lỗi deadlock/serialization, retry toàn transaction có giới hạn.
- Khi rời/loại: xóa `group_members`, giữ participant và chốt `history_visible_through_message_id` theo tin cuối tại thời điểm transaction. Vào lại: tạo membership mới với joined_at mới và cập nhật biên nhìn thấy theo lượt mới. Không tự cấp lại tin trong khoảng vắng mặt. G02/G03 phối hợp Minh về predicate thống nhất cho list/search/around/ACK.

## 4. Đề xuất phạm vi mã hóa cho E01–E04

- V2 bảo vệ nội dung tin nhóm theo mô hình end-to-end ở thiết bị; TLS vẫn bắt buộc cho transport. Chỉ OWNER ACTIVE có thể quyết định chế độ mã hóa cho **tin mới**, cần xác nhận UI trước khi thay đổi. Không tự giải mã hay viết lại tin cũ khi đổi trạng thái; chỉ hiển thị trạng thái per-message, cảnh báo trước khi gửi plaintext.
- Server giữ ciphertext, keyVersion/metadata đã thống nhất, không giữ plaintext hoặc khóa giải mã nhóm. Tin mã hóa lưu `content IS NULL`, `ciphertext` khác NULL, `key_version` hợp lệ; tin thường không mang ciphertext. Admin hệ thống xem metadata, không có đặc quyền giải mã. Tin ciphertext không đưa vào tìm kiếm full-text phía server.
- Phạm vi V2 là một thiết bị nhận khóa được đăng ký trên mỗi tài khoản. Thiết bị có thể mở nhiều socket. Kho khóa nằm ở client và có mật khẩu riêng. Mất khóa cần đăng ký và xác minh thiết bị mới. Chỉ cấp khóa các phiên bản tiếp theo và không có chức năng server khôi phục khóa cũ.
- E01 phải chốt epoch/key envelope, tiêu chí thiết bị hợp lệ, đồng thời membership và epoch, cách bảo vệ lưu trữ thiết bị. Khi thành viên rời/bị loại hoặc tài khoản bị khóa/xóa, không cho họ nhận khóa mới; ngừng gửi ở epoch cũ sau điểm thay đổi. Không khẳng định thu hồi được bản plaintext hoặc khóa người đó đã nhận trước đây.
- E02/E03/E04 phụ trách thực thi và kiểm thử mật mã. Nếu epoch đang đổi hoặc client thiếu khóa, UI giữ bản nháp, báo trạng thái và chặn gửi. Chat E2EE tắt LLM trong V2. Chat thường giữ chức năng LLM.

## 5. Ca nghiệm thu dự kiến

| Ca | Kỳ vọng |
|---|---|
| MEMBER đổi tên/thêm thành viên; thử loại người khác | Hai thao tác đầu thành công, thao tác loại bị FORBIDDEN |
| ADMIN nhóm loại MEMBER; thử loại ADMIN/OWNER | Chỉ loại MEMBER được phép |
| OWNER chỉ định kế nhiệm đúng/sai | Đúng chuyển nguyên tử; sai giữ nguyên |
| OWNER rời không chỉ định; hòa joined_at | Chọn đúng ADMIN/MEMBER hợp lệ và user_id nhỏ hơn |
| Owner bị khóa/xóa, không có người kế nhiệm | Khóa/xóa vẫn thành công, nhóm đóng, dữ liệu cũ nguyên vẹn |
| Mở khóa OWNER cũ | Không giành lại quyền OWNER |
| Thành viên rời và vào lại | Không thấy tin trong thời gian vắng mặt; không rò event sau khi mất quyền |
| Admin hệ thống không thuộc nhóm | Xem metadata được, không đổi quyền/đọc tin thông qua Admin API |
| MEMBER/ADMIN thử đổi mã hóa | Bị từ chối; OWNER bật/tắt chỉ ảnh hưởng tin mới |
| Mất thiết bị khóa / thay thành viên | Không tự khôi phục khóa cũ; không gửi bằng epoch hết hiệu lực |

Các ca trên là tiêu chí cho G02–G06/E01–E04, không phải kết quả đã chạy tại G01.

## 6. Xác nhận trước khi bàn giao

- [ ] Khoa xác nhận bảng quyền, đổi chế độ mã hóa, phạm vi một thiết bị và không khôi phục khóa.
- [x] Anh xác nhận phạm vi mã hóa, thiết bị và khôi phục khóa để triển khai E01–E04.
- [x] Minh phản hồi contract đóng nhóm, lịch sử, sự kiện và điểm kiểm tra trong G05.
- [ ] Nhóm review bảng quyền, tích hợp F01/B02 và schema/API cho luồng mã hóa và lịch sử.
- [ ] Reviewer cập nhật PR #139 nếu cần bổ sung action; G01 mở PR riêng vào dev sau khi F01 được chốt. Không coi issue Done trước khi review/merge và ghi evidence.
