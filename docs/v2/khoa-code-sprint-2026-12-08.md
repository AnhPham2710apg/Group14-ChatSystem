# Bàn giao code Khoa ngày 08/12

Base tích hợp `1f0b14f` từ PR #207. Phần client crypto đã bàn giao riêng ở PR #211, dựa trên source #173. Hai nhánh giữ phạm vi review riêng. [Phân công #186](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/186) · [CODE-08 #211](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/211)

## Đổi khóa nhóm và kiểm đồng thời

- Migration `006_group_epoch_lifecycle` giữ `005_group_history_intervals` của base. `006` kiểm tên migration đã dùng và dừng khi số bị trùng. Khi ghép cùng Minh, đối chiếu sổ migration trước khi chốt thứ tự chạy.
- Thao tác đổi thành viên, trạng thái account/device và chế độ nhóm thu hồi epoch đang dùng hoặc đang chờ trong cùng giao dịch. Gói khóa lịch sử và khoảng lịch sử hiện có được giữ lại. Chủ nhóm chuẩn bị danh sách thiết bị rồi công bố đầy đủ các gói cho cùng phiên bản.
- PostgreSQL 16.15/JDK 21. `E03EpochCheck` đạt 33 ca đối với vòng đời epoch và hàng khóa. `G06NetworkCheck` đạt 30 ca gửi nhóm thường qua dispatcher production và TLS, gồm gửi đồng thời với loại thành viên, vào/rời nhóm và khóa OWNER. Hai kết quả này chưa gồm gửi bản mã qua `MESSAGES.SEND`.
- Khi ghép #196/#197, Minh nối `GroupEpochService` vào giao dịch gửi sau bước kiểm ID gửi lại. Hàm `requireSendEpoch` đang lấy khóa user rồi group, nên gọi trước khi lấy khóa group chia sẻ hoặc thống nhất dùng kiểm tra dưới các khóa đã giữ. Ghi head và chạy lại các ca tin mã hóa trước/sau đổi thành viên. [CODE-12 #199](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/199) · [CODE-13 #200](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/200)

```powershell
mvn verify org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
./scripts/verify-jdbc.ps1 -PostgresBin 'C:/path/to/PostgreSQL/16/bin' -Check G06
```

## Kiểm cơ sở dữ liệu

Runner xác minh migration `001` đến `006`, và thêm thiết bị, phiên bản khóa, người nhận và gói khóa vào dữ liệu được đối chiếu khi phục hồi. Lượt `-SkipBuild -SkipUi` trên gói vừa build đạt cài mới/demo, nâng cấp V1, rollback/chạy lại, V2 backup/restore và đổi DB/cổng. API sau phục hồi đạt 3 ca, M2 đạt 4 ca và gửi nhóm thường đạt 5 ca. Lượt đầy đủ trước đó đã qua hai UserApp JVM nhưng dừng ở ca đăng nhập User trong `ReleaseUiCheck`. Chạy lại bằng PowerShell 7 trên đúng SHA của bản ứng viên phát hành khi #202 hoàn tất. [CODE-16 #203](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/203)
