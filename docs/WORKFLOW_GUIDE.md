# HƯỚNG DẪN QUẢN LÝ DỰ ÁN VÀ PHỐI HỢP NHÓM (WORKFLOW GUIDE)
**Hệ thống phối hợp 3 công cụ:** GitHub (Code) + GitHub Projects (Task) + Google Drive (Docs)

---

## 1. GitHub Projects (Quản lý Tiến độ & Phân công)
Nhóm tạo một **GitHub Project (Board)** gắn liền với repository `Group14-ChatSystem`:
- **Bảng Kanban chuẩn gồm 4 cột:**
  1. **Todo (Cần làm):** Danh sách các tính năng được phân rã từ WBS.
  2. **In Progress (Đang làm):** Task thành viên đang code trên nhánh riêng.
  3. **In Review (Kiểm tra chéo):** Đã tạo Pull Request, thành viên khác rà soát code và kiểm thử.
  4. **Done (Hoàn thành):** Đã merge vào `main` và cập nhật xong `CHANGELOG.md` + `AI-LOG`.
- Mỗi Issue/Task gắn nhãn rõ ràng: `Track 1: Backend`, `Track 2: User Client`, `Track 3: Admin Client`.

---

## 2. Google Drive (Lưu trữ Báo cáo & Tài nguyên lớn)
- Google Drive dùng để:
  - Lưu file Word/PDF Báo cáo Đồ án V1 và V2 để cả nhóm cùng chỉnh sửa đồng thời (Google Docs).
  - Lưu trữ bản sao lưu (backup) các video quay màn hình demo YouTube.
  - Lưu trữ các tài liệu tham khảo bài giảng của thầy ThS. Hồ Tuấn Thanh.

---

## 3. GitHub (Mã nguồn & Bằng chứng Liêm chính)
- Kho chứa toàn bộ mã nguồn có thể chạy được.
- Chứa toàn bộ lịch sử commit minh chứng cho từng thành viên.
- Chứa thư mục `docs/ai-logs/` và `docs/ai-evidence/` phục vụ việc tổng hợp vào `README.md`.
