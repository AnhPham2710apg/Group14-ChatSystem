# BỘ QUY TẮC SỬ DỤNG TRÍ TUỆ NHÂN TẠO (AI USAGE RULES) - NHÓM 14
**Học phần:** Lập trình ứng dụng Java (LTUDJ) | **Lớp:** 24KTPM2  
**Khoa:** Công nghệ Thông tin, Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM  
**Giảng viên:** ThS. Hồ Tuấn Thanh  

---

## I. NGUYÊN TẮC CỐT LÕI (Dựa trên thông báo của Giảng viên)
> *"Không thể cấm các bạn dùng AI được. Nên dùng AI với mục tiêu để nâng cấp bản thân, chứ không đơn thuần là giải bài tập nhanh... Đọc hiểu những gì AI phát sinh ra. Chịu trách nhiệm trên những gì AI phát sinh ra."*

Tất cả thành viên Nhóm 14 phải tuân thủ nghiêm ngặt 4 nguyên tắc:
1. **Minh bạch tuyệt đối (Transparency):** Mọi tương tác với AI (ChatGPT, Claude, Gemini, Copilot...) có liên quan đến đồ án đều phải được ghi lại nhật ký (prompt, phản hồi, bằng chứng ảnh chụp).
2. **Hiểu sâu & Chịu trách nhiệm (Understanding & Accountability):** Tuyệt đối không sao chép máy móc bất kỳ đoạn mã nào mà bản thân không hiểu cặn kẽ. Từng thành viên phải bảo vệ và giải thích được 100% dòng code của mình khi giảng viên vấn đáp trực tiếp.
3. **Mục tiêu Nâng cấp Bản thân (Self-Upgrade):** AI được sử dụng như một người trợ giảng (tư vấn kiến trúc, gợi ý tối ưu thuật toán, tra cứu API, phát hiện lỗ hổng). Thời gian tiết kiệm được phải dùng để tự học, nghiên cứu sâu hơn về bảo mật TLS, cơ chế phân tán, giải thuật đồ thị và thiết kế phần mềm.
4. **Không nộp là Cheating:** Trong file zip nộp bài bắt buộc phải có file `README.md` tại thư mục gốc tổng hợp việc sử dụng AI. Nếu không có file này, giảng viên mặc định nhóm không dùng AI, và nếu phát hiện có dấu vết AI sẽ bị tính là gian lận (**0 điểm cho toàn bộ học phần**).

---

## II. DANH MỤC ĐƯỢC PHÉP VÀ BỊ CẤM

### 1. Hành vi ĐƯỢC PHÉP:
- Tra cứu tài liệu, hỏi đáp thuật toán (ví dụ: cơ chế bắt tay TLS trong Java, thuật toán duyệt đồ thị BFS, cơ chế mã hóa AES-GCM).
- Gợi ý cấu trúc tổ chức mã nguồn (MVC, DAO pattern, Clean Architecture).
- Kiểm tra lỗi (debugging), gợi ý tối ưu hóa hiệu năng câu truy vấn SQL hoặc luồng Socket.
- Hỗ trợ soát lỗi chính tả, cải thiện câu từ trong báo cáo kỹ thuật.
- Sinh tập dữ liệu thử nghiệm giả lập nhỏ (Mock Data) để kiểm thử chức năng.

### 2. Hành vi NGHIÊM CẤM TUYỆT ĐỐI:
- Yêu cầu AI viết tự động toàn bộ ứng dụng hoặc toàn bộ file nghiệp vụ mà không qua chỉnh sửa, kiểm thử.
- Sao chép nguyên văn mã nguồn từ AI mà không chạy thử, không hiểu logic.
- Dùng AI viết toàn bộ nội dung báo cáo hoặc làm giả kết quả thử nghiệm.
- Xóa lịch sử, làm sai lệch hoặc làm giả bằng chứng sử dụng AI trong thư mục `ai-evidence/`.

---

## III. QUY TRÌNH THỰC HIỆN CỦA MỖI THÀNH VIÊN
1. **Trước khi làm việc:** Mở file log cá nhân trong `docs/ai-logs/member[X]_[mssv]_[tentat]-ai-log.md`.
2. **Trong khi trao đổi với AI:** 
   - Chụp ảnh màn hình các câu prompt và kết quả quan trọng.
   - Lưu ảnh vào thư mục `docs/ai-evidence/member[X]_[mssv]_[tentat]/` theo quy chuẩn đặt tên.
3. **Sau khi hoàn thành task:**
   - Ghi lại bản tóm tắt vào file log: Mục đích, phần AI hỗ trợ, phần tự tay làm & kiểm chứng, và **đặc biệt là bài học/kiến thức mình đã nâng cấp được**.
   - Dẫn link Markdown tương đối tới file ảnh chụp màn hình trong `ai-evidence/`.
4. **Trước khi nộp bài:** Các thành viên rà soát lại nhật ký cá nhân trong thư mục `docs/ai-logs/` và cập nhật/tổng hợp phần báo cáo sử dụng AI của mình vào mục tương ứng trong file `README.md` ở thư mục gốc của dự án trước khi đóng gói nộp bài.
