# QUY CHUẨN ĐẶT TÊN DỰ ÁN (NAMING CONVENTIONS) - NHÓM 14

Nhằm đảm bảo tính đồng bộ, sạch đẹp và chuyên nghiệp trong quá trình phối hợp Git giữa 3 thành viên, toàn bộ nhóm thống nhất tuân theo quy chuẩn sau:

---

## 1. QUY CHUẨN THƯ MỤC & FILE TÀI LIỆU (DOCS & AI)

| Hạng mục | Quy chuẩn đặt tên | Ví dụ cụ thể |
| :--- | :--- | :--- |
| **Thư mục Nhật ký AI** | `docs/ai-logs/` | Chứa file log của từng thành viên |
| **File Log thành viên** | `member[STT]_[MSSV]_[TenKhongDau]-ai-log.md` | `member1_24127014_an-ai-log.md`<br>`member2_24127015_binh-ai-log.md`<br>`member3_24127016_cuong-ai-log.md` |
| **Thư mục Bằng chứng** | `docs/ai-evidence/member[STT]_[MSSV]/` | `docs/ai-evidence/member1_24127014/` |
| **File Ảnh Screenshot** | `screenshot-[STT3So]-[TenTinhNang].png` | `screenshot-001-tls-setup.png`<br>`screenshot-002-postgres-schema.png`<br>`screenshot-003-chat-bubble.png` |
| **Đường dẫn ảnh trong file log** | Dùng link tương đối từ thư mục `ai-logs/` | `![Minh chứng](../ai-evidence/member1_24127014/screenshot-001-tls-setup.png)` |
| **Đường dẫn ảnh trong README.md** | Dùng link tương đối từ thư mục gốc | `![Minh chứng](docs/ai-evidence/member1_24127014/screenshot-001-tls-setup.png)` |

---

## 2. QUY CHUẨN GIT (BRANCH & COMMIT MESSAGE)

### A. Tên nhánh (Branch Naming)
Mọi tính năng mới đều phải rẽ nhánh từ `dev`:
- Định dạng: `<loai-nhanh>/track[X]-[ten-tinh-nang-ngan-gon]`
- Ví dụ:
  - `feature/track1-tls-socket-server` (Nguyễn Văn An)
  - `feature/track2-user-chat-room` (Trần Thị Bình)
  - `feature/track3-admin-statistics` (Lê Văn Cường)
  - `fix/track1-socket-disconnect-nullpointer`

### B. Thông điệp Commit (Conventional Commits)
- Cú pháp: `<type>(<scope>): <mô tả ngắn>`
- Các loại `type`:
  - `feat`: Thêm tính năng mới (ví dụ: `feat(server): add TLS handshake with keystore.p12`)
  - `fix`: Sửa lỗi (ví dụ: `fix(chat): fix autoscroll issue on new message`)
  - `docs`: Cập nhật tài liệu / AI-log (ví dụ: `docs(ai): update member1 AI-log and screenshots`)
  - `style`: Thay đổi giao diện CSS (ví dụ: `style(user): adjust chat input padding`)
  - `refactor`: Tái cấu trúc code (ví dụ: `refactor(dao): clean user query in PostgreSQL`)
  - `test`: Kiểm thử (ví dụ: `test(auth): add unit test for password hashing`)

---

## 3. QUY CHUẨN MÃ NGUỒN JAVA (JAVA CODING STANDARDS)
- **Tên Package:** Chữ thường toàn bộ: `com.group14.server`, `com.group14.user`, `com.group14.admin`, `com.group14.common`.
- **Tên Class / Interface:** `PascalCase` (danh từ): `ServerMain`, `TLSUtil`, `UserApp`, `AdminDashboardController`.
- **Tên Method:** `camelCase` (động từ): `sendMessage()`, `handleUnlockUser()`, `createSSLServerSocket()`.
- **Tên Biến:** `camelCase` (rõ nghĩa, tránh viết tắt khó hiểu): `currentUser`, `chatTargetName`.
- **Tên Hằng số:** `UPPER_SNAKE_CASE`: `DEFAULT_PORT`, `TLS_ENABLED`.
- **File Giao diện FXML:** `kebab-case.fxml`: `main-chat.fxml`, `admin-dashboard.fxml`.
