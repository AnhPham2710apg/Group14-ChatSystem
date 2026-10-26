# HƯỚNG DẪN ĐÓNG GÓP & QUY CHUẨN LÀM VIỆC NHÓM (CONTRIBUTING GUIDE)
**Đồ án:** Hệ thống Chat (Chat System) | **Học phần:** Lập trình ứng dụng Java (LTUDJ)  
**Nhóm thực hiện:** Nhóm 14 | **Lớp:** 24KTPM2 - Khoa CNTT, HCMUS  

Tài liệu này là cẩm nang hướng dẫn dành cho cả 3 thành viên Nhóm 14 khi làm việc với mã nguồn, Git/GitHub, và tuân thủ quy chế học thuật của giảng viên.

---

## 1. THIẾT LẬP MÔI TRƯỜNG & CHẠY BẮT ĐẦU (QUICKSTART)

### Yêu cầu cài đặt trên máy cá nhân:
1. **JDK 21 LTS:** Đảm bảo `java -version` và `javac -version` hiển thị phiên bản 21.
2. **JavaFX 21:** Đã được tích hợp sẵn trong thư mục `lib/javafx-sdk-21.0.2/` của dự án (không cần cài thêm).
3. **PostgreSQL 16:** 
   - Đã cài đặt dịch vụ PostgreSQL cục bộ (cổng 5432, user `postgres`, pass `postgres`), **hoặc**
   - Chạy lệnh Docker: `docker compose up -d` tại thư mục gốc của dự án.
   - Khởi tạo bảng: Chạy script `script/01_create_database_postgres.sql` và nạp dữ liệu `script/02_dummy_data_postgres.sql`.

### Các lệnh kiểm tra và khởi chạy (thư mục `scripts/`):
- **Biên dịch:** Chạy `scripts\compile.bat` (kết quả class xuất ra thư mục `bin/`).
- **Chạy Server Socket (TLS):** Chạy `scripts\run-server.bat` (lắng nghe cổng 8814).
- **Chạy Giao diện Người dùng:** Chạy `scripts\run-user.bat`.
- **Chạy Giao diện Quản trị viên:** Chạy `scripts\run-admin.bat`.

---

## 2. CHIẾN LƯỢC PHÂN CHIA TRACK TRÁNH XUNG ĐỘT (MODULARITY)

Để hạn chế tối đa xung đột mã nguồn (Merge Conflicts), dự án được phân chia thành 3 track độc lập:

| Thành viên | Track phụ trách | Phạm vi thư mục & File chính |
| :--- | :--- | :--- |
| **Nguyễn Văn An** (24127014) | **Track 1:** Server Core, Socket TLS, DB PostgreSQL | `com.group14.server.*`<br>`com.group14.common.security.*`<br>`script/` |
| **Trần Thị Bình** (24127015) | **Track 2:** Giao diện User Client, Chat Realtime, AI Suggestion | `com.group14.user.*`<br>`resources/.../user/` |
| **Lê Văn Cường** (24127016) | **Track 3:** Giao diện Admin Dashboard, Thống kê Biểu đồ, Bạn của bạn | `com.group14.admin.*`<br>`resources/.../admin/` |

> [!IMPORTANT]
> Thư mục `com.group14.common` (chứa Model, Config chung) là tài nguyên dùng chung. Bất kỳ ai muốn sửa đổi `common` phải trao đổi trước với cả nhóm.

---

## 3. CHIẾN LƯỢC PHÂN NHÁNH GIT (GIT BRANCHING MODEL)

```mermaid
gitGraph
   commit id: "Init Starter Code"
   branch dev
   checkout dev
   commit id: "Setup dev branch"
   branch feature/track1-socket
   commit id: "feat(server): socket listener"
   checkout dev
   merge feature/track1-socket
   branch feature/track2-chat-ui
   commit id: "feat(user): layout chat room"
   checkout dev
   merge feature/track2-chat-ui
   checkout main
   merge dev id: "Release Final Submission" tag: "v1.0-final"
```

### Quy tắc các nhánh:
1. **`main` (Protected):**
   - Chỉ chứa code ổn định, sạch sẽ, đã kiểm thử toàn diện và sẵn sàng đóng gói nộp bài.
   - **Tuyệt đối không commit trực tiếp vào `main`.**
2. **`dev` (Development):**
   - Nhánh tích hợp chung của nhóm. Tất cả tính năng sau khi kiểm tra xong sẽ được merge vào đây.
3. **Nhánh tính năng (`feature/...` hoặc `fix/...`):**
   - Được tạo nhánh mới từ `dev`: `git checkout dev && git pull && git checkout -b feature/track...`
   - Cú pháp đặt tên nhánh:
     - `feature/track1-tls-handshake`
     - `feature/track2-user-chat-room`
     - `feature/track3-admin-statistics`
     - `fix/track1-db-connection-leak`

---

## 4. QUY CHUẨN COMMIT (CONVENTIONAL COMMITS)

Mỗi commit phải có ý nghĩa rõ ràng, tuân thủ định dạng:
`type(scope): mô tả ngắn gọn về thay đổi`

### Các loại `type` chuẩn:
- `feat`: Thêm tính năng mới (ví dụ: `feat(user): add real-time message sending via socket`).
- `fix`: Sửa lỗi chương trình (ví dụ: `fix(server): handle client sudden disconnection gracefully`).
- `docs`: Cập nhật tài liệu hoặc nhật ký AI (ví dụ: `docs(ai): update member2 ai-log and add screenshot 003`).
- `style`: Chỉnh sửa FXML hoặc CSS mà không đổi logic (ví dụ: `style(admin): adjust table padding and fonts`).
- `refactor`: Tái cấu trúc code mà không thay đổi chức năng (ví dụ: `refactor(db): extract UserDAO interface`).
- `test`: Thêm hoặc cập nhật mã kiểm thử (ví dụ: `test(security): add test script for TLS handshake`).

---

## 5. QUY TRÌNH TẠO PULL REQUEST (PR) & CODE REVIEW

Khi hoàn thành một tính năng trên nhánh cá nhân, thành viên thực hiện quy trình sau:

1. **Kiểm tra trước khi đẩy code:**
   - Chạy `scripts\compile.bat` và đảm bảo **0 lỗi biên dịch**.
   - Chạy thử ứng dụng để chắc chắn không bị crash giao diện.
2. **Đẩy nhánh lên GitHub:**
   ```bash
   git push -u origin feature/track[X]-ten-tinh-nang
   ```
3. **Mở Pull Request vào nhánh `dev` trên GitHub:**
   - Tiêu đề PR: `[Track X] Tên tính năng ngắn gọn`
   - Nội dung PR phải điền theo mẫu sau:
     ```markdown
     ### 1. Mục tiêu công việc
     - Hiện thực chức năng ...

     ### 2. Các file thay đổi chính
     - File A, File B...

     ### 3. Kết quả kiểm thử
     - Đã chạy compile.bat thành công: Có
     - Đã test chức năng chạy ổn định: Có

     ### 4. Khai báo sử dụng AI (Tuân thủ Quy định Thầy Thanh)
     - Task này có dùng AI không? (Có / Không)
     - Nếu có, AI hỗ trợ việc gì? (Tư vấn thuật toán / Tra cứu cú pháp / Debug...)
     - Bằng chứng ảnh đã lưu tại: docs/ai-evidence/memberX_mssv/screenshot-XXX.png
     - Đã cập nhật file docs/ai-logs/memberX_... chưa? (Rồi / Chưa)
     - Bản thân học/nâng cấp được gì qua task này?
     ```
4. **Code Review:**
   - Phải có ít nhất **1 thành viên khác trong nhóm** vào xem code, chạy thử và bấm **Approve** thì mới được merge vào `dev`.
   - Nếu có xung đột (conflict), thành viên phụ trách phải pull `dev` về nhánh của mình để giải quyết trước khi merge.

---

## 6. QUY TẮC SỬ DỤNG AI & HOÀN THIỆN README.MD KHI NỘP BÀI

1. **Ghi chép liên tục trong suốt quá trình làm đồ án:**
   - Mỗi lần trao đổi với AI để giải quyết vấn đề kỹ thuật: Chụp ảnh màn hình lưu vào `docs/ai-evidence/member[X]_[mssv]/`.
   - Ghi lại vào file cá nhân `docs/ai-logs/member[X]_[mssv]_[tentat]-ai-log.md`.
2. **Hiểu sâu mã nguồn của mình:**
   - Bạn chịu trách nhiệm giải thích từng dòng code mà AI gợi ý khi Thầy vấn đáp trực tiếp.
3. **Cập nhật báo cáo trước hạn nộp bài:**
   - Mở file `README.md` tại thư mục gốc của đồ án.
   - Sao chép và tóm tắt phần nội dung từ file log cá nhân vào mục **4.1, 4.2 hoặc 4.3** tương ứng trong `README.md`.
   - Kiểm tra đường dẫn ảnh minh chứng hiển thị chính xác.
4. **Đóng gói nộp bài:**
   - Nén toàn bộ thư mục dự án thành file `.zip`.
   - **Tuyệt đối đảm bảo file `README.md` nằm tại thư mục gốc trong file zip nộp bài**. (Không có file này sẽ bị mặc định tính là không dùng AI, và nếu phát hiện có dấu vết AI sẽ bị đánh trượt môn theo quy chế chống gian lận học thuật).
