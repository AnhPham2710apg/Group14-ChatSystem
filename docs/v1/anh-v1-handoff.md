# Bàn giao phần Anh cho báo cáo V1

## Nội dung sử dụng
Dán từng mục từ [anh-report-content.md](report/anh-report-content.md) vào Google Docs. Giữ nguyên cột B/C. Phần A01–A13 đã có mô tả 2–4 câu và nguồn thực tế; miền A đã viết theo schema tích hợp, không dùng checklist đề xuất cũ làm quyết định hiện hành. Tỷ lệ nhóm giữ Minh 34%, Anh 33%, Khoa 33% theo xác nhận trước đó.

## Mốc kỹ thuật
Baseline ứng dụng dev 8228b13 (đã merge #71–#74). Gallery trong PR này dùng view ứng dụng trực tiếp; không thay schema/seed hoặc triển khai backend V2. Tên file dùng tiếng Anh, chữ thường và dấu gạch ngang theo các file anh-report-facts.md, application-flow.md; tài liệu để dán đặt cùng thư mục report. Ảnh A giữ tên a01…a22 đã được liên kết từ trước, không đổi tên gây đứt link. Gallery có menu tra cứu khác ứng dụng nhưng nguồn dựng màn hình được dùng chung.

## Kiểm chứng đã hoàn tất
- Compile 29 source; gallery 79, shared 32, composer 21, application flow 42, account 16, spam 7 và AdminStats PASS. Thay đổi cuối callback demo/kích thước chạy lại compile/gallery 79 và capture 22 ảnh. Xem anh-gallery-current.md.
- Không sửa SQL: giữ kết quả PostgreSQL16 từ #71 và CI dev đã xanh. Không cần nghiệm thu lại thiết kế DB khi không có lỗi cụ thể.
- DOCX người dùng gửi: 45 media, 37 khớp SHA256 ảnh tracked, 8 không khớp. CSV lưu ánh xạ tại report/anh-report-image-check.csv. Không có ảnh khớp screenshots/anh cũ; không suy từ đó rằng mọi ảnh còn lại đều sai hoặc mới. Ảnh trong báo cáo chỉ được xác nhận theo dữ liệu này, không tự chứng nhận toàn bộ định dạng PDF.
- Sửa toàn bộ request changes #75 trong bản hợp nhất này: mục 4.2 Minh lấy nguyên dev, không còn ký tự regex sót; log lịch sử giữ nguyên và bổ sung đính chính; #73/#74 đã merge. PR này thay thế #75 để review một bản thống nhất.

## Việc còn thiếu thật sự trước nộp ZIP
1. Ảnh lịch sử commit Anh và Khoa chưa có trên dev. Đã bổ sung anh-commits-dev.txt trích từ git log thật cho Anh; đây là văn bản đối chiếu, không giả là screenshot. Anh chụp terminal/GitHub chứa lịch sử tương ứng, lưu anh-commits-dev-1.png, -2.png… theo cách Minh. Không được đánh dấu #28 hoàn tất bằng file txt.
2. Google Docs vẫn cần người dùng dán phần Anh và xuất báo cáo cuối. Sau đó mới chạy package-v1.ps1 với báo cáo cùng đủ ảnh ba thành viên; bản báo cáo còn ô trống không thể được gọi là gói nộp cuối. Chạy lại kiểm tra giải nén trên ZIP thực tế ở bước này.
3. Review PR hợp nhất và thao tác native gallery mới chưa được thành viên xác nhận; kiểm tra tự động không thay chữ ký hoặc trải nghiệm thủ công. Chưa merge/main/tag hoặc đóng task phát hành thay nhóm.

Các mục trên là đầu việc giao nộp còn thiếu, không phải quyết định nghiệp vụ DB/UI đang chờ chốt. Các nguồn Anh cần dán đã hoàn chỉnh; không cần đợi backend V2.

## Rà hồ sơ theo Minh
Nhật ký đã tổ chức theo nhóm phiên #001–#011 với evidence/nguồn, giữ lịch sử và đính chính; xem [đối chiếu toàn bộ phần Anh](anh-evidence-audit.md). Các nhóm phiên không phải full transcript hay mã phiên CLI.
