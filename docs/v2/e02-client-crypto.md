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
