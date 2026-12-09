Cập nhật scope09/12: runtime ứng dụng vẫn sau909f852, source/ref4dcd711; native psql runner sửa riêng không đổi Java/SQL/ZIP. [L03 Done theo scope](anh-scope-done-2026-12-09.md), [native psql và các gate còn mở](native-psql-acceptance-2026-12-09.md). Phần bàn giao/base ban đầu dưới đây là lịch sử.

> Cập nhật thực thi: #222 đã ghép backend217/e3b6a79,218/dcf12b1,221/40cf74c và UI223/65825ed. Anh sửa historical authorized signer + multi-HIDE ởbc47212; Gson đồng bộ909f852. Contract payload/error/locks hiện thực xem[e2ee-server-contract.md](e2ee-server-contract.md); phần bên dưới là baseline bàn giao ban đầu. [Kết quả và gate review/RC](e2ee-integration-progress-2026-12-08.md).

# Phương án A — base và bàn giao code của Anh

Ngày 08/12/2026, UTC+7. Đây là bản bàn giao kỹ thuật cho CODE-01/#188, không phải xác nhận cả ba thành viên đã duyệt contract hoặc hoàn tất V2.

## Base và quyền sửa file

Base ban đầu: PR #187, `e9338365501dc6801fc0a0f40235294014b88b4a`; phần code Anh ở #207. Bản ghép hiện tại là PR #222, nhánh `integration/v2-reviewed-code-20261208`, runtime `7a47181ce8af5a0637d1b9f5fd4c03d90edbec0e` (UI215 + search/CLEAR209 + thẻ AI216). Những commit sau đó đang bổ sung kiểm/evidence/docs, không nhận là full RC. Không lấy đồng thời cả chuỗi PR chat gốc và các bản tích hợp đã chọn lọc. Không tự merge dev/main; reviewer phải khác người viết.

| Người | Code và file giữ | Reviewer dự kiến |
|---|---|---|
| Anh | #189/#190 AdminDao, LiveAdminWorkspace, AdminM2Pane; #193 SocialPane, LiveGroupPane, UserWorkspace; #194 provider, launcher, cấu hình; ChoiceLabels và CI | Minh: Admin; Khoa: social/secret/wiring |
| Minh | #191/#192 LiveDirectPane cho search/CLEAR trước khi giao Khoa; #196/#197 device/envelope API và encrypted backend; #201 fault; #204 role package; #206 code bundle | Khoa/Anh theo tác giả thực tế |
| Khoa | #195 crypto/device store; #198 crypto UI sau bàn giao LiveDirectPane; #199 rotation; #200 G06; #203 DB/migration | Minh/Anh theo tác giả thực tế |

Trước khi sửa cùng file: gửi head SHA đã review, danh sách file và diff. Anh ghép CI/ChoiceLabels/UserWorkspace; không ghi đè WIP. Số migration tiếp theo cần Khoa kiểm tra trên nhánh tích hợp, không tự mặc định 006 còn trống ở các nhánh khác.

## Quyết định đã có

- Một thiết bị khóa logic/tài khoản, có thể nhiều socket; không khôi phục khóa cũ trên Server. Mật khẩu kho khóa độc lập mật khẩu đăng nhập.
- Nhóm mã hóa fail closed, AI bị tắt cho nhóm mã hóa. Không gửi plaintext/key cho Server để mở khóa tính năng.
- Người rời rồi vào lại giữ tin thuộc những khoảng từng có quyền, ẩn tin trong khoảng vắng mặt. Giữ migration 005 và khoảng lịch sử cũ.
- Không hạ E2EE thành tùy chọn để kịp hạn. Ưu tiên code; video/báo cáo/slide làm sau.

## Contract baseline; phần hiện thực đã cập nhật ở tài liệu server

Đã đọc PR #173 head `472a9bcb97b5eb8260cd35020b6005f6ca1a423f`, `docs/v2/e02-client-crypto.md`, và migration 003 tại base. Đây là contract hiện có, chưa phải runtime đã tích hợp:

- Device: X25519/Ed25519 public key 32 byte, fingerprint SHA-256 32 byte; UUID device và user ID; một active key device/user (unique index).
- Envelope suite 1: HPKE X25519/HKDF-SHA256/AES-256-GCM; encapsulated key 32 byte, wrapped key 48 byte, signature Ed25519 64 byte. Context và chữ ký phải giữ đúng byte order/identity của PR #173, không serialize lại tùy ý.
- Message: AES-256-GCM, nonce ngẫu nhiên 12 byte, tag 16 byte; AAD gồm group/conversation/key version/sender user/device/client request UUID theo PR #173. Retry cùng request giữ nguyên UUID và ciphertext; không mã hóa lại khi retry.
- Epoch schema: PENDING/ACTIVE/RETIRED, chỉ một ACTIVE/group, snapshot member/device và envelope theo user. Runtime hiện vẫn chặn gửi/tạo nhóm mã hóa; schema không chứng minh protocol đã chạy.

Tại thời điểm baseline, Minh và Khoa cần ghi chung payload/action/error thực tế cho đăng ký/thu hồi device, lấy danh tính/envelope, tạo/rotate epoch và encrypted send/history. Ghi rõ encode base64/giới hạn độ dài; ai xác minh fingerprint qua UI; giới hạn nonce theo key; chính sách offline OWNER; key-version conflict/retry; thứ tự khóa transaction giữa membership/epoch/send và kiểm quyền lịch sử. Không suy đoán tên action hoặc enum chưa có trong code. Bàn giao contract này trước prototype hai client để Anh kiểm độc lập.

## Cổng tích hợp #202 và nghiệm thu #205

#202 đã có head nguồn/search/CLEAR/backend/UI/rotation/G06 tích hợp; còn reviewer khác tác giả và RC cuối. Các phần bàn giao dưới đây được đối chiếu với contract hiện thực217/218. #205 cần RC đã ghép đủ, hai JVM/client thật, revoke/leave/rejoin/rotate/offline/retry, DB fresh/upgrade/restore và role ZIP. Kết quả Admin/social/secret của Anh chỉ là phần con; không đánh dấu cả hai task Done từ các test này.

Thứ tự: review fix nhỏ → search/CLEAR → device/backend envelope → crypto UI/rotation → race/fault → RC freeze → package/DB → acceptance → code bundle. Nếu hợp đồng hoặc code chưa đến, ghi owner/blocker thực tế và giữ task mở; không tạo bằng chứng giả.
