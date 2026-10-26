# HƯỚNG DẪN QUẢN LÝ DỰ ÁN VÀ PHỐI HỢP NHÓM (WORKFLOW GUIDE)
**Hệ thống phối hợp 3 công cụ:** GitHub (Code & PR) + GitHub Projects (Task Kanban) + Google Drive (Tài liệu Báo cáo)  
**Nhóm:** Nhóm 14 | **Lớp:** 24KTPM2  

---

## 1. GITHUB PROJECTS (QUẢN LÝ TIẾN ĐỘ & BẢNG KANBAN)
Toàn bộ việc phân chia công việc, giao việc và theo dõi tiến độ sẽ được nhóm quản lý tập trung trên **GitHub Projects**:
- **Bảng Kanban chuẩn gồm 4 cột:**
  1. **Todo (Cần làm):** Danh sách các tính năng, nhiệm vụ được bóc tách từ yêu cầu đồ án.
  2. **In Progress (Đang làm):** Task thành viên đang hiện thực trên nhánh tính năng riêng.
  3. **In Review (Kiểm tra chéo):** Đã tạo Pull Request vào nhánh `dev`, thành viên khác rà soát code và kiểm thử biên dịch.
  4. **Done (Hoàn thành):** Đã Approve, merge vào `dev` và thành viên đã ghi nhận đầy đủ nhật ký tại `docs/ai-logs/`.
- **Gán nhãn (Labels) phân loại:** `Backend`, `User Client`, `Admin Dashboard`, `Database`, `Security`, `Bug`, `Documentation`.
- **Giao việc (Assignee):** Từng task trên Kanban sẽ được gán người phụ trách trực tiếp trên GitHub Projects tùy theo tiến độ từng tuần.

---

## 2. GOOGLE DRIVE (LƯU TRỮ BÁO CÁO & TÀI NGUYÊN LỚN)
Google Drive phục vụ việc cộng tác soạn thảo tài liệu học thuật:
- **Soạn thảo đồng thời:** Lưu file Báo cáo Đồ án (Google Docs) để cả nhóm cùng viết nội dung, nhận xét và căn chỉnh định dạng theo mẫu của Khoa.
- **Tài nguyên truyền thông:** Lưu trữ video quay màn hình chạy demo hệ thống (dự phòng trường hợp đường truyền YouTube có trục trặc).
- **Tài liệu tham khảo:** Tập hợp các slide bài giảng, đề thi mẫu và tài liệu chuẩn từ ThS. Hồ Tuấn Thanh.

---

## 3. GITHUB (MÃ NGUỒN & MINH CHỨNG LIÊM CHÍNH HỌC THUẬT)
- Kho chứa toàn bộ mã nguồn Java 21, JavaFX 21, kịch bản SQL và cấu hình TLS.
- Theo dõi lịch sử làm việc trung thực thông qua commits và Pull Requests.
- Lưu trữ minh chứng sử dụng AI minh bạch tại `docs/ai-logs/` và `docs/ai-evidence/`, sẵn sàng tích hợp vào file `README.md` khi nộp bài.
