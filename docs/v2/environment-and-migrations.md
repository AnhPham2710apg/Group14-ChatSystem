# F06 — PostgreSQL 16, môi trường demo và CI V2

Refs #92, #87, #88, #134. Bản triển khai nền dự kiến trên dev `04c2664`; F01 PR #139 và F02 draft PR #140 còn chờ review. F06 chuẩn bị đường chạy fresh/upgrade; R03 sẽ chốt danh mục migration và seed V2 cuối cùng sau C02/E01. Không coi migration 001 đã được Anh/Minh chấp thuận khi chưa review.

## Yêu cầu môi trường

- JDK 21, Maven 3.9+, PowerShell 7 trên Windows/Linux, PostgreSQL **server** 16 và psql; có thể dùng PostgreSQL cục bộ hoặc container riêng cho demo.
- Giữ schema/seed V1 tích hợp hiện có. Tạo DB thử riêng, không chạy Fresh trên DB đang có dữ liệu. Compose hiện hành chỉ nạp V1 trên volume mới; migration V2 là bước riêng, không xóa volume để ép chạy lại.
- Cấu hình JDBC của server theo `AppConfig` và F02; chỉ chỉnh bản local của `config.properties`, không commit mật khẩu thật. Dùng `db.url=jdbc:postgresql://127.0.0.1:5432/chat_v2_demo`, `db.user` và `db.password` phù hợp PostgreSQL riêng. Giữ cấu hình TLS hiện hành; chứng chỉ/truststore production thuộc F03. Không đưa cấu hình DB/private key vào client.

## Khởi tạo fresh demo

Tạo DB rỗng `chat_v2_demo` bằng quyền quản trị PostgreSQL, rồi chạy ở gốc repo. Ví dụ PowerShell (nhập mật khẩu qua `.pgpass` hoặc `PGPASSWORD` trong session, không ghi vào repository):

```powershell
$env:PGHOST = '127.0.0.1'
$env:PGPORT = '5432'
$env:PGUSER = 'your_local_db_user'
$env:PGDATABASE = 'chat_v2_demo'
./scripts/v2-db.ps1 -Mode Fresh -Demo
psql -X -v ON_ERROR_STOP=1 -f scripts/checks/v2-demo-check.sql
mvn --batch-mode --no-transfer-progress clean verify
```

Chỉ cần seed demo khi muốn dữ liệu minh họa; không dùng `-Demo` cho dữ liệu thật. Mật khẩu các tài khoản seed V1 là mật khẩu demo có trong comment của `script/02_dummy_data_postgres.sql`; không dùng bên ngoài môi trường thử.

| Tài khoản | Tình huống |
|---|---|
| admin | Quản trị hệ thống ACTIVE |
| anh.demo | OWNER của Java demo |
| minh.demo | ADMIN nhóm Java demo, OWNER nhóm Encrypted demo |
| khoa.demo | MEMBER nhóm Java demo, ADMIN nhóm Encrypted demo |
| locked.demo | Tài khoản bị khóa |
| deleted.demo | Tài khoản xóa mềm |
| dung.demo, other.demo | USER ACTIVE khác |

Server chạy bằng `scripts/run-server.bat` (Windows, sau compile theo README). Kiểm server lắng nghe tại cổng đã cấu hình; full login/DB qua server thuộc F02, F04/A02. Không nhầm UI preview hoặc socket lắng nghe với nghiệm thu kết nối JDBC của backend. Seed ciphertext minh họa V1 chưa có khóa thực, không dùng để khẳng định giải mã V2.

## Nâng cấp V1 tích hợp

1. Sao lưu DB V1 và kiểm tra phục hồi sang DB thử trước khi nâng cấp. Xác nhận PG16 và đúng schema tích hợp 12 bảng, không dùng starter 7 bảng.
2. Đặt PGDATABASE tới **bản sao** V1. Không chạy lại 01/02 trên DB này, không dùng `-Demo`.
3. Chạy `./scripts/v2-db.ps1 -Mode Migrate`. Migration đi theo thứ tự tên file trong `script/v2-migrations`. Mỗi file có transaction, advisory lock riêng và ghi ledger khi commit. Migration lỗi dừng ngay, giữ bản sao để rà soát thay vì drop/reset.
4. Chạy lại lệnh Migrate để xác minh migration 001 không áp dụng hai lần. Kiểm dữ liệu/role/count trước và sau; chỉ chạy `v2-demo-check.sql` trên DB demo.

001 candidate bổ sung `users.auth_version` theo F01: tăng đúng một khi password_hash/status/deleted_at/role thực sự đổi, không tăng khi chỉnh profile. F02/A07 phải thống nhất không tự tăng từ Java lần thứ hai. Ledger `v2_schema_migrations` lưu version/name/applied_at. Không sửa file đã được áp dụng khi nhóm chốt phiên bản; thay đổi tiếp dùng migration mới. C02 (#112), A06 (#98) và E01 (#125) có migration riêng; nối vào pipeline này sau review.

## CI và nghiệm thu

Workflow `V2 PostgreSQL integration` dùng service PG16 và hai DB riêng: fresh V2 demo và V1 seed → migrate → migrate lần nữa. Kiểm schema V1, migration, role demo, auth_version và đếm user trước/sau. `ON_ERROR_STOP=1` và exit code làm job fail trên lỗi SQL. Java Maven build giữ trong workflow hiện hành, không xóa V1 CI. Khi source và check F02 có mặt, workflow compile/run `JdbcFoundationCheck` trên DB đã migrate bằng biến `JDBC_CHECK_*` theo tài liệu F02 draft; khi F02 chưa có, ghi warning rõ ràng. Chưa claim integration server hoặc CI online đã pass.

### Kết quả chạy local ngày 01/12/2026

Codex dựng cluster thử PostgreSQL **16.15** trên loopback, hai DB riêng. Lượt đầu dùng schema/seed và check V1 từ `origin/dev` local 5d4f179: fresh + demo, 76 assertion V1 trước migration, upgrade + rerun + demo đều pass; user 8 → 8. Sau khi Khoa tự fetch, chạy lại cùng schema và source F02 trên commit `ec93eec` với JDK 21, PostgreSQL JDBC 42.7.2: fresh + demo PASS, fresh trên DB đã có dữ liệu bị từ chối đúng yêu cầu, 76 assertion V1 PASS, upgrade + rerun + demo PASS, user 8 → 8, `JdbcFoundationCheck` PASS 23 checks. Đã dừng cả hai cluster thử thành công. Java check được biên dịch bằng `javac --release 21` trên AppConfig, JdbcDatabase và JdbcFoundationCheck, chưa phải Maven toàn project. GitHub Actions và backend V2 end-to-end vẫn chưa kiểm.

### Checklist bàn giao F06

- [x] Runner fresh/migration không xóa dữ liệu.
- [x] Seed demo theo vai trò từ V1 (chưa phải seed cuối V2).
- [x] Workflow và SQL check bổ sung.
- [ ] Review migration 001 với Anh (#88/#99), Minh (#112) và schema E01.
- [x] Chạy PG16 integration trên commit F02 `ec93eec`, 23 JDBC checks pass.
- [ ] Chạy Maven toàn project, xác minh GitHub Actions, checkout sạch chạy backend thật theo F02/F04.
- [ ] PR vào dev với Minh review; chỉ Done khi nghiệm thu/merge và có log AI đã cập nhật.
