# R03 — Cài mới, nâng cấp và khôi phục cơ sở dữ liệu V2

R03 chạy các migration V2 theo thứ tự tên sau khi có schema V1. Bộ phát hành gồm 001 phiên đăng nhập, 002 mã chống lưu trùng tin, 003 dữ liệu khóa nhóm, 004 yêu cầu đặt lại mật khẩu, 005 khoảng tham gia nhóm, 006 vòng đời khóa nhóm và 007 thiết bị gửi cùng bộ đếm tin mã hóa.

Trong repo, chạy `./scripts/v2-db.ps1`. Từ thư mục gốc của ZIP đã giải nén, dùng `./script/v2-db.ps1` với cùng tham số. Cả hai chế độ kiểm tra `auth_version`, danh sách phiên bản 001–007 và các ràng buộc phát hành trước khi báo PASS.

## Cài mới hoặc chạy demo

Dùng PostgreSQL 16 và tài khoản có quyền tạo schema trong database đích. Đặt `PGHOST`, `PGPORT`, `PGUSER` và `PGDATABASE` cho database mới rỗng. Dùng cấu hình xác thực PostgreSQL của môi trường.

```powershell
./scripts/v2-db.ps1 -Mode Fresh
# Chỉ dùng cho database demo riêng.
./scripts/v2-db.ps1 -Mode Fresh -Demo
```

Chọn một trong hai lệnh. Seed demo có tài khoản mẫu và quyền nhóm để thử các luồng thông thường. Bản ghi ciphertext của nhóm demo cũ là dữ liệu minh họa chưa có khóa tương ứng. Khi demo cần dùng tin thường hoặc tin mã hóa gửi và nhận thật sau khi E02–E04 đã tích hợp.

## Sao lưu và nâng cấp V1

Dùng cả `pg_dump` và `pg_restore` phiên bản 16 khi database đích chạy PostgreSQL 16. Kiểm bằng `pg_dump --version` và `pg_restore --version` trước khi chạy. CI dùng các công cụ cùng phiên bản chính với máy chủ.

1. Dừng ghi dữ liệu trong lúc nâng cấp. Đặt kết nối PostgreSQL vào đúng database V1. Tạo backup custom format với một tên mới. Khôi phục thử trên một database rỗng khác và kiểm dữ liệu trước khi chạy trên database đích.
2. Chạy `Migrate` trên bản sao V1 đã khôi phục trước. Kiểm dữ liệu người dùng, tin nhắn và nhóm. Ghi lại phiên bản migration và xác nhận lượt chạy lần hai bỏ qua các bản đã áp dụng.
3. Nếu một file migration lỗi, giao dịch của file đó hoàn tác. Các file đã hoàn tất trước đó vẫn được ghi nhận. Sửa nguyên nhân trên bản sao rồi thử lại. Khi cần quay về toàn bộ bản V1, khôi phục backup vào một database rỗng khác và đối chiếu dữ liệu trước khi chuyển ứng dụng.

```powershell
pg_dump -w -Fc -f v1-before-upgrade.dump $env:PGDATABASE
pg_restore -w --exit-on-error --single-transaction -d chat_restore_test v1-before-upgrade.dump
$env:PGDATABASE = 'chat_restore_test'
./scripts/v2-db.ps1 -Mode Migrate
./scripts/v2-db.ps1 -Mode Migrate
```

Tạo `chat_restore_test` rỗng trước khi chạy ví dụ.

## Kiểm thử lặp lại

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:\Program Files\PostgreSQL\16\bin' -Check R03
```

`verify-v2-release-db.ps1` dùng chung trong CI và trên máy cá nhân. Runner dựng bốn database thử để kiểm cài mới không nạp demo, cài demo, nâng cấp và phục hồi. Bài kiểm tạo một bảng xung đột trong database thử để buộc migration 003 lỗi sau khi đã bắt đầu tạo bảng, rồi đối chiếu schema, lịch sử migration và dữ liệu trước khi cho chạy lại. Nó cũng kiểm cài lại bị từ chối trên database đã có dữ liệu, và dữ liệu demo chưa có khóa thật vẫn được nhận diện là dữ liệu minh họa.

## Native psql trên PowerShell

Giữ `psql-native.ps1` cạnh `v2-db.ps1` và hai tệp `v2-schema-check.sql`, `release-migration-check.sql` trong thư mục con `checks/`. Nếu bước kiểm tra cuối thất bại sau khi đã tạo bảng, kiểm tra nguyên nhân và chạy lại bằng `-Mode Migrate` sau khi sửa. `Fresh` chỉ chạy trên schema rỗng. [Kiểm thử psql trên PowerShell](native-psql-acceptance-2026-12-09.md).
