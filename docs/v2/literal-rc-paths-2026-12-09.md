<!-- CURRENT-ANH-SCOPE-20261209 -->
> Ưu tiên code theo chỉ đạo mới: #131 Done theo scope composer, #133/#135/#202/#205 In Review; #136/báo cáo/video/tự đánh giá/slide để sau, không chặn task code. Anh7 Done/18 In Review/2 In progress. [Tiêu chí Done L03](anh-scope-done-2026-12-09.md) · [Native psql và kiểm lỗi SMTP từ JAR](native-psql-acceptance-2026-12-09.md). Không đóng cha/E04/RC tổng hoặc nhận hồ sơ đã xong; số cũ bên dưới giữ lịch sử.
<!-- /CURRENT-ANH-SCOPE-20261209 -->
# P3: đường dẫn ZIP chứa [RC] — 09/12/2026

Theo [review6255228153 của Khoa trên b6a9bd5](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/222#pullrequestreview-6255228153), đã sửa các runner đọc tên đường dẫn đúng nghĩa literal. Khoa đã đọc recovery historical signer, multi-HIDE/giới hạn100/actor-local, Gson2.13.2 và role-helper CI/opt-in; review là **COMMENTED**, chưa APPROVED. Khoa chờ kiểm độc lập đúng ba ZIP tại #203; Minh chưa review. Review request đang chờ hiện chỉ còn Minh.

## Phạm vi sửa

- Sáu runner: full RC, Admin spam, service wrapper/standalone, E2EE và release preflight.
- Resolve-Path/Get-FileHash đều dùng LiteralPath, gồm ZIP đầu vào và hash ZIP/JAR trước/sau. Các Get-Content/Test-Path/Get-ChildItem/Set-Content liên quan cũng dùng LiteralPath; Filter cho danh sách PID vẫn giữ là filter có chủ ý.
- Giữ encoding/BOM gốc của runner. Không sửa source Java, helper Java/IPC, SQL, JAR hoặc ZIP; không build lại application và không gọi thêm SMTP/Gemini thật.
- CI Windows chạy hồi quy đường dẫn ở cả PowerShell7 và Windows PowerShell5.1.

## Expected/actual

| Kiểm | Actual | Scope |
|---|---|---|
| PowerShell7.6.9 |354 checks PASS;87 lệnh thực từ runner;87 đối chứng wildcard cũ|ZIP hợp lệ và file ZIP/JAR decoy có nội dung khác; đường dẫn/thư mục chứa khoảng trắng và [RC]|
| Windows PowerShell5.1.26100.9818 |354 checks PASS;87 lệnh thực;87 đối chứng wildcard cũ|Cùng regression, parse cả6 runner; chưa đại diện toàn bộ RC trên shell cũ|
| Full RC PowerShell7 |PASS từ3 role ZIP đã kiểm hash, cả tên ZIP và thư mục có [RC]|Startup, account/social/history/Admin, pair/E2EE JVM, fault, DB001–007/restore/port, services fixture; xem raw log/result|
| Full RC Windows PowerShell5.1 |FAIL được giữ|Dừng tại psql NOTICE của migration002: NativeCommandError trong v2-db.ps1. Không gọi là path failure hoặc full legacy RC PASS|
| Full RC7 lần đầu / lần kiểm lại |History watchdog110s lần đầu;156 PASS ở lượt kiểm lại|Không thay Java helper/timeout/assertions. Thread dump ở40/70s của lượt kiểm lại cho thấy helper đang seed80 tin và xử lý/render history; giữ cả log timeout và diagnostics|

Regression lấy chính CommandAst của runner để thực thi, không dùng bản sao logic đã sửa. Đối chứng bỏ LiteralPath phải chọn sai file decoy hoặc không tìm được file. PSScriptRoot phụ thuộc file không được re-evaluate trong anonymous snippet; cờ LiteralPath tại root được kiểm qua AST, root thật được runner full sử dụng. Lượt fixture đầu phát hiện khác biệt PSScriptRoot này, đã sửa riêng regression harness; không bỏ kiểm ZIP/JAR, tăng timeout hoặc sửa runtime để làm xanh.

Lượt full RC legacy dừng và cleanup trước khi kiểm UI; giữ log thất bại. Full RC được chạy lại bằng PowerShell7 với cùng byte ZIP đầu vào, không thay cách xử lý lỗi/NOTICE trong v2-db.ps1. Vì vậy **chỉ chứng nhận LiteralPath trên cả hai shell và full RC trên PowerShell7**. Full-suite tương thích Windows PowerShell5.1 còn vấn đề native stderr riêng, không được che hoặc tự ghi Done.

## Artifact và tái lập

Ba file thực `User [RC].zip`, `Server [RC].zip`, `Admin [RC].zip` nằm trong thư mục `rc-literal-input-[RC]-…`; là bản sao byte-identical của bộ candidate trước. User ZIP f305ee8b942e845097cbc47cd4365269ad1af86afba5f8711bd627ea8eaa8d1e; Server598b0a39df71f0cfa4829de658ca3bda5b8536b02cd3e4b24a853c0f368c92ae; Admin7181b8386a3168678ece886e9ccb13a0536396be7f9e9d1396841b11552c578e. Raw result ghi SHA256 ZIP/JAR trước/sau và phase PID. Không đưa ZIP/config/kho khóa/password/DB dump vào Git.

```powershell
./scripts/checks/LiteralRcPathsCheck.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/checks/LiteralRcPathsCheck.ps1
# Full RC dùng pwsh7, JDK21, PG16 và JavaFX Windows; fixture DB riêng.
./scripts/verify-full-rc.ps1 -PostgresBin '<PG16>/bin' -UserZip '<folder [RC]>/User [RC].zip' -ServerZip '<folder [RC]>/Server [RC].zip' -AdminZip '<folder [RC]>/Admin [RC].zip' -RuntimeRef b6a9bd52c9e26c3bb784e41308f6305be520a511
```

[Raw log/result/review/metadata và manifest](../ai-evidence/member1_24127014/literal-rc-2026-12-09/). Các số assertions không là số chức năng. Lượt full dùng services fixture; dòng PENDING live trong raw result là gate của lượt fixture đó, không hủy bằng chứng live RC46/inbox đã xác nhận trước. Không lặp live.

## Checklist và việc còn lại của Anh

- [x] Khoa review đọc mã đúng b6a9bd5, ghi scope COMMENTED và P3; bỏ thông tin “Khoa chưa review head mới”.
- [x] Sửa P3 và hồi quy LiteralPath354 trên mỗi engine; full RC PowerShell7 dùng đúng3 ZIP [RC] cùng hash đã đạt.
- [x] #133/#202/#205: nối review/finding/fix/evidence, giữ ranh giới kiểm của tác giả với independent RC203.
- [x] #136: cập nhật report/runbook hiện hành, hướng dẫn môi trường tái lập; không nhận video/đóng góp/tự đánh giá đã được sinh viên xác nhận.
- [ ] Reviewer chốt bản sửa P3 và RC độc lập203; Minh review/kiểm chéo phần phụ trách; không tự approve hoặc merge dev/main.
- [ ] #133/#135/#136/#186/#202/#205 và hồ sơ cuối theo điều kiện riêng; #131 giữ In Review. Không đóng task toàn phần từ P3 hoặc COMMENTED này.

Task chi tiết Anh vẫn6 Done/15 In Review/6 In progress. Done95/103/189/190/193/194 giữ phạm vi cũ; các ô Final RC57 chức năng/17 mục hồ sơ chưa tự tick. Khoa chưa ghi đã kiểm độc lập3 ZIP; không đóng #203 thay Khoa. Bằng chứng tự động do Codex hỗ trợ, nguồn code/quyết định sinh viên giữ riêng.
