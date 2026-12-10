# JavaFX dùng chung cho Anh và Minh

Đối chiếu 05/11/2026 với dev `6724f6d` (đã merge #34). Cấu hình/code nằm trong nhánh feature/anh-v1-checkpoint để review vào dev.

## Nền tảng thống nhất

| Thành phần | Cấu hình |
|---|---|
| Java | JDK 21; script SDK dùng javac/java cùng JDK, compile --release 21 |
| JavaFX | 21.0.2, giữ đúng pom.xml và SDK của nhóm |
| Cấu trúc | Non-modular; chưa có module-info.java; Launcher → Application → FXMLLoader |
| Resource | src/main/resources, nạp bằng đường dẫn classpath /com/group14/... |
| CSS | Token chung common/styles/tokens.css; stylesheet riêng từng cụm |
| Model/DB/socket | Preview của Anh không đổi contract User hoặc thêm kết nối nghiệp vụ |

Minh dùng UserLauncher/UserApp, main-chat.fxml và MainChatController. Anh dùng AnhPreviewLauncher/AnhPreviewApp, preview.fxml và AnhPreviewController. Cả hai là JavaFX thuần. Không cần Swing/WebView hoặc đổi framework để ghép source.

## Cách 1: SDK local trên Windows, không cần Maven

Cần JDK 21 và bản JavaFX SDK Windows x64 21.0.2 đầy đủ (lib có JAR, bin có glass.dll/prism_sw.dll). SDK trong workspace hiện tại đã có native DLL; checkout mới từ Git không nhất thiết có đủ native thư viện.

Từ root repo:

```powershell
./scripts/compile.bat
./scripts/run-user.bat
./scripts/run-admin.bat
./scripts/run-anh-preview.bat
```

Chỉ mở một app cần xem. Các script GUI gọi scripts/javafx.ps1, tự build mọi file .java trong src/main/java và đưa src/main/resources vào classpath. Không còn danh sách cứng 10 file khiến controller mới bị bỏ sót. Lỗi compile/runtime trả exit code khác 0.

Có thể gọi trực tiếp:

```powershell
./scripts/javafx.ps1 -App User
./scripts/javafx.ps1 -App Admin
./scripts/javafx.ps1 -App AnhPreview
./scripts/javafx.ps1 -CompileOnly
./scripts/preview-anh.ps1 -JavaFxSdk 'C:/SDK/javafx-sdk-21.0.2'
```

JavaFxSdk là **thư mục SDK**, không phải thư mục lib. Nếu không truyền, script đọc JAVAFX_HOME (nếu có), rồi mới dùng lib/javafx-sdk-21.0.2 trong repo. Không tự sửa biến môi trường toàn máy; JAVA_HOME chỉ được dùng nếu đã có, hoặc tìm javac trong PATH.

SDK mode đọc lib/ và target/dependency/. Với code SMTP V2, resolve dependency trước bằng `mvn dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'`. Dùng dấu nháy cho tham số -D khi chạy Maven .cmd qua PowerShell. Helper báo lỗi rõ nếu chưa có Jakarta Mail; không chép thủ công JAR khác phiên bản. Server script cũng đọc target/dependency/.

## Cách 2: Maven

Cần Maven 3.9+ và JDK 21. OpenJFX dependency Maven cung cấp artifact theo nền tảng; không cần trỏ Maven vào SDK local hoặc trộn SDK vào pom bằng systemPath.

```powershell
mvn --batch-mode --no-transfer-progress clean verify
mvn -Puser javafx:run
mvn -Padmin javafx:run
mvn -Panh-preview javafx:run
```

Default javafx:run chọn UserLauncher. javafx-maven-plugin 0.0.8 chỉ thêm lệnh chạy, không gắn việc mở GUI vào lifecycle verify; CI vẫn build headless. Chọn một profile app mỗi lần.

Máy hiện tại không có mvn trong PATH. Phiên kiểm tra dùng bản Maven portable tại LTUDJ/temp/apache-maven-3.9.9, repository cache cũng ở temp; không cài global. Các lệnh .bat phía trên vẫn dùng được trên máy hiện tại.

JAR Maven hiện là artifact build thông thường, không phải gói phân phối đầy đủ JavaFX/native/dependencies. V1 chốt source/UI/schema/hồ sơ; đóng gói JAR chạy độc lập cho V2 cần cấu hình release riêng.

## Tương thích source và giới hạn tích hợp

- Đã ghép source/config mới của Anh với dev ở worktree kiểm tra riêng verify-anh-dev, không đổi nhánh main hoặc sửa code chat của Minh.
- Gallery tài khoản có root/CSS riêng, dùng lại token màu; không đè user-style.css của Minh và không thay constructor User.
- Shell preview là FXML. Các màn tài khoản và hồ sơ (đăng nhập, đăng ký, hồ sơ, đổi/đặt lại mật khẩu, tạo/sửa người dùng) dùng chung `src/main/resources/com/group14/preview/anh/account-form.fxml`, có thể mở và chỉnh bố cục bằng Scene Builder. Controller chỉ cấu hình biến thể màn hình và trạng thái mẫu. Bảng, thống kê, khóa/mở và xác nhận xóa vẫn dựng trong Java; chưa tách thành FXML riêng.
- Chưa nối đăng nhập → chat, profile/friends/spam hoặc menu Admin; cần chốt ownership và contract trước khi thay luồng chung. Các nội dung này không được coi là đã hoàn tất chỉ vì source compile được.
- Nếu chuyển các view sang cùng một Scene, phải kiểm tra lại CSS cascade trên app tích hợp; kiểm tra ba root riêng không chứng minh mọi tổ hợp stylesheet tương lai đều đúng.

## Kết quả kiểm chứng ngày 05/11

- Script SDK compile toàn bộ 13 source Java thành công; compile.bat chạy được qua Windows PowerShell, preview-anh.ps1 dùng helper mới.
- Maven clean verify thành công cả workspace main + phần Anh và worktree dev 6724f6d + phần Anh. Repo chưa có test suite; đây là build check.
- Maven resolve đúng mainClass ở ba profile user/admin/anh-preview.
- Kiểm tra runtime bằng FXMLLoader + applyCss/layout/snapshot thành công với chat của Minh trên dev, Admin và gallery Anh. Chạy được cả bằng SDK và javafx-maven-plugin (override mainClass sang chương trình smoke tạm ở target/classes, không thêm source test vào repo).
- Môi trường sandbox in cảnh báo quyền cache native JavaFX và Maven nhưng các lần build/runtime kiểm chứng trên đều exit 0; chưa dùng kết quả này để khẳng định nghiệp vụ V2 hoặc mọi thao tác tay đã đạt.

## Tài liệu chính thức

- https://openjfx.io/openjfx-docs/
- https://github.com/openjfx/javafx-maven-plugin


## Gói ZIP V1 sau review #58 (12/11/2026)

ZIP mang theo `pom.xml`, `scripts/`, `docs/` và các file `lib/` được Git theo dõi (kèm giấy phép). Không đưa build output hoặc SDK/cache ngoài repo vào ZIP. Ảnh commit chỉ đóng vào `git/<member>/`; hướng dẫn trong docs/v1/git-commits vẫn được giữ.

Trên bản giải nén, cách build tái hiện ưu tiên là JDK 21 + Maven:

```powershell
mvn --batch-mode --no-transfer-progress clean verify
mvn -Puser javafx:run
# Hoặc -Padmin / -Panh-preview
```

Cần mạng ở lần Maven resolve dependency đầu, hoặc cache đã có. Nếu dùng `.bat`, các JAR SDK được track trong lib cho phép compile nhưng **không bảo đảm có native DLL Windows**: bin/ của SDK không có trong Git. Để chạy GUI bằng SDK mode, dùng JavaFX Windows x64 SDK 21.0.2 đầy đủ:

```powershell
$env:JAVAFX_HOME = 'C:\SDK\javafx-sdk-21.0.2'
.\scripts\compile.bat
.\scripts\run-user.bat
```

JAVAFX_HOME phải trỏ tới thư mục có lib/ và bin/glass.dll, không phải riêng lib/. Không coi việc thêm lib/ vào ZIP là đã phân phối SDK Windows hoàn chỉnh. Maven không cần JAVAFX_HOME. Hai đường chạy có cùng JDK 21/JavaFX 21.0.2; kiểm tra native Windows riêng trên máy người review.

Kiểm chứng 12/11/2026: tạo repo fixture riêng từ các file tracked và nội dung đang review; thêm ảnh TEST ONLY cho đủ ba thành viên trong vị trí GitImages mặc định, stage các ảnh, dùng PDF TEST ONLY. DryRun và tạo ZIP đều exit 0; kiểm tra archive có lib/JAR/giấy phép và chỉ một bản ảnh ở git/ (không có ảnh lặp dưới docs/v1/git-commits). Giải nén sang thư mục mới: SDK CompileOnly dùng chính lib trong ZIP thành công 23 source; Maven offline clean verify với JDK 21 và cache dependency có sẵn BUILD SUCCESS. Không dùng fixture này làm bản nộp hoặc bằng chứng commit thật; chưa xác nhận GUI runtime của ZIP trên máy reviewer.
