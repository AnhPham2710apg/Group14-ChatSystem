# Tích hợp xác thực V2

Phạm vi #94 và #95, ngày 30/11/2026. Ghép service/DAO của #140–#142 với TLS/server/transport tại các head #143 `b7ebab8`, #144 `658f2c8`, #145 `580ca48`. Contract theo #139 `8096409`.

## Cài đặt và chạy

1. Dùng JDK 21, JavaFX 21.0.2 và PostgreSQL 16. Với DB mới, chạy `script/01_create_database_postgres.sql`, rồi `script/02_dummy_data_postgres.sql`.
2. Với DB V1 đã có dữ liệu, giữ dữ liệu hiện có và chỉ chạy migration dưới đây. Không nạp lại schema/seed trên DB đang sử dụng.
3. Chạy `psql -X -v ON_ERROR_STOP=1 -d chat_system_group14 -f script/migrations/001_account_auth_version.sql` bằng tài khoản quản lý DB. Migration transactional, chạy lại được, áp dụng sau schema V1; không thay hai script V1.
4. Cấu hình server DB và TLS trong `config.properties`, client dùng truststore công khai đúng máy chủ. Chứng chỉ dev đi kèm chỉ phục vụ môi trường nhóm. Nếu đổi hostname, tạo cert/truststore tương ứng bằng `scripts/gen-dev-certs.ps1`.
5. `scripts/compile.bat`, `scripts/run-server.bat`, rồi `scripts/run-user.bat`. SDK Windows cần đủ native DLL. UI cũng chạy được bằng `mvn -Puser javafx:run`.

`lib/jbcrypt-0.4.jar` và giấy phép đi kèm giúp SDK/script mode chạy cùng dependency BCrypt như Maven. Script server lấy `lib/*`, không bỏ sót BCrypt khi đăng nhập. Client không nhận DB credential hoặc keystore riêng qua giao thức.

## Phân tầng và hợp đồng

`AccountFormController` cung cấp Submission đã kiểm form. `AuthWorkspace` quản lý loading/feedback và cập nhật JavaFX thread. `AccountClient` tạo kết nối ngoài UI thread và gọi `ClientTransport`. `AccountHandlers` kiểm JSON, chuyển lỗi có fieldErrors, lấy IP từ socket và gọi service. Service giữ hashing/transaction, DAO giữ SQL.

- REGISTER từ chối trường role/status/actor/IP ngoài contract, cấp USER/ACTIVE ở server, trả userId sau commit.
- REGISTER/LOGIN dùng cửa sổ giới hạn chung theo IP, mặc định 20 lượt/60 giây, tối đa 4096 IP được theo dõi. Giới hạn trước BCrypt/JDBC, áp dụng qua nhiều socket và reconnect. Các key `server.auth.*` nằm trong config. Khi đầy bộ theo dõi, từ chối IP mới thay vì cấp bộ nhớ vô hạn.
- LOGIN giữ API `authenticate` cho caller cũ; `authenticateVerified` bổ sung version nội bộ. Audit SUCCESS/FAILED được commit trước khi trả proof. Profile trả về không chứa hash/password/version.
- Handler bind actor/role/version sau commit, kiểm DB ngay sau bind. Nếu version/role/status không còn khớp, gỡ phiên. Lỗi đọc DB sau bind cũng gỡ phiên và trả DEPENDENCY_UNAVAILABLE.
- Dispatcher kiểm DB/version trước mỗi action cần xác thực, trong cùng read lock với handler. LOGIN/LOGOUT lấy write lock, không thể đổi actor xen vào giữa guard và handler. Các request thường vẫn được xử lý đồng thời; không tuần tự hóa toàn bộ lưu lượng của socket.
- Registry tuần tự hóa attach/add/remove/revoke để bind không thêm socket vào set đã bị xóa. Mọi thao tác trong registry chỉ xử lý bộ nhớ và queue gửi; không giữ registry lock khi JDBC/BCrypt chạy.
- `auth_version` khởi tạo 1 cho account đã có và account mới. Trigger tăng khi password_hash, role, status hoặc deleted_at thực sự đổi. Profile update/no-op giữ version. Giá trị NEW do caller tự gán không thay thế version do trigger quản lý.
- Bên cập nhật tài khoản commit trước rồi gọi revokeAll. Nếu revokeAll chạy trước late bind hoặc event bị mất, guard version vẫn từ chối proof cũ. Các business service ghi dữ liệu tiếp tục giữ khóa user/tài nguyên theo contract trong transaction; kiểm tại dispatcher không thay thế kiểm quyền nguyên tử của service.

## Hành vi UI và ranh giới task

Entry UserApp yêu cầu đăng nhập thật, không có đường demo bỏ qua xác thực. Đăng ký thành công về login. Sai credentials hiển thị thông báo chung và giữ username. Loading khóa form, phản hồi của view đã rời không cập nhật view mới. Mất kết nối/SESSION.REVOKED đóng transport, về login; lần thử tiếp theo tạo socket mới. Không lưu password để tự đăng nhập.

Bản nháp được giữ trong bộ nhớ theo userId khi mất phiên/kết nối. Đăng nhập lại cùng user khôi phục bản nháp; logout chủ động xóa bản nháp của user đó. Hồ sơ hiển thị đúng public profile vừa login, ở chế độ xem để không báo lưu DB giả. Chat/social hiện dùng dữ liệu minh họa V1; adapter của #96–#103/#117 là các task tiếp theo. Reset password qua email thuộc #98 và UI chưa gửi thông báo thành công giả.

AUTH.REGISTER/LOGIN/LOGOUT đã nối server thật. ACCOUNT.TEST/ACCOUNT.WAIT và seam capture trong check chỉ đăng ký tại test, không tồn tại ở ServerMain.

## Kiểm chứng tái hiện

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check AccountNetwork
# Thêm kiểm JavaFX thật trên Windows
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check AccountNetwork -WithUi -JavaFxModules 'C:/path/to/javafx-sdk-21.0.2/lib' -JavaFxNative 'C:/path/to/javafx-sdk-21.0.2/bin'
```

Runner tạo PG16 riêng, nạp V1 schema/seed, áp dụng migration hai lần, chạy JDBC/registration/authentication/network rồi UI nếu chọn. Luôn dừng cụm trong finally. Evidence ở `target/jdbc-check-*`; không chạy Maven clean khi cụm này còn chạy.

Các ca mới bao gồm hai socket cùng user, logout một socket, audit remote IP, profile không lộ credential metadata, đổi role/password dù ACTIVE giữ nguyên, commit-auth → đổi password → revokeAll rỗng → late bind, guard/handler xen logout, bind/revoke đồng thời, UI đăng ký/login sai/đúng/loading, profile đúng identity, khôi phục draft, logout xóa draft và mất kết nối về login.

CI chạy backend/network checks sau kiểm schema V1 và migration hai lần. UI native chạy riêng bằng runner Windows, không gán kết quả Maven compile thành kết quả test UI.

Kết quả local ngày 30/11/2026

| Kiểm tra | Kết quả |
|---|---|
| Maven verify / SDK compile | đạt, JDK 21 |
| JdbcFoundationCheck | 23 |
| RegistrationCheck | 97 |
| AuthenticationCheck | 86 |
| AccountNetworkCheck | 166 |
| AccountUiCheck | 21, log không có CSS warning/error |
| TlsCheck | 11 |
| ServerNetworkCheck | 45 |
| ClientTransportCheck | 418 |
| ApplicationFlowCheck | 40 |
| SharedUiCheck | 32 |

Ca giới hạn auth xác nhận hai socket chung IP cùng bị chặn khi vượt cửa sổ. 100 lượt bind/revoke cạnh tranh kiểm không có actor đã attach nhưng mất dấu khỏi registry. Kết quả trên là kiểm tự động do trợ lý chạy, chưa thay phần test tay của Anh và review độc lập của Minh/Khoa.

## Review tích hợp

Các PR mạng độc lập được review theo đúng head ở đầu tài liệu. #144 cần sửa registry/guard và #145 cần bounded queue/backpressure, loại write cũ chưa gửi sau timeout/newSession. Checkout này chứa bản sửa registry/guard để Minh đối chiếu. Không sửa nhánh cá nhân của Minh; khi Minh cập nhật #144/#145, ghép lại và chạy lại các check trước khi bỏ draft/tích hợp dev.

Khoa review migration và account service, Minh review điểm nối dispatcher/registry/client. Chỉ merge sau review đạt và chủ repo xác nhận.
