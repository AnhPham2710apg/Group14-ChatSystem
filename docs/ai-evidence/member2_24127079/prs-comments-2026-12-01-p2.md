# Comment trên GitHub phiên #019 (2026-12-01)

Bản sao nguyên văn comment Claude Code đăng dưới tên Minh, theo yêu cầu của Minh.

## #149, 2026-12-01 20:55 ([link](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/149#issuecomment-7313281292))

@AnhPham2710apg Đã sửa điểm 2 theo lựa chọn của Anh (comment 7300759257). Xin lỗi vì comment đề xuất quy tắc của Minh đã bỏ sót lựa chọn này; bỏ mốc 03/12.

**Cách làm** (`11bd85b`)
- `OPEN_DIRECT` chỉ thêm participant cho **người mở** (`ON CONFLICT DO NOTHING`). A mở thì A thấy, B chưa thấy.
- B tự gọi `OPEN_DIRECT` (bấm Chat) thì B thành participant và thấy hội thoại, kể cả khi chưa có tin.
- Tin đầu: `MESSAGES.SEND` thêm người nhận làm participant trong cùng transaction với INSERT tin (C02 #153, `ebdac42`). B thấy hội thoại và nhận `MESSAGE.CREATED` sau commit.
- Bị từ chối (block, khóa, `SESSION_REVOKED`) thì rollback nên không thêm participant.
- Ẩn/CLEAR không xóa dòng participant, nên hội thoại đã từng có tin vẫn ở trong danh sách với `lastMessage` null. Không cần cột metadata mới.
- `FORBIDDEN` đổi thông báo thành "Không thể trò chuyện với người dùng này." (cả `OPEN_DIRECT` và `MESSAGES.SEND`). Lịch sử cũ giữ như lựa chọn của Anh.
- Contract cập nhật ở `docs/v2/conversations.md` và `docs/v2/messages.md`.

**Regression**
- `ConversationCheck` (65): A mở thì A thấy, B không thấy; B tự mở thì thấy (chưa có tin); DIRECT cũ chỉ có A, B chặn A rồi B mở thì `FORBIDDEN` và B vẫn không thấy.
- `MessageCheck` (54, #153): B không thấy trước tin đầu và gửi vào thì `NOT_FOUND`; sau tin đầu B nhận event, thấy trong `CONVERSATIONS.LIST` và trả lời được; tin đầu bị chặn thì B vẫn không thấy.
- `MessageHistoryCheck` (#158/#159): người nhận ẩn hết tin, hoặc CLEAR hết, thì hội thoại vẫn còn trong danh sách với `lastMessage` null.
- Đột biến: thêm cả hai participant khi mở, bỏ thêm participant khi mở DIRECT có sẵn, bỏ thêm người nhận khi gửi, lọc danh sách theo tin còn thấy: đều làm check FAIL.

**Kiểm chứng** (Claude chạy, PostgreSQL 16 Docker, JDK 21.0.13)
- Đã ghép xuống chuỗi C02 #153 → C04 #157 → C05 #158 → C06 #159. Trên đầu chuỗi `34ebec7`: `ConversationCheck` 65, `MessageCheck` 54, `MessageHistoryCheck` 90, `ClientTransportCheck` 443, `ServerNetworkCheck` 53, `TlsCheck` 11 PASS.
- `mvn --batch-mode --no-transfer-progress clean verify` exit 0.

Nhờ Anh re-review head `11bd85b`.
