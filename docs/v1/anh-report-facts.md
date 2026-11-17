# Dữ kiện báo cáo phần Anh — nguồn hiện hành

Nội dung hoàn chỉnh để dán: [report/anh-report-content.md](report/anh-report-content.md). Quyết định và việc giao nộp còn thiếu: [anh-v1-handoff.md](anh-v1-handoff.md). Các trạng thái chờ bên dưới là lịch sử đã được thay thế bởi tài liệu bàn giao.

<details><summary>Dữ kiện lịch sử trước bản bàn giao</summary>

# Dữ kiện phần Anh để viết báo cáo V1 — #27

14/11/2026. Đối chiếu dev `41fe4dd`, UI chung #60 `7e1f94b`; tài liệu #62 chưa merge. Đây là ghi chú dữ kiện để Anh tự viết và xác nhận phần đóng góp theo #27, không phải lời tự đánh giá hoặc tỷ lệ đóng góp đã được xác nhận. Các màn hình là prototype; chưa có xác thực/DB/socket/email thật. Chưa đọc hoặc sửa Google Docs riêng của nhóm; thông tin Minh đã điền chỉ được ghi nhận từ comment #27.

## Thông tin đã có trong repo

| Thành viên | MSSV | Cụm V1 |
|---|---|---|
| Phạm Nhựt Anh | 24127014 | A — Tài khoản và quản lý người dùng |
| Bùi Nguyễn Đăng Khoa | 24127421 | B — Nhóm, spam, thống kê và quan hệ |
| Nguyễn Tiến Minh | 24127079 | C — Chat và nhóm; phối hợp tích hợp |

Email, tỷ lệ đóng góp và xác nhận cá nhân cần từng người cung cấp/đối chiếu. Vai trò tích hợp cuối theo #45, không mặc định đã chốt từ bảng này.

## Đối chiếu công việc và bằng chứng

| Công việc của Anh | Nguồn theo dõi | Trạng thái có thể khẳng định |
|---|---|---|
| Ma trận màn hình và checklist phối hợp | #19; docs/v1/screen-matrix.md, coordination-checklist.md; PR #37 | Có inventory/đề xuất phân công; còn cần xác nhận chủ màn hình và điểm nối |
| Gallery Admin/tài khoản A01–A13 | #21/#23; PR #37, commit 2de1291, 9143b16, 4194f07 | 14 trang do thêm/sửa tách route; có form FXML, lưới thích ứng và 22 ảnh; #37 đã merge dev |
| Thiết kế miền A | #47; PR #53, commit 90aaeea và các commit đồng bộ | Contract/ERD/DDL thử độc lập, kiểm tra PostgreSQL 17.7; chưa phải schema tích hợp hoặc PostgreSQL 16 đã nghiệm thu |
| Review chéo V1 | Review các PR #38–#41, #54–#57 | Review/merge prototype và tài liệu theo phạm vi; có yêu cầu sửa #38/#56 và kiểm chứng ghi trong review |
| Bổ sung gói nộp tái hiện được | PR #58, commit 36882e0 và 31f6796; #56 f100206 | #58 đã được Minh review/merge vào #56; #56 đã merge dev ngày 14/11. Có build/run/docs/lib, ảnh commit một chỗ và ZIP entry chuẩn; fixture TEST ONLY không là gói nộp thật |
| Đồng bộ inventory sau merge Minh | PR #59 b662e1b | C04 dùng ảnh c17/c18; đã được Minh approve và merge dev ngày 14/11 |
| Đồng bộ UI ba miền | PR #60 7e1f94b | Shared theme/dialog/shell Admin A/B, User chat/social/profile; sửa ba lỗi review, Minh approve sau native DPI125/150; đã merge dev |
| Scope/evidence và chuẩn bị DB | PR #62 625c053 | Ma trận 31 ID, kế hoạch D1–D6/#51/#52, evidence văn bản Anh; chờ Minh/Khoa review, chưa phải scope/DDL cuối |
| Review sửa chat của Minh | PR #63 3ca4b86 → bd4f223 | Review đầu phát hiện Shift+Tab và focus, đã request changes. Re-review 15/11 tại bd4f223: Maven JDK21, 574 assertion gallery, 38 shell, 18 ComposerInputCheck và AdminStatsReviewCheck đạt; đã approve bản sửa, chưa merge. Không nhận code chat của Minh là đóng góp code Anh |

Nguồn code A hiện tại: `src/main/java/com/group14/preview/anh/AnhPreviewController.java`, `AccountFormController.java`, `PreviewLayout.java`, `PreviewPage.java`; view `src/main/resources/com/group14/preview/anh/preview.fxml`, `account-form.fxml`, `preview.css`. Không ghi các tên AD/US đề xuất cũ thành file đã tồn tại.

## Dữ kiện mô tả màn hình A

Ảnh ở `docs/v1/screenshots/anh/`; các link dưới có thể dùng để tra khi tự viết chú thích. Đối chiếu trực tiếp ảnh cuối trước đưa vào PDF/DOCX.

| ID | Nội dung thể hiện trong prototype | Ảnh |
|---|---|---|
| A01 | Danh sách người dùng, khu vực lọc/sắp xếp và lối tới các thao tác quản lý; có trạng thái rỗng mẫu | [Danh sách](screenshots/anh/a01-users.png), [rỗng](screenshots/anh/a19-users-empty.png) |
| A02 | Thêm và sửa tài khoản; nhóm thông tin đăng nhập/cá nhân; mật khẩu-xác nhận cùng cụm, sửa có username chỉ đọc | [Thêm](screenshots/anh/a02-create-user.png), [sửa](screenshots/anh/a03-edit-user.png) |
| A03 | Trang xác nhận xóa user mục tiêu với cảnh báo và nút xác nhận/hủy; chưa xóa DB | [Xóa](screenshots/anh/a04-delete-user.png) |
| A04 | Khóa/mở tài khoản theo trạng thái minh họa; chưa thay trạng thái bền vững | [Khóa](screenshots/anh/a05-lock-user.png), [mở](screenshots/anh/a06-unlock-user.png) |
| A05 | Admin đặt mật khẩu mới và xác nhận, có trường che nội dung | [Mật khẩu Admin](screenshots/anh/a07-admin-password.png) |
| A06 | Lịch sử đăng nhập toàn bộ/theo user, bảng và bộ lọc dùng dữ liệu mẫu | [Toàn bộ](screenshots/anh/a08-login-history.png), [theo user](screenshots/anh/a09-user-logins.png) |
| A07 | Danh sách bạn của user đang xem và lối quay lại | [Bạn của user](screenshots/anh/a10-user-friends.png) |
| A08 | Thống kê bạn trực tiếp/bạn qua hai bước, điều kiện số lượng và sắp xếp; số liệu minh họa | [Thống kê](screenshots/anh/a11-friend-statistics.png) |
| A09 | Username/password, nút đăng nhập và lối đăng ký/reset; lỗi mẫu không xác nhận đã validate thật | [Đăng nhập](screenshots/anh/a12-login.png), [lỗi](screenshots/anh/a13-login-error.png) |
| A10 | Form đăng ký đủ nhóm tài khoản/cá nhân, có trạng thái lỗi và bản cửa sổ nhỏ | [Đăng ký](screenshots/anh/a14-register.png), [lỗi](screenshots/anh/a20-register-error.png), [nhỏ](screenshots/anh/a22-register-min-size.png) |
| A11 | Hồ sơ mẫu và các trường cho phép chỉnh sửa, lưu/hủy trong preview | [Hồ sơ](screenshots/anh/a15-profile.png) |
| A12 | Mật khẩu hiện tại, mật khẩu mới và xác nhận; thông báo lỗi mẫu | [Đổi mật khẩu](screenshots/anh/a16-change-password.png), [lỗi](screenshots/anh/a21-password-error.png) |
| A13 | Username/email yêu cầu reset và thông báo mật khẩu ngẫu nhiên qua email ở mức minh họa | [Yêu cầu](screenshots/anh/a17-reset-request.png), [kết quả](screenshots/anh/a18-reset-result.png) |

## Điều kiện dùng trong báo cáo cuối

- Minh ban đầu đề xuất Anh 34%, Khoa 33%, Minh 33% trong [comment #27 ngày 14/11](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/27#issuecomment-6876686436). Sau đó Anh phản hồi trực tiếp trong hội thoại: “Tiến Minh 34 còn lại 33”. Phương án Anh chọn là **Nguyễn Tiến Minh 34%, Phạm Nhựt Anh 33%, Bùi Nguyễn Đăng Khoa 33%**, tổng 100%. Anh đã xác nhận ý kiến của mình; chờ Minh/Khoa đồng ý trước khi ghi là tỷ lệ được cả nhóm chốt. Không dùng thứ tự số 34/33/33 thiếu tên vì dễ nhầm người nhận 34%.
- Thông tin công khai có thể đối chiếu: Anh — MSSV 24127014, GitHub AnhPham2710apg, lớp 24KTPM2 theo README. Email, ngày nộp thực tế và các xác nhận cá nhân do Anh cung cấp; không suy email từ tên GitHub.
- Chỉ mục evidence văn bản Anh tại [README evidence](../ai-evidence/member1_24127014/README.md); kết quả review #63 tại [ghi nhận review](../ai-evidence/member1_24127014/pr63-review-result.md). Không bắt buộc thêm ảnh chat khi đã có văn bản theo xác nhận người dùng. Ảnh lịch sử commit #28 vẫn riêng.

- #27 cần thành viên tự viết và xác nhận phần đóng góp; dùng ghi chú này làm dữ kiện, kiểm tra câu chữ/nội dung với source và trải nghiệm thật.
- Giữ mô tả prototype khác với nghiệp vụ V2. Nhãn lỗi/thành công/email mẫu không phải bằng chứng server/DB/email đã chạy.
- Số assertion/layout trong tài liệu review là kiểm tra tự động ở commit cụ thể, không thay kiểm tra native bàn phím/DPI hay nghiệm thu từng thành viên.
- Cập nhật ảnh sau khi triển khai kế hoạch đồng bộ UI; không dùng bộ ảnh cũ nếu diện mạo source đã đổi.
- Báo cáo cuối phải có ERD toàn hệ thống khớp script tích hợp, tỷ lệ tổng 100% được cả ba xác nhận, ảnh Git thật và minh chứng AI thật theo #28/#29; các mục này hiện chưa đủ để đóng #27/#30.

## Cập nhật review ngày 15/11/2026

Minh approve phần C của #62 và xác nhận luồng User/chat ở #64; còn thử tay và review Admin/B. #65 làm rõ mốc đọc/giao, đã được Anh review approve; CHECK đã tồn tại, không phải DDL mới. #66 đã request changes vì hai dòng prompt cuối lặp/ngắt nội dung cần đối chiếu transcript. Các trạng thái trên không thay nghiệm thu V1 hoặc quyền merge của chủ repo. Bản Word phần Anh lưu local đã có 17 ảnh luồng #64 tại b0b6a68; sau thay đổi UI/merge cuối cần cập nhật lại ảnh theo đúng commit, không tự gọi bản hiện tại là báo cáo nhóm đã chốt.

</details>
