# Đối chiếu báo cáo trước review PR78

Nguồn đối chiếu: Báo cáo V1 - Nhóm 14 (1).pdf (61 trang), code PR78, dev 8228b13 và hai ảnh Git Anh gửi. Không coi tài liệu PDF là đã được sửa chỉ vì source này cập nhật.

## Kết luận phạm vi
Nội dung chuyên môn phần Anh (A01–A13, thiết kế DB A, quy trình V1, source mới và hồ sơ AI/Git) đủ để các thành viên review chốt ở PR78. Nếu PR được approve/merge và không phát hiện lỗi mới, không cần thiết kế lại DB hoặc bổ sung backend V2 cho báo cáo V1. Merge không tự cập nhật Google Docs/PDF hoặc hoàn thành ZIP.

## Những mục đã khớp
- A01–A13 mô tả đúng mức minh họa, không tuyên bố auth/DB/email thật.
- AdminUsersView trong preview/anh, form chung và shell User khớp đường dẫn bản PR; sau merge source dev sẽ khớp báo cáo.
- DB miền A và 12 bảng thống nhất schema/seed #68/#71; tỷ lệ Minh34/Anh33/Khoa33 giữ nguyên.
- AI có bảng/chi tiết 11 nhóm phiên hồi cứu, chỉ mục, prompt/kết quả và đính chính; không giả full transcript.
- Ảnh Git Anh đủ 53 commit ở dev lúc chụp, chưa gồm commit PR78; đây là mốc ghi rõ, không phải thiếu ảnh đã tuyên bố bao phủ toàn bộ source sau merge.

## Sửa cụ thể trong Google Docs/PDF cuối
| Vị trí PDF | Cần sửa |
|---|---|
| Mục lục trang PDF2–3 | Cập nhật lại mục lục tự động: A01 đang ghi11 nhưng thực tế trang đánh số19 |
| Bảng thông tin trang PDF4 | Email Anh hiện 24127014@student.hcmus.edu.vn khác email Anh đã cung cấp pnanh2437@clc.fitus.edu.vn; dùng email đã xác nhận trừ khi Anh chủ động đổi. Email/GitHub Khoa còn trống |
| Nguồn miền A trang PDF13 | Dẫn nguồn cuối database-v1.md, decisions-2026-11-15.md và script/01_create_database_postgres.sql; data-contract-a.md là bản nháp lịch sử |
| Task #28 | Bổ sung Anh đã cung cấp hai ảnh, 53 commit trên dev8228b13; cập nhật từ report/anh-report-content.md |
| Task #29, phụ lục AI mục7 | Ghi hồ sơ tại PR78 thay thế PR75; có thể thêm nhật ký tổ chức nhóm phiên #001–#011. Không gọi là 11 phiên CLI có timestamp đầy đủ |
| Trang PDF61 | Giữ chú thích Hình C08 cùng trang ảnh; tránh trang gần trắng chỉ có caption |

Thời gian AI “tháng 10–11/2026, một số lượt thiếu giờ/phút” trong PDF không sai dữ kiện; bản nguồn repo ghi chi tiết hơn, không bắt buộc đổi chỉ để đồng dạng câu chữ. Không thêm lại câu hướng dẫn soạn thảo vào nội dung báo cáo.

## Phạm vi reviewer cần xác nhận
Minh/Khoa review head hiện tại của PR78: source/gallery chạy và điều hướng đúng; bố cục A theo phong cách chung; mô tả/source/ảnh không nhầm gallery với app; DB A đúng hợp đồng nhóm; log lịch sử còn nguyên và khai báo mới đúng giới hạn; ảnh Git và nội dung phần việc có nguồn. Cần thử tay các thao tác gallery mới, không ký thay trải nghiệm cá nhân Anh.

## Những việc không thể kết luận bằng merge PR78
Bổ sung thông tin và ảnh Git của Khoa theo hồ sơ thật; xuất PDF sau sửa các điểm trên; package/giải nén bản nộp cuối. Không tự ghi báo cáo/ZIP nộp đã hoàn tất chỉ từ CI hoặc approval PR.
