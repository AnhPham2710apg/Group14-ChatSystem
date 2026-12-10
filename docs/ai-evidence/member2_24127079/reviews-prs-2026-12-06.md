# Review và comment trên GitHub phiên #025 (2026-12-06)

Bản sao nguyên văn nội dung Claude Code đăng dưới tên Minh, theo yêu cầu của Minh.

## Review #176 (APPROVE head `6388c3a`), 23:39 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/176#pullrequestreview-6211861780))

Minh review head `6388c3a`: approve. Minh đọc code và xem CI 2/2 xanh, chưa chạy PG16 trên máy mình.

**Ổn**
- `BlockService` khóa hai hàng `users` theo `user_id` tăng dần rồi mới kiểm actor/version, cùng thứ tự với `block_user`, S02 và chat nên không tạo vòng khóa.
- `block_user` có `ON CONFLICT DO NOTHING`, nên chặn lại khi còn sót quan hệ bạn cũ vẫn dọn được friendship mà không lỗi trùng khóa.
- Bỏ chặn không khôi phục bạn bè, và xóa luôn quan hệ cũ nếu còn sót. Hai chiều chặn độc lập.
- `BLOCKS.LIST` chỉ trả người mình chặn, không lộ ai chặn mình. Cursor dùng chung định dạng với S01 và có gắn loại `BLOCKS`.
- Tách `SocialNotifications` không đổi hành vi `tryLock` mà Minh đã xem ở #172.

**Về `review-c01-c02-auth-version.md`**
Minh đồng ý với nhận xét. Chuỗi C01–C06 của Minh dựng trên #142 (`d19c183`), lúc đó chưa có `auth_version`, nên service chỉ kiểm ACTIVE/đã xóa. Nhánh trả kết quả `clientMessageId` đã có cũng nằm trước bước khóa users. Anh đã sửa cả hai chỗ ở #180 (`ChatAccess`, kiểm trùng sau `lockPair`). Minh hỏi cách xử lý chuỗi gốc ở #180.

## Review #165 (COMMENT head `4c2d6c8`), 23:39 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/165#pullrequestreview-6211862034))

Minh xem phần G03 ở head `4c2d6c8`, vì G05 (#123) của Minh dựa vào thứ tự khóa và ranh giới lịch sử ở đây. Minh chỉ đọc code và xem CI 3/3 xanh, chưa chạy `M2NetworkCheck` trên máy. PR đang draft nên Minh để COMMENT.

**Ổn**
- `mutate` khóa `users` FOR UPDATE theo ID tăng dần, rồi `chat_groups`, rồi `conversations`. Đọc lại `roles` sau khi khóa; có thành viên mới ngoài tập đã khóa thì retry với `40001`. Actor kiểm cả version trong transaction.
- Rời/bị loại thì chốt `history_visible_through_message_id` theo tin cuối và xóa `group_members`. Rời lần nữa khi đã rời là no-op để retry.
- Phân quyền khớp bảng G01: MEMBER thêm được người, chỉ OWNER/ADMIN loại được, ADMIN không loại ADMIN, không ai loại OWNER.

**Cần nhóm chốt (P2)**
- Vào lại nhóm làm mất phần lịch sử cũ. `join` upsert participant với `from = max+1` và `through = NULL`. Người từng thấy tin 1..50, rời, rồi vào lại sẽ không còn thấy 1..50 nữa, vì một hàng participant chỉ giữ được một khoảng. `khoa-m2.md` ghi "Người rời vẫn đọc được phần lịch sử cho phép", nên Minh hiểu phần cũ phải giữ. Nếu nhóm chấp nhận mất lịch sử cũ khi vào lại thì nên ghi rõ vào `group-permissions-and-encryption.md`. Nếu không, cần bảng khoảng nhìn thấy riêng (hoặc thêm cột) và cập nhật `visible_messages`.

**Cho G05 của Minh (không chặn PR này)**
- `depart` lấy `max(message_id)` và `join` lấy `max+1` trong lúc giữ khóa `conversations`. G05 sẽ khóa `conversations` FOR SHARE trước khi `INSERT` tin, để tin đang gửi luôn commit trước khi ranh giới được tính. Minh sẽ giữ đúng thứ tự `users → chat_groups → conversations`.
- Mỗi thay đổi thành viên khóa FOR UPDATE hàng `users` của mọi thành viên. Nhóm tối đa 100 người nên chấp nhận được, chỉ ghi lại để biết DIRECT của các thành viên đó sẽ chờ trong lúc này.

## Comment #180, 23:40 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/180#issuecomment-7460925717))

@AnhPham2710apg Minh xem #180 thấy Anh đã làm C07 (#117, issue giao cho Minh) và lấy code server từ C06 `34ebec7` của Minh. Nhờ Anh chốt giúp 3 việc để Minh làm tiếp cho đúng:

1. **C07 #117 ai giữ?** Nếu #180 là bản dùng thì Minh đề nghị chuyển issue sang Anh, hoặc ghi rõ phần chia: server C01–C06 là của Minh, UI và tích hợp là của Anh. Log AI phải ghi đúng người làm, nên Minh không muốn nhận phần Anh đã làm.
2. **Chuỗi PR gốc của Minh (#149, #153, #157, #158, #159) còn merge không?** Chuỗi này dựng trên #142 (`d19c183`), lúc đó chưa có `auth_version`. Muốn sửa giống `ChatAccess` ở #180, Minh phải rebase cả chuỗi lên #147, mà #180 đã làm đúng việc đó. Minh đề xuất: đóng chuỗi gốc, giữ C01–C06 trong nhánh integration của Anh, và Minh chuyển sang review phần chat trong #180. Nếu Anh muốn giữ chuỗi gốc thì Minh rebase và sửa trong 1 ngày.
3. **C03 #113 (reconnect, retry) và C08 #118 (nhiều client, mất kết nối) vẫn là của Minh?** #181 đã có một phần ca lỗi mạng. Nếu Minh làm tiếp thì Minh sẽ làm trên #181 để không trùng.

Trong lúc chờ, Minh không sửa gì ở chuỗi gốc.

## Comment #139, 23:40 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/139#issuecomment-7460926389))

@AnhPham2710apg @buikhoa130406 Đề nghị nhóm chốt lịch merge. Còn 6 ngày đến hạn nộp 12/12 mà `dev` chưa nhận PR V2 nào từ 03/12. M1 (01/12) và M2 (05/12) đều đã quá hạn, chưa đóng issue nào.

Hiện có 12 PR đã approve nhưng chưa merge: #139, #140, #141, #142, #147, #161, #166, #169, #170, #171, #172, #176. Phần mới (#178–#182) đang xếp chồng trên các PR này, nên càng để lâu thì càng khó review và retarget.

Minh đề xuất:
- **07/12:** merge chuỗi nền theo thứ tự #139 → #140 → #141 → #142 → #147 → #161 → #166 → #169 → #170, rồi #171 → #172 → #176. Mỗi lần merge xong thì retarget PR kế tiếp về `dev` và đợi CI xanh.
- **08/12 (hạn M3):** chốt các PR integration (#179–#182) vào `dev`, và Khoa mở khỏi draft các PR cần vào (#165, #168, #173…).
- **09–10/12:** nghiệm thu và báo cáo (M4). **11–12/12:** đóng gói và nộp (M5).

Repo là của Anh nên Anh quyết thứ tự cuối cùng. Cần Minh retarget, rebase hay chạy lại check nhánh nào thì nhắn Minh.
