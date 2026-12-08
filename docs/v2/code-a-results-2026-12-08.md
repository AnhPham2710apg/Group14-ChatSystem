# Kết quả phần Anh — phương án A, 08/12/2026

Code tại [PR #207](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/207), base #187/e933836. Production code ở `905d0ee`; phần bổ sung sau đó là test UI/evidence/tài liệu. Không merge dev/main, không tự approve, không dùng CI/task board để nhận hoàn tất toàn V2.

## Task và bàn giao

| Task | Kết quả thực tế | Cổng còn lại |
|---|---|---|
| CODE-01 #188 | Base/SHA, quyền sửa file, merge map và contract đọc từ #173/migration003 | Minh/Khoa chốt payload/error/locking/nonce/runtime; chưa nhận là cả ba đã duyệt |
| CODE-02 #189 | fullName trong DAO/DTO/UI; giữ dòng thiếu user và username lúc đăng nhập | Minh review, RC |
| CODE-03 #190 | LT/EQ/GT đúng biên, giữ GE/LE tương thích ở thống kê bạn/hoạt động | Minh review, RC |
| CODE-06 #193 | Online/search → chọn sẵn user thật → nhóm thật; hủy, stale action và giữ nháp | Khoa review, RC |
| CODE-07 #194 | DPAPI store/ACL, launcher Server/client, Google endpoint cố định, prevention CI; đã chuyển cấu hình thật và bỏ hai User env plaintext sau kiểm chứng | Khoa review; cloud restriction/quota chưa kiểm |
| CODE-15 #202 | Có handoff/base, đã đọc source contract crypto; chưa ghép code chưa bàn giao | Minh #191/#192/#196/#197/#201, Khoa #195/#198/#199/#200 và review khác tác giả |
| CODE-18 #205 | Source acceptance và packaged regular DIRECT/GROUP/DB/GUI nhiều JVM | Full RC còn search/CLEAR/E2EE/rotation/G06 và review stack; giữ mở |

[Handoff](code-a-handoff-2026-12-08.md) ghi rõ file/owner, thứ tự tích hợp và các quyết định đã có. Video/báo cáo nộp/slide làm sau; tài liệu này chỉ là bằng chứng kỹ thuật cho code.

## Kiểm mới và phạm vi

| Kiểm | Actual | Phạm vi |
|---|---|---|
| AdminFinal | 74 PASS | Production AUTH/TLS/PG16; rename/soft-delete/NULL user, cursor timestamp trùng hai chiều, LT/EQ/GT/LE/GE biên và phân trang size1 |
| ProviderBoundary | 12 PASS | Fake key, không network; Google route đúng, chặn HTTP/custom host/port/userinfo/query/fragment/path; loopback qua test DI |
| CodeAUi | 56 PASS | UserApp/Admin thật, PG16/TLS; commit nhóm từ online và search, peer thấy nhóm; hủy/stale action/nháp; revoke group-member dialog; cột fullName/comparator |
| ServerSecret | 27 PASS | DPAPI/ACL/atomic replacement/corrupt metadata/junction; ba launcher chạy child JVM canary bằng fixture JAR |
| Live protected store | 10/10 PASS | Hai Gemini calls + một SMTP submission, kích hoạt mật khẩu chờ/thu hồi phiên; source integration |
| Release build/architecture | PASS | Maven package; 5132 dependency edges + negative fixtures; ba role JAR/entrypoint/manifest dependencies |
| Role ZIP preflight | PASS | Giải nén role/helper isolation/jdeps/hash; DIRECT sender6/peer3; hai UserApp JVM sender11/peer7; M2 full10/restored4; GROUP thường full7/restored5; API full12/restored3; User5/Admin3 smoke |
| DB preflight | PASS | Fresh/demo/upgrade/rerun/rollback/V1 và V2 backup-restore; đổi DB/port không rebuild JAR |

Maven không có JUnit suite; integration runner được chạy riêng. Preflight không gọi SMTP/Gemini và không chứng nhận crypto. 15 bộ backend có tổng 1.156 kiểm tra PASS. Chi tiết backend regression và số kiểm từng runner nằm trong `run-metadata.json` và `backend-regression.log` của evidence.

Model live `gemini-3.5-flash-lite`: rewrite/suggest trả 118/30 ký tự, không lưu nội dung. Mật khẩu B được quan sát trong RAM sau real SMTP send để kiểm kích hoạt, không đọc từ inbox. Người dùng đã xác nhận nhận thư lượt 07/12; email mới lượt 08/12 chưa có xác nhận inbox. Không nhận SMTP accepted là đã đọc thư.

## Secret local và giới hạn

Đã import store và đối chiếu chính xác với hai giá trị legacy trước khi bỏ `CHAT_LLM_KEY`/`CHAT_SMTP_PASSWORD` khỏi persistent User environment. Không đổi key/App Password. Quét chính giá trị đang dùng theo UTF-8/UTF-16: **2159 Git blobs, 785 files, 31 archive paths/36 unique nested archives/7824 entries, một shell history; 0 match, 0 key-pattern candidate, 0 skipped**. Phạm vi chi tiết trong JSON, không tuyên bố quét toàn máy hoặc remote objects đã xóa.

DPAPI bảo vệ lúc lưu theo tài khoản Windows; chương trình cùng user vẫn có thể giải mã/đọc bộ nhớ. Tiến trình/terminal cũ có thể giữ environment cũ và cần khởi động lại. Store ngoài repo/ZIP; xem [cách dùng](server-secret-store.md). Cloud restriction/quota/billing chưa được kiểm.

## Những lỗi đã gặp

Fixture Admin ban đầu thiếu opened_at và username quá dài: sửa dữ liệu kiểm thử. UI harness dùng text Cancel bị bản địa hóa và giả định form social mở đồng bộ: đổi sang ButtonType.CANCEL, chờ bất đồng bộ. ACL ban đầu đòi SeSecurityPrivilege, PowerShell nạp lệch module và pause làm mất exit code: sửa DACL-only, module đúng runtime, giữ exit code launcher. Log thất bại ban đầu vẫn giữ; kết luận dựa vào các lượt accepted/online-commit cuối.

Các log SQLState42501, reset unavailable và notification skipped trong regression là ca cố tình hạ quyền/gây lỗi; phải kiểm PASS và exit code từng runner, không chỉ tìm chữ ERROR.

## Xem lại

[Evidence và SHA256SUMS](../ai-evidence/member1_24127014/code-a-2026-12-08/), [metadata](../ai-evidence/member1_24127014/code-a-2026-12-08/run-metadata.json), [scan](../ai-evidence/member1_24127014/code-a-2026-12-08/secret-audit-results.json), [ma trận đã cập nhật](acceptance-matrix.md). CI snapshot `905d0ee` đạt 4/4; xem CI head mới nhất trực tiếp PR #207 khi review. Chưa có review độc lập/full RC; không đánh dấu Done task cha.
