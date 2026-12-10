# Phiên tích hợp G03 ngày 04/12/2026

Khoa yêu cầu làm theo kế hoạch của Minh. Kế hoạch G05 đặt mốc bắt đầu sau khi G03 trong #165 được tích hợp. [Đặc tả G05 #175](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/175)

- Codex xác minh head `4c2d6c8` của #165 và ba kiểm tra GitHub đã đạt. Đã gửi yêu cầu review cho Anh và Minh và ghi lại thứ tự G03 rồi G05 trên PR. Draft vẫn dùng nền tích hợp để giữ phạm vi review M2. [Ghi chú #165](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/165#issuecomment-7413241773)
- Codex kiểm đúng head `2583c73` của #142 trên JDK 21 và PostgreSQL 16. Bộ JDBC, đăng ký, xác thực đạt lần lượt 23, 97 và 100 ca, gồm kiểm lại tên đăng nhập trong giao dịch. Đã duyệt lại. [Review #142](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/142#pullrequestreview-6190045114)
- Codex kiểm đúng head `0af0cc1` của #147. Lifecycle 13, mạng tài khoản 171, JavaFX 25 và các ca hồi quy xác thực đều đạt. Đã duyệt lại bản sửa đăng nhập sau timeout. Bản ghép thử với `4c2d6c8` không xung đột và Maven verify thành công ở local. [Review #147](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/147#pullrequestreview-6190067516)
- Codex kiểm đúng head `a97825a` của #169. Maven verify và `ArchitectureCheck --self-test` đạt, gồm ba ca DTO phụ thuộc implementation bị từ chối và ca DTO thuần Java được chấp nhận. Đã duyệt lại. [Review #169](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/169#pullrequestreview-6190078172)

Các phép kiểm do Codex thực hiện. Nhóm vẫn cần review #165, chủ repo chốt lượt merge PR nền và kiểm CI khi chuyển M2 sang `dev`.
