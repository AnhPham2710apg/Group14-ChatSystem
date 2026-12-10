# Review và comment trên GitHub phiên #021 (2026-12-02)

Bản sao nguyên văn nội dung Claude Code đăng dưới tên Minh, theo yêu cầu của Minh.

## Comment #150, 07:59 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/150#issuecomment-7331184644))

@AnhPham2710apg Đã sửa ở `7fc0ca7`: dòng nền đổi thành "từ nền #142 `d19c183`, ghép F05 `df9dbd6` bằng merge commit `78caa03`, rồi commit `89e459c`". Đã kiểm `git merge-base 89e459c d19c183` = `d19c183`. Nhờ Anh xem lại.

## Review #147 (APPROVE head `0af0cc1`), 11:18 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/147#pullrequestreview-6144700516))

@AnhPham2710apg Minh re-review head `0af0cc1`: approve.

**P2 login timeout: đã sửa**
- `AUTH.LOGIN` lỗi ngoài `RemoteError` gọi `resetIfCurrent(expected)` và bỏ socket của lần thử đó. Kiểm `generation` nên callback trễ không reset phiên mới. `RemoteError` giữ socket để thử lại.
- Phía server, `attach` từ chối kết nối đã đóng. Một tài khoản được có nhiều socket, nên phiên trễ trên socket cũ không chặn lần đăng nhập mới.
- `matchesUsername` (#142) kiểm lại tên trong cùng transaction đang khóa hàng. Fixture `ServerNetworkCheck` chờ LOGOUT xếp hàng trên `sessionLock` và ghép response theo `requestId`.

**Nhỏ, không chặn merge**
- Chưa có test cho ca LOGIN đang chờ thì `reset()` rồi mới timeout (callback trễ không được reset generation mới). Code đã chặn đúng, chỉ thiếu test.

**Kiểm chứng** (Claude chạy theo yêu cầu của Minh, PostgreSQL 16.16 Docker, JDK 21; nạp SQL như `ci.yml`, `001_auth_version.sql` hai lần)
- `JdbcFoundationCheck` 23, `RegistrationCheck` 97, `AuthenticationCheck` 100, `AccountClientLifecycleCheck` 13, `AccountNetworkCheck` 171, `TlsCheck` 11, `ServerNetworkCheck` 54, `ClientTransportCheck` 445: PASS.
- `mvn --batch-mode --no-transfer-progress clean verify`: BUILD SUCCESS.
- Đột biến bỏ lời gọi `resetIfCurrent`: `AccountClientLifecycleCheck` FAIL (`Read timed out`).
- Chưa chạy `AccountUiCheck` (cần JavaFX SDK).

## Review #161 (APPROVE head `f118820`), 11:18 ([PR](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/161#pullrequestreview-6144700702))

@AnhPham2710apg Minh re-review phần client/UI lifecycle ở head `f118820`: approve.

**3 điểm nhỏ ở review trước: đã xử lý**
1. Lưu bị timeout: form tải lại từ DB và báo chưa xác nhận được lần lưu trước.
2. GET chạy song song với UPDATE: `ProfileClient` xếp GET/UPDATE tuần tự theo workspace. `requestAfter` chốt `generation` lúc xếp hàng, nên đăng xuất trong lúc chờ thì request bị bỏ.
3. Login timeout: nhận bản sửa của #147.

**Nhỏ, không chặn merge**
- Khi UPDATE timeout, server có thể vẫn đang xử lý nên lần tải lại có thể đọc bản cũ. Thông báo đã nói "chưa xác nhận" nên chấp nhận được.

**Kiểm chứng** (Claude chạy theo yêu cầu của Minh, PostgreSQL 16.16 Docker, JDK 21; nạp SQL như `ci.yml`)
- `JdbcFoundationCheck` 23, `RegistrationCheck` 97, `AuthenticationCheck` 100, `AccountClientLifecycleCheck` 13, `AccountNetworkCheck` 171, `ProfileCheck` 75, `TlsCheck` 11, `ServerNetworkCheck` 54, `ClientTransportCheck` 445: PASS.
- `mvn --batch-mode --no-transfer-progress clean verify`: BUILD SUCCESS.
- Chưa chạy `AccountUiCheck` và chưa test tay giao diện (cần JavaFX SDK).
