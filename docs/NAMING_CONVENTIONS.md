# QUY CHUẨN ĐẶT TÊN DỰ ÁN (NAMING CONVENTIONS) - NHÓM 14

Nhằm đảm bảo tính đồng bộ, sạch đẹp và chuyên nghiệp trong quá trình phối hợp Git giữa 3 thành viên, toàn bộ nhóm thống nhất tuân theo quy chuẩn sau:

---

## 1. Quy chuẩn Thư mục & File Tài liệu (Docs & AI)

| Hạng mục | Quy chuẩn đặt tên | Ví dụ cụ thể |
| :--- | :--- | :--- |
| **Thư mục Nhật ký AI** | `docs/ai-logs/` | Chứa file log của từng thành viên |
| **File Log thành viên** | `member[STT]_[MSSV]_[TenKhongDau]-ai-log.md` | `member1_24127014_an-ai-log.md`<br>`member2_24127015_binh-ai-log.md`<br>`member3_24127016_cuong-ai-log.md` |
| **Thư mục Bằng chứng** | `docs/ai-evidence/member[STT]_[MSSV]_[TenKhongDau]/` | `docs/ai-evidence/member1_24127014_an/` |
| **File Ảnh Screenshot** | `screenshot-[STT3So]-[TenTinhNang]-[YYYYMMDD].png` | `screenshot-001-setup-tls-20261026.png`<br>`screenshot-002-postgres-dao-20261027.png`<br>`screenshot-003-chat-bubble-20261028.png` |
| **Đường dẫn link trong MD** | Dùng link tương đối từ thư mục `ai-logs/` | `![Minh chứng](../ai-evidence/member1_24127014_an/screenshot-001-setup-tls-20261026.png)` |

---

## 2. Quy chuẩn Git (Branch & Commit Message)

### A. Tên nhánh (Branch Naming)
Mọi tính năng mới đều phải tạo nhánh từ `main`, không commit trực tiếp vào `main`:
- Định dạng: `<loai-nhanh>/<track>/<ten-tinh-nang-ngan-gon>`
- Ví dụ:
  - `feature/track1/tls-socket-server` (Thành viên làm Backend/TLS)
  - `feature/track2/user-chat-bubble` (Thành viên làm Giao diện User)
  - `feature/track3/admin-postgres-charts` (Thành viên làm Admin/Thống kê)
  - `bugfix/track1/socket-disconnect-nullpointer`

### B. Thông điệp Commit (Conventional Commits)
- Cú pháp: `<type>(<scope>): <mô tả ngắn bằng tiếng Anh hoặc tiếng Việt không dấu>`
- Các loại `type`:
  - `feat`: Thêm tính năng mới (ví dụ: `feat(server): add TLS handshake with keystore.p12`)
  - `fix`: Sửa lỗi (ví dụ: `fix(chat): fix autoscroll issue on new message`)
  - `docs`: Cập nhật tài liệu / AI-log (ví dụ: `docs(ai): update member1 AI-log and screenshots`)
  - `style`: Thay đổi giao diện CSS (ví dụ: `style(user): apply Cupertino theme to chat input`)
  - `refactor`: Tái cấu trúc code (ví dụ: `refactor(dao): migrate user query to PostgreSQL`)

---

## 3. Quy chuẩn Mã nguồn Java (Java Naming Conventions)
- **Tên Package:** Chữ thường toàn bộ, phân tầng rõ: `com.group14.server.network`, `com.group14.common.models`.
- **Tên Class / Interface:** `PascalCase` (danh từ): `UserSocketClient`, `DatabaseConnection`, `MessageDAO`.
- **Tên Method:** `camelCase` (động từ): `sendMessage()`, `authenticateUser()`, `findFriendsOfFriends()`.
- **Tên Hằng số:** `UPPER_SNAKE_CASE`: `DEFAULT_PORT`, `MAX_RETRIES`.
- **File Giao diện FXML:** `kebab-case.fxml`: `main-chat.fxml`, `admin-dashboard.fxml`.
