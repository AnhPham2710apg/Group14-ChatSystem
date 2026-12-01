# Admin V2 M1 — B01–B05 (#104–#108)

Draft tích hợp trên `feature/v2-auth-integration` (5aabc32), chứa F02, A02, F05. Các issue S01/S03 và G01 còn chưa nghiệm thu; kiểm tra thực tế thực hiện trên schema V1 + migration A02 của Anh (không chạy chồng 001 candidate F06). Không merge trước khi thống nhất API và review.

| Issue | Thành phần |
|---|---|
| #104 B01 | AdminDao, AdminService, AdminHandlers và LiveAdminWorkspace: truy vấn DB, filter username/tên/trạng thái, sort whitelist, keyset cursor, giữ lựa chọn theo userId |
| #105 B02 | Create USER, update profile theo ID, hash BCrypt, soft delete/lock/unlock qua `change_account_state`, revoke session sau commit |
| #106 B03 | Login toàn hệ thống/theo ID, direct friends qua friend_edges, sort thời gian thật, giữ attempted username |
| #107 B04 | Data từ `friend_statistics`, filter direct count, sort direct/two-hop/name/date và phân trang; giữ quy tắc 2A V1 |
| #108 B05 | Registrations theo `[from,until)` ngày Việt Nam, list/keyset và monthly_statistics đủ 12 tháng |

Server lấy actor và authVersion từ session; check lại ACTIVE/ADMIN/version trong cùng transaction. Không nhận role/actor từ payload, không trả password hash. Quản trị account USER trong scope này, không khóa/xóa chính mình hoặc ADMIN khác (cần nhóm xác nhận nếu nghiệp vụ khác). Mật khẩu render qua PasswordField, hash trước mở transaction ghi; không log plaintext. Với session revoke, nhận event ở client rồi về login. B02 G01 kế nhiệm OWNER vẫn dựa trên DB V1 đã chốt; phạm vi mã hóa chưa thuộc B02.

### Cách chạy

Trên bản tích hợp M2, nạp schema và seed V1 vào database thử PG16 rỗng rồi áp dụng các file trong `script/v2-migrations` theo thứ tự tên. Với database đã dùng migration auth cũ của A02, cần kiểm tra trạng thái schema trước khi chuyển sang bộ migration chuẩn. Cấu hình server theo F02 và chạy `AdminApp` ở chế độ live mặc định. Đăng nhập bằng tài khoản admin của môi trường thử. Các màn hình nối ở milestone tiếp theo được mô tả trong [hướng dẫn M2](khoa-m2.md).

`AdminM1Check` và `AdminNetworkCheck` dùng `JDBC_CHECK_URL/USER/PASSWORD` trỏ đến DB thử disposable. Biên dịch JDK21 cùng PostgreSQL JDBC, Gson, BCrypt và JavaFX; chương trình tự thay đổi seed thử, không chạy trên DB thật. Network check chạy server TLS loopback, dùng cert demo nguồn F03 và verify USER bị từ chối/ADMIN đọc dữ liệu, event thu hồi phiên. Chưa test UI native hoặc Maven CI toàn project. Thống nhất sort/comparator/state và date payload với F01 trước merge; API nhận timestamp ISO-8601 hoặc ngày yyyy-MM-dd quy đổi theo Asia/Ho_Chi_Minh.

Ví dụ Windows sau khi tạo DB thử và thiết lập ba biến JDBC_CHECK_*:

```powershell
$sources = @(Get-ChildItem src/main/java -Recurse -Filter '*.java' | Select-Object -ExpandProperty FullName)
New-Item -ItemType Directory -Force target/m1-check | Out-Null
javac --release 21 -encoding UTF-8 -cp 'lib/*;lib/javafx-sdk-21.0.2/lib/*' -d target/m1-check @sources
javac --release 21 -encoding UTF-8 -cp 'target/m1-check;lib/*' -d target/m1-check scripts/checks/AdminM1Check.java scripts/checks/AdminNetworkCheck.java
java -cp 'target/m1-check;lib/*;src/main/resources' AdminM1Check
java -cp 'target/m1-check;lib/*;src/main/resources' AdminNetworkCheck
```

Chạy mỗi lần với DB seed mới để tránh kiểm tra trùng dữ liệu test.

Điểm tích hợp cần review: khi S01/S03 merge, đối chiếu predicate social với dữ liệu view hiện tại; xác nhận G01 và auth_version duy nhất cho cả nhánh F06/A02. Không đóng #104–#108 chỉ từ kết quả test DAO/service.

**Kết quả local 01/12:** toàn source `javac --release 21` PASS; `AdminM1Check` 21 checks PASS; `AdminNetworkCheck` 6 checks PASS trên TLS loopback + PostgreSQL 16.15. Kiểm unauthenticated/USER bị từ chối, ADMIN nhận dữ liệu, thay đổi trạng thái commit và event thu hồi phiên. Cụm DB thử đã dừng. UI đã compile, chưa nghiệm thu native UI/CI online. [Evidence](../ai-evidence/member3_24127421/session-2026-12-01-m1-admin.md).
