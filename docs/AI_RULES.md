# BỘ QUY TẮC SỬ DỤNG TRÍ TUỆ NHÂN TẠO (AI USAGE RULES) - NHÓM 14
**Học phần:** Lập trình ứng dụng Java (LTUDJ) | **Lớp:** 24KTPM2  
**Khoa:** Công nghệ Thông tin, Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM  
**Giảng viên:** ThS. Hồ Tuấn Thanh  

---

> Cập nhật 14/11/2026 theo xác nhận chủ repo: evidence AI văn bản được chấp nhận; có thể dùng `.md`/`.txt` chứa prompt và kết quả thay ảnh chat. Ghi rõ nguyên văn/trích chọn/tóm tắt, nguồn và timestamp chưa có. Ảnh là tùy chọn bổ sung; ảnh lịch sử commit V1 #28 là yêu cầu riêng. Đây là cập nhật quy ước theo chỉ đạo người dùng, không thay nội dung trích dẫn giảng viên bên dưới.

## I. NGUYÊN TẮC CỐT LÕI (Dựa trên thông báo chính thức của Giảng viên)
> *"Không thể cấm các bạn dùng AI được.*  
> *Nên dùng AI với mục tiêu để nâng cấp bản thân, chứ không đơn thuần là giải bài tập nhanh. Khi có AI, bạn làm việc nhanh hơn, có thời gian dư ra, bạn dành một ít để nghỉ ngơi cho bản thân và dành thời gian còn lại để nâng cấp bản thân, thể hiện ngay chính trong các bài tập, trong seminar và project.*  
> *Đọc hiểu những gì AI phát sinh ra.*  
> *Chịu trách nhiệm trên những gì AI phát sinh ra...*  
> *Các bạn viết tất cả vào 1 file README.md và nộp trong file zip nộp bài. Nếu trong file zip không có file README.md, các thầy sẽ xem như bạn không dùng AI, nhưng khi đó, nếu phát hiện ra, các bạn sẽ được tính là cheating trong môn học."*

Tất cả thành viên Nhóm 14 phải tuân thủ nghiêm ngặt 4 nguyên tắc:
1. **Minh bạch tuyệt đối (Transparency):** Mọi tương tác với AI (ChatGPT, Claude, Gemini, Copilot...) có liên quan đến đồ án đều phải được ghi lại nhật ký (câu hỏi/prompt, phản hồi/kết quả, minh chứng văn bản hoặc ảnh).
2. **Hiểu sâu & Chịu trách nhiệm (Understanding & Accountability):** Tuyệt đối không sao chép máy móc bất kỳ đoạn mã nào mà bản thân không hiểu cặn kẽ. Từng thành viên phải bảo vệ và giải thích được 100% dòng code của mình khi giảng viên vấn đáp trực tiếp.
3. **Mục tiêu Nâng cấp Bản thân (Self-Upgrade):** AI được sử dụng như một người trợ giảng (tư vấn kiến trúc, gợi ý tối ưu thuật toán, tra cứu API, phát hiện lỗi). Thời gian tiết kiệm được phải dùng để tự học, nghiên cứu sâu hơn về giao thức TLS, cơ chế đa luồng Socket, thiết kế cơ sở dữ liệu và giải thuật đồ thị.
4. **Bắt buộc có file README.md khi nộp bài:** Trong file zip nộp bài bắt buộc phải có file `README.md` tại thư mục gốc tổng hợp việc sử dụng AI. Nếu không có file này, nhóm sẽ bị tính là không dùng AI, và nếu phát hiện có dấu vết AI sẽ bị tính là gian lận (**0 điểm cho toàn bộ môn học**).

---

## II. DANH MỤC HÀNH VI ĐƯỢC PHÉP VÀ BỊ CẤM

### 1. Hành vi ĐƯỢC PHÉP:
- Tra cứu tài liệu, hỏi đáp thuật toán (ví dụ: cơ chế bắt tay TLS trong Java qua `SSLServerSocket`, thuật toán duyệt bạn bè BFS, cơ chế mã hóa mật khẩu BCrypt).
- Gợi ý cấu trúc tổ chức mã nguồn (MVC, DAO pattern, Clean Code).
- Kiểm tra lỗi (debugging), gợi ý tối ưu hóa hiệu năng câu truy vấn SQL hoặc luồng Socket.
- Hỗ trợ soát lỗi chính tả, cải thiện câu từ trong báo cáo kỹ thuật.
- Sinh tập dữ liệu thử nghiệm giả lập nhỏ (Mock Data) để kiểm thử chức năng ban đầu.

### 2. Hành vi NGHIÊM CẤM TUYỆT ĐỐI:
- Yêu cầu AI viết tự động toàn bộ ứng dụng hoặc toàn bộ file nghiệp vụ mà không qua chỉnh sửa, kiểm thử.
- Sao chép nguyên văn mã nguồn từ AI mà không chạy thử, không hiểu logic.
- Dùng AI viết toàn bộ nội dung báo cáo hoặc làm giả kết quả thử nghiệm.
- Xóa lịch sử, làm sai lệch hoặc làm giả bằng chứng sử dụng AI trong thư mục `ai-evidence/`.

---

## III. QUY TRÌNH THỰC HIỆN CỦA MỖI THÀNH VIÊN
1. **Trước khi làm việc:** Mở file log cá nhân trong `docs/ai-logs/member[X]_[mssv]_[tentat]-ai-log.md`.
2. **Trong khi trao đổi với AI:** 
   - Lưu prompt/kết quả bằng `.md`/`.txt` hoặc ảnh thật; phân biệt nguyên văn với tóm tắt.
   - Lưu trong `docs/ai-evidence/member[X]_[mssv]/`; dùng `session-YYYY-MM-DD-prompts.md`, `task.md`, `result.md` hoặc ảnh tùy chọn `screenshot-XXX-<mo-ta>.png`. Thiếu timestamp thì ghi rõ.
3. **Sau khi hoàn thành task:**
   - Ghi lại bản tóm tắt vào file log: Mục đích, phần AI hỗ trợ, phần tự tay làm & kiểm chứng, và **đặc biệt là bài học/kiến thức mình đã nâng cấp được**.
   - Dẫn link Markdown tương đối tới minh chứng văn bản/ảnh trong `ai-evidence/`.
4. **Khi tạo Pull Request:** Điền mục khai báo sử dụng AI trong PR template theo hướng dẫn tại [CONTRIBUTING.md](../CONTRIBUTING.md).
5. **Trước khi nộp bài:** Các thành viên rà soát lại nhật ký cá nhân trong thư mục `docs/ai-logs/` và cập nhật/tóm tắt phần báo cáo sử dụng AI của mình vào mục 4 tương ứng trong file `README.md` ở thư mục gốc của dự án trước khi nén zip.
