# T8: CODE-04 #191 + CODE-05 #192 (search hit ngoài danh sách đã tải, CLEAR theo watermark server)

Repo: AnhPham2710apg/Group14-ChatSystem (Java 21, JavaFX, PostgreSQL 16, TLS socket). Hạn gấp: đã trễ mốc 12:00 ngày 08/12/2026, khóa tính năng 16:00 (UTC+7). Làm nhanh, diff nhỏ nhất.

## Base và nhánh
- Worktree đã tạo từ `origin/integration/v2-anh-code-a-20261207` (head `1f0b14f`, PR #207). Kiểm `git log -1` ra `1f0b14f` trước khi sửa.
- Tạo nhánh `feature/v2-code04-05-search-clear` từ đó. Commit trong worktree. **Không push, không mở PR, không merge.** Điều phối sẽ review rồi push.

## Bối cảnh code (đọc trước)
- `src/main/java/com/group14/user/LiveDirectPane.java` (UI chat DIRECT/GROUP live):
  - `around(Hit hit)` khoảng dòng 225: nếu `hit.conversation()` không có trong `conversations.getItems()` (danh sách đang hiển thị, đã lọc theo loại/từ khóa) thì báo "Tải hội thoại từ danh sách trước khi mở kết quả này." và dừng. Đây là lỗi #191.
  - `confirmClear()` khoảng dòng 208: lấy `through=rows.lastKey()`, tức tin cuối của đoạn UI đang xem. Nếu đang xem đoạn AROUND hoặc trang cũ thì chỉ xóa tới đó, tin mới hơn vẫn còn. Đây là lỗi #192.
  - `loadedConversations` là toàn bộ hội thoại đã tải; `refreshConversations(...)` tải lại; `choose(id,title,type)` chọn hội thoại và lưu/khôi phục nháp (`drafts`); `stale(id,view)`, `selectionRevision`, `historyRevision` chống kết quả async cũ.
- `src/main/java/com/group14/user/services/ChatClient.java`: `list(cursor)` gọi `CONVERSATIONS.LIST` (phân trang `nextCursor`), `clear(id,through)` gọi `MESSAGES.CLEAR` với `throughMessageId`, `search`, `around`.
- Server: `src/main/java/com/group14/server/network/MessageHandlers.java` (`MESSAGES.CLEAR` dòng ~126, `SEARCH`, `AROUND`), service/DAO tương ứng trong `server/services/chat` và `server/dao`. Tài liệu `docs/v2/` (tìm `MESSAGES.CLEAR`).

## Việc cần làm
### CODE-04 #191
Khi bấm kết quả tìm kiếm thuộc hội thoại chưa có trong danh sách đang hiển thị:
1. Tìm trong `loadedConversations` trước (có thể đang bị bộ lọc loại/từ khóa ẩn). Nếu không có, tải tiếp `CONVERSATIONS.LIST` theo `nextCursor` cho tới khi thấy hoặc hết trang. **Không thêm action protocol mới** (nhóm cấm tự đặt action chưa có trong contract).
2. Thấy thì bỏ bộ lọc danh sách nếu nó đang che hội thoại đó, chọn hội thoại qua `choose(...)` (giữ nháp theo hội thoại), rồi gọi AROUND đúng `messageId` và chọn/cuộn tới tin.
3. Không thấy (mất quyền, bị xóa khỏi nhóm) thì báo lỗi tiếng Việt rõ ràng, không đổi hội thoại đang mở.
4. Giữ chống race: người dùng chuyển hội thoại trong lúc đang tải thì bỏ kết quả cũ.

### CODE-05 #192
CLEAR phải xóa toàn bộ lịch sử phía actor tới **mốc của server tại thời điểm thao tác**, không phụ thuộc đoạn UI đang xem:
1. Đọc `MESSAGES.CLEAR` ở server. Nếu server đã có cách lấy mốc (ví dụ `throughMessageId` tùy chọn) thì dùng. Nếu chưa: cho `throughMessageId` thành tùy chọn; khi vắng, server lấy `max(message_id)` của tin actor đang thấy trong hội thoại, ngay trong transaction và sau khi khóa như luồng CLEAR hiện có. Giữ nguyên hành vi khi client gửi `throughMessageId` (tương thích ngược, vẫn kiểm ranh giới như cũ). Cập nhật tài liệu `docs/v2/` của CLEAR.
2. Client: `confirmClear()` không dùng `rows.lastKey()`; gọi CLEAR không kèm mốc. Bỏ điều kiện `rows.isEmpty()` nếu nó chặn CLEAR khi đang xem đoạn không có tin. Câu xác nhận đổi cho đúng: xóa toàn bộ lịch sử phía bạn tới hiện tại.
3. Chỉ xóa phía actor; tin đến sau mốc vẫn giữ. HIDE vài tin vẫn chạy như cũ.

## File được sửa
- `LiveDirectPane.java`, `ChatClient.java`, server CLEAR (`MessageHandlers.java` và service/DAO CLEAR), `docs/v2/*` phần CLEAR/search, các check trong `scripts/checks/` liên quan (thêm ca mới vào check sẵn có, không tạo framework test mới).
## File không được đụng
- `UserWorkspace.java`, `ChoiceLabels.java`, `.github/`, CSS, launcher/secret/release script, migration đã có (không sửa file migration cũ; nếu thật sự cần schema mới thì dừng và báo lại, không tự thêm).

## Kiểm chứng (bắt buộc, ghi output thật)
- Tìm check sẵn có cho lịch sử/CLEAR/search (`git grep -l "MESSAGES.CLEAR" scripts/checks`, ví dụ `MessageHistoryCheck`) và check UI live chat (`git grep -l LiveDirectPane scripts/checks`). Thêm ca:
  - #191: hit thuộc hội thoại không có trong danh sách đang hiển thị (bị lọc) và hội thoại chưa tải ở trang đầu (dùng `pageSize` nhỏ hoặc tạo đủ hội thoại) mở đúng tin; hội thoại không có quyền thì báo lỗi, không đổi hội thoại; nháp hội thoại cũ còn nguyên.
  - #192: đang xem đoạn AROUND/trang cũ, CLEAR xong thì không còn tin nào cũ hơn hoặc bằng mốc; tin gửi sau CLEAR vẫn thấy; người kia vẫn thấy đủ lịch sử; client cũ gửi `throughMessageId` vẫn đúng.
- Chạy check DB thật: PostgreSQL 16 qua Docker (`postgres:16`) và script sẵn có `scripts/verify-jdbc.ps1` (đọc tham số trong file; repo đã có ví dụ trong `.github/workflows/ci.yml`). Chạy check UI liên quan như CI chạy.
- Build: `mvn --batch-mode --no-transfer-progress clean verify`. Máy không có `mvn` thì dùng Docker `maven:3.9-eclipse-temurin-21` như `scripts/package-release.ps1` làm.
- Mutation nhanh: đưa lại `rows.lastKey()` hoặc bỏ phần tải thêm trang thì ít nhất một ca mới phải FAIL. Ghi lại.

## Kết quả cần nộp
- Commit tiếng Việt, kiểu `fix(chat): ... (#191)` / `fix(chat): ... (#192)`. **Không thêm dòng Co-Authored-By hay "Generated with"** (hook sẽ chặn).
- Ghi `results/T8.md` (không commit file này, chỉ để trong worktree): head SHA, file đổi, lệnh đã chạy kèm output tóm tắt PASS/FAIL thật, ca nào chạy được/không, giới hạn, và mục **"Giải thích cho vấn đáp"**: giải thích từng thay đổi bằng lời đơn giản để Minh trả lời được khi bị hỏi.
- Không bịa kết quả. Lệnh nào không chạy được thì ghi rõ lý do.

## Quy tắc
- Caveman: trả lời ngắn gọn, giữ nguyên lệnh/đường dẫn/lỗi. Ponytail: diff nhỏ nhất, tái dùng code sẵn có, không abstraction thừa, không `any`/tắt lint/`setTimeout`-kiểu workaround.
- Không đụng secret, `.env`, không in key.
