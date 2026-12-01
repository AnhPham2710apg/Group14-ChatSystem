# G02 — Tạo nhóm, rename, danh sách (#120)

Draft trên C01 `89e459c`; G01 #119/#151 chưa chốt. DAO/service tạo group, OWNER/member, GROUP conversation và participant trong một transaction; toàn bộ member ID được khử trùng, khóa/kiểm trạng thái theo ID tăng dần trước insert. Rename giữ nguyên groupId/conversationId. User đọc nhóm theo membership, Admin hệ thống đọc metadata qua `ADMIN.GROUPS.*`, không đọc tin hoặc khóa; quyền dựa trên DB, actor từ kết nối. Group list lọc tên, sort whitelist tên/ngày tạo, cursor keyset.

Chỉ cho tạo nhóm thường lúc này; request encrypted=true trả CONFLICT để không tạo trạng thái mã hóa nửa vời. E01/E02/E03 và G01 cần review trước khi cho phép provisioning thật. G03/G04 chịu trách nhiệm thay đổi thành viên/role, event và UI.

`GroupHandlers.install(dispatcher, db)` đã chuẩn bị các action CREATE/RENAME/LIST/GET và ADMIN.GROUPS.LIST/GET theo F01. C01 hiện chưa mount auth thật trong ServerMain; không thay fail-closed thành guard giả. Sau khi auth integration được merge, lắp GroupHandlers và ConversationHandlers trên dispatcher đã được AccountHandlers cài version guard. Mỗi service tiếp tục kiểm ACTIVE/role/membership trong DB. Không đổi chung ServerMain của Anh/Minh trên draft này.

Kiểm `GroupCreateCheck.java` trên database V1 seed riêng bằng JDK21, PostgreSQL JDBC 42.7.2. Dependency BCrypt từ nhánh auth integration hoặc Maven cần có khi biên dịch toàn source C01. Các ca: actor khác/invalid member, encrypted fail closed, lỗi constraint test-only ở bước participant để kiểm rollback sau khi đã insert group/member/conversation, khử trùng, OWNER, participant, rename ID, filter/admin và member guard. Chưa chạy tuyến TLS từ UI vì phụ thuộc auth/G04.

**Kết quả local 01/12:** toàn source compile JDK21 PASS (dùng BCrypt 0.4 từ auth integration); GroupCreateCheck 11 checks PASS, PostgreSQL 16.15 disposable. Cluster dừng. [Evidence](../ai-evidence/member3_24127421/session-2026-12-01-m1-g02.md).
