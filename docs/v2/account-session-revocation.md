# A07 — Thu hồi phiên liên phân hệ (#99)

## Phạm vi triển khai

Cập nhật tích hợp04/12: nhánh `integration/v2-anh-acceptance-20261204` ghép #170 với completion #177 để kiểm cùng schema001/004, social/presence/reset/LLM và Admin. Đây là nhánh thử, không phải merge dev/main hoặc duyệt thay dependency #154. Bằng chứng lịch sử bên dưới giữ nguyên phạm vi source `ac0f23d`; kết quả bản ghép được ghi riêng tại integration-acceptance.md.

Admin khóa, xóa mềm hoặc đặt mật khẩu của USER qua API thật; mọi socket đang giữ bằng chứng xác thực cũ nhận `SESSION.REVOKED`. UserApp về đăng nhập, đóng workspace và subscription của phiên cũ. Bản nháp chat giữ riêng theo userId; chuyển sang tài khoản khác không thấy bản nháp đó.

Nhánh này dựa trên `integration/v2-anh-revocation-deps`, ghép nền tài khoản/kiểm kiến trúc #169 và Admin M1 #154. Không thay nhánh của Khoa, không tính các phần Admin còn lại đã nghiệm thu. Hỏi Anh trước khi merge dev/main.

## Transaction và xử lý đồng thời

- Service kiểm lại actor ADMIN, tài khoản đích và authVersion trong transaction có khóa hàng. DAO trả authVersion sau UPDATE; chỉ sau commit handler mới thông báo thu hồi.
- Registry thu hồi các socket có version **nhỏ hơn** version vừa commit. Đăng nhập bằng mật khẩu mới, hoặc đăng nhập sau khi đã mở khóa, có thể xen giữa commit và thông báo: bằng chứng mới đó được giữ. Không dùng revokeAll cho thay đổi có version vì sẽ thu hồi nhầm phiên mới.
- Khóa dùng lý do `ACCOUNT_LOCKED`, xóa mềm dùng `ACCOUNT_DELETED`, đổi/đặt mật khẩu dùng `PASSWORD_CHANGED`. Mở khóa không phục hồi phiên cũ; thao tác trạng thái không đổi và lặp lại xóa mềm không tăng version hay phát thu hồi.
- Guard DB/version vẫn kiểm ở mỗi request, kể cả khi client bỏ lỡ sự kiện. Commit thất bại rollback hash/trạng thái/version và không thu hồi phiên.
- Admin không được tự đổi trạng thái/đặt mật khẩu tài khoản đang dùng, quản trị ADMIN khác trong phạm vi này, hoặc nhận actor/role/version giả từ JSON. Không thể mở khóa tài khoản đã xóa mềm.

## Phân tầng và giao diện

UI Admin gọi AccountClient/TLS; AdminHandlers ánh xạ protocol và phát sự kiện; AdminService quản lý nghiệp vụ/transaction; AdminDao truy vấn DB. Luồng đổi mật khẩu cá nhân dùng cùng quy tắc version thông qua PasswordChangeService/UserDao. SessionRegistry chỉ quản lý bằng chứng của các socket, không truy vấn SQL.

LiveAdminWorkspace nhận Connector để chạy cùng giao diện với server kiểm thử; constructor mặc định giữ cách kết nối ứng dụng. Dialog khóa/xóa/đặt mật khẩu có owner và stylesheet chung. Không tạo đường bypass quyền cho kiểm thử.

## Kiểm chứng

`SessionRevocationCheck` dùng PG16/TLS thật: hai socket cùng tài khoản, một tài khoản khác, quyền/JSON giả, khóa/mở/xóa/đặt mật khẩu, rollback tại commit, guard khi bỏ lỡ event. Ca race giữ monitor registry để đăng nhập mới bind chính xác sau commit và trước notification; không dùng sleep đoán thời điểm.

`RevocationUiCheck` điều khiển một cửa sổ Admin và hai UserApp thật qua TLS: khóa, đăng nhập lại sau mở khóa, đặt mật khẩu, xóa mềm; xác nhận bản nháp giữ theo tài khoản và không rò sang người khác. Đây là kiểm tự động do Codex thực hiện; không thay nghiệm thu bàn phím, focus, resize và DPI thủ công của Anh.

```powershell
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Revocation
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check Revocation -WithUi -JavaFxModules 'C:/path/to/javafx/lib' -JavaFxNative 'C:/path/to/javafx/bin'
```

Runner tạo PG16 tạm riêng và dừng trong finally; không dùng DB cá nhân. SQLState42501 là lỗi commit fixture chủ động tạo. AdminM1Check lọc DELETED theo trạng thái và sự hiện diện fixture, không giả định cả DB chỉ có một tài khoản đã xóa. AdminNetworkCheck dùng constructor transport hiện hành với queue có giới hạn.

Kết quả 02/12/2026, source `ac0f23d`: Maven verify PASS (67 source), ArchitectureCheck 2538 cạnh + negative fixture PASS. Runner PG16/JavaFX Windows: JDBC23, Registration97, AdminM1 21, Authentication100, Lifecycle13, AccountNetwork171, Profile75, PasswordChange50, AdminNetwork6, SessionRevocation81, AccountUi52, RevocationUi38 — tất cả PASS. CI GitHub run46905881496 đạt Build và PostgreSQL16/network; CI không chạy UI native Windows.

PR triển khai: [#170](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/170). Anh kiểm tay bằng tài khoản thử: mở Admin và hai User cùng tài khoản, thử khóa/mở/đặt mật khẩu/xóa mềm; dùng Tab/Shift+Tab, kiểm focus dialog và resize/DPI. Đổi sang tài khoản khác phải không thấy bản nháp của tài khoản trước. Không đánh Done chỉ từ nhánh riêng trước nghiệm thu tích hợp và merge.
