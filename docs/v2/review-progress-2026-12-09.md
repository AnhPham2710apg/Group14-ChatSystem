# Review được request và bộ bàn giao RC — 09/12/2026

Lượt này xử lý review và bàn giao kỹ thuật theo yêu cầu chủ repo, không làm báo cáo học phần/video/slide/tự đánh giá. Source/code được đọc của PR222 là848f421; commit tiếp theo chỉ ghi tài liệu/evidence, không thay application/SQL/JAR/ZIP.

## Review đã đăng

Sau xác nhận riêng “Cho phép đăng14review”, đã đăng8 APPROVE scope nhật ký (#160/#162/#164/#167/#174/#175/#183/#210),3 REQUEST_CHANGES (#154/#163/#165),3 COMMENT (#155/#156/#212), đúng commit_id của từng PR, khác tác giả. Search review-requested:@me sau đăng trả0PR. Không merge/close PR gốc hoặc approve222 của Anh.

- #154/8b658a1: LoginRow thiếu fullName cho B03; fix CODE-02 đã có ở207/222, không merge bản cũ làm mất fix.
- #163/1b0bad3: hai finding cũ đã sửa, nhưng OutDir trùng target/release vẫn qua prefix guard; lib nguồn và đích trùng, bước xóa lib làm mất nguồn trước copy. Chỉ đối chiếu mã/đường dẫn, không chạy thao tác xóa. Dùng hardening220 đã ghép222 hoặc supersede rõ ràng.
- #165/4c2d6c8: rejoin ghi đè from/through, mất khoảng lịch sử cũ; cần interval implementation đã tích hợp222. Chưa chạy lại DB/UI của PR gốc.
- #155/#156 là draft theo scope/base cũ; chưa có independent auth/DB/RC acceptance ở lượt này. #212 là phương án AI tự động cũ, không đưa lại thay icon/consent mỗi lần của215/216/222.

8PR log được kiểm1539 lượt link local (có lặp giữa các snapshot),0missing;4ảnh174 được xem trực tiếp, đúng UI preview, không nhận là live V2. Lời tự khai/ô Minh tự điền không được biến thành xác nhận của reviewer. Approval log không phải approval code hoặc Done hồ sơ.

## Review Khoa hiện hành

Khoa đã [COMMENTED đúng848f421](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6259255079) về LiteralPath/native psql/SMTP fixture và kiểm riêng native process trên PowerShell5.1/7.7. URL review chính xác được đối chiếu qua API trong bước ghi bằng chứng, không dùng COMMENTED như APPROVED. PG riêng của Khoa chưa kết nối được; #203 vẫn thiếu kiểm độc lập đúng3ZIP. Minh còn pending review222.

## Bộ bàn giao sẵn sàng

Local artifact: `V2-RC-review-848f421-[RC].zip`,68,502,485bytes; SHA256 `c0a55f1612e59f5d3e4d6d1926ca0a01ab59bce2ba5d0511891c3f3fcbdc2133`. Chứa source archive git848f421, đúng3roleZIP nguyên byte, manifest/checksum, launcher kiểm hash mặc định và fullRC opt-in. Chưa upload hoặc xác nhận Khoa nhận được ở máy khác; không ghi đường dẫn local là link chia sẻ nội bộ đã hoạt động.

Integrity4hash đạt trên PowerShell7/WindowsPowerShell5.1;32script trong source archive parse được và có native-helper/v2-db/fullRC/R03/checks cần thiết.4guard fixture đạt: integrity không tạo cluster/run-dir; hash sai bị từ chối; manifest path thoát folder bị từ chối; thiếu binaryPG bị chặn trước giải nén/cluster. Kiểm tên runtime/private entries không thấy .git/.env/pg-password.tmp/postmaster.pid; không gọi đó là một lượt quét secret toàn bộ mới. Không rerun fullRC/live trong lượt đóng kit; fullRC trước giữ nguyên scope/evidence.

Minh204 bàn giao bộ ZIP có thể truy cập → Khoa203 kiểm DB độc lập → Anh205 chốt acceptance → Minh206 chốt bundle với psql-native.ps1. Task cha giữ owner, source/reviewer không bị đổi theo assignee. #136/#137/#138 hồ sơ vẫn để sau code. Chưa có task toàn phần mới đủ Done; Anh7 Done/18 In Review/2 In progress.

[Payload/review links và giới hạn](../ai-evidence/member1_24127014/requested-reviews-2026-12-09/reviews.md) · [Metadata kit/review](../ai-evidence/member1_24127014/requested-reviews-2026-12-09/metadata.json) · [Native/fullRC trước](native-psql-acceptance-2026-12-09.md).

## Follow-up code: staging overlap còn trong222

Khi đối chiếu finding163 với packager hiện hành, phát hiện staging-overlap vẫn có trong222, dù hardening reparse/cert inventory đã được ghép từ220. Nhận định chung rằng mọi finding ở PR gốc đều đã có fix trong222 phải được giới hạn lại: fullname154 và interval165 đã có delta, còn staging163 được sửa trong follow-up này.

`package-release.ps1` giờ chuẩn hóa build staging và từ chối output bằng staging, nằm trong staging hoặc bao staging trước Maven và trước ghi/xóa. Positive fixture có root/output `[RC]` phát hiện thêm Push-Location/Resolve-Path còn mặc định wildcard; cả hai đã chuyển LiteralPath. Không sửa Java application/SQL, không build lại hoặc thay3role ZIP. Có thể dùng kit848f421 trước cho fullRC history, nhưng khi bàn giao source/packager phải dùng head có fix mới; kit mới được tạo riêng theo commit mới, không ghi đè kit cũ hoặc nhận hash cũ là build mới.

PackageStagingCheck chạy chính script đã sửa trong repo thử chỉ chứa file giả:70checks PASS trên PS7 và WindowsPowerShell5.1. Kiểm5case output chồng staging (gồm normalized/case variant), Maven canary không được gọi và inventory không đổi;2positivecontrol là output `[RC]` và sibling release-sibling `[RC]` chép đủ12file đúnghash, mọi source fixture giữ nguyên. Không chạy bản cũ có xóa staging để tái hiện. Lượt đầu positivecontrol FAIL ở Push-Location wildcard, giữ fixture thất bại và sửa script; không bỏ kiểm. CI Windows thêm chạy regression ở cả hai shell.
