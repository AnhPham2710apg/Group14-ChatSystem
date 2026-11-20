# NHẬT KÝ SỬ DỤNG AI (AI USAGE LOG) — THÀNH VIÊN 3

**Họ và tên:** Bùi Nguyễn Đăng Khoa  
**MSSV:** 24127421  

**Vai trò / Nhiệm vụ:** UI Admin thống kê/quan hệ (#22), UI User bạn bè/tìm người/báo spam (#24), thiết kế dữ liệu nhóm/spam/hoạt động trong task chung #20; tham gia hồ sơ V1 cùng nhóm.

**Tình trạng sử dụng AI:** Tuyên bố B theo báo cáo V1. Sử dụng OpenAI Codex trên ứng dụng desktop Windows. Các nguồn đã đối chiếu chưa xác nhận tên và phiên bản model theo từng lượt.

> Cập nhật ngày 20/11/2026. Các mục nhóm theo công việc. [E01–E08](../ai-evidence/member3_24127421/khoa-ai-evidence-v1-conversation.md) trích chọn prompt đến 09/11 và ghi kết quả đối chiếu. [E09–E12](../ai-evidence/member3_24127421/session-2026-11-15-20-prompts.md) bổ sung các lượt đã đối chiếu thời gian từ 15–20/11. Bản ghi đầu tháng thiếu giờ từng lượt.

---

## BẢNG TỔNG HỢP CÁC LẦN TƯƠNG TÁC VỚI AI

| Mã nhóm | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng |
| :---: | :--- | :--- | :--- | :--- |
| **#001** | Đến 05/11/2026, chưa rõ giờ | OpenAI Codex desktop | Tiếp cận repo, phân công và quy trình nhánh/PR | E01 |
| **#002** | Đến 05/11/2026, chưa rõ giờ | OpenAI Codex desktop | Học JavaFX/FXML/CSS và dựng UI Admin #22 | E02 |
| **#003** | Đến 05/11/2026, chưa rõ giờ | OpenAI Codex desktop | Dựng UI bạn bè/spam #24 | E03 và [ghi chú #24](../ai-evidence/member3_24127421/task24-work-notes.md) |
| **#004** | Đến 06/11/2026, chưa rõ giờ | OpenAI Codex desktop | Phân tích, thiết kế và thử SQL nháp miền B #20 | E04 |
| **E05–E06** | Đến 07/11/2026, chưa rõ giờ | OpenAI Codex desktop | Chuẩn bị nhật ký, sửa góp ý UI và đồng bộ tiến độ | Minh chứng giai đoạn đầu |
| **E07–E08** | 09/11/2026, chưa rõ giờ | OpenAI Codex desktop | Phối hợp liên miền, review sơ bộ PR của Minh | Minh chứng giai đoạn đầu |
| **E09–E12** | 15–20/11/2026, giờ ghi theo từng lượt | OpenAI Codex desktop | Đồng bộ Admin B, review DB/UI, bổ sung báo cáo | Minh chứng giai đoạn sau |

Thời điểm commit/PR là mốc của sản phẩm, **không dùng để suy ra ngày giờ bắt đầu hoặc toàn bộ thời gian trao đổi**. Cần kiểm tra giờ từ lịch sử thực tế trước khi điền chi tiết.

---

## CHI TIẾT TỪNG NHÓM CÔNG VIỆC VỚI AI

Các mục #001–#004 dưới đây giữ kết quả và giới hạn của bản nháp đầu tháng. Những PR ghi là draft hoặc chưa tích hợp phản ánh thời điểm đó. Các mốc tiếp theo, sửa review, merge và kết quả mới được ghi ở E05–E12 trong hai tệp minh chứng đã liên kết ở đầu nhật ký.

### #001 — Tiếp cận repo và phân công V1

- **Thời gian truy cập:** trước và đến 05/11/2026; giờ cụ thể chờ Khoa đối chiếu.
- **Công cụ, phiên bản và nền tảng:** OpenAI Codex trên ứng dụng desktop; tên/phiên bản model cụ thể chưa được xác minh.
- **Mục đích:** tìm hiểu repo, tổ chức dự án, phân công GitHub và lập cách làm từng task trên nhánh riêng.
- **Prompt tiêu biểu (tóm tắt):** yêu cầu truy cập repo, đọc yêu cầu final project, phân tích cấu trúc và các task được giao; sau đó thống nhất làm từng task và tạo PR vào `dev`.
- **AI hỗ trợ:** đọc và giải thích repo, đề xuất trình tự thực hiện, kiểm tra GitHub và giải thích cách làm việc bằng nhánh/PR. Một lần AI đã mô tả sai tiêu đề một số issue; Khoa phát hiện, yêu cầu đối chiếu lại GitHub, và nội dung phân công được sửa lại dựa trên issue thực tế.
- **Khoa thực hiện / quyết định:** yêu cầu kiểm tra lại khi thấy số và tiêu đề task không khớp; đặt quy tắc không làm trực tiếp trên `main`, làm từng đầu việc trên nhánh riêng và chờ nhóm review.
- **Minh chứng:** E01 ghi các prompt trích chọn về đối chiếu phân công và làm việc theo nhánh.

### #002 — Prototype Admin V1 (#22)

- **Thời gian truy cập:** các trao đổi đến 05/11/2026; giờ cụ thể chờ Khoa đối chiếu.
- **Công cụ, phiên bản và nền tảng:** OpenAI Codex trên ứng dụng desktop; model cụ thể chưa xác minh.
- **Mục đích:** tìm hiểu yêu cầu, công nghệ JavaFX/FXML/CSS và chuẩn bị giao diện Admin nhóm, spam, đăng ký và hoạt động/thống kê để nhóm xem.
- **Prompt tiêu biểu (tóm tắt):** yêu cầu giải thích bản phác thảo và các file; đề nghị dùng đúng kiểu dữ liệu khi sắp xếp; yêu cầu đánh giá và chuyển sang công nghệ nhóm dùng, tham khảo PR của Nhựt Anh.
- **AI hỗ trợ:** phân tích issue và giao diện hiện có; tạo prototype với dữ liệu mẫu, chuyển bố cục sang JavaFX/FXML/CSS, giải thích cấu trúc và soạn hướng dẫn; sửa cách sắp xếp theo kiểu ngày/số, kiểm tra biên dịch, nạp FXML và thứ tự dữ liệu mẫu.
- **Khoa thực hiện / quyết định:** xem bản phác thảo ban đầu, phát hiện việc sắp xếp giống theo chuỗi và yêu cầu dùng kiểu dữ liệu phù hợp; đề xuất đồng bộ công nghệ với nhóm, xem xét phương án tổ chức file và yêu cầu tạo draft PR.
- **Giới hạn kiểm chứng:** ghi chú gốc cho biết Khoa đã xem bản trước chuyển đổi; cần xác nhận việc tự xem bản FXML sau chuyển đổi và tiếp tục review cùng nhóm. Các kiểm tra biên dịch/nạp trang/sắp xếp được ghi nhận là do Codex thực hiện, không khai là Khoa tự chạy.
- **Sản phẩm liên quan:** [draft PR #38](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/38), commit `447bd45`.
- **Minh chứng:** E02 ghi các prompt trích chọn về bố cục, sắp xếp và JavaFX.

### #003 — Prototype User social V1 (#24)

- **Thời gian truy cập:** các trao đổi đến 05/11/2026; giờ cụ thể chờ Khoa đối chiếu.
- **Công cụ, phiên bản và nền tảng:** OpenAI Codex trên ứng dụng desktop; model cụ thể chưa xác minh.
- **Mục đích:** tìm hiểu cách bố trí và dựng giao diện bạn bè, tìm người, lời mời và hộp thoại báo spam, có tính đến phần chat của nhóm.
- **Prompt tiêu biểu (tóm tắt):** đề nghị phân tích bố cục, tạo hình tham khảo, dùng một khu vực bạn bè riêng; sau đó yêu cầu gộp danh sách trực tuyến thành bộ lọc và sửa lỗi lựa chọn bị mất chữ.
- **AI hỗ trợ:** đối chiếu issue và code chat, đề xuất bố cục; tạo prototype JavaFX/FXML/CSS, dữ liệu và thao tác minh họa; sửa CSS bộ lọc, viết hướng dẫn và ghi chú tích hợp. Codex kiểm tra biên dịch, nạp FXML, chuyển tab, lọc dữ liệu mẫu, trạng thái rỗng và màu chữ/nền của lựa chọn.
- **Khoa thực hiện / quyết định:** xem giao diện tham khảo và prototype, chọn khu vực bạn bè riêng; đề xuất gộp trạng thái online/offline vào bộ lọc; phát hiện mục đang chọn bị mất chữ; đánh giá bản hiện tại phù hợp để nhóm review và yêu cầu tạo draft PR.
- **Giới hạn kiểm chứng:** prototype chưa kết nối server/CSDL; các thao tác là mô phỏng. Kết quả kiểm tra kỹ thuật ở trên do Codex thực hiện; phần tích hợp và review nhóm chưa hoàn tất.
- **Sản phẩm liên quan:** [draft PR #39](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/39), commit `684ade9`. Ghi chú chi tiết #24 nằm trong PR đó tại `docs/ai-evidence/member3_24127421/task24-work-notes.md`; file này chưa có trên nhánh `dev` tại thời điểm tạo bản log.
- **Minh chứng:** E03 và ghi chú #24 ghi prompt, quyết định lọc trạng thái và kết quả chỉnh UI.

### #004 — Thiết kế CSDL nháp phần B (#20)

- **Thời gian truy cập:** các trao đổi đến 06/11/2026; giờ cụ thể chờ Khoa đối chiếu.
- **Công cụ, phiên bản và nền tảng:** OpenAI Codex trên ứng dụng desktop; model cụ thể chưa xác minh.
- **Mục đích:** đối chiếu yêu cầu và schema hiện có; thiết kế dữ liệu nhóm/quyền, spam và hoạt động để đưa nhóm review.
- **Prompt tiêu biểu (tóm tắt):** yêu cầu đối chiếu yêu cầu dữ liệu và giải thích trước khi vẽ ERD/viết SQL; thảo luận OWNER, trạng thái spam, xóa mềm, lượt mở ứng dụng và thống kê chat; sau đó yêu cầu tạo bản nháp và hướng dẫn chạy PostgreSQL.
- **AI hỗ trợ:** phân tích schema, giải thích khóa và ERD, đề xuất các lựa chọn; tạo ERD, từ điển dữ liệu, SQL thử độc lập và script kiểm tra; hướng dẫn thiết lập PostgreSQL và chạy trong terminal VS Code; ghi các điểm còn mở để nhóm quyết định.
- **Khoa thực hiện / quyết định:** đề xuất OWNER và quyền chuyển sở hữu; cách xử lý báo cáo khi khóa tài khoản; xóa mềm; phân biệt số người với số lượt mở app; chọn tính số người/nhóm chat theo tin đã gửi. Khoa thông báo đã tự chạy hai script và nhận kết quả như hướng dẫn.
- **Giới hạn kiểm chứng:** Codex chưa quan sát trực tiếp terminal của Khoa. Công cụ `psql --version` trên máy trả về 16.15; chưa độc lập xác nhận server hoặc lần chạy đó. Schema thử dùng bảng user giả lập, chưa tích hợp miền A/C và chưa thực hiện các nghiệp vụ thật.
- **Sản phẩm liên quan:** [draft PR #40](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/40), commit `4f144d0`; đặc tả và kết quả do Khoa báo được ghi trong `docs/v1/khoa-data-contract-b.md` của PR đó.
- **Minh chứng:** E04 ghi các prompt thiết kế và lời nhắn của Khoa báo kết quả tự chạy.

---

## PHẦN TỰ ĐÁNH GIÁ: BẢN THÂN ĐÃ NÂNG CẤP ĐƯỢC GÌ NHỜ DÙNG AI?

**Khoa tự viết hoặc chỉnh sửa sau khi đối chiếu quá trình học và thực hành.** Các mục dưới đây chỉ là khung theo template, chưa phải lời tự đánh giá đã được xác nhận:

1. **Kiến thức kỹ thuật mới đã lĩnh hội được:** chờ Khoa bổ sung.
2. **Kỹ năng đã cải thiện:** chờ Khoa bổ sung.
3. **Thời gian tiết kiệm được và cách sử dụng:** chờ Khoa bổ sung; không tự ước tính khi chưa có số liệu/trải nghiệm xác nhận.

## Việc còn cần hoàn thiện

- [ ] Đối chiếu giờ của các lượt đầu tháng và tên/phiên bản model nếu còn bản ghi gốc.
- [ ] Khoa tự kiểm tra và xác nhận những việc mình đã làm; bổ sung phần tự đánh giá bằng lời của mình.
