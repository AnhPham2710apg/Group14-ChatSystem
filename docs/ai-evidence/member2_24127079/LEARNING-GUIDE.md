# Giải thích LEARNING-PATH.md

> Tài liệu đi kèm `LEARNING-PATH.md`. Mỗi mục giải thích kiến thức cần đạt, chỉ vào code thật của dự án, và gợi ý cách làm checklist.
> Viết tắt: **MCC** = `src/main/java/com/group14/user/controllers/MainChatController.java`, **FXML** = `src/main/resources/com/group14/user/views/main-chat.fxml`, **CSS** = `src/main/resources/com/group14/user/styles/user-style.css`.
> Số dòng đúng tại thời điểm viết (04/11/2026); nếu code đổi, tìm theo tên hàm.

## Tổng quan

- **Giai đoạn 1**: hiểu code V1 đã làm cùng AI, để vấn đáp. V1 là giao diện minh họa: dữ liệu nằm trong các `Map` trong controller, chưa có server.
- **Giai đoạn 2**: học nền cho V2 (CSDL, socket, TLS, realtime, tin offline).
- Ưu tiên trước checkpoint 08/11: mục 1.1 → 1.4 và 1.7.
- Chỉ tick checklist khi tự làm lại hoặc tự giải thích được mà không nhìn code.

---

## 1.1 JavaFX: FXML + Controller

### FXML nạp ra cây node thế nào
`FXMLLoader` đọc từng thẻ trong FXML và tạo object Java tương ứng: `<HBox>` thành `new HBox()`, thẻ con thành con của thẻ cha.

- `fx:controller="com.group14.user.controllers.MainChatController"` (FXML:6): loader tạo object controller này.
- `fx:id="searchField"` (FXML:32) được gán vào field `@FXML private TextField searchField` (MCC:23). Tên phải khớp chính xác.
- `onAction="#handleSendMessage"` (FXML:71) gọi method `@FXML private void handleSendMessage()` (MCC:244).

### `initialize()` chạy khi nào
Thứ tự: **constructor → loader gán các field `@FXML` → `initialize()`**.

Trong constructor, `searchField` vẫn còn `null`. Đụng vào nó sẽ gây `NullPointerException`. Vì vậy mọi việc dựng UI đặt trong `initialize()` (MCC:50).

### Layout

| Thành phần | Vai trò | Ví dụ trong dự án |
|---|---|---|
| `BorderPane` | Chia vùng left / center / right | Thanh trái + danh sách (FXML:10), khung chat (FXML:46), panel thông tin (FXML:82) |
| `HBox` / `VBox` | Xếp con theo hàng ngang / dọc | Header chat, cột danh sách |
| `StackPane` | Chồng các node lên nhau | Avatar + chấm online (FXML:49-52); ô nhập + lớp gợi ý AI (FXML:70-73) |
| `Region` + `HBox.hgrow="ALWAYS"` | Một "lò xo" rỗng, giãn ra chiếm chỗ trống | Đẩy nút `+` sang phải (FXML:28) |

### `visible` khác `managed`
- `visible=false`: node vô hình nhưng **vẫn giữ chỗ**, để lại khoảng trống.
- `managed=false`: layout bỏ qua node, **không chiếm chỗ**.
- Muốn panel biến mất và phần còn lại giãn ra, phải đặt cả hai. Ví dụ `detailsPane` (MCC:316).

### Checklist
**Luồng chọn hội thoại:**
1. Người dùng bấm một dòng. Listener của `selectedItemProperty` (MCC:98) chạy.
2. Listener gọi `showConversation(selected)` (MCC:134):
   - xóa ô soạn và gợi ý;
   - cập nhật header (tên, avatar, trạng thái);
   - ẩn/hiện các khối của panel phải tùy nhóm hay cá nhân;
   - xóa badge chưa đọc rồi `refresh()` danh sách.
3. Cuối cùng gọi `renderMessages()` (MCC:167). Hàm này xóa sạch `messagesContainer`, rồi dựng lại từng bong bóng từ `messages.get(selected)`.

**Thêm nút vào header** (bài tập):
```xml
<!-- FXML, chèn trước nút tìm kiếm ở dòng 60 -->
<Button text="Gọi" onAction="#handleCall" styleClass="ghost-icon-button"/>
```
```java
@FXML private void handleCall() { previewNotice(); }
```

**Vì sao panel phải dùng `setVisible(false)` + `setManaged(false)`**: xem mục `visible` khác `managed` ở trên.

---

## 1.2 ListView, ObservableList, cell factory

### `ObservableList` và `filtered(...)`
- `ObservableList` tự báo khi thay đổi. Gọi `conversations.add(...)` thì `ListView` tự hiện thêm dòng.
- `conversations.filtered(predicate)` (MCC:322) trả về một "góc nhìn" đã lọc theo ô tìm kiếm và tab. Nó không sao chép dữ liệu.

### Cell factory, `updateItem(item, empty)`, tái sử dụng cell
`ListView` chỉ tạo khoảng số cell vừa màn hình. Ví dụ có 100 hội thoại nhưng chỉ hiện 10 dòng thì có khoảng 10 cell. Khi cuộn, cell cũ được dùng lại cho item mới, và `updateItem` được gọi lại.

Nếu không xử lý `empty` (MCC:59), cell trống vẫn giữ graphic cũ, tạo "dòng ma". Mẫu chuẩn:
```java
if (empty || name == null) { setGraphic(null); setText(null); return; }
```

### Khi nào cần `refresh()` (lỗi #4)
Item của `ListView` chỉ là `String` (tên hội thoại). Khi xóa tin, tên không đổi, nên `ListView` không biết dòng preview đã cũ.

`conversationListView.refresh()` buộc gọi lại `updateItem` cho mọi cell. Vì vậy sau gửi, xóa tin hoặc chuyển tiếp đều có `refresh()`.

### Checklist
**Vì sao cell có giờ, preview, badge mà không tạo lại ListView:** mỗi lần `updateItem` chạy, nó đọc `lastTimes`, `messages`, `unread` (MCC:68-85) rồi dựng `HBox` mới làm graphic của cell. `ListView` giữ nguyên, chỉ nội dung cell được vẽ lại.

**Cell factory cho danh sách bạn bè** (bài tập):
```java
friendList.setCellFactory(lv -> new ListCell<>() {
    @Override protected void updateItem(String name, boolean empty) {
        super.updateItem(name, empty);
        setText(empty || name == null ? null : name + (online.getOrDefault(name, false) ? " ●" : ""));
    }
});
```

---

## 1.3 Property, listener, sự kiện

### Listener
```java
searchField.textProperty().addListener((obs, old, value) -> applyFilter());
```
Ba tham số: property đang theo dõi, giá trị cũ, giá trị mới. Dự án dùng listener cho ô tìm kiếm (MCC:99), ô soạn tin (MCC:100-102), hội thoại được chọn (MCC:98).

### `ToggleGroup` + `ToggleButton`
Mặc định, bấm lại tab đang chọn sẽ **bỏ chọn** nó, khiến không tab nào được chọn. Danh sách khi đó không rõ đang lọc gì.

Dòng MCC:310 ép `setSelected(true)` để luôn giữ một tab.

### Bắt phím Tab
Bình thường Tab chuyển focus sang control khác. `setOnKeyPressed` bắt phím Tab khi có gợi ý, nối gợi ý vào ô soạn. Sau đó `event.consume()` (MCC:110) chặn hành vi chuyển focus.

### Checklist
**Cơ chế gợi ý AI nội tuyến** (FXML:70-73, MCC:265-278, CSS:90-91):
1. `StackPane` đặt một `HBox` chồng lên `TextField`. `HBox` chứa hai `Text`:
   - `suggestionPrefix`: chép đúng chữ đã gõ, tô `-fx-fill: transparent`. Nó không hiện ra, chỉ để **chiếm đúng bề rộng** phần đã gõ.
   - `suggestionSuffix`: phần gợi ý màu xám `#8a979c`. Nhờ prefix đứng trước, nó bắt đầu ngay sau chữ cuối.
2. `mouseTransparent="true"`: bấm chuột đi xuyên lớp phủ xuống `TextField`.
3. Gợi ý chỉ hiện khi đủ ba điều kiện (MCC:267, 273):
   - đã gõ ít nhất 3 ký tự;
   - con trỏ ở cuối dòng;
   - tổng bề rộng còn vừa trong ô.
4. Cờ `acceptingSuggestion`: `appendText` kích hoạt lại listener. Cờ này chặn việc vừa nhận gợi ý xong lại sinh gợi ý mới.

**Vì sao chuyển hội thoại phải xóa ô soạn (lỗi #6):** `messageInput` là **một ô dùng chung** cho mọi hội thoại. Nếu đang gõ cho A rồi chuyển sang B mà không xóa, Enter sẽ gửi nhầm vào B. Dòng MCC:137 sửa lỗi này.

---

## 1.4 Dialog, Alert, MenuButton

### `Dialog<T>`, `ButtonType`, `ButtonData`, `showAndWait()`
- `T` là kiểu kết quả trả về.
- `showAndWait()` chặn đến khi dialog đóng, rồi trả `Optional<T>`.
- `ButtonData` là vai trò của nút:
  - `OK_DONE`: nút mặc định, Enter kích hoạt.
  - `CANCEL_CLOSE`: Esc kích hoạt.
  - Vai trò cũng quyết định vị trí nút trên thanh nút.

Ví dụ:
```java
if (alert.showAndWait().orElse(ButtonType.CANCEL) == clear) { ... }
```
Người dùng đóng bằng dấu X thì coi như Hủy.

### Vì sao không gọi `showAndWait()` trong animation
JavaFX ném lỗi:
```
IllegalStateException: showAndWait is not allowed during animation or layout processing
```
Cách sửa: bọc trong `Platform.runLater(() -> ...)`, để dialog mở sau khi frame hiện tại xử lý xong.

### Helper `styled()` (MCC:406-421)
- **Gắn stylesheet** cho `DialogPane`: dialog là cửa sổ riêng, không thừa hưởng CSS của scene chính.
- **Thêm class `app-dialog`**: CSS dialog trong `user-style.css` chỉ áp dụng dưới class này.
- **`initOwner`**: dialog căn giữa trên cửa sổ app và chặn thao tác với cửa sổ đó.
- **`replaceAll`**: đổi OK / Cancel / Close sang "Đồng ý" / "Hủy" / "Đóng". Thay `ButtonType` thì `DialogPane` **tạo lại các `Button`**. Class `danger-button` gắn trước đó sẽ mất, nên phải gắn **sau** khi gọi `styled()` (MCC:353, có comment).
- **Guard `contains("app-dialog")`**: gọi `styled()` hai lần trên cùng dialog vẫn an toàn (MCC:353-354).

### `MenuButton` + `MenuItem`
Menu 3 chấm cạnh mỗi bong bóng (MCC:198-218). Mỗi `MenuItem` (Trả lời, Sao chép để sửa, Ghim, Chuyển tiếp) có `setOnAction` riêng.

### Checklist
**Luồng tạo nhóm** (MCC:364-375):
1. Nút "Tạo nhóm" bị `setDisable(true)` ngay từ đầu.
2. `Runnable validate` tắt nút nếu tên trống **hoặc** chưa chọn thành viên nào.
3. Hai listener cùng gọi `validate`: một trên ô tên, một trên danh sách thành viên được chọn. Nút luôn phản ánh đúng trạng thái hợp lệ.
4. Bấm Tạo: thêm `"Nhóm " + tên` vào danh sách. Tiền tố quan trọng vì `isGroup()` (MCC:116) nhận diện nhóm bằng nó.

**Vì sao đổi tên nhóm phải chuyển dữ liệu sang khóa mới** (MCC:376-396):
- Dữ liệu nằm trong 6 `Map`: `messages`, `encryptedGroups`, `pinnedMessages`, `lastTimes`, `unread`, `groupMemberCounts`. Tất cả **dùng tên làm khóa**.
- Nếu chỉ đổi tên trong `conversations`, các Map vẫn giữ khóa cũ. Nhóm sẽ mất tin nhắn, tin ghim, trạng thái mã hóa.
- Mẫu chuyển: `map.put(newKey, map.remove(oldKey))`.
- Bài học cho V2: dùng `id` làm khóa, không dùng tên.

---

## 1.5 JavaFX CSS và token màu chung

### Khác CSS web
- Thuộc tính có tiền tố `-fx-`, ví dụ `-fx-background-color`.
- Không có biến `var()`. Thay vào đó dùng **looked-up color**:
  - Định nghĩa trong `.root` của `common/styles/tokens.css`: `-brand-primary: #176b67;`
  - Dùng thẳng tên: `-fx-background-color: -brand-primary;`
- `user-style.css` dòng 1: `@import "../../common/styles/tokens.css";`

### Pseudo-class

| Pseudo-class | Khi nào | Ví dụ |
|---|---|---|
| `:hover` | rê chuột | `.message-actions:hover` |
| `:selected` | đang chọn | tab lọc `.segment:selected` (CSS:40) |
| `:focused` | đang có focus | `.search-field:focused` (CSS:35) |
| `:default` | nút mặc định của dialog (`OK_DONE`) | `.app-dialog .button:default` (CSS:130) |

### Độ ưu tiên selector
`.app-dialog .button:default` gồm 2 class + 1 pseudo-class, cụ thể hơn `.button:default` của theme mặc định modena. Selector cụ thể hơn thắng, nên nút mặc định có màu teal của nhóm.

### Quy ước nhóm
Xem `docs/UI-CSS-GUIDELINES.md`:
- Màu dùng chung nằm trong `tokens.css`.
- Màu riêng của User chỉ dùng khi không có token phù hợp, ví dụ `#8a979c` cho chữ gợi ý.

### Checklist
**Đổi màu chủ đạo chỉ bằng token:** sửa `-brand-primary` (và `-brand-primary-hover`) trong `tokens.css`. Mọi selector dùng token tự đổi theo.

Lưu ý: `tokens.css` dùng chung với Admin. Muốn chỉ đổi phía User, ghi đè trong `user-style.css`:
```css
.root { -brand-primary: #2a5db0; }
```

**Bo góc bong bóng:** 4 số theo chiều kim đồng hồ: **trên-trái, trên-phải, dưới-phải, dưới-trái**.
- `LEARNING-PATH.md` ghi `16 16 4 16`, nhưng CSS hiện tại là:
  - `.bubble-sent`: `18 18 6 18` (CSS:66). Góc dưới-phải nhỏ, thành "đuôi" chỉ về phía mình.
  - `.bubble-received`: `18 18 18 6` (CSS:67). Góc dưới-trái nhỏ, chỉ về phía người gửi.
- Học theo số hiện tại.

---

## 1.6 Git, Pull Request, CI

### Mô hình nhánh
Tạo `feature/...` từ `dev` → mở PR vào `dev` → cần 1 người Approve mới merge.

### Vì sao nhánh phải merge `dev` + `main`
Lúc làm, `tokens.css` có trên `main` nhưng `dev` thiếu. Không có file đó, `@import` hỏng, giao diện mất màu token.

### Viết lại commit
- **Bỏ trailer co-author:** quy ước của nhóm, không để dòng `Co-Authored-By` của AI trong commit.
- **`--force` khác `--force-with-lease`:**
  - `--force` ghi đè remote mù quáng, có thể xóa commit người khác vừa đẩy.
  - `--force-with-lease` chỉ ghi đè nếu remote **vẫn đúng như lần fetch cuối** của mình. Ai đẩy thêm thì bị từ chối.
- **Không xóa nhánh rồi push lại:** xóa nhánh remote làm PR gắn với nó tự đóng, mất thảo luận và review.

### GitHub Actions (`.github/workflows/ci.yml`)
- **Trigger:**
  - `push` vào `main` / `dev`;
  - `pull_request` vào `main` / `dev`;
  - `workflow_dispatch`: bấm chạy tay trên tab Actions.
- **`permissions: contents: read`:** job chỉ được đọc repo (quyền tối thiểu). Có bị lộ cũng không sửa được repo.
- **`timeout-minutes: 15`:** job treo sẽ tự hủy.
- **Các bước:**
  1. `actions/checkout`: tải code về máy chạy.
  2. `actions/setup-java`: cài Java 21 Temurin, `cache: maven` lưu `~/.m2`, lần sau không tải lại thư viện.
  3. `mvn --batch-mode --no-transfer-progress clean verify`: xóa build cũ, biên dịch, chạy test.
- **CI xanh** chỉ chứng minh build và test qua. Nó không chứng minh giao diện đúng hay chức năng chạy đúng ý.

### Checklist
**Tác giả commit được gắn với tài khoản dựa vào email:** GitHub so email trong commit (`git config user.email`) với các email đã xác thực của tài khoản. Trùng thì hiện avatar và tên tài khoản. Không trùng thì commit hiện tên trơn, không liên kết.

**Đọc log CI:** mở tab Actions → chọn lần chạy → job "Build with Java 21". Mỗi bước trong log ứng với một `name:` trong `ci.yml`.

---

## 1.7 Dùng AI có trách nhiệm

### 7 thông tin bắt buộc của "Ghi chú sử dụng AI" (mục 5B)
1. Tên công cụ, phiên bản, nền tảng.
2. Thời gian truy cập (ngày và giờ).
3. Câu prompt đã sử dụng.
4. Mục đích sử dụng.
5. Nội dung nào do AI tạo.
6. Nội dung nào tự thực hiện, và cách chỉnh sửa, kiểm chứng.
7. Hình ảnh hoặc lịch sử chat tương ứng.

### Các mục khác cần nhớ
- **Mục 4, được làm:** tra cứu kiến thức, gợi ý và kiểm tra lỗi code, sửa ngữ pháp, tạo dữ liệu thử nhỏ.
- **Mục 4, không được:** chép code AI mà không hiểu, nộp code AI mà không chạy thử.
- **Mục 4.5, cấm:** để AI viết toàn bộ báo cáo, sinh kết quả giả, sinh phân tích không có kết quả thật.
- **Mục 6.1, vi phạm:**
  - không khai báo phần AI tạo;
  - không giải thích được khi vấn đáp;
  - dùng AI cho việc bị cấm;
  - làm sai lệch ghi chú AI (xóa prompt, bằng chứng giả).
- **Mục 6.2, xử lý:** lần 1 cảnh cáo + trừ điểm. Lần 2 bị 0 điểm.

### Quy trình điều phối của nhóm
1. Claude viết spec `tasks/T<n>.md`.
2. Codex làm trong worktree, ghi `results/T<n>.md`.
3. Claude review diff, tự chạy build.
4. Ghi log vào `docs/ai-logs/member2_24127079_minh-ai-log.md`, kèm bằng chứng trong `docs/ai-evidence/member2_24127079/`.

---

## Giai đoạn 2: chuẩn bị V2

### 2.1 CSDL tin nhắn (#20)
Dự án dùng PostgreSQL (driver `postgresql` trong `pom.xml`). Gợi ý DDL:
```sql
CREATE TABLE messages (
  id              BIGSERIAL PRIMARY KEY,
  conversation_id BIGINT NOT NULL REFERENCES conversations(id),
  sender_id       BIGINT NOT NULL REFERENCES users(id),
  content         TEXT NOT NULL,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_msg_conv_time ON messages (conversation_id, created_at DESC);
```
- **Chỉ mục ghép `(conversation_id, created_at)`:** truy vấn "50 tin mới nhất của hội thoại X" chạy nhanh, không quét cả bảng.
- **"Xóa lịch sử phía mình" phải là xóa mềm theo từng người.** Người kia vẫn cần thấy tin, nên không xóa cứng dòng trong `messages`.
- Cách đơn giản: thêm cột `cleared_at` vào bảng thành viên hội thoại. Khi đọc, chỉ lấy tin có `created_at > cleared_at`.

### 2.2 Socket TCP và server đa luồng (#3)
Server echo tối giản:
```java
try (ServerSocket server = new ServerSocket(5000)) {
    ExecutorService pool = Executors.newCachedThreadPool();
    while (true) {
        Socket client = server.accept();          // chặn tới khi có client kết nối
        pool.submit(() -> {                        // mỗi client chạy trên một luồng riêng
            try (client;
                 var in = new BufferedReader(new InputStreamReader(client.getInputStream()));
                 var out = new PrintWriter(client.getOutputStream(), true)) {
                String line;
                while ((line = in.readLine()) != null) out.println(line);  // gửi lại đúng dòng nhận được
            } catch (IOException ignored) {}
        });
    }
}
```
- **Vì sao tách luồng:** `accept()` và `readLine()` đều **chặn**. Không tách luồng thì một client chậm làm cả server đứng.
- **Giao thức gói tin:** mỗi gói có kiểu lệnh + dữ liệu, ví dụ `{"type":"SEND","to":"anh","content":"..."}`. Dispatcher đọc `type` rồi gọi hàm xử lý tương ứng.
- **Danh sách người online:** nhiều luồng cùng đọc và ghi, nên dùng `ConcurrentHashMap<String, ClientHandler>` thay cho `HashMap`.

### 2.3 TLS (#2)
**Vấn đề hiện tại:** `src/main/java/com/group14/common/security/TLSUtil.java:37-44` có `checkServerTrusted` rỗng, tức là **tin mọi chứng chỉ**. Kẻ đứng giữa (MITM) có thể giả làm server và đọc toàn bộ tin nhắn.

**Cách đúng:** server có keystore (khóa riêng + chứng chỉ). Client có truststore, chỉ chứa chứng chỉ server mà nó tin.
```
keytool -genkeypair -alias server -keyalg RSA -keystore server.jks
keytool -exportcert -alias server -keystore server.jks -file server.cer
keytool -importcert -alias server -file server.cer -keystore client-trust.jks
```

**Bắt tay TLS:**
1. Client kết nối.
2. Server gửi chứng chỉ.
3. Client kiểm tra chứng chỉ có trong truststore không.
4. Hai bên thỏa thuận khóa phiên để mã hóa dữ liệu.

### 2.4 Client nền và realtime 1-1 (#6, #7)
JavaFX chỉ cho đụng UI từ **FX Application Thread**. Luồng nền đọc socket nhận tin xong phải chuyển việc cập nhật UI sang luồng đó:
```java
Platform.runLater(() -> messagesContainer.getChildren().add(bubble));
```
- `Task` / `Service` của JavaFX: chạy việc nền, có sẵn `setOnSucceeded` / `setOnFailed` chạy trên luồng UI.
- **Mất kết nối:** `readLine()` trả `null` hoặc ném `IOException`. Khi đó báo UI "mất kết nối", rồi thử kết nối lại sau vài giây.

### 2.5 Lịch sử và tin offline (#9)
- **Tin offline:** người nhận offline thì tin vẫn lưu DB với trạng thái chưa giao. Khi họ đăng nhập, server truy vấn tin chưa giao rồi đẩy xuống.
- **Chống SQL injection:** dùng `PreparedStatement` với dấu `?`. Dữ liệu người dùng không bao giờ ghép thẳng vào chuỗi SQL.
```java
var ps = conn.prepareStatement(
    "SELECT sender_id, content, created_at FROM messages " +
    "WHERE conversation_id = ? ORDER BY created_at DESC LIMIT 50");
ps.setLong(1, convId);
```
  Kết quả ra mới nhất trước, nhớ đảo ngược trước khi hiển thị.
- **Phân trang:** lần sau lấy thêm 50 tin cũ hơn bằng `WHERE created_at < <thời gian tin cũ nhất đang có>`.
- **DAO:** gom các câu SQL của một bảng vào một lớp, ví dụ `MessageDAO`. Controller chỉ gọi `messageDAO.findLatest(convId, 50)`.

---

## Cách học
- Học mục nào thì tự làm bài tập của mục đó, rồi mới tick checklist trong `LEARNING-PATH.md`.
- Tự kiểm tra: che code, giải thích lại luồng bằng lời của mình, rồi mở code đối chiếu.
