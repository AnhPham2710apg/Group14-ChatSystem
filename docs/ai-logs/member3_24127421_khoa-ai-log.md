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
| **#005** | 01/12/2026, chưa rõ giờ từng prompt | OpenAI Codex desktop | F06 môi trường PG16/migration/CI, G01 đặc tả quyền nhóm | [Session V2 M0](../ai-evidence/member3_24127421/session-2026-12-01-v2-m0.md) |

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

### #005 — Nền V2: F06 (#92), G01 (#119)

- **Thời gian truy cập:** 01/12/2026; giờ từng prompt chưa có nguồn xác nhận.
- **AI hỗ trợ:** đối chiếu task GitHub, quyết định 15/11, F01 #139 và F02 #140; soạn bản đề xuất quyền nhóm/OWNER/mã hóa; chuẩn bị runner PostgreSQL 16, migration auth_version, CI và check SQL.
- **Khoa thực hiện / quyết định:** yêu cầu ưu tiên hai task quá hạn; báo đã tự fetch remote, Codex xác nhận ref mới. Chưa có xác nhận Khoa tự chạy test F06 hoặc đồng ý các lựa chọn mới ở G01.
- **Kiểm chứng do Codex thực hiện:** PG16.15, snapshot F02 `ec93eec`, 76 assertion schema V1 và 23 JDBC checks pass; fresh, upgrade, rerun, demo roles và 8/8 user pass; không tự nhận kết quả Maven toàn project, CI online hoặc test server end-to-end.
- **Sản phẩm:** G01 draft PR [#151](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/151), F06 bản chuẩn bị chờ push/review. Cả hai chưa nghiệm thu.
- **Minh chứng và nội dung cần tự học:** [session 01/12](../ai-evidence/member3_24127421/session-2026-12-01-v2-m0.md); đọc hiểu transaction migration, auth_version, phân biệt quyền hệ thống/nhóm, ranh giới lịch sử và giới hạn phục hồi khóa. Khoa cần tự xác nhận sau khi đọc/chạy.

## PHẦN TỰ ĐÁNH GIÁ: BẢN THÂN ĐÃ NÂNG CẤP ĐƯỢC GÌ NHỜ DÙNG AI?

Nội dung được Codex hỗ trợ diễn đạt từ quá trình làm việc và được Khoa đồng ý bổ sung ngày 20/11/2026. Minh chứng tương ứng nằm trong E01–E12.

### 1. Kiến thức kỹ thuật đã tiếp thu

- **JavaFX và tổ chức giao diện.** Tôi hiểu thêm vai trò của FXML, controller và CSS, cách tách bố cục khỏi xử lý sự kiện và cách tổ chức các màn hình để thuận tiện tích hợp. Qua lỗi sắp xếp, tôi nhận ra cần dùng đúng kiểu ngày và số để thứ tự hiển thị phản ánh ý nghĩa dữ liệu.
- **Thiết kế cơ sở dữ liệu.** Tôi học cách đi từ yêu cầu nghiệp vụ đến bảng, khóa chính, khóa ngoại và ràng buộc. Việc thảo luận miền B giúp tôi hiểu thêm vai trò OWNER, quy tắc chuyển quyền, xóa mềm, trạng thái báo cáo spam và cách giữ dữ liệu lịch sử.
- **Ý nghĩa của thống kê.** Tôi phân biệt được số lượt mở ứng dụng với số người mở ứng dụng, số người và số nhóm đã chat. Tôi biết cần xác định sự kiện được đếm và khoảng thời gian trước khi thiết kế dữ liệu thống kê.
- **Git và quy trình cộng tác.** Tôi hiểu hơn cách sử dụng nhánh tính năng, tạo PR vào dev, phản hồi review và kiểm tra đúng commit khi tác giả cập nhật. Tôi cũng thực hành lấy lịch sử commit và tự chụp ảnh để đối chiếu đóng góp.

### 2. Kỹ năng đã cải thiện

- **Làm rõ yêu cầu và kiểm soát phạm vi.** Tôi chủ động đối chiếu task với GitHub khi thấy thông tin sai khác, yêu cầu giải thích điểm chưa rõ và giữ các đề xuất trong phạm vi V1. Tôi phân biệt phần cá nhân đã hoàn thành với bước tích hợp và nghiệm thu của nhóm.
- **Đánh giá giao diện và phản hồi cụ thể.** Tôi chọn bố cục khu vực Bạn bè, đề xuất bộ lọc trạng thái, phát hiện lỗi hiển thị tùy chọn và yêu cầu sửa sắp xếp theo kiểu dữ liệu. Tôi biết mô tả vấn đề quan sát được để người thực hiện có thể chỉnh và kiểm tra lại.
- **Cân nhắc phương án thiết kế.** Tôi thảo luận các lựa chọn về OWNER, xử lý spam và giữ thống kê lịch sử, đồng thời phân biệt đề xuất cá nhân với quyết định chung cần các thành viên xác nhận.
- **Sử dụng AI có kiểm chứng.** Tôi yêu cầu giải thích file và công nghệ, xem bản mẫu trước khi đẩy và đối chiếu kết quả với yêu cầu, GitHub hoặc phản hồi của nhóm. Tôi học cách ghi rõ phần AI hỗ trợ, phần mình quyết định và nguồn minh chứng.

Khả năng tự viết JavaFX và tự thiết kế, kiểm thử SQL độc lập của tôi đang ở mức thực hành bước đầu. Tôi đã báo kết quả tự chạy hai script miền B. Các ca kiểm tra kỹ thuật và tái hiện lỗi sâu trong review có Codex hỗ trợ thực hiện. Tôi cần tiếp tục tự đọc mã, sửa một tình huống cụ thể và chạy lại để củng cố khả năng giải thích khi vấn đáp.

### 3. Thời gian tiết kiệm được và cách sử dụng

Quá trình trao đổi ghi nhận tôi dành thêm lượt để yêu cầu giải thích cấu trúc mã, công nghệ và phương án dữ liệu sau khi có bản mẫu. Tôi chưa theo dõi thời gian làm cùng một công việc để định lượng số giờ tiết kiệm.

## Việc còn cần hoàn thiện

- [ ] Đối chiếu giờ của các lượt đầu tháng và tên/phiên bản model nếu còn bản ghi gốc.
- [x] Bổ sung tự đánh giá theo quá trình làm việc và sự xác nhận của Khoa ngày 20/11/2026.

## Phiên V2 M1 (#006) — 01/12/2026

- Mục đích: ưu tiên bảy issue đến hạn M1 (#104–#108, #120, #125), chuẩn bị draft theo các nhánh phụ thuộc chưa merge.
- Công cụ: OpenAI Codex desktop; giờ từng lượt và model chưa xác minh. Prompt trích chọn: “Hãy tiến hành thực hiện và hoàn thành các task có deadline trong hôm nay”.
- Phần Codex hỗ trợ: truy vấn GitHub, viết DAO/service/handler/UI Admin, G02 group transaction và E01 thiết kế/migration; biên dịch, chạy PG16 và TLS check trên các DB thử riêng. B01–B05 đạt 21 service checks + 6 network checks; G02 đạt 11 checks; E01 fresh/rerun và ràng buộc schema đạt. Chưa test UI native, CI online, E2EE runtime hoặc nghiệm thu nhóm.
- Phần Khoa thực hiện/xác nhận: yêu cầu xử lý 7 task. Chưa ghi nhận Khoa tự test code hoặc tự duyệt thiết kế; chỉ bổ sung khi có xác nhận thực tế.
- Minh chứng: [Admin B01–B05](../ai-evidence/member3_24127421/session-2026-12-01-m1-admin.md); G02 [#120](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/120), E01 [#125](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/125) có evidence riêng trên nhánh của từng task. Khi tích hợp, bổ sung liên kết tương đối vào index chung. Cần tự học phân trang keyset, giao dịch và kiểm quyền server, epoch/key envelope, kiểm thử rollback/TLS.

## Phiên V2 M2 (#007) — 01/12/2026

- Khoa chọn thực hiện B06, B07, G03 và G04 trước vì cùng hạn 05/12/2026. Chưa ghi nhận Khoa tự chạy bộ kiểm trong phiên này.
- Codex desktop đọc tiêu chí GitHub, ghép các nhánh phụ thuộc, triển khai Java/PostgreSQL/JavaFX, bổ sung kiểm thử và tài liệu. Tên model và giờ từng lượt chưa được đối chiếu.
- [Minh chứng](../ai-evidence/member3_24127421/session-2026-12-01-v2-m2.md) và [hướng dẫn chạy](../v2/khoa-m2.md) ghi những luồng đã kiểm và phạm vi phụ thuộc G05.
