# T17: Sửa deadlock MINE với PREPARE (#217, review Anh 21:45)

Quy tắc: caveman + ponytail. Không push, không merge. Không thêm Co-Authored-By hay "Generated with Claude Code" vào commit.

## Bối cảnh
Worktree `C:/Users/Minh/Desktop/chatServer-t10`, nhánh `feature/v2-e2ee-device-api` (head `a7c4220`, PR #217).
Repro của Anh: C (vừa rejoin) gọi `GROUP_KEYS.MINE` → `GroupEpochService.mine` → `lockOpenMember` khóa `users(C) FOR UPDATE` (`GroupMembershipDao.lockUsers`), rồi chờ `chat_groups FOR UPDATE` (`lockGroup`). Cùng lúc OWNER A chạy `prepareDevices`: giữ `chat_groups FOR UPDATE`, INSERT `group_epoch_members` cần FK `FOR KEY SHARE` trên `users(C)` → chờ C. PostgreSQL abort với `40P01`.

## Việc
1. `MINE` chỉ đọc: khóa `users` của actor `FOR SHARE` (không xung đột với `FOR KEY SHARE` của FK) và `chat_groups FOR SHARE`. Vẫn kiểm `active`/`authVersion`/membership/closed trong cùng transaction như hiện tại. Giữ thứ tự `users → chat_groups`.
   - Cách nhỏ nhất: thêm biến thể khóa share trong `GroupMembershipDao` (ví dụ tham số `boolean share` hoặc hàm `shareUsers`/`shareGroup`), và `lockOpenMember` nhận cờ share; chỉ `mine` dùng share. Các writer (`prepare`, `publish`, `setEncryption`, revoke, membership) giữ `FOR UPDATE`.
   - Rà các đường khác chỉ đọc trong `GroupEpochService`/`DeviceHandlers` (ví dụ `DEVICES.LIST`) có cùng mẫu khóa `FOR UPDATE` users rồi group không; có thì sửa tương tự, ghi lại trong results.
2. Regression có barrier trong `scripts/checks/E2eeDeviceCheck.java` (hoặc file check mới đăng ký trong `scripts/verify-jdbc.ps1`): dùng `DatabaseBarriers.waiters` sẵn có trong repo. Transaction 1 giữ đúng lock prefix của MINE mới (share users(C)); transaction 2 chạy `prepareDevices` thật đến khi chờ / hoặc qua FK; transaction 1 tiếp tục khóa group. Kỳ vọng: không có `40P01`, cả hai commit, MINE sau đó trả epoch đúng. Test phải FAIL khi đổi lại `FOR UPDATE`; ghi output FAIL đó vào results.
3. Commit: `fix(e2ee): MINE dùng khóa share để không deadlock với PREPARE`.

## Không được đụng
UI, migration, `SendMessageService` (nhánh #218 sẽ merge sau).

## Cách kiểm tra (Git Bash)
```
MSYS_NO_PATHCONV=1 docker run --rm -v "C:/Users/Minh/Desktop/chatServer-t10:/src" -v "C:/Users/Minh/.m2:/root/.m2" -w /src maven:3.9-eclipse-temurin-21 sh -c "mvn -q --batch-mode --no-transfer-progress clean verify && mvn -q --batch-mode --no-transfer-progress dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency && echo BUILD_OK"
export JAVA_HOME="C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9" PATH="/c/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9/bin:$PATH" PGOPTIONS='-c client_min_messages=warning'
for k in E2eeDevice GroupSend; do powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jdbc.ps1 -PostgresBin 'C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin' -Check $k; done
```
Cả hai PASS, có regression mới.

## Ghi kết quả
`C:/Users/Minh/Desktop/chatServer/results/T17.md` (không commit): head mới, output check, output FAIL khi revert khóa, mục "Giải thích cho vấn đáp" (vì sao FOR SHARE không xung đột FOR KEY SHARE, vì sao không làm yếu kiểm auth/membership).
