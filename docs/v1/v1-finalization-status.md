# Bàn giao V1

Nội dung và nguồn phần Anh: [anh-v1-handoff.md](anh-v1-handoff.md). Đặc tả miền A hiện hành: [data-contract-a.md](data-contract-a.md). Nội dung báo cáo: [report/anh-report-content.md](report/anh-report-content.md).

V1 bàn giao giao diện Admin/User, ma trận31ID, schema/seed PostgreSQL16 và hồ sơ AI/Git. Quyết định nghiệp vụ đã xác lập ngày15/11; DB được tích hợp qua #68 và kiểm chứng tại #71. PR78 đồng bộ gallery/source/tài liệu miền A và evidence của Anh. Quy trình review và xuất bản báo cáo/ZIP thực hiện theo phân công nhóm.

<details><summary>Lịch sử trạng thái theo mốc kiểm tra</summary>

# Mốc bàn giao hiện hành 17/11/2026

DB đã chốt theo #71; UI ứng dụng đã merge #72/#73. Nội dung phần Anh và gallery dùng chung view được bàn giao tại [anh-v1-handoff.md](anh-v1-handoff.md). Việc thiếu thật sự là ảnh Git Anh/Khoa, ghép Google Docs, review PR và ZIP cuối; không mở lại quyết định nghiệp vụ đã chốt. Các trạng thái ngày 15/11 phía dưới là lịch sử theo mốc.

# Cửa hoàn thành V1 — cập nhật 15/11/2026

## Hiện trạng hiện hành — 15/11/2026, dev `53affb1`

Baseline đối chiếu đầy đủ: `53affb1378014dedefca9bd21755fd24e2ac12af`. #64 đã merge tại `74eab49`, #69 đã merge tại `53affb1`; #62/#65/#68/#70 cũng đã merge. #53 đã đóng không merge, DDL chung dùng kết quả #68. Không còn PR mở tại thời điểm kiểm tra; main chưa phải baseline này.

Quyết định nhóm xem [biên bản](decisions-2026-11-15.md); schema/ERD/dictionary xem [DB V1](database-v1.md). Tỷ lệ Minh 34%, Anh 33%, Khoa 33% được Anh xác nhận đã thống nhất cùng Minh/Khoa; không giả chữ ký riêng của từng người.

Kiểm tra sau tích hợp trên baseline: UI PASS (574 gallery, 32 shared, 19 composer, AdminStatsReviewCheck, 7 spam, 42 application flow, 16 account); DB PostgreSQL 16.16 PASS 76 assertions và 3 ca hai kết nối. Xem [evidence và giới hạn](baseline-verification-2026-11-15.md).

| Phần | Hiện trạng | Cửa còn lại |
|---|---|---|
| UI #19/#46 | Có ứng dụng Admin 9 đích và User auth → demo chat → social/profile → quay lại/đăng xuất; ma trận 31 ID đã cập nhật | Nhóm nghiệm thu Windows và chọn ảnh nộp theo baseline |
| DB #20/#51/#52 | DDL/seed chung 12 bảng đã merge; source giải nén PostgreSQL 16.16 PASS 76 + 3; Anh đã chấp nhận chốt DB V1 ngày 15/11 | Hoàn thiện báo cáo theo schema đã chốt; cập nhật task theo bằng chứng; chỉ sửa SQL khi có lỗi cụ thể. Xem [xác nhận](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/71) |
| Báo cáo/đóng gói #27–#30 | Không được coi là hoàn tất từ việc merge UI/DB | Ghép nội dung/ảnh cuối, hồ sơ Git/AI thực tế, kiểm tra ZIP rồi chốt tag V1 riêng |

Chưa tự đổi trạng thái Project hoặc ghi nghiệm thu thủ công bản cuối thay thành viên. Việc hiện tại là đồng bộ tài liệu bước 1, chưa triển khai backend V2.

<details>
<summary>Lịch sử trước khi đồng bộ baseline — các trạng thái chờ bên dưới đã được thay bằng bảng hiện hành</summary>

## Hiện trạng ngày 15/11 sau review

Các mục ngày 14/11 bên dưới là lịch sử, không thay trạng thái mới. #65 đã merge. Các quyết định nhóm được xác nhận ngày 15/11; #68 head 5780ac0 đã được Khoa/Minh approve và merge vào dev d5a6bbb. Schema/seed đạt 76 kiểm tra PostgreSQL 16 và ba ca hai kết nối. Xem [quyết định nhóm](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/dev/docs/v1/decisions-2026-11-15.md), [schema chung](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/dev/docs/v1/database-v1.md). Kiểm chứng tích hợp sau merge và đồng bộ ERD/báo cáo/ZIP vẫn cần đối chiếu tại #52/#30; chưa đóng các cửa này chỉ từ bản nháp cũ.

#64 đã sửa request tại a523305, CI xanh, chờ Khoa/Minh re-review. #69 đã approve nhưng phụ thuộc #64. Khi chọn UI #64 cho bản cuối, kiểm tra 9 đích điều hướng Admin và các thao tác tài khoản theo dòng được chọn; không dùng số 15 trang gallery làm menu ứng dụng. UI/ảnh nộp cuối chưa chốt; tỷ lệ Minh34/Anh33/Khoa33 đã được nhóm xác nhận qua Anh.

## Mốc lịch sử trước cập nhật


Hạn theo kế hoạch repo: 23:00 ngày 22/11/2026, giờ Việt Nam. Đây là kế hoạch làm việc đề xuất, không tự đổi deadline/assignee hoặc ghi nhóm đã xác nhận.

| Cửa | Hiện trạng kiểm chứng | Việc tiếp theo / người nhận |
|---|---|---|
| UI #21–26 | Done trên Project; #60 head 7e1f94b đã Minh approve sau native 125%/150%, CI xanh | Đã được chủ repo đồng ý và merge #59/#60; Khoa review inventory B #43 |
| Scope #19/#46 | Ma trận cập nhật đủ 31 ID, source thực và ảnh phân biệt dev/PR | Anh/Khoa/Minh review; xác nhận ownership #45, chưa đóng #19 |
| DB #20 | B #48 Done; C đã merge #55; A #53 còn Draft, Minh review PG16 đạt | Chốt D1–D6 trong db-integration-readiness.md, làm #51 rồi #52 |
| Báo cáo #27 | #56 chỉ là khung có danh mục file/ảnh và chỗ tự điền | Anh thông tin nhóm/công việc A; Khoa ERD/dictionary; Minh ghép ảnh; cả ba xác nhận tỷ lệ tổng 100% |
| Git #28 | #56 có hai ảnh thật Minh; chưa có ảnh Anh/Khoa | Anh/Khoa chụp lịch sử Git thật, đối chiếu tác giả/commit và bổ sung |
| AI #29 | #61 log Minh #008; link mới tồn tại, CI xanh | Người dùng xác nhận văn bản AI được chấp nhận; Anh có prompt/task/result. Mỗi người kiểm chứng nội dung và tự đánh giá; không tự khai thay |
| ZIP #30 | #56 f100206: re-test TEST ONLY thành công DryRun/ZIP/giải nén/SDK compile 23 source/Maven JDK21 offline verify; 206 entry, không backslash, không lặp ảnh; thiếu hồ sơ bị chặn exit 1 | Chỉ đóng gói thật khi có DB + báo cáo + ảnh; người kiểm tra khác người tạo; lưu SHA256, tag V1 và thời điểm nộp |

## Mốc làm việc đề xuất

- 14–15/11: hoàn tất review #56/#61, xin phép merge PR đã đạt; nhận xác nhận scope/DB và ảnh Git còn thiếu.
- 15–17/11: tích hợp #51 sau khi chốt D1–D6, Khoa/Minh kiểm chứng #52; song song nội dung báo cáo.
- 18–20/11: đối chiếu ảnh/source/DDL/báo cáo, hoàn thiện PDF/DOCX và kiểm tra ZIP độc lập.
- 21/11: dành thời gian sửa lỗi cuối, chốt commit/tag/ZIP V1; nộp trước hạn chính thức. Mốc này là đề xuất để nhóm xác nhận.

## Checklist thủ công dành cho Anh

- [ ] Xác nhận thông tin nhóm/MSSV/email và mô tả công việc của mình; tự điền nội dung trải nghiệm/đóng góp, không mặc định chia đều 1/3.
- [ ] Chụp ảnh commit thật của Anh trên GitHub, có tên tác giả, mã commit, mô tả phần việc; gửi/lưu vào docs/v1/git-commits/anh theo hướng dẫn #56. Không dùng PNG fixture TEST ONLY.
- [ ] Đọc evidence văn bản AI đã lưu (prompt trích chọn/task/result), xác nhận phần tự làm/học được. Gemini #001/#002 cũ chưa có lịch sử gốc: bổ sung transcript thật nếu còn hoặc sửa khai báo đúng thực tế; không bắt buộc thêm ảnh chat và không dựng lịch sử. Ảnh commit #28 vẫn cần riêng.
- [ ] Xác nhận inventory A #42 và review ma trận #46; các lựa chọn DOB/reset/thống kê theo D1/D2 cần rõ.
- [ ] Sau khi được cung cấp build đúng commit cuối: nếu dùng #64, thử Admin đủ 9 đích điều hướng và các thao tác tài khoản theo dòng, form mật khẩu/xác nhận không lệch, field lỗi có nhãn và cuộn tới nút hành động; thử user chat → social/profile → quay lại, giữ composer, mở panel chi tiết ở cửa sổ hẹp. Minh đã test #60; bài này là kiểm tra chéo bản cuối sau tích hợp.
- [ ] Khi có PDF/DOCX cuối, mở bằng trình đọc thật: chữ/ảnh đủ nét, mục lục/chú thích đúng, tỷ lệ 100%, không còn placeholder, đủ ERD/dictionary, ảnh theo UI cuối.
- [ ] Đồng ý riêng trước mọi merge. Approve của reviewer không phải lời đồng ý merge của chủ repo.

## Giới hạn và phụ thuộc

Chưa có ZIP nộp thật, tag hay GitHub Release V1. Dev đã lên 41fe4dd sau bốn PR được chủ repo cho phép merge; main vẫn ed975bf. #62 còn review, không nằm trong lần merge đã cho phép. Không đóng task từ fixture hoặc chỉ vì build xanh. Không đưa DAO/socket/LLM/E2EE thật của V2 vào cửa nghiệm thu V1. Nội dung Google Docs của thành viên không được xem là đã kiểm tra nếu chưa truy cập được bản cụ thể.

Các kiểm tra ở đây chỉ chứng minh công cụ đóng gói và mã nguồn tương ứng build được; không chứng minh nội dung PDF TEST ONLY là báo cáo hợp lệ. Lưu tag/ZIP V1 riêng trước tích hợp V2.


## Kiểm chứng sau merge 14/11

Chủ repo đồng ý merge #59/#60/#56/#61. Bốn PR đã merge, CI dev 41fe4dd thành công; bản local sạch verify-current-dev được cập nhật cùng commit, Maven JDK21 offline clean verify BUILD SUCCESS (27 source). #62 đã retarget về dev và rebase, giữ các mục log AI ngày 11/12/14, không loại lịch sử khi giải quyết conflict. Đây không phải lời đồng ý merge #62/#53 hay lên main.

Bộ scripts/verify-shared-ui.ps1 sau tích hợp hoàn tất: AnhPreviewCheck 574 assertions, SharedUiCheck 38 checks, AdminStatsReviewCheck PASS, capture C01–C08 và 22 ảnh A thành công. Chưa thực hiện lại OS keyboard/Tab hoặc DPI thủ công trên bản tích hợp; kết quả native trước đó thuộc review của Minh ở #60.

</details>

</details>
