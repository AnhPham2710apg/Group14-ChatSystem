# E01 — Thiết kế mã hóa nhóm và migration (đề xuất)

Refs #125, G01 #119/#151, F03 #89, F06 #92/#152, E02–E04 #126–#128. Đầu vào G01 và F03 còn draft; không coi các lựa chọn mới đã được duyệt. Migration 002 là nháp trên pipeline F06; cần phối hợp Anh về migration auth_version của A02 trước khi tích hợp. Không triển khai primitive mật mã tự chế tại E01.

## 1. Mô hình đe dọa và giới hạn

TLS xác thực server/bảo vệ transport. E2EE hướng tới bảo vệ nội dung đối với mạng trung gian, server/DB chỉ lưu ciphertext, admin hệ thống và thành viên không thuộc epoch. Không bảo vệ khi endpoint đã bị kiểm soát, thành viên hợp lệ sao chép plaintext, hoặc mất khóa thiết bị. Metadata (ID, thời gian, hội nhóm, kích thước) vẫn lộ cho server. Không hứa forward secrecy cho tất cả lịch sử hoặc thu hồi ciphertext đã giải mã. Server độc hại có thể tráo public key nếu thiết bị không kiểm fingerprint ngoài kênh; không tuyên bố E2EE an toàn trước server thay thế khóa trong trường hợp chưa xác minh.

## 2. Thiết bị, identity và envelope

- Đề xuất G01: một thiết bị nhận khóa hoạt động trên mỗi tài khoản; nhiều socket không phải nhiều identity. Thiết bị sinh khóa riêng trên máy, public key X25519 và Ed25519 đăng ký qua session xác thực. Không gửi private key hoặc group key thô lên server. Khóa riêng dùng kho khóa thiết bị thích hợp; E02 review cách lưu và khả năng mất khóa.
- Fingerprint SHA-256 của định dạng public key chuẩn, có version và domain separation nhất quán cho cả bộ identity/signing key. Hiển thị fingerprint để thành viên kiểm tra theo kênh độc lập đáng tin cậy trước khi đồng ý cấp khóa. Thay key phải yêu cầu xác minh lại, không tin rollover âm thầm từ server. Không dùng tên hiển thị làm identity.
- Đề xuất dùng thư viện triển khai chuẩn HPKE RFC 9180 (X25519/HKDF-SHA256/AES-GCM suite được nhóm xác nhận) và Ed25519 ký metadata/envelope. Không tự ghép KEM/AEAD, không reuse ephemeral key; E02 chọn library đã review và chốt test vector. Bản migration lưu raw public key 32 byte, fingerprint 32 byte, encapsulated key 32 byte, wrapped 32-byte group key + 16-byte tag, Ed25519 signature 64 byte; nếu library chọn suite khác sửa migration candidate trước khi áp dụng.
- Envelope ký và bind protocol version, groupId, keyVersion, recipient userId/deviceId, identity fingerprint của người tạo và người nhận, encapsulated key + wrapped blob. Dùng serialization canonical có độ dài rõ ràng (không nối string mơ hồ); không dùng dữ liệu bí mật làm log. Máy nhận kiểm fingerprint/signature, epoch/member và recipient trước khi giải mã; fail closed, không fallback plaintext.

## 3. Ciphertext tin nhắn

Group key ngẫu nhiên 256 bit do thiết bị có quyền sinh cho mỗi epoch. AES-GCM với tag 128 bit; nonce 96 bit duy nhất theo key, do thiết kế E02 xác minh không tái sử dụng giữa nhiều thiết bị. AAD bind version, group/conversation, epoch, sender (identity) và clientMessageId, không cho thay đổi metadata khi tái phát. `messages.ciphertext` là binary versioned blob nonce/ciphertext/tag; `key_version` chứa epoch >0, `content` NULL. C02/E04 duyệt định dạng serialization và idempotency; không đặt key/nonce hoặc payload bí mật trong log. Migration không tạo khóa giả cho ciphertext seed V1, không tự giải mã lịch sử cũ.

## 4. Vòng đời và quyền

E03 điều phối transaction theo thứ tự khóa đã chốt V1; snapshot `group_epoch_members` chứa thành viên hợp lệ và thiết bị đã xác minh tại thời điểm tạo epoch. `PENDING` đến khi có envelope đầy đủ và đồng bộ membership; chỉ một `ACTIVE` cho nhóm. Thay thành viên/thiết bị hoặc khóa/xóa tài khoản làm epoch cũ ngừng nhận tin mới ngay tại điểm thay đổi; chưa đủ envelope thì chặn gửi và hiển thị đang cập nhật khóa. Không cho thành viên đã rời nhận envelope epoch mới. Khi tin đã commit trước thời điểm đổi, lịch sử vẫn theo ranh giới quyền DB; ai đã giữ khóa cũ không thể bị buộc quên khóa.

Server xác thực actor từ session, kiểm quyền OWNER khi bật/tắt mã hóa, quyền membership/identity khi phân phối và truy vấn envelope, đồng thời áp dụng epoch/send trên cùng transaction. Không cấp quyền giải mã đặc biệt cho admin. Nếu chuyển sang không mã hóa theo G01 được duyệt chỉ ảnh hưởng tin mới; UI cảnh báo rõ, không giải mã cũ tại server. E04 chỉ cho user chủ động chấp thuận nội dung gửi ra ngoài tới LLM, không tự gửi plaintext mã hóa.

## 5. Recovery và migration

Lost-device: đề xuất không recovery khóa cũ từ server. Thu hồi public device cũ, xác minh thiết bị mới, cấp khóa epoch tương lai sau consent nhóm; không tự cấp khóa cho lịch sử. Multi-device/backup/recovery nâng cao ngoài scope nếu nhóm không duyệt. Cần chốt G01 trước khi cho phép `encrypted=true` ở G02.

`script/v2-migrations/002_group_key_epochs.sql`: ledger transactional, thêm `key_devices`, `group_key_epochs`, `group_epoch_members`, `group_key_envelopes` với khóa ngoại, one-active-device/epoch và kiểm độ dài. Các FK giữ ranh giới recipient/epoch; chưa thay đổi bảng messages cũ hay đưa auth vào DB. Các điều kiện snapshot ACTIVE và envelope đủ là nghiệp vụ E03, không chỉ dựa constraint. Legacy demo không được quảng cáo là tin giải mã được. C02/E04 review thêm binding hoặc constraint cho các tin V2 mới mà không làm mất dữ liệu V1.

## 6. Nghiệm thu/review

Kiểm chứng local do Codex thực hiện: PostgreSQL 16.15, disposable DB, `v2-db.ps1 -Mode Fresh -Demo` và `-Mode Migrate` lần hai PASS; `group-key-schema-check.sql` PASS metadata, unique epoch, ownership và recipient FK. Không phải test mật mã/end-to-end. Các byte fixtures chỉ kiểm độ dài và FK. Cluster đã dừng.

- [ ] Anh/Minh/Khoa chốt fingerprint verification, thư viện và suite, G01/F03, một thiết bị, recovery, quyền bật/tắt. Đây là điều kiện Done của E01.
- [ ] Minh review ảnh hưởng C01/C02, schema ciphertext/event/history.
- [ ] E02: vector interoperability; từ chối ciphertext/envelope/signature/fingerprint không hợp lệ, đảm bảo không có plaintext/khóa trong DB/log.
- [ ] E03: đổi thành viên/thiết bị đồng thời với gửi, không sử dụng epoch cũ cho tin sau khi đổi.
- [ ] E04: demo end-to-end, mất khóa, trạng thái cập nhật key, rõ ranh giới giữa TLS/E2EE.
