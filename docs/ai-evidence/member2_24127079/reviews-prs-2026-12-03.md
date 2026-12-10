# Review và comment trên GitHub phiên #022 và #023 (2026-12-03)

Bản sao nguyên văn nội dung Claude Code đăng dưới tên Minh, theo yêu cầu của Minh.

## Phiên #022: review #170 (APPROVE head `af285cb`), 08:34 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/170#pullrequestreview-6162183345))

Approve head af285cb.

Đã kiểm:
- `mvn clean verify` trên nhánh PR: BUILD SUCCESS. CI 2/2 pass (Build Java 21, PostgreSQL 16 + SessionRevocationCheck).
- Trigger `bump_user_auth_version` là BEFORE UPDATE nên `RETURNING auth_version` trả version đã tăng; `revokeOlderThan` giữ được phiên đăng nhập mới chen giữa commit và notification (test `freshBindRace`).
- Xóa lặp: `changed=false`, `byId` không lọc dòng đã xóa nên không NPE. Mở khóa không thu hồi phiên là hợp lý.

Góp ý nhỏ, không chặn merge:
- `AdminService.changeState` gọi thêm `lockUser` sau update chỉ để lấy version; có thể lấy qua `RETURNING` trong `change_account_state`.
- Base đang là `integration/v2-anh-revocation-deps` (có #154 draft): nhớ retarget về `dev` và chạy lại kiểm tra trước khi merge.


## Phiên #023: review #171 (APPROVE head `91a857c`), 22:37 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/171#pullrequestreview-6173029793))

Minh review head `91a857c`: approve. Minh đọc code và xem CI 2/2 xanh, chưa chạy PG16 trên máy mình.

**Ổn**
- Actor và authVersion lấy từ socket, service kiểm lại dưới `FOR SHARE`, payload thừa trường thì trả `VALIDATION_ERROR`.
- Query dùng `strpos`, nên `%` và `_` được hiểu đúng là ký tự thường. Block được loại ở cả hai chiều và lọc trước `LIMIT`.
- Cursor gắn actor, loại danh sách, query và onlineOnly. Sửa ID cuối thì chỉ bỏ qua dòng, không lộ thêm gì.
- Online được đối chiếu version trong registry với DB, nên proof cũ không bị tính là online.

**Đề nghị nhóm chốt (P3, không chặn merge)**
- `USERS.SEARCH` trả `online` của mọi người, kể cả người lạ. Đề chỉ yêu cầu xem online/offline trong danh sách bạn (mục 6a, 8). Bảng event ghi `PRESENCE.CHANGED` gửi cho "người có quyền thấy trạng thái". Nếu nhóm hiểu chỉ bạn bè mới có quyền đó, nên trả `online=false` khi `relationship` khác `FRIEND`. Nếu cho mọi người thấy thì nên ghi rõ vào `social-directory.md` để #103 làm theo.

## Phiên #023: review #172 (APPROVE head `6d4032e`), 22:37 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/172#pullrequestreview-6173030300))

Minh review head `6d4032e` phần Anh nhờ: notification, `tryLock` và contract `FRIENDS.CHANGED`. Approve. Minh đọc code và xem CI 2/2 xanh, chưa chạy PG16 trên máy mình.

**tryLock**
- `notify` chạy trong handler đang giữ khóa đọc của socket actor. Với socket hiện tại, `ReadLock.tryLock()` vào lại được. Với socket khác, `tryLock` chỉ hụt khi có `AUTH.*` đang giữ khóa ghi. Socket đó sau khi login xong sẽ tải lại từ DB, nên mất event không làm sai trạng thái.
- `ReadLock.tryLock()` chen hàng kể cả khi lock fair, nên không bị writer đang xếp hàng chặn. Không chờ khóa thì không có vòng chờ giữa hai handler.
- `connection.send` chỉ `offer` vào outbox. Hàng đợi đầy thì đóng socket, không block khi đang giữ khóa.

**Contract cho #103/C07**
- `REFRESH_REQUIRED` hợp với client: nhận event thì gọi lại `FRIENDS.LIST` / `FRIEND_REQUESTS.LIST` từ đầu, bỏ cursor cũ. Phía client Minh sẽ làm theo cách này.
- Ghi chú cho client: socket của actor nhận `FRIENDS.CHANGED` **trước** response (event được enqueue trong handler, response sau khi handler trả về). Client cần chịu được thứ tự này. Với tín hiệu tải lại thì không sao, chỉ tốn thêm một lượt tải.

**Nhỏ (không chặn)**
- Người ngoài gọi ACCEPT/REJECT với ID có tồn tại thì nhận `FORBIDDEN`, ID không tồn tại thì nhận `NOT_FOUND`/no-op. Từ đó suy ra được ID lời mời nào đang tồn tại. Rủi ro thấp vì không lộ ai với ai. Nếu muốn kín hơn thì gộp hai trường hợp về cùng một mã.

## Phiên #023: comment #149, 22:38 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/149#issuecomment-7383473678))

@AnhPham2710apg Nhờ Anh re-review head `11bd85b` khi rảnh. Điểm 2 đã sửa theo lựa chọn của Anh từ 01/12 (chi tiết ở comment trước): `OPEN_DIRECT` chỉ thêm người mở, B chỉ thấy hội thoại sau tin đầu đã lưu, có regression. Từ lúc đó PR chưa có review mới.

C02 #153, C04 #157, C05 #158 và C06 #159 xếp chồng trên nhánh này, nên C01 xong thì cả chuỗi mới đi tiếp được.

## Phiên #023: comment #153, 22:38 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/153#issuecomment-7383474534))

@AnhPham2710apg Nhờ Anh xem giúp các PR Minh mở từ 01/12, hiện chưa có review nào:
- #153 C02: gửi tin DIRECT, chống gửi trùng
- #157 C04: lịch sử keyset, ACK giao/đọc
- #158 C05: ẩn tin, xóa lịch sử phía người dùng
- #159 C06: tìm lịch sử, nạp đoạn quanh tin
- #163 R01: đóng JAR Server/User/Admin (base `dev`, không phụ thuộc chuỗi C)

Chuỗi C đã ghép bản sửa C01 mới nhất. Lúc push, check đầu chuỗi đều PASS (Conv 65, Msg 54, History 90) và `mvn verify` exit 0. Nếu Anh bận thì có thể xem #163 trước vì PR đó độc lập.

## Phiên #023: comment #147, 22:38 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/147#issuecomment-7383475357))

@AnhPham2710apg @buikhoa130406 Minh đề nghị nhóm merge dần các PR nền đã approve: #139 → #140 → #141, rồi #161, #166, #170. Chuỗi này chưa vào `dev` thì #147 cũng chưa vào được, mà `ServerMain`, UI chat thật (C07), reconnect (C03) và R01 đóng gói lại đều đang chờ #147. M1 đã quá hạn 01/12, M2 hạn 05/12.

Riêng #147: Minh đã approve head `0af0cc1`. Khoa còn CHANGES_REQUESTED từ head `a0a76e0` (lỗi login timeout), Anh đã sửa ở `1907619`. Nhờ Khoa re-review để gỡ trạng thái này. #142 bên dưới cũng đang CHANGES_REQUESTED.

Repo là của Anh nên Anh quyết thứ tự merge. Cần Minh retarget hay rebase nhánh nào thì nhắn Minh.
