# Kế hoạch tiếp tục phần Anh — 11/11/2026

## Kết quả review và thứ tự thực hiện

1. #54: review hồ sơ AI; Approve với lưu ý title/body chưa khớp diff, không xác nhận trải nghiệm cá nhân thay Minh.
2. #57: review Java/FXML/CSS, build Java 21 và harness visibility/Unicode/Hủy/Dùng đạt; Approve prototype V1. Sau merge cập nhật C04 và ảnh c17/c18.
3. #55: review contract/DDL miền C; chạy DDL/check PASS trên PostgreSQL 17.7 thử riêng, rollback và tắt server. Approve bản nháp; chưa kiểm chứng lại PostgreSQL 16/concurrency/schema tích hợp.
4. #56: Request changes vì thiếu đường build/chạy và docs trong ZIP. Bản sửa ở PR #58 vào nhánh feature/v1-packaging; Minh review trước, sau đó re-review #56. Fixture thử ở temp chỉ kiểm tra đóng gói, không phải báo cáo hoặc ảnh Git thật.
5. Merge các PR đạt review theo quyết định của nhóm; fetch dev và giải quyết xung đột tài liệu nếu phát sinh. Không đóng issue chung chỉ vì merge bản nháp.

## Quyết định liên miền cần #50 xác nhận

| Chủ đề | Phương án kỹ thuật của Anh | Nguồn/điều kiện |
|---|---|---|
| ID user | INTEGER, ID bất biến | #53/#55 tương thích kiểu; chưa đổi model chung |
| Xóa user | deleted_at; giữ quan hệ/lịch sử, RESTRICT chặn purge ngầm | A3 trong domain-a-review.md; giữ LOGIN SET NULL phòng vệ purge tường minh |
| Hội thoại | conversations cho DIRECT/GROUP, cặp DIRECT chuẩn hóa | Minh đề xuất, Khoa đồng ý hướng trong comment #55 ngày 09/11; cần xác nhận nhóm |
| Membership | group_members là quyền hiện tại; participants là state chat | Khoa phản hồi đồng ý; writer phải cùng transaction, chốt thứ tự lock B/C |
| Vào lại | from mới, không lộ đoạn vắng mặt | Minh chọn, Khoa đồng ý; cần xác nhận phạm vi lịch sử khi rời và khi vào lại |
| Thống kê | không giảm theo clear/hidden; giữ sau xóa mềm | Khoa đề xuất; B/C cần xác định chính sách nhóm bị xóa và retention |
| Điểm nối tài khoản | login → chat theo session user ID; avatar tài khoản → profile → quay lại | Đã phản hồi kỹ thuật #55; chưa coi callback/API hiện có là đã tích hợp |

Nguồn phản hồi Khoa: https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/55#issuecomment-6735777738 . Bảng này là đề xuất/đối chiếu, không phải biên bản cả ba đã thông qua. Anh cần xác nhận A1–A8; Khoa/Minh phản hồi chính thức #53. Không tự đánh Done #47/#50.

## Chuẩn bị #51 sau quyết định chung

- Giữ một users thật, bỏ stub A/B/C khi tích hợp; user/group INTEGER, conversation/message BIGINT theo contract đã duyệt.
- Kiểm kê dữ liệu cũ: case-insensitive username/email trùng; cặp friendship đảo/trùng; action_user_id ngoài cặp; BLOCKED có hướng; tin có cả/hỏng receiver/group. Báo trường hợp mơ hồ thay vì đoán hoặc xóa.
- Tách script tạo schema sạch khỏi reset/migration. Seed dùng BCrypt hợp lệ; không giữ khóa mã hóa mẫu rõ. Không chạy DDL thử lên DB dự án.
- Thống nhất FK/delete, OWNER và khóa giao dịch. Chỉ viết script tích hợp sau #50; không lấy schema thử đã PASS làm nghiệm thu tích hợp.
- #52 kiểm chứng SERVER PostgreSQL 16 sạch + transaction cạnh tranh, ERD/dictionary/report khớp commit cuối.

## Phần Anh có thể tiếp tục độc lập

- #42/#46: xác nhận inventory A, tổng hợp phản hồi B/C đúng nguồn; chưa thay lời xác nhận cá nhân.
- #27: viết mô tả kỹ thuật phần A theo source/ảnh; tỷ lệ đóng góp và tự đánh giá phải được thành viên xác nhận.
- #28/#29: cung cấp ảnh commit/chat thật và nội dung cá nhân còn thiếu; không dùng fixture hoặc ảnh dựng.
- UI consistency: kế hoạch local docs/ui-consistency-plan tại commit 1447365; triển khai nhánh riêng sau baseline, không trộn vào PR DB.

Các PR đang chờ merge không tự xuất hiện trong dev local. Bản ghép kiểm tra ở review-minh-v1 là môi trường thử, không phải nhánh phát hành. V1 cần tag/ZIP riêng trước tích hợp nghiệp vụ V2.
