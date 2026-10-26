# NHẬT KÝ THAY ĐỒI MÃ NGUỒN (CHANGELOG) - NHÓM 14
**Học phần:** Lập trình ứng dụng Java (LTUDJ) | **Đồ án:** Hệ thống Chat (Chat System)  

---

### [Commit #001] - 2026-10-26
- **Người thực hiện:** Cả nhóm 14
- **Hạng mục:** Khởi tạo kiến trúc dự án chuẩn với PostgreSQL và Socket TCP có TLS
- **Các file tạo mới:**
  - `pom.xml`: Khai báo Java 21, JavaFX 21, AtlantaFX 2.0.1, PostgreSQL Driver 42.7.2, Gson, Jakarta Mail.
  - `config.properties`: Cấu hình PostgreSQL và cờ bảo mật Socket TLS (Port 8814).
  - `docker-compose.yml`: Hỗ trợ 1-click khởi chạy PostgreSQL 16 cho cả nhóm.
  - `script/01_create_database_postgres.sql`: Schema 8 bảng PostgreSQL hoàn chỉnh với GIN fulltext index.
  - `script/02_dummy_data_postgres.sql`: Dữ liệu kiểm thử người dùng, bạn bè, tin nhắn.
  - `src/main/resources/certs/chat_keystore.p12`: Chứng chỉ số tự ký PKCS12 cho Socket TLS.
  - `src/main/java/com/group14/common/security/TLSUtil.java`: Quản lý SSLServerSocket và SSLSocket.
  - `docs/AI_RULES.md`, `docs/NAMING_CONVENTIONS.md`, `docs/WORKFLOW_GUIDE.md`: Bộ quy tắc và quy chuẩn nhóm.
  - `docs/ai-logs/` & `docs/ai-evidence/`: Thư mục theo dõi nhật ký AI và bằng chứng ảnh chụp của 3 thành viên.
  - `README.md`: Hướng dẫn khởi chạy và Phụ lục Báo cáo sử dụng AI tuân thủ quy định giảng viên.
