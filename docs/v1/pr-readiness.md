# Checkpoint V1 phần A — tổng hợp để review

Ngày 05/11/2026. Nhánh `feature/anh-v1-checkpoint`, nền `dev` tại `6724f6d`.

## Đã làm

- Ma trận màn hình và checklist ownership/điểm nối cho #19.
- Dictionary, ERD và DDL nháp riêng miền users/logins/friendships/user_blocks cho #20. Không thay DDL chung.
- Gallery JavaFX A01–A13 (14 trang) cho #21/#23; trạng thái mẫu, điều hướng, cửa sổ desktop có cuộn.
- Form tài khoản FXML dùng lại, controller riêng; khôi phục đủ địa chỉ/ngày sinh/giới tính trong form đăng ký và quản lý user sau lần refactor.
- Cấu hình Maven JavaFX và script Windows dùng JDK 21/JavaFX 21.0.2; hướng dẫn chạy.
- 22 ảnh JavaFX snapshot cập nhật theo source; nhật ký hỗ trợ AI và giới hạn kiểm chứng.

## Kiểm chứng

- Fetch xác nhận dev vẫn ở `6724f6d`; bản ghép không sửa code chat của Minh.
- Maven offline clean verify: BUILD SUCCESS, không có JUnit test nghiệp vụ.
- SDK compile 16 source; runtime check PASS 574 assertion, 56 tổ hợp trang/trạng thái, 11 route, phản hồi Hủy/reset và snapshot kích thước nhỏ.
- SQL miền A đã chạy trên cluster PostgreSQL 17.7 riêng; chưa kiểm chứng phiên bản đích PostgreSQL 16.

## Có thể mở PR chưa?

Có thể mở PR review vào `dev`, dùng `Refs #19, #20, #21, #23` thay vì đóng các issue. Đây là đầu ra checkpoint; chưa phải nghiệm thu hoặc bản đóng gói V1 cuối.

Trước khi nghiệm thu: Anh kiểm tra Tab/focus/cuộn và nội dung form; nhóm chốt ownership/contract/DDL; kiểm tra PostgreSQL 16; bổ sung ảnh hội thoại/Git thật và phần tự đánh giá AI; một thành viên khác review và Approve theo CONTRIBUTING.md.

Không đưa vào payload: worktree/clone lồng, script thao tác dashboard, kế hoạch nháp cũ, bộ ảnh compact trùng, SDK/native/cache và kết quả build. Các bản local được giữ tại workspace gốc.


Cập nhật bố cục 07/11: xem [anh-layout-review.md](anh-layout-review.md). Đã kiểm tra lưới và cặp trường ở ba mức rộng; 22 ảnh đã cập nhật.
