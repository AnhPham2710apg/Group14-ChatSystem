# ĐỒ ÁN CUỐI KỲ: HỆ THỐNG CHAT (CHAT SYSTEM) - NHÓM 14
**Học phần:** Lập trình ứng dụng Java (LTUDJ) | **Lớp:** 24KTPM2  
**Khoa:** Công nghệ Thông tin, Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM  
**Giảng viên phụ trách:** ThS. Hồ Tuấn Thanh  

---

## 1. THÔNG TIN THÀNH VIÊN NHÓM 14
1. **Phạm Nhựt Anh** - MSSV: 24127014 (Nhóm trưởng)  
2. **Nguyễn Tiến Minh** - MSSV: 24127079  
3. **Bùi Nguyễn Đăng Khoa** - MSSV: 24127421  

> *Kế hoạch phân công nhiệm vụ chi tiết và tiến độ từng giai đoạn được quản lý linh hoạt trên GitHub Projects của nhóm.*

---

## 2. NGĂN XẾP CÔNG NGHỆ CHÍNH THỨC (TECH STACK)
- **Giao diện (UI):** **JavaFX 21** + **Scene Builder** (chuẩn JavaFX Modena thuần, tương thích mọi phiên bản Scene Builder).
- **Backend:** **Java 21 LTS** thuần, kiến trúc MVC & DAO pattern.
- **Truyền thông mạng:** **Socket TCP có bảo mật TLS (TLSv1.3/TLSv1.2)** với chứng chỉ số PKCS12 tự ký đóng gói sẵn.
- **Cơ sở dữ liệu:** **PostgreSQL 16** (kết nối qua JDBC Driver `org.postgresql:postgresql:42.7.2`).
- **Quản lý dự án:** GitHub (Code & PR) + GitHub Projects (Bảng Kanban) + Google Drive (Tài liệu/Báo cáo).
- **Quản lý thư viện:** Maven 3.9+ (`pom.xml`).
- **Quy chuẩn làm việc nhóm:** Xem chi tiết tại [CONTRIBUTING.md](CONTRIBUTING.md).
- **Quy ước giao diện và CSS:** [UI-CSS-GUIDELINES.md](docs/UI-CSS-GUIDELINES.md) và token màu chung tại `src/main/resources/com/group14/common/styles/tokens.css`.
- **Phân chia vai trò và kế hoạch:** [Vai trò V1](docs/TEAM-ROLES-V1.md) · [Chuẩn bị họp](docs/HOP-NHOM-CHUAN-BI-NOP-LAN-1.md).

---

## 3. CẤU TRÚC THƯ MỤC VÀ FILE

| Đường dẫn | Mục đích |
|---|---|
| `src/main/java/com/group14/admin/` | Điểm khởi chạy và mã nguồn giao diện quản trị; `controllers/` chứa controller dashboard. |
| `src/main/java/com/group14/user/` | Điểm khởi chạy và mã nguồn giao diện người dùng; `controllers/` chứa controller chat. |
| `src/main/java/com/group14/server/` | `ServerMain.java`, điểm khởi chạy socket server. |
| `src/main/java/com/group14/common/` | Thành phần dùng chung: cấu hình, model và TLS security. |
| `src/main/resources/com/group14/` | FXML trong `admin/views/`, `user/views/`; CSS trong `admin/styles/`, `user/styles/`. Hiện có một dashboard Admin và một view chat User. |
| `src/main/resources/certs/` | Keystore PKCS12 dùng cho TLS trong môi trường hiện tại. |
| `script/01_create_database_postgres.sql` | DDL PostgreSQL; hiện tạo 7 bảng: `users`, `logins`, `friendships`, `spam_reports`, `chat_groups`, `group_members`, `messages`. |
| `script/02_dummy_data_postgres.sql` | Dữ liệu mẫu PostgreSQL. |
| `scripts/compile.bat` | Biên dịch bằng JDK/JavaFX cục bộ vào `bin/`. |
| `scripts/run-server.bat` | Chạy socket server. |
| `scripts/run-user.bat`, `scripts/run-admin.bat` | Chạy hai ứng dụng JavaFX. |
| `scripts/setup_project_issues.py` | Hỗ trợ thao tác GitHub Project; xem nội dung script trước khi chạy. |
| `config.properties` | Cấu hình chạy ở gốc: socket, DB và tích hợp ngoài. Không lưu secrets thật trong Git. |
| `release/config.properties` | Cấu hình trong khu vực chuẩn bị phát hành; rà soát trước khi đóng gói. |
| `docker-compose.yml` | Khai báo PostgreSQL 16, cổng 5432, volume và script khởi tạo. |
| `pom.xml` | Cấu hình Maven, Java 21, JavaFX và các dependency. |
| `lib/` | JavaFX SDK 21.0.2 và PostgreSQL JDBC dùng bởi script `.bat`. |
| `docs/` | Quy tắc AI, quy ước tên, workflow, kế hoạch nộp, vai trò và log/minh chứng AI. |
| `CONTRIBUTING.md` | Quy tắc nhánh, commit, pull request và đóng góp. |
| `bin/`, `target/` | Đầu ra build, bị `.gitignore` loại khỏi Git. |

> Repo hiện còn ở giai đoạn starter; một số controller và tính năng chưa hoàn thiện. Bảng trên mô tả file hiện có, không khẳng định các chức năng đã chạy đủ.

## 4. HƯỚNG DẪN KHỞI CHẠY HỆ THỐNG
1. **Khởi tạo Database PostgreSQL:**
   - Tạo database `chat_system_group14` trên PostgreSQL.
   - Chạy script `script/01_create_database_postgres.sql` để tạo 7 bảng hiện có.
   - Chạy script `script/02_dummy_data_postgres.sql` để nạp dữ liệu kiểm thử.
   *(Hoặc chạy `docker compose up -d` khi Docker daemon đang chạy. Compose đặt DB password là `postgrespassword`, còn `config.properties` hiện ghi `postgres`; cần đồng bộ hai giá trị để kết nối.)*
2. **Biên dịch toàn bộ hệ thống:**
   - Chạy file: `scripts/compile.bat`
3. **Chạy các ứng dụng:**
   - Mở Server Socket: `scripts/run-server.bat` (Lắng nghe cổng TLS 8814)
   - Mở Giao diện Người dùng: `scripts/run-user.bat`
   - Mở Giao diện Quản trị viên: `scripts/run-admin.bat`

---

## 5. PHỤ LỤC: BÁO CÁO SỬ DỤNG AI & QUÁ TRÌNH NÂNG CẤP BẢN THÂN
*(Tuân thủ nghiêm ngặt Quy định sử dụng AI của Khoa CNTT - HCMUS và thông báo của ThS. Hồ Tuấn Thanh)*

> **Quy định nộp bài:** Báo cáo sử dụng AI được tích hợp trực tiếp vào file `README.md` tại thư mục gốc của đồ án khi nộp bài. Nhật ký chi tiết và ảnh chụp minh chứng gốc của từng thành viên được duy trì độc lập tại `docs/ai-logs/` và `docs/ai-evidence/`.

---

### 4.1. Thành viên 1: Phạm Nhựt Anh - MSSV: 24127014 (Nhóm trưởng)
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member1_24127014_anh-ai-log.md](docs/ai-logs/member1_24127014_anh-ai-log.md)

#### Bảng tổng hợp các phiên làm việc với AI:
| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | Minh chứng |
| :---: | :---: | :---: | :--- | :--- |
| **#001** | 2026-10-26 14:00 | Google Gemini Assistant | Tư vấn kiến trúc TCP Socket bảo mật với TLS (SSLServerSocket) | [screenshot-001-tls-setup.png](docs/ai-evidence/member1_24127014/screenshot-001-tls-setup.png) |
| **#002** | 2026-10-26 14:45 | Google Gemini Assistant | Chuyển đổi mô hình CSDL từ MySQL sang PostgreSQL 16 (SERIAL, Index FTS) | [screenshot-002-postgres-schema.png](docs/ai-evidence/member1_24127014/screenshot-002-postgres-schema.png) |

#### Chi tiết các phiên làm việc tiêu biểu:
- **Phiên #001 (Thiết lập Socket TCP TLS):** 
  - *Prompt:* *"Tôi cần thiết lập Socket TCP có mã hóa TLS trong Java 21 bằng SSLServerSocket và SSLSocket sử dụng chứng chỉ tự ký PKCS12 (.p12)..."*
  - *AI hỗ trợ:* Gợi ý lệnh `keytool` tạo keystore PKCS12 và luồng khởi tạo `KeyStore`, `KeyManagerFactory`, `SSLContext`.
  - *Sinh viên tự làm & kiểm chứng:* Tự chạy lệnh tạo chứng chỉ vào `src/main/resources/certs/chat_keystore.p12` với mật khẩu riêng, viết `TLSUtil.java` dùng chung kèm cờ Dual-Mode trong `config.properties`, kiểm thử bắt tay TLS qua port `8814`.
  - *Minh chứng:* `docs/ai-evidence/member1_24127014/screenshot-001-tls-setup.png`
- **Phiên #002 (PostgreSQL Schema & FTS):**
  - *Prompt:* *"So sánh cú pháp bảng tin nhắn và chỉ mục tìm kiếm full-text giữa MySQL và PostgreSQL..."*
  - *AI hỗ trợ:* Hướng dẫn dùng `SERIAL`, `TIMESTAMP WITH TIME ZONE`, hàm `to_tsvector` và chỉ mục `GIN`.
  - *Sinh viên tự làm & kiểm chứng:* Viết hoàn thiện `script/01_create_database_postgres.sql`, kiểm tra các ràng buộc khóa ngoại `ON DELETE CASCADE`, thiết lập `docker-compose.yml` chạy local.
  - *Minh chứng:* `docs/ai-evidence/member1_24127014/screenshot-002-postgres-schema.png`

#### Bản thân tôi đã nâng cấp được gì nhờ sử dụng AI?
1. **Làm chủ kỹ thuật Bảo mật mạng trong Java:** Hiểu sâu bản chất bắt tay TLS (TLS Handshake), cách nạp và quản lý chứng chỉ số bằng Java Keystore (`.p12`) thay vì chỉ giao tiếp văn bản trần (Plaintext) như bài tập cơ bản.
2. **Nâng cao năng lực Quản trị CSDL PostgreSQL:** Biết cách khai thác tính năng tìm kiếm văn bản toàn phần (Full-Text Search) với `tsvector` và chỉ mục `GIN`, hiểu cách viết câu truy vấn đệ quy cho mạng xã hội bạn bè.
3. **Tư duy Kiến trúc Hệ thống:** Biết cách tách bạch các tầng cấu hình, tầng bảo mật và tầng truyền thông độc lập theo chuẩn công nghiệp.

---

### 4.2. Thành viên 2: Nguyễn Tiến Minh - MSSV: 24127079
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member2_24127079_minh-ai-log.md](docs/ai-logs/member2_24127079_minh-ai-log.md)

*(Thành viên điền tiếp các phiên làm việc và bài học nâng cấp bản thân từ file log cá nhân vào đây trước khi nộp bài)*

---

### 4.3. Thành viên 3: Bùi Nguyễn Đăng Khoa - MSSV: 24127421
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member3_24127421_khoa-ai-log.md](docs/ai-logs/member3_24127421_khoa-ai-log.md)

*(Thành viên điền tiếp các phiên làm việc và bài học nâng cấp bản thân từ file log cá nhân vào đây trước khi nộp bài)*
