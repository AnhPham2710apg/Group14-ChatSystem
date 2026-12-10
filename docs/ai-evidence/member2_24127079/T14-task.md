# T14: Sửa 2 finding review của Anh trên chuỗi E2EE #217 → #218 → #221

Quy tắc: bật caveman (trả lời ngắn) và ponytail (diff nhỏ nhất, không abstraction thừa). Không push, không merge. Không thêm Co-Authored-By hay "Generated with Claude Code" vào commit.

## Bối cảnh
Worktree: `C:/Users/Minh/Desktop/chatServer-t10`. Ba nhánh nối nhau, đều đã có trên `origin`:
- `feature/v2-e2ee-device-api` (#217, head `353a87a`)
- `feature/v2-e2ee-encrypted-send` (#218, head `9574e86`, nối trên #217)
- `feature/v2-retry-offline-check` (#221, head `7fdae32`, nối trên #218)

## Việc 1, trên `feature/v2-e2ee-device-api` (#217, P1)
Finding: thành viên C đã nhận envelope epoch N, bị remove rồi add lại (cùng thiết bị chưa revoke) thì `GROUP_KEYS.MINE` trả `[]`. Quyết định sản phẩm: rejoin vẫn giữ tin từng có quyền thấy, ẩn tin trong thời gian vắng mặt.
- `src/main/java/com/group14/server/dao/GroupEpochDao.java` hàm `mine`: bỏ điều kiện `AND e.created_at>=current_member.joined_at`. Giữ join `group_epoch_members` (snapshot) + `group_members` (phải là thành viên hiện tại) + `recipient.revoked_at IS NULL`. Epoch tạo lúc vắng mặt không có C trong snapshot nên tự bị loại; thành viên mới chưa từng có trong snapshot cũ nên vẫn không lấy được khóa cũ.
- `scripts/checks/E2eeDeviceCheck.java` quanh dòng 167-170: thay kỳ vọng `rejoin does not restore envelopes from before departure` bằng:
  1. Sau khi remove C, OWNER `prepare`/`publish` một epoch mới không có C (epoch lúc vắng mặt).
  2. Add C lại. Assert `c.mine` chứa đúng các epoch C từng có trong snapshot (`next.keyVersion()`), không chứa epoch lúc vắng mặt.
  3. Giữ các assert sẵn có: không phải thành viên thì `NOT_FOUND`; thiết bị revoked thì rỗng; thành viên mới không đọc epoch cũ.
- `docs/v2/e2ee-server-contract.md` nếu có trong nhánh: sửa CHỐT 3 thành "Thành viên mới không lấy được khóa trước khi vào. Người bị loại rồi vào lại lấy lại được epoch mình từng có trong snapshot, không lấy được epoch tạo lúc vắng mặt." Không có file thì bỏ qua.
- Commit: `fix(e2ee): rejoin giữ envelope của epoch từng được cấp`.

## Việc 2, trên `feature/v2-e2ee-encrypted-send` (#218, P2)
Trước tiên `git merge --no-edit feature/v2-e2ee-device-api` (đã có việc 1).
Finding: gửi thành công một ciphertext, OWNER tắt mã hóa, retry cùng `clientMessageId` trả `CONFLICT` thay vì trả tin đã lưu. Nguyên nhân: `src/main/java/com/group14/server/services/chat/SendMessageService.java` hàm `groupSend` kiểm `state.encrypted() != (encrypted != null)` (khoảng dòng 99) trước `messages.findByClientId` (dòng 102).
- Đảo thứ tự: sau các guard session/membership/closed đang có, gọi `findByClientId` trước; có bản cũ (đúng conversation) thì trả duplicate ngay. Chỉ áp kiểm mode, `canSend`, `countMessage` cho tin mới. Không đổi thứ tự khóa DB (`users → chat_groups FOR SHARE → conversations → group_key_epochs → messages`).
- `scripts/checks/E2eeSendCheck.java`: thêm 3 ca:
  1. Gửi ciphertext thành công, OWNER `setEncryption(false)`, retry cùng request trả đúng message id cũ; số dòng `messages` không tăng, `messages_sent` không tăng, không có thêm `MESSAGE.CREATED`.
  2. Chiều ngược: tin thường đã commit ở nhóm không mã hóa, OWNER bật mã hóa, retry cùng request trả tin cũ.
  3. Request mới (clientMessageId mới) sai mode vẫn bị `CONFLICT`.
- Commit: `fix(e2ee): gửi lại tin đã lưu trước khi kiểm chế độ mã hóa`.

## Việc 3, trên `feature/v2-retry-offline-check` (#221)
`git merge --no-edit feature/v2-e2ee-encrypted-send`. Không sửa gì thêm nếu không xung đột.

## Không được đụng
UI (`src/main/java/com/group14/user/**`, `admin/**`), migration đã có (`001`-`007`), file ngoài phạm vi trên.

## Cách kiểm tra (chạy trên từng nhánh sau khi sửa; chép output vào results/T14.md)
Build (Git Bash):
```
MSYS_NO_PATHCONV=1 docker run --rm -v "C:/Users/Minh/Desktop/chatServer-t10:/src" -v "C:/Users/Minh/.m2:/root/.m2" -w /src maven:3.9-eclipse-temurin-21 sh -c "mvn -q --batch-mode --no-transfer-progress clean verify && mvn -q --batch-mode --no-transfer-progress dependency:copy-dependencies -DexcludeGroupIds=org.openjfx -DoutputDirectory=target/dependency && echo BUILD_OK"
```
Check (Git Bash, `JAVA_HOME=C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9`, thêm `$JAVA_HOME/bin` vào PATH, `PGOPTIONS='-c client_min_messages=warning'`):
```
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jdbc.ps1 -PostgresBin 'C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin' -Check E2eeDevice
```
- Nhánh #217: `E2eeDevice` PASS.
- Nhánh #218: `E2eeDevice`, `E2eeSend`, `GroupSend` PASS.
- Nhánh #221: `RetryOffline` PASS.

## Tiêu chí xong
Ba nhánh có commit mới, các check trên PASS, `results/T14.md` (không commit, để untracked) ghi head từng nhánh, output check, và mục "Giải thích cho vấn đáp" (vì sao bỏ `joined_at` vẫn an toàn; vì sao tra duplicate trước kiểm mode không mở đường gửi sai mode).
