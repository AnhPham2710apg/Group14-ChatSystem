# T9: Đưa khung AI ra khỏi chat, bật/tắt trong trang Cài đặt, chat tự áp dụng

Repo: AnhPham2710apg/Group14-ChatSystem (Java 21, JavaFX, PostgreSQL 16, TLS socket). Code sprint 08/12/2026, khóa tính năng 16:00 (UTC+7). Làm nhanh, diff nhỏ nhất.

## Base và nhánh
- Worktree tạo từ `origin/integration/v2-rc-followup-20261208` (head `85333a1`, PR #208). Kiểm `git log -1` ra `85333a1`.
- Nhánh `feature/v2-llm-settings`. Commit trong worktree. **Không push, không mở PR, không merge.**

## Yêu cầu của Minh (quyết định sản phẩm)
Hiện `src/main/java/com/group14/user/LlmComposer.java` vẽ một khung ngay trên ô nhập tin: combobox giọng văn, nút "Sửa văn phong", "Gợi ý trả lời", "Hủy AI", "Dùng gợi ý", dòng trạng thái, ô kết quả, và hỏi đồng ý mỗi lần. Minh muốn **bỏ khung này khỏi chat**. Các tính năng AI được **bật/tắt trong trang Cài đặt của app**, còn chat **tự động áp dụng** những gì đã bật.

## Thiết kế cần làm
### 1. Trang "Cài đặt" (User app)
- Thêm nút rail "Cài đặt" (icon bánh răng, `accessibleText` "Cài đặt") trong `UserWorkspace`, mở một pane mới `SettingsPane` qua `showContent(...)` như các trang khác. Dùng lại `application.css`/`user-style.css` và token V1 (teal `#176b67`, nền `#f3f6f5`, panel trắng, Segoe UI), không tạo style Modena mặc định.
- Mục "Trợ lý AI":
  - `CheckBox`/toggle "Gợi ý trả lời tự động" (mặc định tắt).
  - `CheckBox`/toggle "Sửa văn phong trước khi gửi" (mặc định tắt).
  - `ComboBox` giọng văn `NEUTRAL`/`FRIENDLY`/`FORMAL`, áp `ChoiceLabels.apply` (nhãn có sẵn: Trung tính/Thân thiện/Trang trọng).
  - Dòng giải thích: chỉ áp dụng cho hội thoại không mã hóa; nội dung bản nháp và tối đa 10 tin gần nhất được gửi tới nhà cung cấp AI.
- **Đồng ý một lần khi bật:** lần đầu bật một toggle thì hiện hộp xác nhận (`AppDialogs.prepare`) nói rõ dữ liệu nào được gửi đi. Bấm Hủy thì toggle trở lại tắt. Đây là sự đồng ý thay cho hộp hỏi mỗi lần trong chat; client gửi `consent=true` chỉ khi toggle tương ứng đang bật.
- Lưu cài đặt theo từng tài khoản bằng `java.util.prefs.Preferences` (stdlib), khóa theo `userId`. Không đổi server, không thêm action protocol, không thêm cột DB.

### 2. Chat (không còn khung)
- `LlmComposer` không hiển thị gì trong chat (không nút, không combobox, không dòng trạng thái, không ô kết quả). Giữ class làm bộ điều khiển gắn với ô nhập `draft` để **không phải sửa `LiveDirectPane.java`** (file đang bàn giao cho Khoa ở #198; `setAssistant` vẫn nhận một `Node`, node đó phải `visible=false`, `managed=false`).
- **Gợi ý trả lời bật:** khi mở hội thoại không mã hóa, hoặc có `MESSAGE.CREATED` của người khác trong hội thoại đang mở (`ChatClient`/`AccountClient.subscribe`, xem `ChatClient.java` dòng ~43), và ô nhập đang trống, thì gọi `LLM.CONTEXT` rồi `LLM.SUGGEST` (debounce ~800 ms, chống kết quả cũ theo hội thoại/revision như code hiện có). Hiện gợi ý làm `promptText` của ô nhập, dạng `Gợi ý: <nội dung> (Tab để dùng)`. Nhấn Tab khi ô trống thì điền gợi ý vào ô. Không tự gửi.
- **Sửa văn phong bật:** khi gửi (Enter trong ô nhập, hoặc nút `#sendMessage`) với bản nháp chưa được sửa: chặn lần gửi đó bằng event filter (không sửa `LiveDirectPane`; tìm nút qua `lookup("#sendMessage")` của scene khi gắn), gọi `LLM.REWRITE` với giọng văn đã chọn, thay nội dung ô bằng bản đã sửa và báo ở `#chatNotice`: "Đã sửa văn phong. Nhấn gửi lần nữa để gửi." Lần gửi tiếp theo với đúng nội dung đó thì cho đi bình thường. AI lỗi thì giữ bản nháp gốc, báo ở `#chatNotice`, lần gửi tiếp theo gửi bản gốc.
- Hội thoại mã hóa hoặc chưa chọn hội thoại: không bao giờ gọi AI (giữ quy tắc hiện tại).
- Đổi cài đặt trong trang Cài đặt có hiệu lực ngay khi quay lại chat, không cần đăng nhập lại.
- Bỏ code chết của khung cũ; không để nút ẩn thừa.

## File được sửa
- `src/main/java/com/group14/user/LlmComposer.java`, `UserWorkspace.java`, file mới `src/main/java/com/group14/user/SettingsPane.java`, `src/main/java/com/group14/user/services/LlmClient.java` nếu cần, CSS user nếu cần (chỉ thêm class mới), `scripts/checks/CompletionUiCheck.java` và check UI liên quan, `docs/v2/system-design-current.md` phần AI.
## File không được đụng
- `LiveDirectPane.java`, `LiveGroupPane.java`, server (`src/main/java/com/group14/server/**`), migration, `.github/`, launcher/secret/release script, `ChoiceLabels.java` (đã có nhãn cần dùng).

## Kiểm chứng (bắt buộc, ghi output thật)
- Sửa check đang dùng khung cũ (`git grep -n -E "llmComposer|Gợi ý trả lời|Sửa văn phong|llmConsent" scripts`) cho khớp thiết kế mới, dùng provider double như check hiện có (không gọi Gemini thật). Thêm ca:
  - Chat không còn nút/combobox AI nào hiển thị.
  - Tắt cả hai: không có request `LLM.*` nào khi mở chat, nhận tin, gửi tin.
  - Bật gợi ý: mở hội thoại thường thì `promptText` có gợi ý; Tab điền vào ô; nhận tin mới làm mới gợi ý; ô đang có chữ thì không gọi; hội thoại mã hóa không gọi.
  - Bật sửa văn phong: Enter lần 1 không gửi mà thay bản nháp; Enter lần 2 gửi đúng bản đã sửa; AI lỗi thì bản gốc còn nguyên và gửi được.
  - Bật toggle rồi bấm Hủy ở hộp đồng ý thì toggle về tắt; cài đặt còn sau khi đóng/mở lại workspace với cùng user, user khác không bị ảnh hưởng.
- Chạy: build `mvn --batch-mode --no-transfer-progress clean verify` (máy không có `mvn` thì dùng Docker `maven:3.9-eclipse-temurin-21`, với Git Bash đặt `MSYS_NO_PATHCONV=1`), rồi `dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency`. PostgreSQL 16 native có sẵn ở `C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin`, JDK 21 ở `C:\Users\Minh\AppData\Local\Temp\chatserver-test-jdk21\jdk-21.0.13+9`, JavaFX Windows JAR ở `C:\Users\Minh\AppData\Local\Temp\claude\s\303546429817\scratchpad\fx`. Dùng `scripts/verify-jdbc.ps1 -PostgresBin <pg> -Check <tên> -WithUi -JavaFxModules <fx> -JavaFxNative <fx>` cho check UI có liên quan (đọc file script để chọn `-Check` đúng, ví dụ `Completion`, `DirectChat`).
- Chụp ảnh thật từ check JavaFX: trang Cài đặt và màn chat có gợi ý ở `promptText`, lưu `target/t9-settings.png`, `target/t9-chat-suggestion.png`.

## Kết quả cần nộp
- Commit tiếng Việt, kiểu `feat(ai): ...` (Refs #131 #16). **Không thêm Co-Authored-By hay "Generated with"** (hook sẽ chặn).
- `results/T9.md` (không commit): head SHA, file đổi, lệnh đã chạy và output PASS/FAIL thật, giới hạn, mục **"Giải thích cho vấn đáp"** bằng lời đơn giản.
- Không bịa kết quả; lệnh nào không chạy được thì ghi lý do.

## Quy tắc
- Caveman: trả lời ngắn, giữ nguyên lệnh/đường dẫn/lỗi. Ponytail: diff nhỏ nhất, tái dùng code sẵn có, không abstraction thừa, không workaround kiểu `setTimeout`.
- Không đụng secret, `.env`, không in key.
