# ĐỒ ÁN CUỐI KỲ: HỆ THỐNG CHAT (CHAT SYSTEM) - NHÓM 14
**Học phần:** Lập trình ứng dụng Java (LTUDJ) | **Lớp:** 24KTPM2  
**Khoa:** Công nghệ Thông tin, Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM  
**Giảng viên phụ trách:** ThS. Hồ Tuấn Thanh  

---

## 1. THÔNG TIN NHÓM 14 & PHÂN CÔNG TRACK
1. **Thành viên 1:** Nguyễn Văn An - MSSV: 24127014 (Nhóm trưởng)  
   *Phụ trách Track 1:* Kiến trúc Server đa luồng, Giao thức TCP Socket bảo mật TLS, Cơ sở dữ liệu PostgreSQL.
2. **Thành viên 2:** Trần Thị Bình - MSSV: 24127015  
   *Phụ trách Track 2:* Phân hệ Người dùng (User Chat Client), Giao diện FXML/CSS JavaFX, Tích hợp Jakarta Mail & LLM AI.
3. **Thành viên 3:** Lê Văn Cường - MSSV: 24127016  
   *Phụ trách Track 3:* Phân hệ Quản trị viên (Admin Dashboard), Thống kê Biểu đồ theo năm, Thuật toán Bạn của bạn, Đóng gói JAR.

---

## 2. NGĂN XẾP CÔNG NGHỆ CHÍNH THỨC (TECH STACK)
- **Giao diện (UI):** **JavaFX 21** + **Scene Builder** (chuẩn JavaFX Modena thuần, tương thích mọi phiên bản Scene Builder).
- **Backend:** **Java 21 LTS** thuần, kiến trúc MVC & DAO pattern.
- **Truyền thông mạng:** **Socket TCP có bảo mật TLS (TLSv1.3/TLSv1.2)** với chứng chỉ số PKCS12 tự ký đóng gói sẵn.
- **Cơ sở dữ liệu:** **PostgreSQL 16** (kết nối qua JDBC Driver `org.postgresql:postgresql:42.7.2`).
- **Quản lý dự án:** GitHub (Code & PR) + GitHub Projects (Bảng Kanban) + Google Drive (Tài liệu/Báo cáo).
- **Quản lý thư viện:** Maven 3.9+ (`pom.xml`).
- **Quy chuẩn làm việc nhóm:** Xem chi tiết tại [CONTRIBUTING.md](CONTRIBUTING.md).

---

## 3. HƯỚNG DẪN KHỞI CHẠY HỆ THỐNG
1. **Khởi tạo Database PostgreSQL:**
   - Tạo database `chat_system_group14` trên PostgreSQL.
   - Chạy script `script/01_create_database_postgres.sql` để tạo 8 bảng.
   - Chạy script `script/02_dummy_data_postgres.sql` để nạp dữ liệu kiểm thử.
   *(Hoặc chạy lệnh `docker compose up -d` nếu máy đã cài Docker).*
2. **Biên dịch toàn bộ hệ thống:**
   - Chạy file: `scripts/compile.bat`
3. **Chạy các ứng dụng:**
   - Mở Server Socket: `scripts/run-server.bat` (Lắng nghe cổng TLS 8814)
   - Mở Giao diện Người dùng: `scripts/run-user.bat`
   - Mở Giao diện Quản trị viên: `scripts/run-admin.bat`

---

## 4. PHỤ LỤC: BÁO CÁO SỬ DỤNG AI & QUÁ TRÌNH NÂNG CẤP BẢN THÂN
*(Tuân thủ nghiêm ngặt Quy định sử dụng AI của Khoa CNTT - HCMUS và thông báo của ThS. Hồ Tuấn Thanh)*

> **Quy định nộp bài:** Báo cáo sử dụng AI được tích hợp trực tiếp vào file `README.md` tại thư mục gốc của đồ án khi nộp bài. Nhật ký chi tiết và ảnh chụp minh chứng gốc của từng thành viên được duy trì độc lập tại `docs/ai-logs/` và `docs/ai-evidence/`.

---

### 4.1. Thành viên 1 (Nhóm trưởng): Nguyễn Văn An - MSSV: 24127014
- **Phân công:** Track 1 - Kiến trúc Core Server, Socket TCP có TLS & Cơ sở dữ liệu PostgreSQL
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member1_24127014_an-ai-log.md](docs/ai-logs/member1_24127014_an-ai-log.md)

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

### 4.2. Thành viên 2: Trần Thị Bình - MSSV: 24127015
- **Phân công:** Track 2 - Phân hệ Người dùng (User Chat Client), Giao diện FXML/CSS JavaFX & Tích hợp Dịch vụ
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member2_mssv_binh-ai-log.md](docs/ai-logs/member2_mssv_binh-ai-log.md)

*(Thành viên điền tiếp các phiên làm việc và bài học nâng cấp bản thân từ file log cá nhân vào đây trước khi nộp bài)*

---

### 4.3. Thành viên 3: Lê Văn Cường - MSSV: 24127016
- **Phân công:** Track 3 - Phân hệ Quản trị viên (Admin Dashboard), Thống kê Biểu đồ & Đóng gói JAR
- **Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**
- **File nhật ký chi tiết:** [docs/ai-logs/member3_mssv_cuong-ai-log.md](docs/ai-logs/member3_mssv_cuong-ai-log.md)

*(Thành viên điền tiếp các phiên làm việc và bài học nâng cấp bản thân từ file log cá nhân vào đây trước khi nộp bài)*
