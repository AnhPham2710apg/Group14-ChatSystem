# JDBC và transaction cho service V2

Phục vụ [#88](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/88), dựa trên [contract kiến trúc](architecture-and-protocol.md). `JdbcDatabase` nằm tại server.persistence, dùng dependency PostgreSQL JDBC đã có trong pom.xml và cấu hình AppConfig hiện hành.

## Sử dụng

```java
JdbcDatabase database = JdbcDatabase.fromConfig();
try (Connection connection = database.openConnection()) {
    // DAO đọc dữ liệu và đóng Statement/ResultSet trước khi connection đóng.
}
var result = database.inTransaction(connection -> {
    // Truyền cùng connection cho các DAO của thao tác nghiệp vụ.
    // DAO không commit, rollback hoặc đóng connection do service cấp.
    return accountDao.create(connection, request);
});
```

`accountDao` trong ví dụ là điểm nối với #93, được triển khai ở task đó. Mỗi openConnection/inTransaction mở connection riêng, cho phép nhiều request chạy song song. Factory có thể dùng chung giữa các service. Connection được giữ trong phạm vi thao tác và đóng bằng try-with-resources.

Factory đọc `db.url`, `db.user`, `db.password` qua AppConfig. URL phải thuộc PostgreSQL, username không rỗng, password không null. Dùng connectTimeout 5 giây và socketTimeout 30 giây của JDBC driver để giới hạn chờ mạng. Không giữ transaction khi chờ SMTP/LLM hoặc client. Không ghi URL/credential vào thông báo lỗi ứng dụng.

Transaction commit khi callback hoàn tất. SQLException, RuntimeException hoặc Error làm rollback trước khi ném lại lỗi gốc. Lỗi rollback được giữ bằng suppressed exception. SQLState được giữ để service map constraint/auth/connection failure thành lỗi giao thức. Nếu kết nối đứt khi commit, kết quả có thể chưa xác định từ phía client; service dựa vào idempotency/state, không tự retry mọi transaction.

DAO mapping dùng `getObject(column, LocalDate.class)` cho DATE, `OffsetDateTime` cho TIMESTAMPTZ, `long` cho BIGINT và nullable typed getter cho trường tùy chọn. Dữ liệu phục vụ UI chuyển sang DTO tại service/client adapter. SQL động chỉ dùng whitelist cho tên cột sort, giá trị truyền qua PreparedStatement.

## Kiểm chứng trên database thử nghiệm

Trên Windows, runner sau tự tạo cụm PostgreSQL16, nạp schema/seed, biên dịch source/check bằng JDK21 và dừng cụm trong finally. Thư mục bằng chứng nằm trong target/jdbc-check-*. Mật khẩu thử được tạo ngẫu nhiên và xóa file sau khi chạy.

```powershell
powershell -NoProfile -File scripts/verify-jdbc.ps1 -PostgresBin 'C:\path\to\PostgreSQL\16\bin'
```

Biên dịch project bằng JDK21/Maven trước. Đặt JDBC_CHECK_URL, JDBC_CHECK_USER và JDBC_CHECK_PASSWORD cho DB PostgreSQL16 tạm có schema/seed, rồi chạy check riêng.

```powershell
mvn --batch-mode --no-transfer-progress clean verify
$driver = Join-Path $env:USERPROFILE '.m2/repository/org/postgresql/postgresql/42.7.2/postgresql-42.7.2.jar'
javac --release 21 -cp "target/classes;$driver" -d target/jdbc-check scripts/checks/JdbcFoundationCheck.java
java -cp "target/classes;target/jdbc-check;$driver" JdbcFoundationCheck
```

Check tạo bảng probe, fail nếu tên đã tồn tại và xóa bảng đó trong finally. Chỉ chạy với DB thử nghiệm riêng. Các ca bao gồm commit, rollback SQL/runtime, đóng connection, SQLState, hai transaction đồng thời, mapping ngày/timestamp/BIGINT và thông tin đăng nhập DB sai. Maven verify hiện biên dịch source chính, check DB được chạy riêng bằng lệnh trên.
