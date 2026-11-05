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
| Inventory Minh + C03/C07 và điểm nối | Chờ Minh | — |
| Người tích hợp DDL; reviewer | Chưa chốt | — |
| Giờ họp/cutoff nhận bản nháp | Chưa chốt | — |
| Ma trận được cả ba đồng ý | Chưa chốt | — |

Bản nháp dữ liệu/ERD miền A (#20) và prototype #21/#23 đã có trong nhánh checkpoint. Bước tiếp theo là nhóm review các đầu ra này, chốt ownership/contract và tích hợp các view vào khung ứng dụng.
