# Review toàn dự án Chat System và PR #78 — 17/11/2026

## Kết luận

Chưa phát hiện lỗi mới đủ căn cứ để chặn merge PR #78 ở head `a94e536363cbdda4b736108804be02a2383dc5ae`. Không đăng approval/review/comment lên GitHub trong lượt này. Chưa xác nhận bộ nộp V1 hoàn chỉnh: source được kiểm tra thiếu ảnh Khoa và lượt review không được cung cấp PDF cuối để đóng gói. Bốn phát hiện bên dưới đều có từ baseline, không quy thành regression của #78.

## Phạm vi và phương pháp

- Baseline: `dev=8228b13735b2a6e696df142df9d507c48b8ca2fc`; PR #78 được đọc từ bản archive đúng head, không checkout đè worktree `feature/user-chat-ui` đang bẩn/cũ.
- Đọc kiến trúc, các entry point, shared config/security/UI, các view/controller User/Admin/gallery, DDL/seed/hàm/view SQL, script build/run/check/package, CI, README, contract/quyết định/ma trận và tài liệu bàn giao của #78. Đối chiếu đề V1 tại `_ref/ChatSystem.md`: UI và CSDL, chưa bắt buộc nghiệp vụ sự kiện/backend.
- Graph hiện có được tạo từ `ed975bf4`, đã cũ; chỉ dùng định hướng rồi kiểm tra source hiện tại. Không tạo graph/index mới.
- Không coi mock data, nút xem thử chat, chưa có JDBC/DAO/auth/LLM thật là regression V1. Không yêu cầu refactor lớn hoặc bổ sung framework.
- Thư viện bên thứ ba, toàn bộ lịch sử chat/AI và từng pixel của mọi ảnh không được kiểm toán đầy đủ. Các khai báo hành động cá nhân của thành viên chỉ được đọc/đối chiếu phạm vi; không chứng thực thay người đó.

## Phát hiện

### 1. [P2, UI hiện tại] Lọc hội thoại làm mất tin đang soạn dù không đổi hội thoại

Vị trí: `src/main/java/com/group14/user/controllers/MainChatController.java:395–401`, liên quan listener selection ở dòng 105 và `showConversation` dòng 141–144.

`applyFilter()` thay `items` của ListView bằng một FilteredList mới rồi chọn lại phần tử cũ. Selection đổi tạm thời làm `showConversation()` chạy lại và `messageInput.clear()`. Việc lọc danh sách vì thế xóa nội dung người dùng đang nhập, kể cả hội thoại đích vẫn giữ nguyên; reply/attachment cũng được reset theo luồng này.

Đã tái hiện bằng JavaFX thật trên head PR, cùng FXML/controller của ứng dụng:

```text
DRAFT_FILTER before=Nhóm Đồ Án Nhóm 14 after=Nhóm Đồ Án Nhóm 14 draft=[]
DRAFT_FILTER2 before=Nhóm Đồ Án Nhóm 14 after=Nhóm Đồ Án Nhóm 14 draft=[]
```

Trước mỗi lần lọc, probe đặt nội dung `draft to keep`; lần lượt nhập `14` và `N` vào ô tìm hội thoại. Không gửi tin và không chuyển sang hội thoại khác.

Sửa nhỏ nhất: giữ một FilteredList và chỉ thay predicate, hoặc ngăn quá trình render/reset khi hội thoại thực tế không đổi trong lúc cập nhật bộ lọc. Thêm một check giữ nguyên composer khi bộ lọc vẫn chứa hội thoại đang chọn. Không cần xây hệ thống lưu draft mới cho mọi hội thoại chỉ để sửa lỗi này.

### 2. [P2, tài liệu V1] README vẫn mô tả schema cũ và file không tồn tại

Vị trí: `README.md:44`, `README.md:67`; tham chiếu file đã không còn ở dòng 49 và cây thư mục dòng 231.

README mở đầu nói schema 12 bảng nhưng bảng cấu trúc và quickstart vẫn nói 7 bảng; còn liệt kê `scripts/setup_project_issues.py` không tồn tại trong head. Người đọc có thể hiểu sai thiết kế hoặc tìm/chạy một file không có trong bản nộp.

Schema thật vừa chạy trên PG16.15 tạo 12 bảng. Sửa hai chỗ 7 thành 12 và đồng bộ danh sách/file theo repo hiện tại. Đây là lỗi có từ dev, không do thay đổi README trong #78 tạo ra.

### 3. [P1 trước khi nối backend V2] TLS client chấp nhận mọi chứng chỉ

Vị trí: `src/main/java/com/group14/common/security/TLSUtil.java:38–47`, `:59–63`.

`checkServerTrusted` và `checkClientTrusted` đều rỗng. Comment nói tin chứng chỉ tự ký của nhóm nhưng implementation không kiểm tra chứng chỉ có thuộc nhóm hay không. Khi client thật dùng `createSSLSocket`, máy chủ giả có chứng chỉ bất kỳ vẫn không bị trust manager từ chối; socket cũng chưa cấu hình xác minh danh tính host.

Cần dùng TrustManagerFactory với truststore chứa chứng chỉ/CA được tin và quy tắc xác minh host tương ứng. Tách server keystore chứa private key khỏi client truststore chứa public certificate; không phân phối private key server như tài nguyên dùng chung cho client.

Đây là kết luận từ source, chưa chạy một cuộc tấn công MITM hay handshake với server giả. Rủi ro thuộc #2/V2; chưa chặn nghiệm thu UI minh họa V1 hoặc PR #78 vì UI chưa gọi TLSUtil.

### 4. [P2, server skeleton/V2] Socket nhận vào không có chủ sở hữu xử lý/đóng

Vị trí: `src/main/java/com/group14/server/ServerMain.java:39–43`.

Vòng lặp accept nhận socket rồi chỉ log; dòng giao cho ClientHandler bị comment, không có nhánh close. Client hiện kết nối được nhưng không có xử lý/handshake ứng dụng/phản hồi, và tài nguyên socket không được thu hồi chủ động. Nhiều kết nối có thể tích lũy tài nguyên hệ điều hành trước khi GC dọn chúng.

Trong giai đoạn skeleton, đóng ngay kết nối chưa phục vụ; khi thực hiện #3, giao socket cho handler có try/finally hoặc try-with-resources, timeout và giới hạn tài nguyên. Không cần triển khai toàn backend trong PR UI này.

Đã trace source; chưa chạy stress test hoặc đo số socket hệ điều hành. Không quy thiếu ClientHandler là lỗi mới của V1.

## Kiểm chứng đã chạy

| Kiểm tra | Môi trường/phạm vi | Kết quả |
|---|---|---|
| Maven `mvn --batch-mode --no-transfer-progress -o clean verify` | Docker image chính thức `maven:3.9-eclipse-temurin-21`, source sạch head PR | BUILD SUCCESS, compile 29 file Java; Maven báo No tests to run |
| Compile source và check | JDK 25.0.4, `javac --release 21`, JavaFX 21.0.2 | Thành công |
| AnhPreviewCheck | JavaFX Windows native DLL lấy từ artifact đã có trong Maven cache; JDK25 | 101 PASS |
| SharedUiCheck | Cùng môi trường | 32 PASS |
| ComposerInputCheck | Cùng môi trường | 21 PASS |
| ApplicationFlowCheck | Cùng môi trường | 42 PASS |
| AdminAccountReviewCheck | Cùng môi trường | 16 PASS |
| SpamReasonCheck | Cùng môi trường | 7 PASS |
| AdminStatsReviewCheck | Cùng môi trường | PASS |
| AnhThemeCapture | Xuất vào thư mục tạm, không thay ảnh trong source | Xuất 22 ảnh; xem trực quan ảnh tạo người dùng và đăng ký 860×540, không thấy lỗi chồng trường ở hai ảnh này |
| DDL/seed/check | Container riêng `postgres:16-alpine`, server 16.15, ON_ERROR_STOP=1 | DDL exit0, seed exit0, 76 assertion PASS |
| Concurrency | Bản Bash cục bộ cùng SQL/điều kiện với ba tình huống trong v1-schema-concurrency.ps1, hai kết nối thật | Chuyển OWNER, tạo DIRECT trùng và đóng nhóm/đồng thời thêm thành viên: 3/3 PASS |
| Probe mất draft | FXML/controller thật, nhập draft rồi lọc mà vẫn chọn cùng hội thoại | Tái hiện lỗi số 1 hai lần |
| Package `-DryRun` | Bản archive head PR được tạo Git index tạm để script dùng ls-files; không commit/push | Exit0 với cảnh báo thiếu ảnh Khoa và không truyền -Report; không tạo ZIP nộp |
| Link Markdown README và docs/v1 cấp đầu | Kiểm đường dẫn tương đối | Không thấy link Markdown local bị thiếu trong phạm vi quét; không kiểm link online/Google Docs |
| `git diff --check origin/dev a94e536` | Repo gốc, chỉ đọc diff | Sạch |

Maven verify không chạy các UI check ở bảng trên; chúng được chạy độc lập. Kết quả UI JDK25 không được gán thành native test trên JDK21. Concurrency chỉ ba tình huống với hai kết nối, không phải load test tổng quát.

## Các việc còn lại trước khi nộp V1

- Minh/Khoa hoàn tất review nội dung và thử tay những luồng mới của #78; chủ repo quyết định merge. Không ký thay trải nghiệm của Anh.
- #76 và #77 của Minh vẫn OPEN; chưa nằm trong source #78, nên ảnh Minh ở head này còn bản cũ và log #012 chưa tích hợp.
- Bổ sung ảnh commit thật của Khoa. #78 đã chứa hai ảnh Anh; việc đối chiếu bằng mắt toàn bộ 53 mã trong ảnh không được thực hiện lại ở lượt này.
- Khoa xác nhận phần CHECK/UNIQUE/PK và bàn giao cuối #52; các lần chạy PG16 và concurrency ở trên là bằng chứng bổ sung, không thay xác nhận con người.
- Hoàn thiện thông tin nhóm, nguồn, mục lục và caption theo `docs/v1/report/anh-report-final-check.md`, xuất PDF cuối và kiểm tra lại.
- Tạo ZIP thật từ source đã tiếp nhận đủ PR/hồ sơ, giải nén và nhờ thành viên khác rà soát trước khi nộp.

## Giới hạn và bảo toàn workspace

Không sửa mã ứng dụng, SQL hoặc script dự án; không đăng review, approve, merge hoặc push. Không mở/sửa Google Docs/PDF báo cáo cuối. Không chạy native keyboard/DPI bằng tay, auth/network end-to-end, MITM hoặc tải nhiều client. Không đánh giá là V2 đã hoạt động.

Source, probe và ảnh kiểm tra nằm trong `%TEMP%/chatserver-review-78-a94e536`. Một số runner tự ghi 35 ảnh vào cwd repo gốc; đã xác định đây là file mới do lượt check tạo, chuyển riêng sang thư mục `runner-captures` trong khu vực tạm, không ghi đè/xóa ảnh của người dùng. Container PostgreSQL tạm đã dừng và tự xóa; database đang dùng của người dùng không bị đụng.

Báo cáo này là tổng hợp từ lệnh và đọc source thực tế, không phải transcript đầy đủ. Phần sinh viên tự thực hiện và kiến thức tự xác nhận (Minh điền ngày 20/11/2026 qua hộp câu hỏi; ý kiến thức chọn từ danh sách AI gợi ý, Minh xác nhận giải thích lại được khi vấn đáp.) Tự thực hiện: đọc báo cáo, đối chiếu phát hiện với source/app, quyết định báo cho Anh và chưa merge #78. Kiến thức: lọc hội thoại làm mất tin đang soạn dù vẫn cùng hội thoại (P2 UI); TLS client chấp nhận mọi chứng chỉ nên dễ bị man-in-the-middle, phải sửa trước khi nối backend V2 (P1); server skeleton nhận socket nhưng không có handler xử lý hay đóng (P2 V2); README còn mô tả schema cũ và trỏ tới file không tồn tại (P2 tài liệu V1).

### Bổ sung 17/11/2026 — head mới đã kiểm tra
Các lỗi draft/DOB/README ở snapshot a94e536 đã được kiểm tra lại trên dff35db. JDK21 và Robot ở scale1.25/1.50 PASS; Escape dialog đã xác nhận. Xem [báo cáo bổ sung](PR78-JDK21-SCALE-2026-11-17.md); giữ nội dung cũ làm lịch sử đúng snapshot.