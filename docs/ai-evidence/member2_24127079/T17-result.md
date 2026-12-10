# T17 — GROUP_KEYS.MINE và PREPARE

Commit `e3b6a79301301417748282088aff8ff1598aca8e` trên `feature/v2-e2ee-device-api`, từ `a7c4220`.

## Thay đổi

- `GroupEpochService.mine` khóa `users` rồi `chat_groups` bằng `FOR SHARE` trong transaction hiện có. Dùng lại `GroupDao.lockGroupForRead`. Các luồng ghi tiếp tục lấy `FOR UPDATE`.
- `DEVICES.LIST` lấy khóa hàng `users`, sau đó đọc `group_members` bằng `SELECT` thường. Luồng này nằm ngoài chuỗi khóa hàng `users` rồi `chat_groups`.
- `E2eeDeviceCheck` dùng `DatabaseBarriers.waiters` và một trigger riêng của fixture. PREPARE thật lấy khóa nhóm và dừng trước khi chèn snapshot. MINE thật đã khóa user và chờ nhóm khi barrier được thả. Hai transaction hoàn tất. Snapshot mới có thiết bị vừa rejoin và MINE chỉ trả epoch đã cấp trước đó.

## Kết quả

```text
BUILD_OK
PASS JdbcFoundationCheck: 23 checks
PASS E2eeDevice (59 checks, TLS + PostgreSQL 16)
E2eeDevice exit=0
PASS JdbcFoundationCheck: 23 checks
PASS DirectChatCheck: 32 (production AUTH/TLS/PG16; no stale-session probes, live mail or provider)
PASS GroupSendCheck: 27 (regular GROUP, three AUTH/TLS clients, PG16, lock barriers; rejoin visibility checked; E2EE not certified)
PASS M2NetworkCheck: 52 checks
GroupSend exit=0
```

Maven chạy `clean verify` và `dependency:copy-dependencies` trong Docker với JDK 21. `git diff --check` exit 0.

### Regression khi trả MINE về `FOR UPDATE`

Tạm đổi cờ của MINE về chế độ ghi cho cả hai hàng và chạy lại `E2eeDevice`. Sau khi ghi kết quả, phục hồi bản sửa rồi chạy bộ kiểm tra ở trên.

```text
PASS JdbcFoundationCheck: 23 checks
java.lang.AssertionError: Concurrent MINE/PREPARE failed with SQLSTATE 40P01
Caused by: org.postgresql.util.PSQLException: ERROR: deadlock detected
  Detail: Process 1528 waits for ShareLock on transaction 803; blocked by process 33772.
Process 33772 waits for ShareLock on transaction 804; blocked by process 1528.
  Where: while locking tuple (0,6) in relation "chat_groups"
E2eeDevice integration check failed.
CHECK_EXIT=1
```

## Giải thích cho vấn đáp

- PREPARE giữ khóa nhóm trong lúc INSERT `group_epoch_members`. FK cần `FOR KEY SHARE` trên hàng `users` của người nhận. `FOR SHARE` tương thích với `FOR KEY SHARE`, nên PREPARE vượt qua FK và commit. Sau đó MINE lấy được khóa nhóm. Với `FOR UPDATE` trên user, FK phải chờ MINE và vòng chờ khép lại. [PostgreSQL 16, Bảng 13.3](https://www.postgresql.org/docs/16/explicit-locking.html#LOCKING-ROWS)
- `FOR SHARE` trên user vẫn xung đột với `UPDATE`, `DELETE` và `FOR UPDATE`. MINE kiểm `active` và `authVersion` dưới khóa. `FOR SHARE` trên nhóm vẫn xung đột với khóa ghi của các luồng thay đổi membership hoặc đóng nhóm. MINE kiểm membership và trạng thái nhóm, đọc epoch, rồi mới kết thúc transaction.
