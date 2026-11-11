# T4 — Nút AI chỉnh câu cho ô soạn tin

## Kết quả

Đã hoàn thành trong `C:\Users\Minh\Desktop\chatServer-t4`, nhánh `feature/ai-rewrite-ui`. Commit: `a5fe16df568774d36d92dadd8958347ac51cd25a` (`feat(user-ui): add illustrative AI draft rewrite dialog`). Không push. `T4-spec.md` và báo cáo này không nằm trong commit.

- Nút SVG nhỏ nằm giữa ô nhập và nút gửi, tái sử dụng `composer-icon` và `action-icon`. Tooltip và accessibleText đều là `AI chỉnh câu (minh họa)`.
- `visible` được bind theo nội dung khác null và khác rỗng sau `trim()`. `managed` bind theo `visible`, nên nút ẩn không giữ chỗ. Handler vẫn tự chặn null/rỗng nếu bị gọi trực tiếp.
- Dialog đi qua `styled()`, có bản gốc chỉ đọc, ba RadioButton cùng ToggleGroup và kết quả chỉ đọc. Có thông báo rõ đây là minh họa, chưa gọi LLM.
- Ba lựa chọn: Lịch sự (thêm lời chào/cảm ơn, bảo đảm dấu kết câu trước lời cảm ơn), Ngắn gọn (giữ câu đầu), Viết hoa, dấu câu (viết hoa ký tự đầu và thêm dấu chấm nếu thiếu). Đặt tên lựa chọn thứ ba đúng khả năng biến đổi chuỗi, không tuyên bố sửa chính tả thật.
- Dùng bản này thay nội dung ô soạn và đưa con trỏ về cuối; Hủy giữ nguyên cả khoảng trắng trong bản gốc.
- Không sửa code gợi ý nội tuyến/Tab, gửi tin hoặc menu tin nhắn. Không thêm dependency, gọi mạng, thay token chung hay schema.

## File thay đổi

1. `src/main/java/com/group14/user/controllers/MainChatController.java`: khai báo nút, bind hiện/ẩn và handler dialog.
2. `src/main/resources/com/group14/user/views/main-chat.fxml`: nút SVG, tooltip, accessibleText và onAction.
3. `src/main/resources/com/group14/user/styles/user-style.css`: một selector `rewrite-dialog` dùng token hiện có cho accent/focus.
4. `docs/screenshots/user/c17-ai-chinh-cau-nut.png`: ảnh thật ô soạn có chữ và nút.
5. `docs/screenshots/user/c18-ai-chinh-cau-dialog.png`: ảnh thật dialog đang mở.

## Kế hoạch và tiến độ

1. Đọc spec, hướng dẫn repo và các đoạn composer, gợi ý, menu, `styled()` liên quan — xong.
2. Thêm đúng các thành phần UI trong phạm vi cho phép — xong.
3. Biên dịch, kiểm tra runtime bằng assertion và chụp ảnh — xong.
4. Rà diff, ghi bàn giao và commit riêng các file được phép — xong.

Spec giới hạn file được sửa nên kế hoạch được ghi trong báo cáo này, không tạo ba file kế hoạch ở gốc. Worktree ban đầu chỉ có `T4-spec.md` chưa tracked; không có `AGENTS.md`, `results/_TEMPLATE.md`, `graphify-out/` hay `.codegraph/` tại worktree để sử dụng. Áp dụng hướng dẫn AGENTS được điều phối cung cấp trong phiên và các tài liệu CONTRIBUTING, NAMING_CONVENTIONS, UI-CSS-GUIDELINES, AI_RULES, TEAM-ROLES-V1.

## Lệnh kiểm tra và output thật

### 1. Script chuẩn bị chặn bởi phiên bản JDK của môi trường

Lệnh tại worktree:

```powershell
cmd /c scripts\compile.bat
```

Exit code: `1`.

```text
JDK 21 required; found: javac 25.0.4.1
At C:\Users\Minh\Desktop\chatServer-t4\scripts\javafx.ps1:25 char:79
```

Điều phối trả lời qua Orca rằng máy không có JDK 21/Maven, cho phép thay kiểm tra này bằng `javac 25 --release 21`, giữ nguyên module-path, add-modules, encoding, classpath và toàn bộ source như script gốc. Không sửa `scripts/javafx.ps1`. CI Java 21 cần kiểm tra lại khi mở PR.

### 2. Biên dịch toàn bộ source và chạy kiểm thử JavaFX

Harness và script tạm nằm ngoài repo:

- `%TEMP%\chatserver-t4-verification\RewriteCheck.java`
- `%TEMP%\chatserver-t4-verification\verify.ps1`
- `%TEMP%\chatserver-t4-verification\verification-output.txt`
- Class output: `%TEMP%\chatserver-t4-verification\classes`

Lệnh chạy cuối cùng:

```powershell
$taskTemp = Join-Path $env:TEMP 'chatserver-t4-verification'
& (Join-Path $taskTemp 'verify.ps1') 2>&1 |
    Tee-Object -FilePath (Join-Path $taskTemp 'verification-output.txt')
exit $LASTEXITCODE
```

Script gọi lệnh biên dịch tương đương script chuẩn, chỉ thay JDK và thư mục output:

```powershell
$taskClasses = Join-Path $taskTemp 'classes'
$taskSources = @(Get-ChildItem -Recurse -LiteralPath src/main/java -Filter '*.java' | ForEach-Object FullName)
$taskJars = @(Get-ChildItem -LiteralPath lib -Filter '*.jar' | ForEach-Object FullName)
$taskCp = (@($taskClasses, (Join-Path (Get-Location) 'src/main/resources')) + $taskJars) -join ';'
javac --release 21 --module-path lib/javafx-sdk-21.0.2/lib --add-modules javafx.controls,javafx.fxml -encoding UTF-8 -cp $taskCp -d $taskClasses @taskSources
$taskModules = @(Get-ChildItem $env:USERPROFILE/.m2/repository/org/openjfx -Recurse -Filter '*21.0.2-win.jar' | ForEach-Object FullName) -join ';'
javac --release 21 --module-path $taskModules --add-modules javafx.controls,javafx.fxml -encoding UTF-8 -cp $taskCp -d $taskClasses (Join-Path $taskTemp 'RewriteCheck.java')
java --enable-native-access=javafx.graphics --sun-misc-unsafe-memory-access=allow --module-path $taskModules --add-modules javafx.controls,javafx.fxml -cp $taskCp RewriteCheck
```

Exit code cuối cùng: `0`. Output thật:

```text
Compiled 23 Java files with javac 25 --release 21 (exit 0).
SNAPSHOT c17-ai-chinh-cau-nut.png 1120x700
SNAPSHOT c18-ai-chinh-cau-dialog.png 1120x700
PASS 27 assertions: visibility, null/blank guard, dialog, tones, cancel, apply, Unicode, caret, Tab, send.
```

27 assertion kiểm tra: ẩn và không chiếm chỗ khi trống/toàn khoảng trắng/null; guard không mở dialog khi rỗng; hiện và chiếm chỗ khi có chữ; tooltip/accessibility; `app-dialog` và owner; bản gốc không đổi và chỉ đọc; kết quả chỉ đọc; đủ ba lựa chọn; biến đổi đúng từng lựa chọn; bản Lịch sự thêm dấu chấm nếu thiếu và giữ nguyên từng dấu kết câu `.`, `!`, `?`, `…`; Hủy giữ nguyên; áp dụng thay đúng; caret cuối; emoji không hỏng và không thêm dấu câu trùng; overlay gợi ý còn hoạt động; handler Tab nối đúng gợi ý; gửi tin giữ đúng nội dung, xóa composer và ẩn nút.

Harness gọi button `fire()` để mở dialog và nhấn Áp dụng/Hủy, dùng `Platform.runLater` để kiểm trong vòng lặp sự kiện của dialog modal. Nó chờ 500ms sau khi Stage hiện để layout ổn định. Các lần thử harness ban đầu gặp UTF-8 BOM, cảnh báo native-access của Java 25, và gọi `showAndWait` từ animation callback; đã sửa trong file tạm, không sửa code sản phẩm để phục vụ harness. Một lần bắn Tab bằng synthetic `fireEvent` không đạt; bản kiểm cuối gọi trực tiếp `getOnKeyPressed().handle(...)` của controller, nên chỉ chứng minh handler Tab hiện có, chưa chứng minh đường đi phím Tab vật lý qua skin JavaFX.

### 3. Ảnh và rà diff

Stage dùng Scene `1120 × 700`, min width 960 và min height 600, giống `UserApp`. Hai ảnh lấy từ Scene.snapshot đang render thật, chuyển PixelReader sang BufferedImage và ghi ImageIO. c18 ghép snapshot Scene dialog thật lên snapshot Scene chính theo đúng tọa độ của hai cửa sổ, không vẽ lại UI hoặc tạo ảnh giả. Không chứa khung/title bar của hệ điều hành. Đã mở xem cả hai PNG: thấy rõ nút c17 và đủ nội dung, lựa chọn, thông báo minh họa, Áp dụng/Hủy ở c18.

`git diff --check` exit `0`, không có output lỗi. Không thay ảnh c01–c16.

## Giải thích cho vấn đáp

### Khai báo và bind nút

`@FXML private Button rewriteButton` nhận nút có cùng `fx:id` từ FXML. `Bindings.createBooleanBinding` tính lại điều kiện khi textProperty của ô nhập thay đổi. Điều kiện null và `trim().isEmpty()` ngăn nút xuất hiện khi chưa có câu. Bind `managed` theo `visible` để HBox thu hồi đúng phần diện tích của nút khi ẩn. Không can thiệp listener đang tạo gợi ý Tab.

### Chuẩn bị kết quả minh họa

Handler đọc nguyên nội dung vào `input`, kiểm tra null/rỗng trước khi thao tác chuỗi. Bản gốc dùng nguyên `input`; chuỗi biến đổi mới được trim và gom khoảng trắng. `offsetByCodePoints(0, 1)` lấy trọn ký tự Unicode đầu tiên, tránh cắt đôi emoji khi viết hoa. Regex chỉ thêm dấu chấm khi ký tự cuối chưa là dấu kết câu. Bản Lịch sự có biến `politeText`: nếu chuỗi đã kết thúc bằng `.`, `!`, `?` hoặc `…` thì giữ nguyên, nếu chưa có thì nối dấu chấm trước khi thêm lời cảm ơn. Mảng ba kết quả tạo cục bộ, không gọi mô hình AI và không gửi dữ liệu khỏi máy. Bản ngắn giữ câu đầu theo dấu kết câu và khoảng trắng; đây là ví dụ đơn giản, không phải thuật toán hiểu nghĩa.

### Tạo dialog và đổi lựa chọn

Hai TextArea chỉ đọc cho người dùng so sánh trước/sau. RadioButton nằm trong một ToggleGroup nên chỉ chọn được một kiểu. Mỗi nút giữ kết quả tương ứng trong `userData`; listener cập nhật ô kết quả khi lựa chọn đổi. Chọn mặc định Lịch sự để dialog luôn có kết quả ngay khi mở. TextArea wrapText và giới hạn số hàng hiển thị giúp câu dài cuộn được, không làm cửa sổ kéo dài tùy nội dung.

### Áp dụng hoặc hủy

ButtonType riêng dùng nhãn Dùng bản này và loại OK_DONE. Nút Hủy đi qua helper `styled()` để có tiếng Việt và CSS chung. ResultConverter chỉ trả chuỗi nếu bấm Dùng bản này; Hủy trả null nên `ifPresent` không chạy. Khi nhận kết quả, setText thay nội dung, requestFocus đưa focus về ô nhập và positionCaret đặt caret ở cuối. Dialog có owner là cửa sổ chính theo helper hiện có.

### FXML và CSS

Nút mới dùng SVGPath thay vì ký tự emoji để nét icon ổn định. Đặt nút sau StackPane chứa ô nhập và trước nút gửi; sự kiện nối đúng handler `handleRewriteMessage`. CSS tái sử dụng class composer/icon hiện có; selector mới chỉ lấy màu accent/focus từ token teal, không thêm màu hex hoặc thay token dùng chung.

## Vấn đề còn lại và giới hạn

- Đây là UI V1 minh họa; chưa gọi LLM, chưa kiểm chứng chất lượng sửa câu thật. Ngắn gọn chỉ giữ câu đầu; người dùng cần xem bản gốc trước khi áp dụng.
- Chưa chạy trên JDK 21 thực; đã biên dịch toàn bộ bằng javac 25 `--release 21` theo chấp thuận của điều phối. Cần CI Java 21 khi mở PR.
- Chưa kiểm thử phím Tab vật lý, screen reader, máy khác hoặc mọi kích thước cửa sổ; đã kiểm handler Tab, accessibleText và ảnh 1120×700.
- Không cập nhật `docs/ai-logs/` hay `docs/ai-evidence/` vì ngoài phạm vi worker; điều phối thực hiện phần nhật ký AI và tích hợp.
- Không push hoặc merge; điều phối review commit trước khi tích hợp.

## Sửa sau review — dấu câu của bản Lịch sự

Theo task `task_6a3e0836ec17`, thêm đúng một biến `politeText` và dùng biến này khi nối lời chào/cảm ơn. Không thay đổi bản Ngắn gọn, Viết hoa/dấu câu hoặc luồng UI khác. Ví dụ kết quả mới: `Chào bạn, bạn xem giúp mình giao diện nhé. mình gửi bản mới chiều nay. Cảm ơn bạn!`.

Đã chạy lại `%TEMP%\chatserver-t4-verification\verify.ps1`: biên dịch 23 file bằng `javac 25 --release 21` exit 0, harness đạt 27 assertion (thêm bốn ca giữ nguyên dấu `.`, `!`, `?`, `…`; ca bản gốc thiếu dấu câu kiểm tra dấu chấm mới). Đã chụp lại và mở xem c18 1120×700; c17 được harness chụp lại nhưng không có diff so với commit trước. `git diff --check` exit 0. Chỉ controller và c18 có diff trong lượt sửa này; đã amend commit tính năng, không push. Giới hạn JDK 21/Tab vật lý nêu trên giữ nguyên.
