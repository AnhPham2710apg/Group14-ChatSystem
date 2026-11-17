# NHẬT KÝ SỬ DỤNG AI - THÀNH VIÊN 1 (NHÓM TRƯỞNG)
**Họ và tên:** Phạm Nhựt Anh  
**MSSV:** 24127014  
**Vai trò:** Thành viên 1 (Nhóm trưởng)  
**Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**  

---

## Minh chứng văn bản cập nhật 14/11/2026

Theo xác nhận của người dùng, evidence văn bản được chấp nhận. [Chỉ mục](../ai-evidence/member1_24127014/README.md) gồm prompt trích chọn, yêu cầu và kết quả/kiểm chứng. Ảnh chat không bắt buộc; ảnh commit #28 là đầu việc khác.

Gemini #001/#002 bên dưới được giữ như ghi chép lịch sử **chưa đối chiếu được transcript gốc**: ngày giờ/model/prompt và các câu “tự làm” chưa được xác nhận thêm trong phiên này. Không dùng prompt Codex mới để thay lịch sử Gemini thiếu. Phần tự đánh giá cũ cần Anh đọc và xác nhận đúng thực tế.

## BẢNG TỔNG HỢP CÁC PHIÊN LÀM VIỆC VỚI AI

| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng văn bản / ảnh |
| :---: | :---: | :---: | :--- | :--- |
| **#001** | 2026-10-26 14:00 | Google Gemini Assistant | Tư vấn kiến trúc TCP Socket bảo mật với TLS (SSLServerSocket) | Chưa có lịch sử gốc; [cần đối chiếu](../ai-evidence/member1_24127014/README.md) |
| **#002** | 2026-10-26 14:45 | Google Gemini Assistant | Chuyển đổi mô hình CSDL từ MySQL sang PostgreSQL 16 (SERIAL, Index FTS) | Chưa có lịch sử gốc; [cần đối chiếu](../ai-evidence/member1_24127014/README.md) |
| **#003** | 2026-10-31 21:36 | OpenAI Codex (GPT-6), ứng dụng Codex Desktop | Rà soát cấu trúc repo, chuẩn bị kế hoạch V1, chuẩn hóa CSS JavaFX và đề xuất/thiết lập CI Maven | Phiên làm việc Codex ngày 2026-10-31; lưu ảnh hội thoại thật nếu nhóm yêu cầu |
| **V1 — Codex (trích chọn)** | Lượt cũ chưa có timestamp | Codex Desktop; chưa xác minh model mọi lượt cũ | Repo, JavaFX, DB A, UI chung và review | [prompt](../ai-evidence/member1_24127014/conversation-prompts-undated.md), [task](../ai-evidence/member1_24127014/V1-task.md), [result](../ai-evidence/member1_24127014/V1-result.md) |
| **14/11/2026 — tiếp tục V1** | 14/11; không có giờ/phút từng tin | OpenAI Codex, Codex Desktop | Review/merge có xác nhận, evidence văn bản | [prompt](../ai-evidence/member1_24127014/session-2026-11-14-prompts.md), [result](../ai-evidence/member1_24127014/V1-result.md) |


---

## CHI TIẾT CÁC PHIÊN LÀM VIỆC

### Phiên làm việc #001: Thiết lập Socket TCP bảo mật bằng TLS (SSL/TLS Keystore)
- **Thời gian truy cập:** 2026-10-26 lúc 14:00 (ICT).
- **Công cụ & Nền tảng:** Google Gemini 1.5 Flash thông qua ứng dụng trợ lý lập trình trên Windows.
- **Mục đích:** Tìm hiểu cách tích hợp giao thức mã hóa đường truyền TLS vào `java.net.ServerSocket` thuần mà không dùng thư viện ngoài, đảm bảo đáp ứng yêu cầu "Socket/TCP có TLS" của đồ án.
- **Câu Prompt đã dùng:**
  > *"Tôi cần thiết lập Socket TCP có mã hóa TLS trong Java 21 bằng SSLServerSocket và SSLSocket sử dụng chứng chỉ tự ký PKCS12 (.p12). Hãy hướng dẫn các bước khởi tạo SSLContext và mã lệnh keytool tương ứng."*
- **Nội dung AI tạo ra:**
  - Đưa ra lệnh `keytool -genkeypair` để tạo keystore `chat_keystore.p12`.
  - Cung cấp đoạn mã Java mẫu nạp `KeyStore`, khởi tạo `KeyManagerFactory`, `TrustManagerFactory` và `SSLContext.getInstance("TLS")`.
- **Nội dung sinh viên tự làm & kiểm chứng:**
  - Tự chạy lệnh `keytool` tạo file keystore lưu vào `src/main/resources/certs/chat_keystore.p12` với mật khẩu riêng của nhóm `group14secret`.
  - Tự viết lớp `TLSUtil.java` để tái sử dụng giữa Server và Client, thêm cơ chế cờ bật/tắt (Dual Mode) trong `config.properties`.
  - Kiểm thử bắt tay TLS thành công trên cổng `8814` qua PowerShell.
- **Minh chứng (Screenshot):**
  Chưa có lịch sử/ảnh gốc; xem [ghi chú đối chiếu](../ai-evidence/member1_24127014/README.md).

---

### Phiên làm việc #002: Chuyển đổi Cơ sở dữ liệu sang PostgreSQL 16
- **Thời gian truy cập:** 2026-10-26 lúc 14:45 (ICT).
- **Công cụ & Nền tảng:** Google Gemini 1.5 Flash.
- **Mục đích:** Rà soát và chuyển đổi cú pháp SQL từ MySQL sang PostgreSQL chuẩn (thay `AUTO_INCREMENT` bằng `SERIAL`, đổi kiểu dữ liệu ngày giờ và chỉ mục tìm kiếm văn bản).
- **Câu Prompt đã dùng:**
  > *"So sánh cú pháp bảng tin nhắn và chỉ mục tìm kiếm full-text giữa MySQL và PostgreSQL. Viết lại script DDL tạo 8 bảng cho PostgreSQL 16 kèm chỉ mục tìm kiếm nhanh."*
- **Nội dung AI tạo ra:**
  - Hướng dẫn dùng kiểu `SERIAL`, `TIMESTAMP WITH TIME ZONE` và hàm `to_tsvector('simple', content)` của PostgreSQL.
- **Nội dung sinh viên tự làm & kiểm chứng:**
  - Viết file `script/01_create_database_postgres.sql` hoàn chỉnh, kiểm tra các ràng buộc khóa ngoại `ON DELETE CASCADE`.
  - Viết file `docker-compose.yml` dự phòng để cả nhóm có thể chạy PostgreSQL nhanh bằng Docker nếu cần.
- **Minh chứng (Screenshot):**
  Chưa có lịch sử/ảnh gốc; xem [ghi chú đối chiếu](../ai-evidence/member1_24127014/README.md).

---

### Phiên làm việc #003: Tài liệu dự án, chia việc, CSS JavaFX và CI
- **Thời gian truy cập:** 2026-10-31 lúc 21:36 (ICT, theo phiên làm việc).
- **Công cụ & nền tảng:** OpenAI Codex, model GPT-6, Codex Desktop.
- **Prompt/yêu cầu đã dùng:** nhờ đọc Final Project và GitHub Project để lập kế hoạch nộp lần 1; tạo/cải thiện file họp và chia việc cho ba thành viên; làm rõ cấu trúc README; đề nghị chuẩn hóa token CSS JavaFX; hỏi có nên thêm CI; yêu cầu thêm CI, tạo task và cập nhật phân chia; yêu cầu tổng hợp hội thoại vào README và AI log.
- **Mục đích:** hỗ trợ phân rã kế hoạch, tổ chức tài liệu repo, xây dựng token màu JavaFX dùng chung, tạo workflow build Maven/JDK 21.
- **Nội dung AI tạo/thực hiện:** bản nháp kế hoạch họp và vai trò; phần mô tả cây thư mục README; `tokens.css`, cập nhật hai stylesheet, hướng dẫn CSS; GitHub Actions workflow chạy `mvn clean verify`; issue CI #31 và cập nhật vai trò C.
- **Phần sinh viên tự rà soát/hoàn thiện:** Nhựt Anh cần kiểm tra lại nội dung README, vai trò, token và phần ghi AI này; xác nhận prompt/thời gian theo lịch sử hội thoại; bổ sung ảnh minh chứng thật vào `docs/ai-evidence/member1_24127014/` nếu được yêu cầu. Không dùng phần “nâng cấp bản thân” dưới đây làm kết luận cho phiên này khi chưa tự viết.
- **Kiểm chứng đã có:** workflow CI chạy xanh trên PR #32 vào `dev` với Maven Java 21. Đây là build check; repo chưa có test suite nghiệp vụ.
- **Minh chứng:** lịch sử hội thoại Codex tương ứng; chưa có ảnh chụp lưu trong thư mục evidence tại thời điểm ghi mục này.

---

### Phiên làm việc #004: Checkpoint V1 phần A và cấu hình JavaFX
- **Ngày:** 05/11/2026; công cụ OpenAI Codex trong Codex Desktop.
- **Yêu cầu:** làm các việc độc lập của Anh trong tuần; cấu hình JavaFX tương thích dev; review local theo đề; tách form FXML; tổng hợp và chuẩn bị thay đổi để review qua PR.
- **AI hỗ trợ:** ma trận màn hình, contract/ERD và SQL nháp miền A; gallery JavaFX 14 trang, form tài khoản FXML dùng lại, script build/chạy và kiểm tra; tài liệu bàn giao và ảnh JavaFX snapshot tự động.
- **Kiểm chứng:** Maven build thành công trên nền dev 6724f6d; kiểm tra JavaFX 159 assertion đạt. SQL nháp đã chạy trong cluster PostgreSQL 17.7 riêng, rollback dữ liệu kiểm tra và tắt server. Chưa xác nhận PostgreSQL 16, kiểm tra bàn phím qua hệ điều hành hoặc nghiệp vụ V2.
- **Minh chứng:** nhật ký thao tác tại [2026-11-05-independent-v1.md](../ai-evidence/member1_24127014/2026-11-05-independent-v1.md); ảnh prototype trong docs/v1/screenshots/anh là ảnh render tự động. Ảnh hội thoại/Git thật và phần tự đọc, tự kiểm chứng, bài học cá nhân cần Anh bổ sung; chưa có xác nhận thay sinh viên.

## BẢN THÂN TÔI ĐÃ NÂNG CẤP ĐƯỢC GÌ NHỜ SỬ DỤNG AI?
1. **Làm chủ kỹ thuật Bảo mật mạng trong Java:** Hiểu sâu bản chất bắt tay TLS (TLS Handshake), cách quản lý chứng chỉ số bằng Java Keystore (`.p12`) thay vì chỉ code Socket truyền văn bản trần (Plaintext) như bài tập cơ bản.
2. **Nâng cao năng lực Quản trị CSDL PostgreSQL:** Biết cách khai thác tính năng tìm kiếm văn bản toàn phần (Full-Text Search) với `tsvector` và chỉ mục `GIN`, hiểu cách viết câu truy vấn đệ quy cho mạng xã hội bạn bè.
3. **Tư duy Kiến trúc Hệ thống:** Biết cách tách bạch các tầng cấu hình, tầng bảo mật và tầng truyền thông độc lập theo chuẩn công nghiệp.

### Bổ sung 07/11/2026: Rà soát bố cục prototype Anh
- Người dùng cung cấp ảnh và yêu cầu rà toàn bộ trang, nhóm lại mật khẩu/xác nhận và căn các khung ngay hàng.
- Codex tổ chức lại FXML theo nhóm đăng nhập/cá nhân; thêm lưới thích ứng dùng chung cho form và bộ lọc; chỉnh nút, nhãn, lỗi mẫu, ngày sinh và tiêu đề bảng.
- Kiểm tra runtime đạt 574 assertion; xuất và xem ảnh rà 14 trang ở desktop/cửa sổ nhỏ, cập nhật 22 ảnh báo cáo. Chưa thay thế kiểm tra bàn phím/thao tác tay hoặc xác nhận cá nhân của sinh viên.
- Ghi nhận chi tiết tại docs/v1/anh-layout-review.md. Hướng dẫn UI/UX Pro Max được dùng cho nhãn và vị trí lỗi.

### 11/11/2026 — Đồng bộ theme và shell JavaFX V1
- Yêu cầu: kiểm tra lại kế hoạch đồng bộ UI và triển khai theo phong cách chat của Minh.
- Codex hỗ trợ: tách base/components/dialogs/tokens, helper dialog giữ ButtonType identity, window sizing, shell Admin A/B, route chat/social/profile, avatar Button, callback tạo nhóm có người chọn sẵn; tài liệu, harness và ảnh snapshot.
- Kiểm chứng: Maven Java 21 build thành công 27 source; kiểm tra theme A đạt 574 assertions, kiểm tra shell/route/draft và các dialog; ảnh được render tự động theo source. Bộ chạy tái hiện scripts/verify-shared-ui.ps1.
- Đã quan sát cửa sổ User native ở work area hiện tại qua Computer Use; chưa xác nhận đủ Tab/Esc hoặc DPI 100/125/150%. Backend/DB/email/LLM thật không được thực thi.
- Review cần Minh/Khoa xác nhận nhận diện và điểm nối, tiếp tục #19/#45; không ghi thay xác nhận cá nhân hoặc tự đánh giá. Chi tiết docs/v1/shared-ui-handoff.md; ảnh baseline Minh còn được giữ riêng, ảnh theme mới ở screenshots/shared.
- Ảnh hội thoại thật và nội dung cá nhân do Anh bổ sung theo #29; không dùng snapshot UI làm minh chứng chat AI.


### 12/11/2026 — Sửa phản hồi review #60
- Codex sửa trùng hội thoại/initials, fixture tự xuất hiện trong bạn bè và logic compact theo Scene; bổ sung kiểm tra Stage resize sau pulse thay cho resize root đồng bộ.
- Kiểm chứng: SharedUiCheck 38 kiểm tra đạt; runner UI hoàn tất và Maven clean verify 27 source thành công. Native DPI trên máy Minh cần reviewer xác nhận lại; không tự ghi nhận đã nghiệm thu.
- Chi tiết và giới hạn preview: docs/v1/shared-ui-handoff.md. Ảnh hội thoại và tự đánh giá cá nhân vẫn do Anh bổ sung.

### 14/11/2026 — Review và chuẩn bị chốt V1
- Người dùng yêu cầu thực hiện kế hoạch V1, báo các bước test thủ công và hỏi trước mọi merge.
- Codex re-review #56 bằng fixture TEST ONLY riêng, DryRun/ZIP/giải nén/SDK compile/Maven JDK21 offline verify đạt; xác nhận entry ZIP dùng /, không lặp ảnh và thiếu hồ sơ bị từ chối. Review #61 dựa trên diff/link mới và phản hồi GitHub, không xác nhận thay transcript hoặc Google Docs riêng.
- Chuẩn bị ma trận source/ảnh A/B/C cập nhật, checklist phát hành và bản đồ tích hợp DB; nêu các quyết định OWNER/xóa nhóm/thống kê/spam chưa chốt. Chưa sửa DDL chính hoặc merge; cần reviewer và chủ repo xác nhận đúng phạm vi.
- README được ghi rõ hai ảnh AI cũ của Anh chưa có trong repo; không dựng minh chứng hoặc nội dung tự đánh giá cá nhân. Phần Anh tự đọc/kiểm chứng, ảnh thật và đóng góp vẫn do Anh xác nhận.

- Cập nhật sau đó ngày 14/11: người dùng đồng ý merge #59/#60/#56/#61; đã merge đúng head được approve/CI xanh, dev lên 41fe4dd. Maven sau tích hợp đạt, CI dev xanh. #62 chỉ rebase/retarget và cập nhật tài liệu, chưa merge; #53/main giữ nguyên.


### 14/11/2026 — Evidence văn bản theo cách Minh
- Người dùng xác nhận văn bản được chấp nhận; Codex trích chọn prompt nguyên văn trong hội thoại, tách lượt chưa có timestamp và lượt 14/11, thêm V1-task/V1-result và chỉ mục.
- Task/result là tổng hợp có nguồn, không phải transcript nguyên văn. Không dựng lịch sử Gemini hoặc điền giờ/model chưa xác minh; bỏ link ảnh không tồn tại, giữ ghi chú cần đối chiếu.
- Đồng bộ README/nhật ký/quy ước/checklist; không viết tự đánh giá thay Anh. Bổ sung vào PR #62 để review, chưa merge.

### 14/11/2026 — Review #63 và cập nhật dữ kiện báo cáo Anh
- Người dùng đồng ý thực hiện bước review #63 và chuẩn bị dữ kiện báo cáo; Codex đọc diff, build Maven JDK21 và chạy runner UI độc lập trong worktree riêng head 3ca4b86, không sửa source Minh.
- Build đạt, 574 assertion A/38 SharedUiCheck/Admin PASS. Probe JavaFX thêm đạt 7 ca dương nhưng tái hiện Shift+Tab nhận gợi ý ngoài ý muốn, click thành viên không chuyển focus khỏi tên nhóm và right-click đổi tick. Đây là event dispatch, không tự nhận đã test OS native.
- Đăng CHANGES_REQUESTED với hai inline comments, chưa merge #63. Chi tiết ở [pr63-review-result.md](../ai-evidence/member1_24127014/pr63-review-result.md).
- Cập nhật anh-report-facts theo dev hiện tại; Minh đề xuất 34/33/33, chờ Anh/Khoa xác nhận. Chưa sửa Google Docs, chưa tự điền tỷ lệ/tự đánh giá hoặc xác nhận cá nhân thay Anh.

### Phản hồi trực tiếp về tỷ lệ đóng góp — 14/11/2026
- Khi được hỏi về đề xuất của Minh, người dùng trả lời nguyên văn: “Tiến Minh 34 còn lại 33”.
- Ghi nhận ý kiến Anh: Nguyễn Tiến Minh 34%, Phạm Nhựt Anh 33%, Bùi Nguyễn Đăng Khoa 33%, tổng 100%. Codex cập nhật dữ kiện và phản hồi #27 để Minh/Khoa xác nhận; chưa coi đây là cả ba đã đồng ý, chưa sửa Google Docs hoặc merge PR.
## Đính chính hiện hành ngày 17/11/2026
Anh xác nhận hai nội dung TLS/PostgreSQL cũ có dùng Codex/ChatGPT; tên Gemini trong bản ghi trước sai. Chưa có lịch sử gốc xác minh ngày/giờ/model/prompt nguyên văn và từng câu tự làm. Các mục #001/#002 cùng tự đánh giá TLS/FTS phía trên được giữ nguyên như lịch sử, đã đính chính và không dùng làm căn cứ kết luận hiện hành.

Phần thực tế Anh đã xác nhận: đọc controller, CSS, thiết kế/SQL miền A; xem/chuyển trang, kiểm tra mật khẩu/xác nhận, resize, nhập liệu/lưu/hủy và luồng chat–bạn bè/hồ sơ. Kiến thức L1–L5: FXML/controller/CSS, bố cục, JDK/JavaFX/Maven, ràng buộc DB/xóa mềm và quy trình PR/review. Không quy kiểm tra tự động của trợ lý thành lệnh Anh tự chạy.

Kết quả chốt UI/DB: #71/#72 đã merge, #73/#74 cũng đã merge. Evidence trích chọn và kết quả: [session-v1-closeout-prompts.md](../ai-evidence/member1_24127014/session-v1-closeout-prompts.md). Tài liệu giữ rõ các trạng thái theo thời điểm; đính chính này thay thế kết luận công cụ và tự đánh giá cũ, không dựng chứng cứ gốc.
### 17/11/2026 — Đồng bộ gallery phần A với ứng dụng V1
- Yêu cầu Anh: “vậy xem lại để cập nhật gallary cho phù hợp với phiên bản hiện tại đi, không để sai vậy được”.
- Codex thay bản dựng UI riêng của gallery bằng AdminUsersView/AuthWorkspace/UserWorkspace và form tài khoản dùng chung; giữ menu tra cứu, chỉ hỗ trợ tình huống có thao tác UI tương ứng. Cập nhật kiểm tra và 22 ảnh gallery; không dùng ảnh gallery để gọi là ảnh luồng ứng dụng.
- Kiểm chứng và nguồn: docs/v1/anh-gallery-current.md; gallery 79, shared 32, composer 21, appflow 42, account 16, spam 7 và AdminStats đạt. Thay đổi cuối callback demo/kích thước được compile và chạy lại gallery 79, xuất 22 ảnh. Chưa nhận là Anh đã test tay bản mới.