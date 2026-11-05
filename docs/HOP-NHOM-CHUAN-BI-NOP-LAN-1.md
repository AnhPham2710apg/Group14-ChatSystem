# Kế hoạch họp nhóm — nộp lần 1

**Deadline V1:** 23:00, 22/11/2026 · **Deadline V2:** 23:00, 12/12/2026 · **Theo dõi:** [GitHub Project #2](https://github.com/users/AnhPham2710apg/projects/2)  
**Phân công đã chốt:** A — Phạm Nhựt Anh · B — Bùi Nguyễn Đăng Khoa · C — Nguyễn Tiến Minh. **Checkpoint nội bộ:** Chủ nhật 08/11/2026.

## 1. Đích nộp lần 1 (20%)

**Hạn chính thức:** 23:00 ngày 22/11/2026 (giờ Việt Nam). Phiên bản 2 hạn 23:00 ngày 12/12/2026. Hai mốc này theo thông báo trong ảnh giảng viên; lên lịch nội bộ sớm hơn để còn review và sửa ZIP.

ZIP cần có `src/` chứa giao diện **cả hai phân hệ** (chưa cần xử lý sự kiện), `script/` tạo CSDL, `git/` chứa ảnh commit **từng thành viên**, và báo cáo gồm: thông tin nhóm; việc từng người; bảng đóng góp tổng **100%**; thiết kế CSDL; danh sách màn hình **kèm ảnh chụp**. Đề ghi cấu trúc ZIP sai hoặc báo cáo thiếu nội dung sẽ bị 0 điểm; người không có commit sẽ 0 điểm. JAR và chức năng hoàn chỉnh thuộc lần nộp 2.

**Hiện trạng:** mới có 2 FXML (`admin-dashboard.fxml`, `main-chat.fxml`); script tạo 7 bảng; chưa có `git/` chứa ảnh commit hoặc báo cáo V1. Cần đối chiếu đủ mục trang 2–3 của đề, không lấy số file hiện tại làm chuẩn.

## 2. Chia việc V1: cả ba đều làm code và hồ sơ

| Vị trí | Code và thiết kế kỹ thuật | Hồ sơ nộp |
|---|---|---|
| **A — Phạm Nhựt Anh: Tài khoản & người dùng** | **#21:** Admin quản lý người dùng, đăng nhập, bạn bè; **#23:** User đăng nhập/đăng ký/hồ sơ/mật khẩu; **#20:** schema tài khoản, đăng nhập, bạn bè/chặn | **#27:** thông tin nhóm, bảng việc theo commit, mô tả và ảnh màn hình A; **#28/#29:** bằng chứng cá nhân; **#30:** kiểm tra cấu trúc và đường dẫn ZIP |
| **B — Bùi Nguyễn Đăng Khoa: Thống kê & quan hệ** | **#22:** Admin nhóm, spam, đăng ký/hoạt động, thống kê và hai biểu đồ; **#24:** User tìm người, bạn bè, lời mời, báo spam; **#20:** schema nhóm/quyền, spam, dữ liệu thống kê | **#27:** ERD/data dictionary sau review, mô tả và ảnh màn hình B; **#28/#29:** bằng chứng cá nhân; **#30:** giải nén ZIP, kiểm tra script/báo cáo/ảnh |
| **C — Nguyễn Tiến Minh: Chat & tích hợp** | **#25:** chat cá nhân, lịch sử/xóa/tìm kiếm, UI AI; **#26:** tạo/quản lý/chat nhóm, trạng thái mã hóa; **#20:** schema tin nhắn/lịch sử/tìm kiếm | **#27:** khung báo cáo, ghép danh sách màn hình và ảnh từ cả ba, mô tả/ảnh màn hình C; **#28/#29:** bằng chứng cá nhân; **#30:** tạo ZIP cuối |

**Issue chung:** #19: mỗi vị trí lập danh mục màn hình của mình, sau đó hợp nhất. #20: mỗi vị trí giao ERD/đặc tả phần mình; một người tích hợp DDL sau review, hai người khác kiểm tra trên DB sạch. #27: mỗi người tự xác nhận việc và tỷ lệ đóng góp; cả ba chốt tổng 100%. #28/#29: mỗi người lưu bằng chứng thật của mình. #30: người tạo ZIP và người kiểm tra ZIP phải khác nhau.

**Cân bằng tải:** cả ba có code, schema, ảnh màn hình, nội dung báo cáo và bằng chứng cá nhân. Tải chưa thể xác nhận là bằng nhau khi chưa đếm view/dialog và ước lượng thời gian DDL, báo cáo. Trong họp cần ước lượng từng cụm; nếu lệch rõ, chuyển một cụm việc trọn vẹn rồi cập nhật Project. Tránh hai người sửa cùng FXML/CSS hoặc SQL khi chưa chốt ranh giới file.

## 3. Giai đoạn hệ thống hoàn chỉnh / V2

Các issue sau **không phải điều kiện nghiệm thu V1**. Hồ sơ và bằng chứng vẫn chia cho cả ba.

| Vị trí | Code V2 | Hồ sơ V2 |
|---|---|---|
| **A** | #1 kết nối DB; #4 xác thực; #5 UI xác thực; #8 bạn bè; #16 dịch vụ AI | #17 log AI cá nhân; #18 hướng dẫn/ảnh tài khoản và bạn bè, kiểm tra cấu hình DB |
| **B** | #10–14 quản trị; #15 nhóm và mã hóa | #17 log AI cá nhân; #18 hướng dẫn/ảnh Admin và nhóm, kiểm tra JAR Admin |
| **C** | #2 TLS; #3 server; #6 client socket; #7 chat realtime; #9 lịch sử/offline | #17 log AI cá nhân; #18 hướng dẫn/ảnh chat, kiểm tra JAR User/Server và ZIP |

V2 cần ước lượng lại: Socket/chat của C và nhóm/mã hóa của B có độ khó cao; số issue không phản ánh số giờ.

## 4. Checkpoint tuần tới — Chủ nhật 08/11/2026

- **A — Nhựt Anh:** ma trận scope/screen #19; danh sách view + wireframe #21/#23; phần ERD user/account cho #20; thông tin nhóm và đóng góp draft #27; commit và ảnh thật #28; cập nhật log AI cá nhân #29.
- **B — Đăng Khoa:** danh sách view + wireframe Admin stats và User social #22/#24; phần ERD group/spam #20; ERD/data dictionary draft #27; commit/ảnh và log AI cá nhân #28/#29; thử giải nén kiểm tra cấu trúc #30.
- **C — Tiến Minh:** danh sách view + wireframe chat/group #25/#26; phần ERD messages/history #20; khung báo cáo và screenshot catalog #27; commit/ảnh và log AI cá nhân #28/#29; chuẩn bị script đóng gói ZIP thử #30.

**Cần xong trước buổi họp:** #19 scope + screen matrix bản chốt; #20 ERD và DDL draft; #21–26 wireframe/prototype và danh sách file còn thiếu; #27 khung báo cáo cùng nội dung từng người ở trạng thái draft; #28 có commit cá nhân; #29 log AI cập nhật hoặc ghi nhận đang chờ xác nhận phạm vi; #30 checklist và ZIP thử giải nén được. Đây là checkpoint nội bộ, chưa phải hạn nộp cuối.

## 5. Việc cần chốt trong cuộc họp

1. **Hạn nội bộ:** V1 phải hoàn tất giao diện/schema, review và ZIP trước 23:00 ngày 22/11/2026; V2 trước 23:00 ngày 12/12/2026. Chốt các mốc nội bộ sớm hơn hạn chính thức.
2. **Người nhận:** ai nhận A/B/C; ai tích hợp DDL, ghép báo cáo, tạo ZIP và kiểm tra ZIP; reviewer chéo từng cụm.
3. **Danh mục #19:** view/dialog bắt buộc, tên file và ảnh cần chụp; đối chiếu trang 2–3 của đề.
4. **Giao diện dữ liệu:** tên trường/trạng thái từ ERD, quy ước CSS/resource, điểm tích hợp giữa các cụm.
5. **Báo cáo:** định dạng/vị trí trong ZIP, nội dung từng người, cách đối chiếu đóng góp với commit.
6. **AI:** hỏi giảng viên hai PDF AI đính kèm có áp dụng cho môn này không (PDF ghi môn Tư duy tính toán); mỗi người vẫn lưu minh chứng thật nếu có dùng AI.

## 5. Trình tự và cửa kiểm tra

| Bước | Điều kiện xong |
|---|---|
| **Chốt** | Ma trận màn hình #19, ranh giới file, phần schema A/B/C, người nhận và hạn |
| **Làm song song** | Giao diện #21–26; ERD/DDL #20; chụp ảnh và ghi mô tả ngay khi mỗi view xong |
| **Review chéo** | Mở được từng view; script chạy trên DB sạch; báo cáo khớp code/schema; mỗi người có commit thật |
| **Đóng gói** | ZIP đủ `src/`, `script/`, `git/`, báo cáo; giải nén kiểm tra độc lập; cả ba xác nhận bản cuối |

## 6. Ghi nhanh trong cuộc họp

**Ngày họp:** … · **Người dự:** … · **Hạn V1:** 23:00, 22/11/2026 · **Hạn V2:** 23:00, 12/12/2026    
**A:** … · **B:** … · **C:** … · **Tích hợp DDL:** … · **Ghép báo cáo:** …  
**Tạo ZIP:** … · **Kiểm tra ZIP:** … · **Reviewer chéo:** …  
**Cần hỏi giảng viên:** … · **Quyết định/việc sau họp:** …





