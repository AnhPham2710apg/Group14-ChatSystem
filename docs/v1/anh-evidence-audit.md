# Rà hồ sơ phần Anh theo cách tổ chức của Minh

Ngày 17/11/2026. Phạm vi: source/UI phần A, DB A, báo cáo, ảnh, nhật ký/evidence, hồ sơ Git và bàn giao. Đối chiếu cấu trúc log Minh trên dev (#001–#011; #012 trong PR #76) và AI_RULES/CONTRIBUTING; không khẳng định transcript riêng của Minh đã được kiểm chứng.

| Phần | Kết quả đối chiếu và xử lý | Trạng thái |
|---|---|---|
| Source phần A | AdminUsersView/form/gallery cùng preview/anh; ứng dụng và gallery dùng chung, shell chỉ ghép/điều hướng. Đường dẫn đã sửa trong ma trận/báo cáo; không tạo FXML không tồn tại | Hoàn thiện trong #78, chờ review |
| UI/ảnh | 14 trang cho 13 ID, 22 ảnh gallery xuất lại; ảnh application/shared giữ nguồn riêng. Gallery79 và các check tích hợp đã đạt | Kiểm chứng tự động đạt; không giả native acceptance |
| DB | Thiết kế cuối dùng #68/#71, không dùng #53 nháp như bản cuối; không thay SQL | Đã chốt nghiệp vụ và kiểm chứng DB16 |
| Báo cáo phần Anh | Nội dung từng mục/A01–A13 và AI 7 mục có sẵn; DOCX đã điền. PDF người dùng gửi vẫn có mục lục cũ, email khác xác nhận, ô Khoa trống, chú thích C08 tách trang | Nội dung A có; ghép/xuất nhóm còn thao tác cuối |
| Nhật ký | Bảng và chi tiết #001–#011 theo một cấu trúc, ngày/công cụ/prompt/AI/phần Anh/test/evidence/bài học. Đánh dấu đây là nhóm phiên hồi cứu, không giả phiên CLI hay full transcript | Đã tổ chức lại |
| Đính chính lịch sử | Ghi công cụ đúng ở đầu; giữ nguyên bản log cũ trong details, không xóa prompt hoặc bằng chứng. README giữ lịch sử riêng, mục 4.2+ không đổi | Đã sửa |
| Evidence | Chỉ mục liệt kê mọi file; thêm prompt 17/11 và kết quả hiện hành; giữ V1-result lịch sử. Không gán timestamp vào prompt cũ | Đã bổ sung trong phạm vi có nguồn |
| Hướng dẫn học | LEARNING-GUIDE tương ứng phần A: JavaFX, selection, DB, build, review; không xác nhận sinh viên đã học xong | Đã thêm |
| Git | anh-commits-dev.txt lấy từ Git thật. README hướng dẫn chụp đủ lịch sử hai tên tác giả Anh Pham/AnhPham. Chưa có ảnh Git Anh/Khoa trên dev | Thiếu ảnh thật, không bù bằng ảnh dựng |
| ZIP cuối | package-v1.ps1 đã có kiểm đủ ảnh ba thành viên/report; chưa có bản báo cáo nhóm cuối và đủ ảnh để chạy nộp thật | Chưa thể chốt gói nộp |

## Dữ kiện không thể tạo thay
- Giờ/phút/model/transcript gốc không được lưu: ghi thiếu, không bịa để đạt mức chi tiết của Minh.
- Xác nhận cá nhân đọc hiểu và test tay phiên bản mới: chỉ Anh/reviewer xác nhận theo thao tác thật.
- Ảnh commit thật và Google Docs/PDF cuối: cần đưa đúng file thực tế vào gói nộp.

## Việc cụ thể Anh còn làm
1. Tự chụp lịch sử Git thể hiện mã commit/tác giả/phần việc và lưu theo git-commits/anh/README.md.
2. Sửa mục lục PDF/Google Docs, email nếu không chủ động đổi (email Anh đã cung cấp pnanh2437@clc.fitus.edu.vn), bổ sung thông tin Khoa và giữ ảnh/chú thích C08 cùng trang.
3. Đọc lại phần việc, khai báo và tự ôn; phản hồi nếu có câu nào không đúng trải nghiệm. Review #78 trước merge, sau đó tạo ZIP từ source/report/evidence cuối.

Những bước này khác việc thiếu quyết định DB/UI: quyết định nghiệp vụ đã có, không yêu cầu nhóm chốt lại.
