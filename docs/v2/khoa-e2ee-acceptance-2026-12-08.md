# Chuẩn bị kiểm thử E2EE trước hạn 12/12

Ca kiểm của Khoa dựa trên hợp đồng API `e12a71e`. Nó dùng lại khóa và thuật toán từ #211. File kiểm nằm riêng để tránh thay API, migration và quy trình CI Minh đang triển khai. [Điều phối #188](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/188) · [CODE-13 #200](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/200)

## Chạy kiểm

```powershell
mvn verify org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath '-Dmdep.outputFile=target/e2ee-classpath'
$classpath = 'target/classes' + [IO.Path]::PathSeparator + (Get-Content -Raw target/e2ee-classpath).Trim()
java -cp $classpath scripts/checks/E2eeHandoffCheck.java --self-test
```

Chế độ `--self-test` kiểm gói khóa và frame tin Unicode, Base64 chuẩn và trường nội dung rỗng của tin mã hóa bằng dữ liệu cục bộ. Khi có cả #196 và #197, chạy `java -cp $classpath scripts/checks/E2eeHandoffCheck.java --wire <cổng>` từ repo, với server TLS trên `localhost` kết nối PostgreSQL thử riêng. Ca này tạo hai tài khoản mẫu một lần dùng trong DB thử để đăng ký thiết bị và thực hiện luồng đầy đủ. Đối chiếu fingerprint từ hai khóa được tạo trong fixture, tương ứng bước ngoài băng của người dùng thật. Hai client trong bộ kiểm này là hai phiên TLS, còn kiểm nhiều tiến trình JAR riêng thuộc nghiệm thu cuối.

## Các điểm nghiệm thu

| Phần | Kết quả cần thấy trên bản tích hợp |
|---|---|
| #198 giao diện User | Khi thiếu khóa, giữ bản nháp trong phiên, chặn gửi/AI, tin cũ hiển thị theo quyền và phần thiếu khóa có trạng thái rõ. Khi server và khóa sẵn sàng, dùng đúng epoch cho nội dung và xác minh fingerprint qua kênh độc lập trước khi chấp nhận thiết bị. |
| #199 đổi khóa | Loại thành viên thu hồi epoch đang dùng. Chủ nhóm công bố bộ gói mới theo danh sách thiết bị. Gửi lại yêu cầu công bố với cùng gói giữ nguyên epoch. |
| #200 gửi và tải lịch sử | Hai tài khoản xác minh thiết bị, trao khóa, giải mã sự kiện, LIST và AROUND. Cùng ID gửi lại trả tin đã lưu. Khi thành viên vắng mặt, tin trong khoảng đó không xuất hiện sau khi vào lại. Tin từng được phép xem giải mã được khi client vẫn có khóa cũ. |
| #203 DB trên gói cuối | Ghim SHA và kiểm checksum gói. Chạy fresh, nâng cấp V1, áp và chạy lại migration theo danh sách bản RC. Sau restore, đối chiếu lịch sử, ciphertext, thiết bị gửi và phiên bản khóa, rồi chạy lại API trên DB phục hồi. Kiểm bản sao lưu PostgreSQL bằng môi trường thử. |

Chính sách lấy lại khóa của các epoch từng được phép xem sau khi mở lại app hoặc đổi thiết bị cần nhóm xác nhận. Bộ kiểm giữ khóa cũ trong phiên thử và không tự kết luận chính sách cấp lại. Ghi riêng các lượt có server thật, các ca chỉ dùng fixture cục bộ, kết quả kiểm UI đóng gói và các lỗi còn mở khi chốt bản nộp.

## Kết quả trên nhánh thử ngày 08/12

- Nhánh thử có backend #218 tại `9574e86`. Bộ kiểm hai client chạy 40 ca qua dispatcher thật, TLS và PostgreSQL 16 tạm. Hai tiến trình độc lập thuộc bộ kiểm của #221. Trên #218, E2eeSend đạt 41, E03Epoch đạt 33 và G06 đạt 29 ca nhóm thường.
- Chế độ `--fixture` khởi động server nội bộ khi đã có `JDBC_CHECK_URL`, `JDBC_CHECK_USER` và `JDBC_CHECK_PASSWORD` của cơ sở dữ liệu thử. Runner dùng cùng môi trường cách ly với `verify-jdbc.ps1`. Chế độ `--wire` tiếp tục dùng được với server thử chạy sẵn.
- Preflight gói thử `-SkipUi` đạt kiểm ranh giới JAR, cài mới, nâng cấp, rollback, chạy lại, khôi phục V1 và kiểm API trên DB đã phục hồi với migration 001–007. Kết quả API từ JAR bao phủ chat thường. Gói CODE-15 của nhóm và UI đóng gói vẫn cần chạy nghiệm thu.
- Lượt trên `9574e86` chưa bao gồm mở lại ứng dụng sau rejoin và gửi lại sau khi đổi chế độ.
- Sau bản sửa `e6d21bd`, E2eeDevice đạt 57 ca và E2eeSend đạt 46 ca, bao gồm nhận lại gói đã được cấp cho cùng thiết bị và gửi lại sau đổi chế độ. [Kết quả #217](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/217#issuecomment-7520118341) · [Kết quả #218](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/218#issuecomment-7520120950)
- UI ở `9deee47` đạt 88 ca, gồm mở lại bằng cùng kho khóa rồi đọc được lịch sử đúng phạm vi sau rejoin. Preflight DB `-SkipUi` chạy lại trên gói thử có `e6d21bd` và đạt 001–007. Còn chờ nghiệm thu trên gói #202 và xác nhận lỗi khóa DB từng ghi nhận ở #217. [PR UI #223](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/223)
