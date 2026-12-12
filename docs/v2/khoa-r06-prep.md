# Chuẩn bị R06 — Git, AI, tự đánh giá và video demo

Mốc M4 ngày 10/12 cho phần Khoa gồm nhật ký AI V2 và tự đánh giá cá nhân. Hồ sơ nhóm còn ảnh commit, báo cáo theo mẫu môn và video YouTube. Mốc repo hướng tới ngày 12/12. Mỗi thành viên cung cấp minh chứng Git, nhật ký AI và bản tự đánh giá của mình theo mẫu môn. Khoa kiểm đủ ba bộ và phối hợp quay video cùng nhóm. Chốt video trên bản chạy R04, đối chiếu ca nghiệm thu R02.

| Đầu vào của Khoa | Nguồn hiện có |
|---|---|
| PostgreSQL 16, quyền nhóm và thiết kế khóa | PR #152 `7017da3`, #151 `f2b3016` và #156 `0174689`. |
| Luồng Admin, tạo nhóm và chức năng mốc 05/12 | PR #154 `8b658a1`, #155 `6192643` và #165 `4c2d6c8`. |
| Cài mới, nâng cấp, backup và restore | PR #168 `7fcda17` và hướng dẫn `docs/v2/release-database.md`. |
| Mã hóa, kiểm thử đồng thời và lịch sử | PR #173 `472a9bc`, nhật ký các phiên M3 và `docs/v2/m3-encrypted-chat.md`. |
| Bàn giao sau họp 07/12 | Kho khóa [#211](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/211) `9f276b8`, vòng đời khóa/DB [#213](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/213) `1f654e1`, giao diện chờ khóa [#214](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/214) `bca5f55` và bộ kiểm [`db44eea`](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/db44eea/docs/v2/khoa-e2ee-acceptance-2026-12-08.md). |
| Nối API và kiểm tối 08/12 | Giao diện [#223](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/223) `e2e69a4`, ảnh ở `a83dc89`, sửa bộ kiểm cửa sổ ở `65825ed`, [kết quả thử DB và TLS](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/6626598/docs/v2/khoa-e2ee-acceptance-2026-12-08.md) và [minh chứng phiên](../ai-evidence/member3_24127421/session-2026-12-08-khoa-code-sprint.md). |
| Review tích hợp ngày 09/12 | [Review #222 tại `b6a9bd5`](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6255228153). Nghiệm thu độc lập DB trên gói cuối còn theo [#203](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/203). |
| Nghiệm thu và review ngày 10/12 | Đã kiểm độc lập #203 trên ZIP chính thức, chạy lại ca ba UserApp và kiểm bản sửa 7ff0064. GitHub ghi nhận [Approve #222](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6278026433). |
| Nhật ký AI của Khoa | [Các phiên đã ghi](../ai-evidence/member3_24127421/README.md). |
| Tự đánh giá phần Khoa | [Bản nháp theo mẫu nhật ký AI của repo](../ai-evidence/member3_24127421/r06-self-assessment-draft.md). |

## Kiểm hồ sơ ba thành viên ngày 09/12

Trang 4–5 của đề môn yêu cầu ảnh commit từng thành viên trong thư mục `git`, bảng đóng góp tổng 100 trong báo cáo, liên kết YouTube và báo cáo tự đánh giá theo mẫu. Mỗi ảnh bên dưới lấy tám commit V2 tiêu biểu từ `git show`, có tác giả, ngày, nội dung và mã Git đầy đủ.

| Thành viên | Ảnh commit V2 | Nhật ký AI đã tìm được | Còn cần xác nhận |
|---|---|---|---|
| Nhựt Anh | [Ảnh commit](../ai-evidence/member3_24127421/r06-git/anh-v2.png) | [Nhật ký trên nhánh tích hợp](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/b6a9bd52c9e26c3bb784e41308f6305be520a511/docs/ai-logs/member1_24127014_anh-ai-log.md), [minh chứng #222](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222) | Anh đã xác nhận 34% ở #136. Đối chiếu bản tự đánh giá theo mẫu môn khi tổng hợp. |
| Tiến Minh | [Ảnh commit](../ai-evidence/member3_24127421/r06-git/minh-v2.png) | [Nhật ký Code Sprint #219](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/219) | Minh đã xác nhận 33% ở #136. Đối chiếu bản tự đánh giá theo mẫu môn khi tổng hợp. PR #219 còn hai mục cá nhân của phiên #27 để Minh điền. |
| Đăng Khoa | [Ảnh commit](../ai-evidence/member3_24127421/r06-git/khoa-v2.png) | [Nhật ký AI](../ai-logs/member3_24127421_khoa-ai-log.md) và [danh mục minh chứng](../ai-evidence/member3_24127421/README.md) | [Bản nháp tự đánh giá](../ai-evidence/member3_24127421/r06-self-assessment-draft.md) ghi mức kiến thức sơ bộ, kỹ năng đọc PR và kiểm chứng, cách ưu tiên công việc và sử dụng AI, cùng kế hoạch ôn sau V2. Khoa đã xác nhận 33% ở [#136](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/136#issuecomment-7583251438). |

## Trình tự quay phần Khoa

| Cảnh | Thao tác | Kết quả cần xuất hiện trên màn hình |
|---|---|---|
| Cơ sở dữ liệu | Mở bằng chứng cài mới, nâng cấp V1 và khôi phục từ bản đã nghiệm thu. Khởi động ứng dụng với cấu hình của cơ sở dữ liệu thử đã khôi phục. | Migration `001`–`007`, ứng dụng chạy được và dữ liệu mẫu còn đúng sau khôi phục. |
| Admin | Mở danh sách người dùng, tìm tài khoản mẫu, kiểm một mục thống kê hoạt động và một báo cáo spam. Nếu quay thao tác khóa tài khoản, dùng tài khoản thử và cho thấy trạng thái sau mở khóa. | Dữ liệu được tải từ máy chủ và thay đổi trạng thái hiện lại khi tải mới. |
| Quyền nhóm | Dùng hai ứng dụng User đóng gói. Tạo nhóm, thêm thành viên, gửi một tin rồi thử quyền thành viên trước và sau khi rời hoặc được thêm lại. | Quyền gửi được cập nhật và lịch sử hiển thị đúng khoảng được phép. |
| Mã hóa nhóm | Mở kho khóa của hai thiết bị thử. Cho thấy draft được giữ khi thiếu khóa, xác minh thiết bị qua kênh tin cậy, rồi gửi và đọc tin sau khi nhận khóa. | Hai người dùng xem được tin được phép. Sau khi đổi khóa hoặc vào lại nhóm, tin ở khoảng vắng mặt vẫn ẩn. |

Trình tự trên dành cho phần Khoa. Nhóm dùng ma trận R02 để ghép với các cảnh còn lại. Khi bản R04 được chốt, lưu mã commit bản quay và mốc thời gian các cảnh, kiểm quyền truy cập của liên kết YouTube và chuyển ảnh Git đã duyệt vào thư mục `git` của gói nộp. [R06 #137](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/137) · [R02 #133](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/133) · [R04 #135](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/135)

### Nguồn nội dung kỹ thuật cho báo cáo nhóm

| Phần Khoa phụ trách | Nội dung đối chiếu khi chốt báo cáo |
|---|---|
| Admin và quyền nhóm | Admin làm việc trên dữ liệu PostgreSQL. Thay đổi thành viên và khoảng được đọc lịch sử được ghi trong cùng giao dịch. [Admin #154](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/154) · [Quyền nhóm #165](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/165) |
| Mã hóa trên ứng dụng User | Thiết bị được xác minh bằng dấu vân tay qua kênh tin cậy. Ứng dụng giữ bản nháp khi thiếu khóa, mã hóa nội dung phía người gửi và dùng khóa đúng phiên bản để đọc lại lịch sử được phép. [Kho khóa #211](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/211) · [Giao diện #223](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/223) |
| Cài đặt và phục hồi DB | Bộ kiểm bao phủ cài mới, nâng cấp V1, chạy lại migration, sao lưu và phục hồi. Đã nghiệm thu độc lập #203 trên ZIP chính thức. Kết quả ZIP thử là nguồn tham chiếu riêng. [Script #168](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/168) · [Kết quả nhánh thử](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/6626598/docs/v2/khoa-e2ee-acceptance-2026-12-08.md) · [#203](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/203) |
