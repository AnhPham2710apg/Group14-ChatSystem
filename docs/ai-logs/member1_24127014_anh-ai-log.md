# NHẬT KÝ SỬ DỤNG AI - THÀNH VIÊN 1 (NHÓM TRƯỞNG)
**Họ và tên:** Phạm Nhựt Anh  
**MSSV:** 24127014  
**Vai trò:** Thành viên 1 (Nhóm trưởng)  
**Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**  

---

## Minh chứng văn bản cập nhật 14/11/2026

Theo xác nhận của người dùng, evidence văn bản được chấp nhận. [Chỉ mục](../ai-evidence/member1_24127014/README.md) gồm prompt trích chọn, yêu cầu và kết quả/kiểm chứng. Ảnh chat không bắt buộc; ảnh commit #28 là đầu việc khác.

Đính chính 16/11/2026: Anh xác nhận có dùng AI cho hai nội dung TLS/PostgreSQL cũ nhưng dùng Codex/ChatGPT, không phải Gemini. Tên Gemini trong bản ghi trước là sai; chưa xác định được nguồn ghi nhầm. Chưa có lịch sử gốc để xác minh ngày giờ, model, prompt nguyên văn và từng thao tác tự làm.

## BẢNG TỔNG HỢP CÁC PHIÊN LÀM VIỆC VỚI AI

| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng văn bản / ảnh |
| :---: | :---: | :---: | :--- | :--- |
| **#003** | 2026-10-31 21:36 | OpenAI Codex (GPT-6), ứng dụng Codex Desktop | Rà soát cấu trúc repo, chuẩn bị kế hoạch V1, chuẩn hóa CSS JavaFX và đề xuất/thiết lập CI Maven | Phiên làm việc Codex ngày 2026-10-31; lưu ảnh hội thoại thật nếu nhóm yêu cầu |
| **#001 — đính chính** | Chưa xác minh ngày/giờ | Codex/ChatGPT (Anh xác nhận; chưa xác minh model) | Hỗ trợ nội dung TLS trong Java; mô tả cũ cần đối chiếu lịch sử gốc | Xem ghi chú đính chính tại chỉ mục evidence |
| **#002 — đính chính** | Chưa xác minh ngày/giờ | Codex/ChatGPT (Anh xác nhận; chưa xác minh model) | Hỗ trợ nội dung PostgreSQL; mô tả cũ cần đối chiếu lịch sử gốc | Xem ghi chú đính chính tại chỉ mục evidence |
| **V1 — Codex (trích chọn)** | Lượt cũ chưa có timestamp | Codex Desktop; chưa xác minh model mọi lượt cũ | Repo, JavaFX, DB A, UI chung và review | [prompt](../ai-evidence/member1_24127014/conversation-prompts-undated.md), [task](../ai-evidence/member1_24127014/V1-task.md), [result](../ai-evidence/member1_24127014/V1-result.md) |
| **14/11/2026 — tiếp tục V1** | 14/11; không có giờ/phút từng tin | OpenAI Codex, Codex Desktop | Review/merge có xác nhận, evidence văn bản | [prompt](../ai-evidence/member1_24127014/session-2026-11-14-prompts.md), [result](../ai-evidence/member1_24127014/V1-result.md) |


---

## CHI TIẾT CÁC PHIÊN LÀM VIỆC

Đính chính 16/11/2026: Anh xác nhận có dùng AI cho hai nội dung TLS/PostgreSQL cũ nhưng dùng Codex/ChatGPT, không phải Gemini. Tên Gemini trong bản ghi trước là sai; chưa xác định được nguồn ghi nhầm. Chưa có lịch sử gốc để xác minh ngày giờ, model, prompt nguyên văn và từng thao tác tự làm.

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

$11. Hiểu thêm vai trò FXML, controller và CSS trong JavaFX.
2. Biết nhóm trường liên quan, căn khoảng cách và xem bố cục khi resize.
3. Phân biệt JDK, JavaFX SDK/JAR/native DLL và Maven.
4. Hiểu thêm khóa/ràng buộc DB, xóa mềm và quan hệ bạn bè/chặn.
5. Hiểu quy trình branch, PR, review và kiểm chứng trước merge.

Các nội dung này dựa trên lựa chọn L1–L5 Anh đã xác nhận trong hội thoại; không khẳng định đã thành thạo toàn bộ source.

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

### Bổ sung chốt V1 — ghi nhận 16/11/2026
- **Công cụ:** OpenAI Codex, Codex Desktop; không suy đoán giờ/model của các lượt cũ.
- **Yêu cầu:** đồng bộ UI, chốt DB PostgreSQL 16, kiểm tra review/CI và merge khi được đồng ý, bổ sung nhật ký AI.
- **AI hỗ trợ:** CSS/kích thước cửa sổ, ma trận/luồng màn hình, tài liệu DB, kiểm chứng và đối chiếu approval trước khi merge #71/#72.
- **Anh trực tiếp xác nhận:** xem/test UI và yêu cầu sửa qua ảnh, duyệt DB và cho phép merge; không nhận các lệnh tự động của AI là thao tác thủ công của Anh.
- **Kết quả:** dev 3bea9e0, CI Java 21/PostgreSQL 16 đạt. #73/#74 đang chờ review ở lần kiểm tra 16/11.
- **Prompt, kiểm chứng và giới hạn:** [evidence chốt V1](../ai-evidence/member1_24127014/session-v1-closeout-prompts.md). Không xác nhận báo cáo/ZIP hoặc backend V2 hoàn tất, không dựng chứng cứ Gemini hoặc tự đánh giá cá nhân.

### Kiến thức Anh đã xác nhận trong hội thoại
Khi được đưa lựa chọn L1–L5, Anh xác nhận đã hiểu thêm: vai trò FXML/controller/CSS; nhóm trường và bố cục khi resize; phân biệt JDK, JavaFX SDK/JAR/native DLL và Maven; khóa/ràng buộc DB, xóa mềm và quan hệ bạn bè/chặn; quy trình branch/PR/review và kiểm chứng trước merge. Đây là ghi nhận lựa chọn trực tiếp của Anh, không phải kết quả vấn đáp hoặc khẳng định đã thành thạo toàn bộ mã nguồn.
