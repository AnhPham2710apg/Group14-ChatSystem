# Phân chia nguồn và bàn giao chat — 07/12/2026

Người dùng yêu cầu ưu tiên cách làm an toàn và sạch. Trong lượt này giữ các PR gốc để bảo toàn review/provenance; chưa tự đóng/merge/retarget, đổi assignee hoặc gửi phản hồi tới Minh. Bảng dưới là phương án cụ thể để review, không phải xác nhận Minh/Khoa đã nhận phần việc mới.

| Phần | Nguồn đã xác minh | Bản tích hợp / phần thực hiện mới |
|---|---|---|
| Server C01/C02/C04–C06 | PR149/153/157/158/159 của Minh; source pin C06 34ebec7, C02 ebdac421 | #180 lấy chọn lọc7 file; trợ lý theo yêu cầu Anh ghép factory/version proof và UI, không nhận server gốc là do Anh viết |
| UI C07 | #180 tại3b72cc7 | Trợ lý thực hiện trong chat của Anh; không gán thành thao tác tay hoặc phần Minh tự triển khai |
| Retry/failure | #181 tại5a15c5a | Kiểm lỗi TLS có kiểm soát; C03/C08 còn cần review, kiểm tay/full RC; không chuyển owner hoặc đánh Done |
| Group/member/activity/spam | M2 Khoa #165 tại4c2d6c8 | #182 tạib990828 ghép chọn lọc, giữ version revoke, một workspace và adapter; không nhận code gốc là phần Anh viết |
| GROUP SEND/rejoin mới | Nhánh group-send từb990828 | Trợ lý thực hiện theo yêu cầu Anh; giao thức/lock order dựa contract nhóm và nhận xét Minh. Không ghi Minh đã chạy các bộ kiểm mới |

## Cách làm đề xuất

1. Tiếp tục trên nhánh tích hợp có SHA rõ; không đồng thời rebase/viết lại chuỗi gốc trên nhánh của Minh khi đã có bản ghép. Minh có thể review chat và tiếp tục phần còn thiếu trên base thống nhất sau khi nhóm xác nhận; không coi câu này là assignment đã gửi.
2. Review độc lập đúng head và mapping file/chức năng. Giữ nguyên comment Changes requested ở #149 tới khi reviewer tự kết luận; không tự dismiss vì bản tích hợp đã sửa.
3. Sau review, lập bảng từng PR gốc → commit/file đã đưa vào bản đích, phần nào bỏ, test nào còn dùng. Nếu bản đích bao phủ đủ, đề xuất đóng PR gốc dưới trạng thái superseded kèm link/provenance; nếu chưa đủ, giữ để xử lý phần thiếu. Không merge cả chuỗi gốc và bản tích hợp chọn lọc mà chưa đối chiếu lại diff.
4. Chỉ cập nhật assignee/board sau khi chủ repo chốt phân công, reviewer/owner biết phạm vi. Nhật ký AI ghi ai yêu cầu, phần trợ lý làm, nguồn của từng thành viên và kiểm tự động, không thay tự đánh giá.

## Dự thảo trả lời Minh (chưa gửi)

Đề xuất dùng nền tích hợp đã giữ source C01–C06 của Minh, UI/tích hợp do trợ lý thực hiện theo yêu cầu Anh và ghi riêng nguồn. Giữ PR gốc trong lúc re-review; chưa yêu cầu Minh rebase cả chuỗi song song để tránh trùng. C03/C08 còn phần kiểm tay/full RC và review; nhóm chốt base/phạm vi trước khi Minh tiếp tục. Khi nhánh đích được duyệt, đối chiếu provenance từng PR rồi mới đề xuất supersede chuỗi gốc. Không tự tính phần UI/tích hợp thành đóng góp triển khai của Minh.

Quy tắc rejoin đã được người dùng chọn riêng: giữ mọi tin từng có quyền thấy, ẩn tin trong khoảng vắng mặt. Đây là quyết định có thật trong hội thoại07/12, không gán là quyết định đã được cả nhóm duyệt.
