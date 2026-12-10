# E02 — Mã hóa và khóa thiết bị

## E02 đã kiểm trên nhánh M3

`GroupMessageCipher` chạy ở phía client bằng JDK 21. Nó sinh khóa AES 256 bit và mã hóa bằng AES-GCM với tag 128 bit. Phần dữ liệu xác thực bổ sung theo thứ tự byte lớn trước gồm chuỗi ASCII `group14-group-message`, phiên bản một byte, ID nhóm và hội thoại 64 bit, phiên bản khóa và ID gửi 32 bit, UUID thiết bị gửi và UUID yêu cầu gửi, mỗi UUID 128 bit. Gói nhị phân gồm một byte phiên bản, nonce 12 byte và phần ciphertext nối tag.

Nonce được sinh bởi `SecureRandom` mỗi lần mã hóa. E03 cần giới hạn số lần mã hóa cộng dồn cho mỗi khóa giữa các thiết bị trước khi đưa luồng gửi vào sử dụng. Khi thử gửi lại cùng yêu cầu, client giữ nguyên gói đã mã hóa và ID gửi đã tạo. [Tài liệu JDK Cipher](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/javax/crypto/Cipher.html) · [NIST SP 800-38D](https://csrc.nist.gov/pubs/sp/800/38/d/final)

Theo phản hồi của Anh ngày 02/12, E02 giữ một thiết bị khóa cho mỗi tài khoản và máy chủ không khôi phục khóa cũ. `DeviceKeys` sinh X25519 và Ed25519 bằng Tink Java 1.24.0. Fingerprint SHA-256 lấy từ `group14-device-fingerprint`, một byte phiên bản và hai khóa công khai 32 byte theo thứ tự X25519 rồi Ed25519. Client phải đối chiếu fingerprint ứng với đúng tài khoản/thiết bị qua kênh đáng tin cậy trước khi nhận gói từ người gửi hoặc cấp khóa cho người nhận. [Phản hồi G01](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/151#issuecomment-7337504530) · [Tink HPKE](https://developers.google.com/tink/hybrid)

`GroupKeyEnvelope` dùng HPKE base mode X25519/HKDF-SHA256/AES-256-GCM và chữ ký Ed25519, không dùng prefix của Tink. `info` gồm ASCII `group14-key-envelope`, một byte phiên bản `1`, ID nhóm và phiên bản khóa 32 bit, sau đó danh tính người gửi rồi người nhận. Mỗi danh tính có user ID 32 bit, UUID thiết bị 128 bit và fingerprint 32 byte. Số ghi theo thứ tự byte lớn trước. Chữ ký bao phủ `info`, encapsulated key 32 byte và khóa bọc 48 byte theo thứ tự đó. Kích thước gói khớp migration E01 `003`. E03 kiểm quyền membership và epoch trước khi cấp/nhận gói. [Tink wire format](https://developers.google.com/tink/wire-format) · [RFC 9180](https://www.rfc-editor.org/rfc/rfc9180.html)

`DeviceKeyStore` lưu cặp khóa thiết bị vào PKCS#12 trên máy người dùng với mật khẩu kho riêng. Caller truyền thư mục cục bộ, mật khẩu ASCII có ít nhất 12 ký tự và quản lý vòng đời mật khẩu. Khi mở kho, caller dùng user ID và device ID đã đăng ký. Lần tạo đầu yêu cầu hệ tệp hỗ trợ hard link, để chỉ công bố file sau khi ghi xong và tránh hai lượt đăng ký ghi đè nhau. Tạo kho, xác minh fingerprint qua giao diện và đăng ký/thu hồi thiết bị qua server cần nối vào luồng ứng dụng trước nghiệm thu tích hợp.

```powershell
mvn verify dependency:build-classpath '-Dmdep.outputFile=target/e02-classpath'
$classpath = 'target/classes' + [IO.Path]::PathSeparator + (Get-Content target/e02-classpath -Raw).Trim()
java --class-path $classpath scripts/checks/E02CipherCheck.java
java --class-path $classpath scripts/checks/E02EnvelopeCheck.java
```

Ngày 03/12 trên JDK 21, Maven `verify` thành công, bộ kiểm AES-GCM đạt 17 ca và bộ kiểm gói khóa/kho thiết bị đạt 26 ca. Kiểm độc lập bằng Bouncy Castle 1.83 mở gói và xác minh chữ ký theo cả hai chiều với Tink. Bouncy Castle chỉ dùng cho lần đối chiếu local. [E02 #126](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/126)

## Bàn giao CODE-08 cho API server

Ngày 08/12, ghép phần client đã có vào base tích hợp #207 tại `1f0b14f`. Maven `verify` đạt trên JDK 21. `E02CipherCheck` đạt 17 ca, `E02EnvelopeCheck` đạt 26 ca.

Giữ nguyên biểu diễn nhị phân và thuật toán của #173. UUID dùng dạng chuẩn của `UUID.toString()` trên JSON. Hai public key và fingerprint dưới dạng Base64 chuẩn biểu diễn đúng 32 byte mỗi giá trị. Người dùng kiểm fingerprint ứng với người gửi/nhận trước khi thiết bị chấp nhận danh tính. Private key và passphrase chỉ dùng ở client.

| Dữ liệu | Phần client đã cung cấp |
|---|---|
| Danh tính | ID tài khoản, UUID thiết bị, public key X25519/Ed25519 và fingerprint tính lại từ hai public key. |
| Gói trao khóa suite 1 | ID nhóm, phiên bản khóa, danh tính người gửi và nhận. Các trường nhị phân Base64 giải mã lần lượt thành encapsulated key 32 byte, wrapped key 48 byte, chữ ký 64 byte. |
| Nội dung tin | Đề xuất dùng `encryptedContent` gồm `ciphertext` Base64, `keyVersion` và `senderDeviceId`. `conversationId` và `clientMessageId` đi cùng request. Server lấy user gửi từ phiên. Kết quả SEND/LIST/AROUND/sự kiện dùng chung cấu trúc và để `content` là `null` cho tin mã hóa. |

Gửi lại giữ nguyên ID và bản mã. Trạng thái chờ đổi khóa, thiếu khóa hoặc khóa đã cũ phải giữ bản nháp e2ee và chặn gửi plaintext. Cần thống nhất tên action, DTO, mã lỗi, giới hạn gửi theo epoch và thời điểm khóa giao dịch với phần server trước khi nối vào UI. [Điều phối #188](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/188) · [CODE-08 #195](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/195) · [Backend #196](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/196) · [Backend #197](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/197)
