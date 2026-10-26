# NHẬT KÝ SỬ DỤNG AI - THÀNH VIÊN 1 (NHÓM TRƯỞNG)
**Họ và tên:** Nguyễn Văn An  
**MSSV:** 24127014  
**Phụ trách:** Track 1 - Kiến trúc Core Server, Socket TCP có TLS & Cơ sở dữ liệu PostgreSQL  
**Tuyên bố:** **Tuyên bố B (Declaration B) - Sử dụng AI có trách nhiệm và minh bạch**  

---

## BẢNG TỔNG HỢP CÁC PHIÊN LÀM VIỆC VỚI AI

| Mã phiên | Ngày giờ (ICT) | Công cụ AI | Mục đích sử dụng | File ảnh minh chứng |
| :---: | :---: | :---: | :--- | :--- |
| **#001** | 2026-10-26 14:00 | Google Gemini Assistant | Tư vấn kiến trúc TCP Socket bảo mật với TLS (SSLServerSocket) | [screenshot-001-tls-setup.png](../ai-evidence/member1_24127014/screenshot-001-tls-setup.png) |
| **#002** | 2026-10-26 14:45 | Google Gemini Assistant | Chuyển đổi mô hình CSDL từ MySQL sang PostgreSQL 16 (SERIAL, Index FTS) | [screenshot-002-postgres-schema.png](../ai-evidence/member1_24127014/screenshot-002-postgres-schema.png) |

---

## CHI TIẾT CÁC PHIÊN LÀM VIỆC

### Phiên làm việc #001: Thiết lập Socket TCP bảo mật bằng TLS (SSL/TLS Keystore)
- **Thời gian truy cập:** 2026-10-26 lúc 14:00 (ICT).
- **Công cụ & Nền tảng:** Google Gemini 1.5 Flash thông qua ứng dụng trợ lý lập trình trên Windows.
- **Mục đích:** Tìm hiểu cách tích hợp giao thức mã hóa đường truyền TLS vào `java.net.ServerSocket` thuần mà không dùng thư viện ngoài, đảm bảo đáp ứng yêu cầu "Socket/TCP có TLS" của đồ án.
- **Câu Prompt đã dùng:**
  > *"Tôi cần thiết lập Socket TCP có mã hóa TLS trong Java 21 bằng SSLServerSocket và SSLSocket sử dụng chứng chỉ tự ký PKCS12 (.p12). Hãy hướng dẫn các bước khởi tạo SSLContext và mã lệnh keytool tương ứng."*
- **Nội dung AI tạo ra:**
  - Đưa ra lệnh `keytool -genkeypair` để tạo keystore `chat_keystore.p12`.
  - Cung cấp đoạn mã Java mẫu nạp `KeyStore`, khởi tạo `KeyManagerFactory`, `TrustManagerFactory` và `SSLContext.getInstance("TLS")`.
- **Nội dung sinh viên tự làm & kiểm chứng:**
  - Tự chạy lệnh `keytool` tạo file keystore lưu vào `src/main/resources/certs/chat_keystore.p12` với mật khẩu riêng của nhóm `group14secret`.
  - Tự viết lớp `TLSUtil.java` để tái sử dụng giữa Server và Client, thêm cơ chế cờ bật/tắt (Dual Mode) trong `config.properties`.
  - Kiểm thử bắt tay TLS thành công trên cổng `8814` qua PowerShell.
- **Minh chứng (Screenshot):**
  ![Minh chứng TLS](../ai-evidence/member1_24127014/screenshot-001-tls-setup.png)

---

### Phiên làm việc #002: Chuyển đổi Cơ sở dữ liệu sang PostgreSQL 16
- **Thời gian truy cập:** 2026-10-26 lúc 14:45 (ICT).
- **Công cụ & Nền tảng:** Google Gemini 1.5 Flash.
- **Mục đích:** Rà soát và chuyển đổi cú pháp SQL từ MySQL sang PostgreSQL chuẩn (thay `AUTO_INCREMENT` bằng `SERIAL`, đổi kiểu dữ liệu ngày giờ và chỉ mục tìm kiếm văn bản).
- **Câu Prompt đã dùng:**
  > *"So sánh cú pháp bảng tin nhắn và chỉ mục tìm kiếm full-text giữa MySQL và PostgreSQL. Viết lại script DDL tạo 8 bảng cho PostgreSQL 16 kèm chỉ mục tìm kiếm nhanh."*
- **Nội dung AI tạo ra:**
  - Hướng dẫn dùng kiểu `SERIAL`, `TIMESTAMP WITH TIME ZONE` và hàm `to_tsvector('simple', content)` của PostgreSQL.
- **Nội dung sinh viên tự làm & kiểm chứng:**
  - Viết file `script/01_create_database_postgres.sql` hoàn chỉnh, kiểm tra các ràng buộc khóa ngoại `ON DELETE CASCADE`.
  - Viết file `docker-compose.yml` dự phòng để cả nhóm có thể chạy PostgreSQL nhanh bằng Docker nếu cần.
- **Minh chứng (Screenshot):**
  ![Minh chứng PostgreSQL](../ai-evidence/member1_24127014/screenshot-002-postgres-schema.png)

---

## BẢN THÂN TÔI ĐÃ NÂNG CẤP ĐƯỢC GÌ NHỜ SỬ DỤNG AI?
1. **Làm chủ kỹ thuật Bảo mật mạng trong Java:** Hiểu sâu bản chất bắt tay TLS (TLS Handshake), cách quản lý chứng chỉ số bằng Java Keystore (`.p12`) thay vì chỉ code Socket truyền văn bản trần (Plaintext) như bài tập cơ bản.
2. **Nâng cao năng lực Quản trị CSDL PostgreSQL:** Biết cách khai thác tính năng tìm kiếm văn bản toàn phần (Full-Text Search) với `tsvector` và chỉ mục `GIN`, hiểu cách viết câu truy vấn đệ quy cho mạng xã hội bạn bè.
3. **Tư duy Kiến trúc Hệ thống:** Biết cách tách bạch các tầng cấu hình, tầng bảo mật và tầng truyền thông độc lập theo chuẩn công nghiệp.
