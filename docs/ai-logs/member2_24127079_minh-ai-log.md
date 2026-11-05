# NHẬT KÝ SỬ DỤNG AI - THÀNH VIÊN 2
**Họ và tên:** Nguyễn Tiến Minh  
**MSSV:** 24127079  
**Vai trò:** Thành viên 2  
**Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**  

---

*(Thành viên ghi nhận các phiên làm việc theo mẫu tại `template-ai-log.md` dựa theo các task được giao trên GitHub Projects)*

## BẢNG TỔNG HỢP CÁC LẦN TƯƠNG TÁC VỚI AI

| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng |
| :---: | :---: | :---: | :--- | :--- |
| **#001** | 2026-11-04 21:17–22:07 | Claude Code (Opus 5.5) điều phối + Codex CLI (gpt-6.1-terra, effort high) qua Orca | Làm lại giao diện chat User (#25, #26), review chéo và sửa lỗi | [T1-task](../ai-evidence/member2_24127079/T1-task.md), [T1-result](../ai-evidence/member2_24127079/T1-result.md), [T2-task](../ai-evidence/member2_24127079/T2-task.md), [T2-result](../ai-evidence/member2_24127079/T2-result.md), [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-prompts.md) |
| **#002** | 2026-11-04 22:12 | Claude Code (Opus 5.5) | Hoàn tất CI build check (#31), lập lộ trình học | [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-prompts.md), PR #35 |
| **#003** | 2026-11-04 21:02–21:13 | Claude Code (Opus 5.5) | Đọc quy định AI của môn, thiết lập quy trình làm việc với AI, xem tiến độ issue | [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-prompts.md) |
| **#004** | 2026-11-04 23:52–23:57; 2026-11-05 20:42 | Claude Code (Opus 5.5) | Giải thích lộ trình học, soạn tài liệu học `LEARNING-GUIDE.md`, cập nhật AI log | [LEARNING-GUIDE](../ai-evidence/member2_24127079/LEARNING-GUIDE.md), [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-05-prompts.md) |

---

## CHI TIẾT TỪNG PHIÊN LÀM VIỆC VỚI AI

### Phiên làm việc #001: Giao diện chat cá nhân và nhóm (#25, #26)
- **Thời gian truy cập:** 2026-11-04, 21:17–22:07 (giờ Việt Nam; mốc giờ lấy từ transcript, xem lịch sử prompt).
- **Công cụ, phiên bản & nền tảng:** Claude Code, model Claude Opus 5.5 (CLI trên Windows, vai trò điều phối và viết code UI); Codex CLI, model gpt-6.1-terra, effort high (worker do Orca giao, review và sửa lỗi).
- **Mục đích sử dụng:** Thiết kế lại màn hình chat User (bố cục, màu theo token chung của nhóm, trạng thái online/offline, nhãn mã hóa nhóm, gợi ý AI nội tuyến, dialog sau khi chọn chức năng) và chụp ảnh màn hình cho báo cáo V1.
- **Câu prompt đã dùng (tóm tắt các yêu cầu của Minh):**
  > "Update thêm cho tôi về UI đi, tôi thấy chưa hài lòng" → chọn "Làm lại giao diện".
  > "Màu chưa được hợp, dấu 3 chấm dọc cạnh tin nhắn bị lệch và không đều, khung chat còn chưa hợp mắt, icon gửi không cần khung, icon đính kèm là dấu +"
  > "phần AI là nội tuyến chứ không phải 1 chức năng gợi ý cả câu"
  > "các phần options sau khi chọn các chức năng như xóa tin nhắn,... chưa được design UI"
  > "giao codex review lại và chụp hình cho xong task đi" ; "giao codex sửa rồi review lại"
  > Spec giao Codex: xem `T1-task.md`, `T2-task.md`.
- **Nội dung do AI tạo ra:**
  - Claude: viết lại `main-chat.fxml`, `user-style.css`; sửa `MainChatController.java` (danh sách hội thoại, bong bóng tin, menu 3 chấm, helper `styled()` cho dialog), `UserApp.java` (kích thước cửa sổ); chụp 16 ảnh vào `docs/screenshots/user/` bằng chương trình chụp scene tạm (không nằm trong repo).
  - Codex (T1): review, phát hiện 7 vấn đề (xem `T1-result.md`).
  - Codex (T2): sửa 6 vấn đề trong `MainChatController.java` (đổi tên nhóm, trạng thái khi lọc rỗng, refresh sau khi xóa, số thành viên nhóm, xóa ô soạn khi đổi hội thoại, đổi nhãn "Sao chép để sửa"). Mục quản lý thành viên thật để V2.
- **Nội dung sinh viên tự thực hiện & kiểm chứng:**
  - Đã kiểm chứng tự động: biên dịch toàn bộ `src/main/java` thành công (JDK 25, JavaFX 21.0.2); `git diff --check -- src` sạch; xem ảnh chụp từng trạng thái.
  - Chưa chạy `mvn verify`; chưa kiểm thử thủ công toàn bộ thao tác.
  - Phần Minh tự làm (ghi lại từ phiên trò chuyện):
    - Đánh giá giao diện cũ chưa đạt, chọn làm lại toàn bộ thay vì chỉ sửa lỗi.
    - Mở ứng dụng xem trực tiếp và nêu 5 điểm cần sửa: màu chưa hài hòa, nút 3 chấm lệch, khung chat chưa hợp mắt, nút gửi bỏ khung, đính kèm dùng dấu +.
    - Xác định đúng yêu cầu đề: AI là gợi ý nội tuyến, không phải nút gợi ý cả câu. AI đã làm sai, Minh yêu cầu bỏ nút AI.
    - Phát hiện các dialog sau khi chọn chức năng chưa được thiết kế và yêu cầu làm.
    - Hỏi rõ nguồn gốc màu (token chung của nhóm hay AI tự đề xuất) trước khi chấp nhận.
    - Duyệt hook để Codex chạy được; quyết định giao Codex sửa lỗi review rồi cho Claude review lại.
    - Quyết định chiến lược nhánh (từ `dev`, gộp `main` để có `tokens.css`), không commit 2 file docs không liên quan.
    - Yêu cầu bỏ dòng co-author của AI khỏi commit; chọn force push thay vì xóa nhánh sau khi được giải thích hệ quả.
    - Chuyển trạng thái các task trên GitHub Project sang In review.
- **Minh chứng:** spec và báo cáo của worker trong `docs/ai-evidence/member2_24127079/` (T1, T2); ảnh giao diện trong `docs/screenshots/user/`. Lịch sử prompt có mốc giờ: [session-2026-11-04-prompts.md](../ai-evidence/member2_24127079/session-2026-11-04-prompts.md). Ảnh chụp màn hình phiên chat: [Minh bổ sung nếu nhóm yêu cầu ảnh].

### Phiên làm việc #002: CI build check (#31) và lộ trình học
- **Thời gian truy cập:** 2026-11-04, từ 22:12 (giờ Việt Nam).
- **Công cụ, phiên bản & nền tảng:** Claude Code, model Claude Opus 5.5, CLI trên Windows.
- **Mục đích sử dụng:** Đối chiếu workflow CI có sẵn với checklist #31, bổ sung phần còn thiếu; lập lộ trình học các kiến thức đã dùng trong đồ án.
- **Câu prompt đã dùng:**
  > "CI làm theo task AnhPham giao cho tôi đi, ... về AI-LOG, sau khi liệt kê danh sách lộ trình để tôi học những gì mà tôi đã hiện hiện cùng kiến thức cần đạt và checklist learning path thì hãy cập nhật các phần TODO của tôi về AI-LOG thông qua phiên trò truyện"
  > "CI task cho tôi có cần phải update thêm gì không"
- **Nội dung do AI tạo ra:**
  - Nhận định `ci.yml` (AnhPham tạo ở PR #32/#33) đã đạt 4/5 mục của #31; thêm chú thích "build check, chưa có test nghiệp vụ" và đổi tên bước build (PR #35, nhánh `ci/build-check-note`).
  - Soạn lộ trình học `LEARNING-PATH.md` (kiến thức cần đạt và checklist theo từng phần đã làm và các issue V2).
  - Soạn bản nháp các mục tự đánh giá bên dưới từ nội dung phiên trò chuyện.
- **Nội dung sinh viên tự thực hiện & kiểm chứng:**
  - CI của PR #35 chạy xanh trên GitHub Actions. CI chỉ kiểm tra biên dịch, không kiểm tra nghiệp vụ.
  - Minh xác nhận phân công #31 với AnhPham và đưa task sang In review.
- **Minh chứng:** PR #35; [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-prompts.md).

### Phiên làm việc #003: Đọc quy định AI và thiết lập quy trình
- **Thời gian truy cập:** 2026-11-04, 21:02–21:13 (giờ Việt Nam).
- **Công cụ, phiên bản & nền tảng:** Claude Code, model Claude Opus 5.5, CLI trên Windows.
- **Mục đích sử dụng:** Chuyển thông báo và file quy định AI của thầy vào tài liệu tham khảo; thiết lập quy tắc làm việc giữa Claude (điều phối) và Codex (thực thi); xem tiến độ các issue được giao.
- **Câu prompt đã dùng:** xem 6 prompt đầu (21:02–21:13) trong [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-prompts.md).
- **Nội dung do AI tạo ra:** bản chữ của PDF quy định AI, file hướng dẫn cho AI (`CLAUDE.md`, `AGENTS.md`, mẫu task), bảng tiến độ issue. Các file hướng dẫn này là file cá nhân, không nộp.
- **Nội dung sinh viên tự thực hiện & kiểm chứng:** Minh cung cấp thông báo và PDF của thầy; chọn quy tắc dùng skill (thêm taste skill, luôn bật caveman và ponytail); đối chiếu tiến độ với GitHub Project.

### Phiên làm việc #004: Tài liệu học theo lộ trình
- **Thời gian truy cập:** 2026-11-04, 23:52–23:57 và 2026-11-05, 20:42 (giờ Việt Nam; mốc giờ lấy từ transcript).
- **Công cụ, phiên bản & nền tảng:** Claude Code, model Claude Opus 5.5, CLI trên Windows.
- **Mục đích sử dụng:** Giải thích từng mục trong `LEARNING-PATH.md` dựa trên code thật của dự án để Minh tự học, chuẩn bị vấn đáp V1 và nền cho V2; cập nhật AI log.
- **Câu prompt đã dùng:**
  > "Hỗ trợ tôi đọc và tìm hiểu hết LEARNING-PATH.md"
  > "tạo thành 1 file để tôi đọc đi"
  > "tôi đã học xong learning guide rồi, hãy điền cho tôi các field tôi còn thiếu trên AI-LOG và commit push"
- **Nội dung do AI tạo ra:**
  - `LEARNING-GUIDE.md`: giải thích mục 1.1–2.5 kèm số dòng code trong `MainChatController.java`, `main-chat.fxml`, `user-style.css`, `ci.yml`, `TLSUtil.java`; ví dụ mẫu (cell factory, server echo đa luồng, DDL `messages`, `PreparedStatement`, lệnh `keytool`). Ví dụ Giai đoạn 2 là code minh họa, chưa chạy thử.
  - AI phát hiện số bo góc bong bóng trong `LEARNING-PATH.md` (`16 16 4 16`) không khớp CSS hiện tại (`18 18 6 18`, `18 18 18 6`).
  - Mục phiên #004 trong log này và file lịch sử prompt.
- **Nội dung sinh viên tự thực hiện & kiểm chứng:**
  - Minh yêu cầu tài liệu học và tự đọc `LEARNING-GUIDE.md`; Minh tự khai báo đã học xong ngày 2026-11-05.
  - Việc tự làm bài tập và tick checklist trong `LEARNING-PATH.md`: [Minh tự điền].
- **Minh chứng:** [LEARNING-GUIDE.md](../ai-evidence/member2_24127079/LEARNING-GUIDE.md); [lịch sử prompt](../ai-evidence/member2_24127079/session-2026-11-04-05-prompts.md).

---

## PHẦN TỰ ĐÁNH GIÁ: BẢN THÂN ĐÃ NÂNG CẤP ĐƯỢC GÌ NHỜ DÙNG AI?
> **Bản nháp do AI soạn từ phiên trò chuyện ngày 2026-11-04. Minh cần đọc, sửa và viết lại bằng lời của mình, xóa dòng này sau khi xác nhận.** Danh sách kiến thức chi tiết và checklist tự kiểm tra nằm trong lộ trình học cá nhân.

1. **Kiến thức kỹ thuật mới đã lĩnh hội được:**
   - Cách FXML nối với controller (`fx:id`, `onAction`), cách `ListView` dùng cell factory, cách `ObservableList.filtered` làm tìm kiếm và lọc.
   - JavaFX CSS dùng looked-up color thay cho biến CSS; vì sao nên lấy màu từ `tokens.css` chung của nhóm.
   - `Dialog`/`Alert` và `showAndWait()`; lý do không được gọi `showAndWait()` trong animation.
   - Git: nhánh tính năng từ `dev`, merge khi `dev` thiếu file của `main`, viết lại commit và `--force-with-lease`, vì sao xóa nhánh sẽ đóng PR.
   - CI trên GitHub Actions chỉ là build check; CI xanh không có nghĩa nghiệp vụ đúng.
2. **Kỹ năng đã cải thiện:**
   - Đánh giá giao diện bằng mắt và nêu yêu cầu sửa cụ thể thay vì chấp nhận bản đầu tiên AI đưa ra.
   - Đọc báo cáo review (7 phát hiện của Codex), phân loại cái nào cần sửa ngay, cái nào để V2.
   - Kiểm tra lại nguồn gốc thông tin AI đưa ra (màu do nhóm quyết định hay do AI gợi ý) trước khi dùng.
3. **Giá trị thời gian tiết kiệm được:**
   - Phần dựng giao diện, chụp 16 ảnh và review chéo hoàn thành trong một buổi tối. Thời gian còn lại dành để học theo lộ trình: hiểu từng phần code đã nộp cho vấn đáp, sau đó Socket đa luồng, TLS và thiết kế bảng `messages` cho V2.
