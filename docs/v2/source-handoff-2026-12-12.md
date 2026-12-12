# Bàn giao mã nguồn Final V2 cho Minh

Nhóm 14, lớp 24KTPM2. Hạn mới **19/12/2026** theo thông báo của nhóm trưởng. Nhóm chưa xác nhận giờ đóng hệ thống. Mốc dưới đây là kế hoạch nội bộ.

## Tạm dừng bàn giao ZIP ef2f2ad

[Khoa báo lỗi](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/138#issuecomment-7654713007). Anh tái hiện cả ba chế độ ở bước cuối, sau khi DB đã thay đổi. Với DB đã khởi tạo, sao lưu rồi dùng bộ đã sửa và chạy Migrate. Không chạy Fresh lần nữa trên DB này.

- [#233](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/233) bổ sung kiểm migration 001–007. [#234](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/234) chứa commit d8b8091 của Khoa, kiểm hai file SQL trước khi ghi DB, sửa launcher mặc định, cấu hình và hướng dẫn cài đặt trong [#232](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/232). Ưu tiên review và merge #233 trước.
- Bản thử 9b6bd79 có SHA-256 `0d485d72bfa684ef313e0bd8193a81fe2d1c7cf4ef4db2cfab4f1d528f043e07`. 400 mục ZIP, 399/399 tệp đúng hash. [Ảnh commit và dữ liệu](../ai-evidence/member1_24127014/final-v2-1212/git/README.md).
- Windows PowerShell 5.1 và PowerShell 7 đạt 63 kiểm tra native tổng cộng và 96 kiểm tra staging mỗi shell. [CI nhánh sửa](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48996491782).
- [#228](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/228#pullrequestreview-6314018313) đã sửa và được duyệt ở 60e38f9. Đã vào dev tại `aba1444`.
- Chỉ tạo tag và SHA-256 bàn giao mới sau khi tích hợp vào dev, chạy lại kiểm thử trên bản đó. Minh xác nhận tải được, Khoa kiểm DB độc lập rồi nhóm mới dùng cùng bộ JAR để quay video.

## Kiểm 9b6bd79 từ ZIP vừa dựng

[Trích kết quả DB](../ai-evidence/member1_24127014/final-v2-1212/db-232.txt) trên PostgreSQL 16 tạm. CI 4/4. Đã kiểm hai đường dẫn trong thư mục có khoảng trắng và [RC]. Chạy lệnh Fresh từ README-RUN.md bằng Windows PowerShell. Dùng DB riêng cho demo và nâng cấp.

| Runner | Fresh | Demo | Nâng cấp V1 | Migrate lần hai | Fresh trên DB có dữ liệu |
|---|---|---|---|---|---|
| src/scripts/v2-db.ps1 | Đạt | Đạt | Đạt | Đạt | Từ chối đúng |
| script/v2-db.ps1 | Đạt | Đạt | Đạt | Đạt | Từ chối đúng |

Cả 8 lần thành công đều có thông báo kiểm 001–007. So với ef2f2ad, nội dung 162 mục Admin, 188 mục Server, 148 mục User sau giải nén JAR và 18 thư viện trùng nhau. Không suy ra hash ZIP giống nhau. Chưa kiểm Docker trên volume riêng hoặc gọi dịch vụ thật lần nữa.

## Lịch sử bản cũ ef2f2ad

- Source [ef2f2ad](https://github.com/AnhPham2710apg/Group14-ChatSystem/commit/ef2f2adde3f450d24c0932337240eb00fc4f1c5d) trên dev. Giữ ba JAR của cùng một bản dựng trong suốt quá trình kiểm và quay video.
- Tệp `ChatSystem-V2-code-ef2f2ad.zip`, 26.416.232 byte, SHA-256 `5e7aaf50b57b2177613d2017428610b89f9e947b51fd6a461248720e68070851`.
- [CI dev](https://github.com/AnhPham2710apg/Group14-ChatSystem/actions/runs/48990532734) đạt 4/4. [#229](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/229) đã ghép kiểm tranh chấp và rollback. [#230](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/230) dành 255 giây cho tiến trình kiểm lịch sử có watchdog 240 giây. [#226](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/226) bổ sung hồ sơ Git và AI của Khoa.
- So với 0b69e74, không đổi mã ứng dụng, SQL hay cấu hình phát hành. Đã so sánh từng mục trong ba JAR với **bản dựng lại của Anh** đã qua full RC. Cả 498 mục, gồm 445 lớp Java, cùng 18 thư viện và 12 tệp script đều có nội dung trùng nhau. Hash vỏ JAR và ZIP có thể khác nhau giữa các lần build. Không gán hash file của Minh cho bản mới.

### Kết quả lịch sử của ef2f2ad, không áp dụng cho ZIP thay thế

| Bước | Kết quả |
|---|---|
| CodeBundleCheck | 399 mục ZIP, 398 tệp trong manifest. Không sai, thiếu hoặc dư. Quét 16.661 mục JAR không có phát hiện. Chỉ có bốn tệp chứng thư thử đã cố định hash. |
| Source giải nén | Maven clean verify trên Windows với JDK 21 đạt. |
| Kiểm JDBC qua TLS | JdbcFoundation 23, E2eeMembershipRace 63 trên PostgreSQL 16 tạm. Hai lỗi SQLState 42501 do chủ động kiểm rollback. |
| Tranh chấp đổi chế độ | SEND trước ghi 1 bản mã, tắt trước ghi 0. Sau rollback PUBLISH và kick không có sự kiện. Bỏ fixture thì thao tác thành công phát đúng sự kiện. |
| Preflight trên ba JAR ef2f2ad | Đạt kiểm tra thư viện, tách vai trò, hai UserApp, UI Admin và User, API chat nhóm và E2EE, DB mới và nâng cấp V1, rollback, backup, restore, chạy lại migration, thay DB và cổng. Đối chiếu lại cả ba JAR sau kiểm thử, không thay đổi byte nào. |
| Phạm vi | Không gọi lại SMTP/Gemini thật. Full RC nhiều JVM và kiểm 27 ca spam ở 0b69e74 là bằng chứng trước đó. Vẫn cần kiểm lại gói nộp sau khi ghép tài liệu. |

[Hash và kết quả trích từ runner](../ai-evidence/member1_24127014/final-v2-1212/bundle-check.txt) · [Ảnh commit từng người](../ai-evidence/member1_24127014/final-v2-1212/git/README.md) · [Checklist](final-v2-checklist.md)

## Minh kiểm tra và ghép hồ sơ sau khi có ZIP thay thế

Chờ nhóm công bố **tên tệp và SHA-256 mới** tại [#138](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/138). Trong PowerShell tại thư mục tải về, nhập đường dẫn tới đúng ZIP code và dán 64 ký tự hash từ thông báo đó. Không dùng hash do chính lệnh kiểm tệp vừa tải trả về làm giá trị mong đợi. Gói thử của #234 chỉ dùng kiểm quy trình.

```powershell
$ErrorActionPreference = 'Stop'
$zip = (Get-Item -LiteralPath (Read-Host 'Duong dan ZIP code moi theo #138')).FullName
$expected = (Read-Host 'SHA-256 cua ZIP code theo #138').Trim()
if ($expected -notmatch '^[0-9a-f]{64}$') { throw 'Invalid SHA-256' }
$actual = (Get-FileHash -Algorithm SHA256 -LiteralPath $zip).Hash
if ($actual -ne $expected) { throw 'ZIP hash mismatch' }
if ($actual -eq '5e7aaf50b57b2177613d2017428610b89f9e947b51fd6a461248720e68070851') {
    throw 'Retired ZIP ef2f2ad'
}
$code = Join-Path $PWD ('code-' + [guid]::NewGuid().ToString('N'))
Expand-Archive -LiteralPath $zip -DestinationPath $code
py -3 (Join-Path $code 'src/scripts/checks/CodeBundleCheck.py') $code $zip
if ($LASTEXITCODE -ne 0) { throw 'CodeBundleCheck failed' }
Write-Output $code
```

1. Dùng thư mục mới tạo bởi đoạn lệnh trên. Kiểm SHA-256 riêng cho gói AI/Git theo thông báo bàn giao. Giữ nguyên `src/`, `release/`, `script/`, `README-RUN.md` và `SHA256SUMS.txt`. Chạy CodeBundleCheck **trước** khi thêm hồ sơ, vì chương trình từ chối tệp ngoài manifest.
2. Làm theo `README-RUN.md` để dựng PostgreSQL 16 thử và chạy ChatServer rồi ChatUser và ChatAdmin trên Windows với Java 21. Không đóng gói cấu hình đã điền thông tin riêng, kho khóa cá nhân hoặc dữ liệu chạy thử.
3. Chép gói hồ sơ vào cùng thư mục gốc. Giữ `README.md` ở gốc theo [quy định AI](../AI_RULES.md), kèm nhật ký của ba thành viên, thư mục `git/` và minh chứng. Phiên #029 của Minh trong [#228](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/228) đã được Minh ghép vào dev tại `aba1444`. Dùng phiên #029 trong nhật ký chính, bỏ phụ lục trùng.
4. Bổ sung báo cáo đã được nhóm rà soát, URL YouTube mở được và bản tự đánh giá theo đúng mẫu. Bản nháp tự đánh giá của từng cá nhân trong nhật ký AI chưa thay thế bản theo mẫu môn học.
5. Tạo ZIP nộp từ nội dung thư mục gốc. Giải nén thử vào thư mục khác, kiểm lại số tệp, hash và khởi chạy. Lưu SHA-256 của ZIP nộp **riêng** với manifest code và biên nhận thật tại [#138](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/138).

## Kế hoạch đến 19 tháng 12

| Mốc đề xuất | Người thực hiện | Đầu ra |
|---|---|---|
| 12–13/12 | Anh và Minh | Xác nhận SHA, giải nén và chạy bản bàn giao. Ghi riêng lỗi chặn nếu có. |
| 14–16/12 | Anh và Khoa | Quay demo trên cùng bộ JAR. Kiểm tra quyền xem video và thay URL tại mục 6.1 báo cáo. |
| 17/12 | Cả nhóm | Chốt phản hồi báo cáo, nhật ký AI từng người, ảnh Git và bản tự đánh giá theo mẫu. |
| 18/12 | Minh tổng hợp, Anh và Khoa kiểm chéo | Giải nén thử ZIP nộp, chạy lại các luồng chính, kiểm DB và URL. |
| 19/12 | Người nộp của nhóm | Xác nhận hạn trên hệ thống môn học, nộp và lưu biên nhận. |
