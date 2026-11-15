> Cập nhật 14/11/2026: phần dưới là ghi chép lịch sử 05–09/11, không dùng các trạng thái chờ/Todo cũ làm hiện trạng. Xem [ma trận cập nhật](screen-matrix.md), [cửa hoàn thành V1](v1-finalization-status.md) và [chuẩn bị tích hợp DB](db-integration-readiness.md). #21–26 đã Done; Minh approve #60 ở 7e1f94b sau native DPI; #59/#60/#56/#61 đã merge dev 41fe4dd theo đồng ý chủ repo ngày 14/11; #62 còn review. Ownership/ma trận chung vẫn cần xác nhận, không tự đóng #19.

# Theo dõi chốt phạm vi V1 — #19

Cập nhật 07/11/2026. Tài liệu làm việc trên nhánh `feature/anh-v1-checkpoint`, trong [PR #37](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/37) vào `dev`.

## Subtask và thứ tự thực hiện

| Task | Người phụ trách | Đầu ra |
|---|---|---|
| [#42](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/42) | Anh | Xác nhận inventory A01–A13 và đối chiếu chéo code/ảnh |
| [#43](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/43) | Khoa | Xác nhận B01–B10, đường dẫn source/ảnh/preview trong PR #38/#39 |
| [#44](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/44) | Minh | Xác nhận C01–C08 và điểm nối User; giữ nghiệm thu V1 #25/#26 |
| [#45](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/45) | Cả ba, Anh điều phối | Chốt owner khung Admin/User, người tích hợp DDL và vai trò đầu ra chung |
| [#46](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/46) | Anh | Tổng hợp ma trận cuối sau các task trên, lấy xác nhận cả ba |

#42–#44 có thể làm song song; #45 phối hợp cùng lúc; #46 hoàn tất sau khi có các xác nhận. Checkpoint nội bộ 08/11/2026, không thay hạn nộp V1 22/11/2026 lúc 23:00.

## Phần Anh đã có và còn cần làm

- Đã lập inventory đối chiếu đề và phân owner trong `screen-matrix.md`; có đề xuất điểm nối/ownership trong `coordination-checklist.md`.
- Đã push gallery A01–A13 gồm 14 trang, form FXML và 22 ảnh vào PR #37. Code giao diện tại commit `4194f07`, CI xanh; Anh đã mở preview trên máy. Task UI #21/#23 đang In Review.
- Chưa có xác nhận đủ nội dung từng mục từ Anh hoặc kết quả đối chiếu chéo của thành viên khác cho #42.
- Chưa có xác nhận cuối của Khoa/Minh về ma trận và các quyết định ownership; chưa chốt người tích hợp DDL. #19 chưa đủ điều kiện Done.

Các bảng trạng thái ngày 05/11 trong hai tài liệu cũ là mốc kiểm kê lịch sử. Phần A hiện đã lên PR #37; phần B đã có PR #38/#39 để kiểm kê; V2 đã được assign. Khi thực hiện #43/#46 phải thay các mô tả cũ bằng file/ảnh/PR thực tế đã đối chiếu. Không lấy trạng thái cũ làm hiện trạng dashboard.

## Cách cùng làm việc

Mỗi owner ghi xác nhận và đường dẫn bằng chứng trong subtask của mình. Nếu sửa tài liệu, tạo nhánh riêng từ nhánh checkpoint hoặc đề xuất thay đổi vào PR #37, tránh cùng ghi đè một file. Anh tổng hợp kết quả vào ma trận và ghi ngày/nguồn xác nhận. Chỉ đóng #19 khi đủ yêu cầu issue gốc; code nghiệp vụ V2 tiếp tục theo task V2 sau khi chốt bản V1 riêng.
