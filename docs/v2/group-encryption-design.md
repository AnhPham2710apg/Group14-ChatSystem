# E01 — Thiết kế mã hóa nhóm và migration (đề xuất)

Refs #125, G01 #119/#151, F03 #89, F06 #92/#152, E02–E04 #126–#128. F03 đã merge qua #143. Anh xác nhận phạm vi G01 để triển khai E01–E04, còn review chung cho chi tiết thiết kế và cách nối ứng dụng. Migration E01 dùng `003` trên pipeline F06, sau `001_auth_version` của F06/A02 và `002_message_client_id` của C02 khi đủ cả ba phần. [Quyết định phạm vi](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/151#issuecomment-7337504530) · [F03 #143](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/143)

## 1. Mô hình đe dọa và giới hạn

TLS xác thực server/bảo vệ transport. E2EE hướng tới bảo vệ nội dung đối với mạng trung gian, server/DB chỉ lưu ciphertext, admin hệ thống và thành viên không thuộc epoch. Không bảo vệ khi endpoint đã bị kiểm soát, thành viên hợp lệ sao chép plaintext, hoặc mất khóa thiết bị. Metadata (ID, thời gian, hội nhóm, kích thước) vẫn lộ cho server. Không hứa forward secrecy cho tất cả lịch sử hoặc thu hồi ciphertext đã giải mã. Server độc hại có thể tráo public key nếu thiết bị không kiểm fingerprint ngoài kênh; không tuyên bố E2EE an toàn trước server thay thế khóa trong trường hợp chưa xác minh.

## 2. Thiết bị, identity và envelope

- Phạm vi G01 là một thiết bị giữ khóa hoạt động trên mỗi tài khoản. Một thiết bị có thể có nhiều socket. Client sinh khóa riêng X25519 và Ed25519 rồi đăng ký khóa công khai qua phiên xác thực. Kho khóa E02 dùng PKCS#12 với mật khẩu kho riêng. Máy chủ chỉ nhận khóa công khai và gói khóa đã bọc.
- Fingerprint phiên bản 1 tính SHA-256 trên ASCII `group14-device-fingerprint`, byte `1`, public key X25519 32 byte rồi public key Ed25519 32 byte. Người dùng so sánh fingerprint của đúng tài khoản và thiết bị qua kênh độc lập trước khi cấp khóa hoặc tin chữ ký. Khi đổi thiết bị phải xác minh lại.
- Suite 1 dùng HPKE RFC 9180 base mode X25519/HKDF-SHA256/AES-256-GCM và Ed25519, bản Tink Java 1.24.0 đã kiểm trên JDK 21. Gói không kèm prefix Tink. Migration lưu raw public key và fingerprint mỗi trường 32 byte, encapsulated key 32 byte, khóa bọc 48 byte và chữ ký 64 byte.
- `info` của HPKE gồm ASCII `group14-key-envelope`, byte `1`, group ID và key version mỗi trường 32 bit, rồi identity người gửi và người nhận. Mỗi identity gồm user ID 32 bit, UUID thiết bị 128 bit và fingerprint 32 byte. Số ghi theo thứ tự byte lớn trước. Chữ ký Ed25519 bao phủ `info || encapsulated_key || wrapped_key`. Client kiểm fingerprint, người nhận, epoch và chữ ký trước khi giải mã. Server kiểm membership và quyền cấp/lấy envelope.

## 3. Ciphertext tin nhắn

Thiết bị có quyền sinh group key AES 256 bit mới cho mỗi epoch. Gói tin phiên bản 1 gồm byte phiên bản `1`, nonce ngẫu nhiên 12 byte và ciphertext kèm tag 16 byte. AAD gồm ASCII `group14-group-message`, byte `1`, group ID và conversation ID 64 bit, key version và sender user ID 32 bit, sender device ID và client message ID dạng UUID 128 bit theo thứ tự byte lớn trước. Retry giữ lại gói đã mã hóa và cùng client message ID. E03 cần giới hạn số nonce dùng với cùng khóa trên toàn bộ các thiết bị trước khi mở gửi nhóm thật. Server lưu gói trong `messages.ciphertext`, epoch trong `key_version`, `content` NULL. Tin seed V1 thiếu dữ liệu xác thực cần giữ trong lịch sử và hiển thị trạng thái không giải mã được.

## 4. Vòng đời và quyền

E03 điều phối transaction theo thứ tự khóa đã chốt V1; snapshot `group_epoch_members` chứa thành viên hợp lệ và thiết bị đã xác minh tại thời điểm tạo epoch. `PENDING` đến khi có envelope đầy đủ và đồng bộ membership; chỉ một `ACTIVE` cho nhóm. Thay thành viên/thiết bị hoặc khóa/xóa tài khoản làm epoch cũ ngừng nhận tin mới ngay tại điểm thay đổi; chưa đủ envelope thì chặn gửi và hiển thị đang cập nhật khóa. Không cho thành viên đã rời nhận envelope epoch mới. Khi tin đã commit trước thời điểm đổi, lịch sử vẫn theo ranh giới quyền DB; ai đã giữ khóa cũ không thể bị buộc quên khóa.

Server xác thực actor từ session và kiểm quyền OWNER khi bật/tắt mã hóa. Kiểm quyền membership/identity khi phân phối và truy vấn envelope. G05 giữ khóa trong cùng giao dịch khi kiểm epoch và lưu tin. Admin không có quyền giải mã đặc biệt. Đổi chế độ chỉ có hiệu lực với tin mới. E04 tắt LLM trong chat E2EE. Tìm kiếm phía server chỉ tìm tin thường.

## 5. Recovery và migration

Khi mất thiết bị, thu hồi đăng ký cũ, đăng ký và xác minh thiết bị mới. Chỉ cấp khóa của phiên bản tiếp theo theo quyền nhóm. Máy chủ không khôi phục khóa cũ. Giữ chức năng tạo nhóm mã hóa ở trạng thái chưa mở cho tới khi luồng khóa và gửi hoạt động đầy đủ.

`script/v2-migrations/003_group_key_epochs.sql` ghi phiên bản trong cùng giao dịch với các thay đổi schema. Script thêm `key_devices`, `group_key_epochs`, `group_epoch_members` và `group_key_envelopes`, kèm khóa ngoại, giới hạn một thiết bị hoặc phiên bản khóa đang hoạt động và kiểm độ dài. Khóa ngoại giới hạn người nhận theo từng phiên bản khóa. E03 chịu trách nhiệm kiểm thành viên ACTIVE và đủ dữ liệu phân phối khóa. C02/E04 review thêm điều kiện cho các tin V2 mới và giữ dữ liệu V1.

## 6. Nghiệm thu/review

Kiểm chứng local ngày 02/12/2026 do Codex thực hiện trên PostgreSQL 16.15 với ba cơ sở dữ liệu thử riêng. E01 độc lập áp dụng `001 → 003`. Cài mới cùng C02 áp dụng `001 → 002 → 003`. Bản nâng cấp từ V1 đã có C02 tiếp nhận `003`, giữ bản ghi `002` và dữ liệu người dùng, tin nhắn, nhóm và người tham gia có sẵn. Cả ba chạy lại thành công và qua `group-key-schema-check.sql`. Phép kiểm này xác minh schema và ràng buộc khóa ngoại bằng byte thử. Kiểm mật mã và gửi tin mã hóa từ client thuộc E02–E04.

- [x] Anh đã xác nhận phạm vi một thiết bị, không khôi phục khóa cũ, tắt LLM trong chat E2EE. F03 đã merge.
- [ ] Anh/Minh/Khoa review fingerprint, suite, kho khóa và cách nối thao tác bật/tắt ở G01/E03.
- [ ] Minh review ảnh hưởng C01/C02, schema ciphertext/event/history.
- [ ] E02: vector interoperability; từ chối ciphertext/envelope/signature/fingerprint không hợp lệ, đảm bảo không có plaintext/khóa trong DB/log.
- [ ] E03: đổi thành viên/thiết bị đồng thời với gửi, không sử dụng epoch cũ cho tin sau khi đổi.
- [ ] E04: demo end-to-end, mất khóa, trạng thái cập nhật key, rõ ranh giới giữa TLS/E2EE.
