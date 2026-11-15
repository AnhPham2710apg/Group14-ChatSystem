> Cập nhật 14/11/2026: phần dưới là ghi chép lịch sử 05–09/11, không dùng các trạng thái chờ/Todo cũ làm hiện trạng. Xem [ma trận cập nhật](screen-matrix.md), [cửa hoàn thành V1](v1-finalization-status.md) và [chuẩn bị tích hợp DB](db-integration-readiness.md). #21–26 đã Done; Minh approve #60 ở 7e1f94b sau native DPI; #59/#60/#56/#61 đã merge dev 41fe4dd theo đồng ý chủ repo ngày 14/11; #62 còn review. Ownership/ma trận chung vẫn cần xác nhận, không tự đóng #19.

# Các điểm cần nhóm xác nhận — #19

Ngày lập: 05/11/2026. Đọc cùng screen-matrix.md. Đây là đề xuất chuẩn bị trao đổi, chưa được gửi cho thành viên hoặc coi là đã thống nhất.

Đã đối chiếu trực tiếp Project #2: #19/#20/#21/#23/#27–30 của Anh vẫn Todo; #25/#26/#31 của Minh là Done. Các assignee cụm đã khớp; việc chọn owner từng file, tên file và người tích hợp DDL vẫn là đề xuất, không phải quyết định có sẵn trên Project. Ngày 05/11 nhóm trưởng xác nhận #25/#26 hoàn thành V1; checklist đã tick. Phần xử lý thật của C03/C07 chuyển theo dõi V2 ở #36/#15, không yêu cầu xác nhận lại việc đóng V1.

## Ranh giới file đề xuất

| Phần | Owner cụm | Cách tránh sửa chồng | Trạng thái |
|---|---|---|---|
| Khung admin-dashboard.fxml, AdminDashboardController, AdminApp/menu | Anh và Khoa cần chọn một người tích hợp | Đề xuất Anh giữ khung; Khoa gửi view riêng và key menu để người tích hợp nối | Chờ Anh/Khoa xác nhận |
| View/controller riêng user, login, friends-statistics Admin | Anh | Tách khỏi view thống kê/nhóm/spam của Khoa; A08 vẫn thuộc Anh theo #21 | Theo issue; tên file chờ chốt |
| View Admin nhóm/spam/activity/charts | Khoa | Controller/view riêng, không cùng sửa khung Admin | Chờ Khoa xác nhận inventory/file |
| Tài khoản User | Anh | Prototype độc lập tại preview/anh: AnhPreviewLauncher, AccountFormController, account-form.fxml và preview.css; dùng token chung | Đã có prototype; điểm nối vào UserApp/chat chờ nhóm chốt |
| Bạn bè/tìm người/lời mời/spam User | Khoa | View riêng; thống nhất callback/menu với Minh | Chờ Khoa/Minh |
| Khung chat, main-chat.fxml, MainChatController, UserApp, user-style.css | Minh | Anh preview tài khoản độc lập đến khi chốt điều hướng đăng nhập → chat; Minh nối lối profile/friends/report | Theo cụm đã giao, điểm nối chờ chốt |
| Model/config/token chung | Người phụ trách thay đổi + nhóm review | Chốt trường, tên trạng thái, palette trước; không sửa constructor/model chung chỉ vì cần dữ liệu mẫu UI | Chờ contract/schema bước sau |
| script/01_create_database_postgres.sql cuối | Chưa chọn | A/B/C gửi đặc tả/ERD miền mình; một người tích hợp, hai người review và chạy DB sạch | Cần cả nhóm chọn |

## Việc Anh cần làm thủ công

1. Đọc A01–A13 và xác nhận đúng phạm vi mình nhận; chốt cách nhận diện tài khoản khi reset mật khẩu với schema ở bước sau. Không cần tự viết FXML trong bước xác nhận này.
2. Trao đổi với Khoa: xác nhận B01–B10; ai sửa khung/menu Admin; thống kê số bạn ở A08 thuộc Anh, Khoa giữ nhóm/spam/đăng ký/hoạt động/biểu đồ. Nếu đổi phân công, ghi quyết định và sửa issue trước.
3. Trao đổi với Minh: rà điểm nối login → chat, chat → profile/friends/spam và đường dẫn preview dùng báo cáo. #25/#26 đã chốt V1; phần xử lý thật tiếp tục ở V2 #36/#15 cùng #7/#9/#16.
4. Cả nhóm chọn người tích hợp DDL và giờ nhận bản nháp/ảnh trước cuộc họp 08/11; giờ họp chưa có dữ liệu xác nhận.
5. Đọc và xác nhận ma trận với cả nhóm. Gửi lại các quyết định để cập nhật tài liệu; không tick Done #19 khi chưa có xác nhận B/C.
6. Khi cần minh chứng AI: chụp hội thoại thật của phiên này, tự ghi phần mình đọc/kiểm chứng và bài học thật. Không dùng nội dung do trợ lý viết thay làm lời xác nhận cá nhân.

## Nội dung có thể gửi nhóm (Anh tự gửi)

“Mình đã lập draft ma trận V1 cho #19 trong docs/v1/screen-matrix.md, đối chiếu trang 2–3 đề. Nhờ Khoa xác nhận B01–B10 và owner khung/menu Admin; Minh xác nhận C01–C08, các trạng thái còn thiếu và điểm nối tài khoản/bạn bè vào chat. Phần thống kê số bạn trực tiếp/bạn của bạn hiện nằm ở #21 của Anh. Nhóm cần chọn một người tích hợp DDL và chốt giờ nhận inventory/preview trước họp 08/11. Mốc tuần này là prototype/draft; phần còn thiếu vẫn phải theo dõi tới khi chốt V1.”

## Biên bản chờ điền sau khi trao đổi

| Quyết định | Người xác nhận | Ngày/nguồn xác nhận |
|---|---|---|
| Owner khung/menu Admin | Chưa chốt | — |
| Inventory Khoa + đường dẫn preview | Chờ Khoa | — |
| Inventory Minh + C03/C07 và điểm nối | Minh (đề xuất) | 09/11/2026; mục “Xác nhận inventory C (Minh) — #44” bên dưới; điểm nối chờ Anh/Khoa xác nhận |
| Người tích hợp DDL; reviewer | Chưa chốt | — |
| Giờ họp/cutoff nhận bản nháp | Chưa chốt | — |
| Ma trận được cả ba đồng ý | Chưa chốt | — |

Bản nháp dữ liệu/ERD miền A (#20) và prototype #21/#23 đã có trong nhánh checkpoint. Bước tiếp theo là nhóm review các đầu ra này, chốt ownership/contract và tích hợp các view vào khung ứng dụng.

## Xác nhận inventory C (Minh) — #44

09/11/2026 · Minh (đề xuất). Đối chiếu source và sự tồn tại file ảnh trên nhánh `feature/db-domain-c` từ `origin/dev`. #25/#26 đã nghiệm thu prototype V1, không mở lại nghiệm thu. Chưa có xác nhận điểm nối từ Anh/Khoa; bảng dưới không thay thế biên bản cả nhóm.

Quy ước đường dẫn: **US** = `src/main/resources/com/group14/user/views/`; **MC** = `src/main/java/com/group14/user/controllers/MainChatController.java`; **SC** = `docs/screenshots/user/`. Tất cả ảnh liệt kê dưới đây hiện có trong SC; bước này kiểm kê file, chưa mở lại từng ảnh hoặc chạy UI để nghiệm thu trực quan.

Cách chạy chung cho C01–C08: từ thư mục gốc chạy `scripts\compile.bat`, rồi `scripts\run-user.bat`. Script gọi `scripts/javafx.ps1 -App User`, chọn lớp thật `com.group14.user.UserLauncher`; lớp này gọi `UserApp`, nạp `US/main-chat.fxml`. Đây là đường chạy đã kiểm tra trong source/script, chưa phải khẳng định đã khởi chạy trong phiên T3. Dialog chat tạo bằng Java trong MC, không cần thêm FXML.

| ID | File / hàm thực tế | Ảnh trong SC | Cách mở sau khi chạy chung | Giới hạn prototype / task V2 |
|---|---|---|---|---|
| C01 | `US/main-chat.fxml`; MC `showConversation(String)`, `renderMessages()`, `handleSendMessage()` | `c02-chat-ca-nhan-truc-tuyen.png`, `c03-chat-ca-nhan-ngoai-tuyen.png` | Chọn hội thoại cá nhân trực tuyến/ngoại tuyến, nhập và gửi tin | Dữ liệu, online/offline và gửi chỉ trong bộ nhớ; realtime #7, lưu/giao offline #9 |
| C02 | MC `handleSelectMessages()`, `handleClearHistory()` | `c11-xoa-tin-da-chon.png`, `c12-xoa-toan-bo-lich-su.png` | Mở panel chi tiết, chọn tin cần xóa hoặc xóa toàn bộ, xác nhận/hủy | Xóa danh sách mẫu trong phiên; chưa ghi state xóa riêng theo user trong DB; #36 và lưu lịch sử #9 |
| C03 | MC `handleSearchHistory()`; tìm tên hội thoại riêng ở `applyFilter()` | `c10-tim-trong-lich-su.png`; `c08-tim-hoi-thoai.png` chỉ tìm tên hội thoại | Mở “Tìm trong lịch sử”, chọn một/tất cả hội thoại, tìm và nhấp đúp kết quả | Tìm chuỗi trong dữ liệu mẫu; kết quả chỉ mở đúng hội thoại bằng tên, chưa định vị/cuộn đến tin; #36. Không dùng ảnh c08 thay tìm nội dung |
| C04 | MC `updateSuggestion(String)`, `handleRewriteMessage()`; nút AI ở composer; `editMessage(String)` là tiện ích sao chép riêng | `c04-goi-y-ai-noi-tuyen.png`, `c17-ai-chinh-cau-nut.png`, `c18-ai-chinh-cau-dialog.png` | Gõ composer để xem gợi ý, Tab để dùng; nút AI mở dialog chỉnh câu, Dùng/Hủy | Gợi ý và chỉnh câu mẫu cục bộ, chưa gọi LLM; c07 chỉ là tiện ích sao chép để sửa riêng. PR #57 đã merge dev ngày 11/11; LLM thật ở #16 |
| C05 | MC `handleCreateGroup()` | `c13-tao-nhom.png` | Nút tạo nhóm, nhập tên, chọn ít nhất một thành viên và tùy chọn mã hóa | Tạo hội thoại mẫu theo tên trong phiên; chưa kiểm tra user ID, membership/quyền hoặc DB; #15 |
| C06 | MC `handleRenameGroup()` | `c15-doi-ten-nhom.png` | Chọn nhóm rồi nút đổi tên, nhập tên mới | Đổi các map mẫu trong bộ nhớ; chưa kiểm quyền, đồng bộ hoặc lưu DB; #15 |
| C07 | MC `handleMembers()` | `c14-quan-ly-thanh-vien.png` | Chọn nhóm, mở quản lý thành viên | Danh sách mẫu; nút thêm/gán admin/xóa đều gọi `previewNotice()`, chưa có form thao tác hay kiểm quyền thật; #15 |
| C08 | `US/main-chat.fxml`; MC `showConversation(String)`, `handleCreateGroup()`, `handleSendMessage()` | `c01-chat-nhom-ma-hoa.png`, `c13-tao-nhom.png` | Chọn hội thoại nhóm; tùy chọn mã hóa lúc tạo nhóm để xem nhãn | Chat và nhãn mã hóa minh họa; không mã hóa payload thật, không phân phối/xoay khóa; nhóm/E2EE #15, realtime #7, lịch sử/offline #9 |

### Điểm nối đề xuất, chưa ai xác nhận

Các callback chưa có được mô tả bằng hành vi dự kiến, không khẳng định là API sẵn có. Khi tích hợp phải dùng user/group/conversation ID thật; tên trong prototype không phải contract nhận diện tài khoản.

| Điểm nối | View nguồn | View đích | Callback / cách điều hướng dự kiến | Người cần xác nhận | Trạng thái |
|---|---|---|---|---|---|
| Đăng nhập → chat | `src/main/resources/com/group14/preview/anh/account-form.fxml`, `AccountFormController`, chế độ `PreviewPage.LOGIN` | `US/main-chat.fxml` / `MainChatController` | Đề xuất dùng callback thành công của login để nạp chat và chuyển session user. `AccountFormController` hiện có `Runnable success` trong preview, nhưng `load(...)`/constructor cấu hình là package-private, chưa là API tích hợp; Anh cần chốt cách công khai và truyền session | Anh và Minh | Chờ xác nhận |
| Chat → hồ sơ | `US/main-chat.fxml`, avatar tài khoản ở thanh trái | `src/main/resources/com/group14/preview/anh/account-form.fxml`, chế độ `PreviewPage.PROFILE` | Đề xuất gắn sự kiện bàn phím/chuột cho avatar mở hồ sơ của session user và có đường quay lại chat. Avatar hiện là `Label`, chưa có handler mở hồ sơ; không nhầm với avatar người đang chat | Anh và Minh | Chờ xác nhận |
| Chat → bạn bè / tìm người | `US/main-chat.fxml`, nút “Bạn bè” | `US/social-view.fxml` / `SocialPreviewController`, trang bạn bè rồi tab tìm người | `handleOpenFriends()` hiện chỉ `previewNotice()`; đề xuất nạp social-view, thống nhất giữ session và quay lại chat. `showFriends()`/`showSearch()` hiện private, chưa là API điều hướng công khai | Khoa và Minh | Chờ xác nhận |
| Chat → báo spam | `US/main-chat.fxml`, chi tiết hội thoại cá nhân | `US/spam-report-dialog.fxml` / `SpamReportDialogController` | `handleReportSpam()` hiện chỉ `previewNotice()`; có thể nối `SpamReportDialogController.showPreview(Window owner, String displayName)` cho V1. V2 phải truyền user ID bị báo đã xác thực, không chỉ displayName | Khoa và Minh | Chờ xác nhận |
| Bạn bè → mở chat / tạo nhóm | `US/social-view.fxml` / `SocialPreviewController` | `US/main-chat.fxml` / `MainChatController`; dialog tạo nhóm của MC | Nút Chat/Tạo nhóm của social hiện chỉ `notice(...)`. Đề xuất callback trả user ID hoặc danh sách ID đã chọn cho Minh, mở/lấy DIRECT duy nhất hoặc mở tạo nhóm với lựa chọn đó. Chưa có callback và chưa chốt chữ ký; `handleCreateGroup()` hiện private và chỉ dùng dữ liệu mẫu | Khoa → Minh | Chờ xác nhận |

Mục này chỉ xác nhận inventory/phân tích source theo đề xuất của Minh. Việc Anh/Khoa đồng ý điểm nối, chọn người tích hợp và đóng #19/#44 cần biên bản/xác nhận riêng; chưa có trong phiên này.


## Cập nhật sau review 11/11/2026
- PR #54/#55/#57 đã merge vào dev; bản nháp miền C và AI chỉnh câu đã có source/ảnh để nhóm đối chiếu.
- Khoa đã phản hồi hướng điểm nối và phân vai dữ liệu trong comment #55 ngày 09/11: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/55#issuecomment-6735777738 . Các câu 'chưa ai xác nhận' ở inventory ngày 09/11 là ghi nhận lịch sử tại lúc lập, không còn là trạng thái hiện tại.
- Anh đã có phản hồi kỹ thuật trong review #55 ngày 11/11: ID INTEGER, hướng xóa mềm/RESTRICT ở #53, login/chat/profile theo session ID. Đây chưa phải xác nhận đã tích hợp hoặc biên bản cả nhóm chốt A1–A8.
- #45/#50 tiếp tục lấy xác nhận owner và quyết định cuối; giữ nguyên các mục chưa xác nhận. PR #56 cần bản sửa payload #58; chưa nghiệm thu gói V1.
