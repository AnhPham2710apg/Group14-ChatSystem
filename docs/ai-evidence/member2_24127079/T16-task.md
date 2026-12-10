# T16: Review chéo phần điều phối tự sửa (#217, #218, #220)

Quy tắc: caveman + ponytail. CHỈ ĐỌC VÀ CHẠY KIỂM, không sửa code, không commit, không push.

## Phạm vi
Worktree `C:/Users/Minh/Desktop/chatServer-t10`:
- `git show a7c4220` (nhánh `feature/v2-e2ee-device-api`, #217): `GroupEpochDao.mine` bỏ lọc `e.created_at>=current_member.joined_at`; test rejoin trong `scripts/checks/E2eeDeviceCheck.java`; contract CHỐT 3.
- `git show e6d21bd` (nhánh `feature/v2-e2ee-encrypted-send`, #218): `SendMessageService.groupSend` tra `findByClientId` trước kiểm mode; 3 ca mới trong `E2eeSendCheck.java`.
Worktree `C:/Users/Minh/Desktop/chatServer-t9`:
- `git show f63f3a3` (nhánh `feature/v2-rc-package-prep`, #220): `package-release.ps1` kiểm `certs/` ngoài allowlist trước build và sau khi chép.

## Cần trả lời
1. Bỏ `joined_at` có làm thành viên mới hoặc người vắng mặt lấy được envelope không nên có không? Xét snapshot `group_epoch_members`, thiết bị revoked, epoch PENDING.
2. Tra duplicate trước kiểm mode: retry có thể trả tin của conversation khác, hoặc bỏ qua kiểm membership/closed không? Thứ tự khóa còn đúng `users → chat_groups FOR SHARE → conversations → group_key_epochs → messages` không?
3. Test mới có fail nếu revert phần sửa không?
4. `package-release.ps1`: có đường nào file ngoài allowlist vẫn lọt gói, hoặc script xóa nhầm file người dùng?
Chỉ báo lỗi thật (P1/P2), bỏ nit.

## Ghi kết quả
`results/T16.md` trong `C:/Users/Minh/Desktop/chatServer` (không commit): mỗi finding một dòng `file:dòng mức: vấn đề. cách sửa.`, hoặc "không có finding P1/P2".
