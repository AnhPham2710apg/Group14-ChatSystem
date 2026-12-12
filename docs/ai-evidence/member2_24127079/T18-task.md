# T18 Review rotation/migration/transaction (#199) và race (#200) của Khoa trên #222

Quy tắc: bật `caveman` (trả lời ngắn) và `ponytail` (không thêm code thừa). Việc này CHỈ REVIEW, không sửa runtime.

## Mục tiêu
Minh là reviewer của Khoa cho CODE-12 (#199) và CODE-13 (#200). Đọc code Khoa viết trong commit `1f654e1` (và `4565fc2`) như nó đang nằm ở head `1881ae3` (`origin/integration/v2-reviewed-code-20261208`, PR #222), ghi findings có dẫn file:dòng.

File cần đọc:
- `script/v2-migrations/006_group_epoch_lifecycle.sql`
- `src/main/java/com/group14/server/dao/GroupEpochDao.java`, `GroupDao.java` (phần đổi)
- `src/main/java/com/group14/server/services/group/GroupEpochService.java` và nơi gọi nó (join/kick/leave/đổi mode/khóa OWNER)
- `scripts/checks/E03EpochCheck.java`, `scripts/checks/G06NetworkCheck.java`, `scripts/checks/E2eeMembershipRaceCheck.java`

Câu hỏi phải trả lời (theo điều kiện bàn giao #199/#200):
1. Người mất quyền (kick/leave/device revoke/account khóa) không nhận được envelope epoch mới; epoch cũ bị chặn khi gửi.
2. Rotation và cập nhật membership/mode nằm trong CÙNG transaction; rollback thì epoch không đổi; event chỉ phát sau commit.
3. Thứ tự khóa (FOR UPDATE / FOR SHARE) nhất quán với luồng SEND (`GroupMessage` send path) → không deadlock 40P01; nếu có thể deadlock thì chỉ ra cặp luồng.
4. Migration 006: chạy lại được (idempotent), upgrade từ DB có dữ liệu V1/005 không mất dữ liệu, có rollback/backup an toàn.
5. Không có fallback plaintext khi thiếu key.
6. Test: hai ca Khoa nói còn thiếu ở #200 — (a) SEND đồng thời với ĐỔI MODE, (b) giao dịch rollback thì KHÔNG phát event. Xác nhận có/không có test; nếu thiếu, viết ca test đề xuất (chỉ mô tả + phác code trong results, không commit vào nhánh).

## Được phép sửa
- Chỉ tạo `results/T18.md`. Không sửa file nào trong `src/`, `script/`, `scripts/`.

## Cách kiểm tra (chạy thật, ghi output)
Môi trường: `JAVA_HOME=C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9`, `PGOPTIONS='-c client_min_messages=warning'`, PostgresBin `C:\Users\Minh\AppData\Local\Temp\chatserver-t8-edb-16.16\pgsql\bin`.
```
git switch --detach origin/integration/v2-reviewed-code-20261208
mvn --batch-mode --no-transfer-progress clean verify
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jdbc.ps1
```
Nếu `verify-jdbc.ps1` có tham số chọn riêng E03/G06/MembershipRace thì chạy riêng các check đó và ghi số ca PASS.

## Tiêu chí xong
`results/T18.md` có: head đã review, lệnh + kết quả thật, findings xếp P1/P2/P3 với file:dòng và kịch bản lỗi cụ thể (không ghi nit), trả lời từng câu 1–6, và mục "Giải thích cho vấn đáp" (giải thích ngắn rotation epoch và thứ tự khóa để Minh nói lại được). Commit `results/T18.md` trong worktree, không push.
