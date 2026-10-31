# Phân chia vai trò và đầu việc — Nhóm 14

Tài liệu này ghi lại phân công đã thống nhất cho **bản nộp lần 1** và checkpoint nội bộ. Mỗi người phụ trách một cụm code, đồng thời có đầu việc hồ sơ; các phần chung được chia rõ dưới đây.

## Thành viên và vai trò

| Vị trí | Thành viên | Phạm vi chính |
|---|---|---|
| **A — Tài khoản & người dùng** | **Phạm Nhựt Anh (24127014)** | UI quản lý người dùng và tài khoản; phần schema users/login/friends |
| **B — Thống kê & quan hệ** | **Bùi Nguyễn Đăng Khoa (24127421)** | UI thống kê/quản trị và social; phần schema groups/spam/activity |
| **C — Chat & tích hợp** | **Nguyễn Tiến Minh (24127079)** | UI chat/group; phần schema messages/history; tích hợp hồ sơ/ZIP |

## Phân công code V1

| Thành viên | GitHub issues | Đầu ra |
|---|---|---|
| Phạm Nhựt Anh | #21, #23, phần A của #20 | Admin quản lý user/login/friends; User login/register/profile/password; schema tài khoản, login, friends/block |
| Bùi Nguyễn Đăng Khoa | #22, #24, phần B của #20 | Admin nhóm/spam/đăng ký/hoạt động/thống kê/biểu đồ; User search/friends/requests/report spam; schema group/roles/spam/activity |
| Nguyễn Tiến Minh | #25, #26, phần C của #20 | UI chat cá nhân/lịch sử/tìm kiếm/AI; UI nhóm và trạng thái mã hóa; schema messages/history/search |

**#19 — Ma trận màn hình:** cả ba liệt kê màn hình của phần mình; Nhựt Anh hợp nhất phạm vi và ma trận sau khi cả nhóm rà với đề.  
**#20 — DDL:** mỗi người bàn giao ERD và đặc tả phần schema phụ trách. Nhóm chọn người tích hợp SQL cuối trong họp; hai thành viên còn lại review và xác nhận chạy được trên DB sạch.

## Phân công hồ sơ V1

| Thành viên | Issue và trách nhiệm |
|---|---|
| Phạm Nhựt Anh | #27: thông tin nhóm, danh sách việc dựa trên commit và mô tả/ảnh màn hình A. #28: ảnh commit của mình. #29: log AI thật nếu có. #30: kiểm tra cấu trúc file và đường dẫn trong ZIP. |
| Bùi Nguyễn Đăng Khoa | #27: ERD/data dictionary, mô tả/ảnh màn hình B. #28: ảnh commit của mình. #29: log AI thật nếu có. #30: giải nén ZIP và kiểm tra script, báo cáo, ảnh. |
| Nguyễn Tiến Minh | #27: khung báo cáo, ghép danh mục/ảnh từ các thành viên, mô tả/ảnh màn hình C. #28: ảnh commit của mình. #29: log AI thật nếu có. #30: tạo ZIP cuối và lưu bản nộp. |

Cả ba cùng xác nhận bảng đóng góp tổng 100%; không ai khai thay thành viên khác. Mỗi người tự tạo commit bằng tài khoản cá nhân và tự cung cấp bằng chứng sử dụng AI nếu có. Người tạo ZIP và người kiểm tra độc lập phải khác nhau.

## Checkpoint và deadline

- **Checkpoint nội bộ:** Chủ nhật **08/11/2026**. Cần có scope/screen matrix #19; ERD và DDL nháp #20; prototype/wireframe các màn hình #21–26; bản nháp phần việc, ERD, danh mục screenshot trong #27; commit thật của từng người #28; log AI cá nhân hoặc ghi rõ đang đợi xác nhận quy định #29; checklist và ZIP thử giải nén được #30.
- **Hạn nộp lần 1:** **23:00 ngày 22/11/2026** (giờ Việt Nam).
- **Hạn nộp lần 2:** **23:00 ngày 12/12/2026** (giờ Việt Nam).

Checkpoint 08/11 là mốc nội bộ để review và sửa; không thay hạn nộp chính thức. Project dùng Target date theo ngày, nên giờ 23:00 được ghi tại đây.

## Nguyên tắc phối hợp

1. Mỗi thành viên sở hữu các file thuộc cụm giao diện của mình; thống nhất resource/style dùng chung trước khi chỉnh.
2. Schema được chia theo miền dữ liệu; chỉ một người tích hợp DDL tại một thời điểm.
3. Chụp ảnh màn hình và viết mô tả ngay sau khi view hoàn tất, không để dồn tới lúc đóng báo cáo.
4. Mỗi đầu việc cần có commit/PR và review chéo trước khi chuyển Done.
5. Khối lượng thực tế được nhóm rà lại sau khi đếm đủ view/dialog; nếu lệch, chuyển cả cụm việc độc lập và cập nhật GitHub Project.

## Phạm vi V2

Sau V1, định hướng theo issue hiện có: Nhựt Anh — #1, #4, #5, #8, #16; Đăng Khoa — #10–15; Tiến Minh — #2, #3, #6, #7, #9. Các issue #17–18 về nhật ký, hướng dẫn và phát hành cần cả ba cung cấp nội dung/ảnh thuộc phần mình; việc tích hợp hồ sơ và ZIP sẽ được nhóm ước lượng lại trước V2 vì tải Socket/chat và mã hóa nhóm cao.
