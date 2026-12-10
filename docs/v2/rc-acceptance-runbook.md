<!-- CURRENT-ANH-SCOPE-20261209 -->
> Ưu tiên code theo chỉ đạo mới: #131 Done theo scope composer, #133/#135/#202/#205 In Review; #136/báo cáo/video/tự đánh giá/slide để sau, không chặn task code. Anh7 Done/18 In Review/2 In progress. [Tiêu chí Done L03](anh-scope-done-2026-12-09.md) · [Native psql và kiểm lỗi SMTP từ JAR](native-psql-acceptance-2026-12-09.md). Không đóng cha/E04/RC tổng hoặc nhận hồ sơ đã xong; số cũ bên dưới giữ lịch sử.
<!-- /CURRENT-ANH-SCOPE-20261209 -->
<!-- CURRENT-P3-LITERAL-20261209 -->
> Review mới: Khoa COMMENTED đúng b6a9bd5 (recovery/multi-HIDE/Gson/CI); P3 LiteralPath đã sửa và kiểm354 trên mỗi PowerShell7/5.1, full RC PowerShell7 với3 ZIP [RC] đạt. [Fix/log/giới hạn](literal-rc-paths-2026-12-09.md). Khoa còn chờ independent RC203 để chốt; Minh chưa review. Lượt full legacy5.1 dừng ở native psql NOTICE, giữ FAIL riêng. Không thêm live/đổi runtime; task tổng chưa Done.
<!-- /CURRENT-P3-LITERAL-20261209 -->
> Tiếp tục #131 ngày09/12: [callback chậm trên ZIP RC](llm-composer-rc-2026-12-09.md) đạt135 assertions/5 ca âm bằng fixture, default fixture46 vẫn đạt; không thêm live, không đổi ứng dụng/ZIP. #131 chuyển In Review, chưa Done; tổng task chi tiết Anh6 Done/15 In Review/6 In progress. Các snapshot review/CI/count trước đó giữ đúng head/lượt đã ghi.
> Cập nhật09/12: account/social/history/Admin/fault/restore từ cùng ZIP đã đạt; live RC46 đạt một lượt riêng cùng hash và người dùng đã nhận email. [Báo cáo full RC và scope/review](full-rc-progress-2026-12-09.md). Còn review độc lập222 và hồ sơ/kiểm chéo chung.

> Cập nhật09/12: hai UserApp JVM đồng thời từ cùng ZIP candidate đã đạt trao khóa/gửi/giải mã, kick–rejoin, mở JVM mới/cùng kho khóa, creator-left và DB restore/rerun001–007. [nghiệm thu E2EE nhiều UserApp JVM09/12](e2ee-userapp-rc-2026-12-09.md). Chưa có review trên155141a của Minh/Khoa; full RC/live cùng artifact đã đạt tự động, còn kiểm chéo độc lập và hồ sơ.

# Runbook nghiệm thu code V2 — #133/#135/#205

Base source tích hợp222: runtime sau ghép8ebf847 và fixbc47212, Gson đồng bộ909f852. Đây chưa phải xác nhận full RC; xem [kết quả](e2ee-integration-progress-2026-12-08.md). Ghi SHA/hash, môi trường, lệnh, actual/log và giới hạn từng lượt.

## 1. Gate trước RC

- [x]217/e3b6a79: rejoin/permission/MINE-PREPARE59 và mutation40P01, review APPROVED; đã tích hợp.
- [x]218/dcf12b1 +221/40cf74c: encrypted SEND46 và fault6 JVM độc lập đạt trên chuỗi tích hợp.
- [x]220/35c4d4a: đã ghép; package unknown-store/junction22 đạt.
- [x]UI223 đã ghép nguồn, sửa historical signer tại222/bc47212; GroupUi117 và DirectUi81 đạt theo lượt ghi trong report. Không tự approve223 gốc hoặc delta tự viết.
- [x]Bổ sung encrypted SEND/kick/leave/OWNER-lock23 với row barrier; G06 thường29/epoch33 đạt.
- [x]Live UserApp40 với Gemini2 calls/SMTP1 mail được người dùng cho phép đã đạt; giữ scope source lịch sử; live RC46 cùng ZIP đã đạt sau đó và inbox đã xác nhận.
- [ ]Reviewer khác tác giả kiểm delta recovery/multi-HIDE/CI/Gson và head222 mới; đối chiếu phần213 đã được đưa qua ancestry217, không ghép lại214 trùng UI.
- [x]Candidate cố định: nhiều process, DB fresh/upgrade/rerun/restore001–007 và live RC46 cùng ZIP/hash đạt09/12; xem full RC report. Không tự lặp live. Một artifact cuối thay đổi vẫn phải kiểm lại phần ảnh hưởng.

## 2. Bộ kiểm source và giao diện

Các ví dụ PowerShell dùng JDK21/Maven/PG16/JavaFX21. Thay `<...>` bằng đường dẫn local, không đưa credential vào command line.

```powershell
git rev-parse HEAD
git status --short
mvn -B -P release package dependency:copy-dependencies -DoutputDirectory=target/dependency
cmd /c scripts\compile.bat
java scripts/checks/ArchitectureCheck.java bin --self-test
java scripts/checks/ReleaseArtifactCheck.java target/release
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check CodeA
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check UiUnification -WithUi -UiOnly -JavaFxModules <fx-modules> -JavaFxNative <fx-native>
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check CodeA -WithUi -UiOnly -JavaFxModules <fx-modules> -JavaFxNative <fx-native>
./scripts/checks/ServerSecretCheck.ps1
py scripts/checks/check-secret-boundaries.py
./scripts/checks/PackageInventoryCheck.ps1
```

Các selector E2eeDevice/E2eeSend/E03Epoch/G06/E2eeRace/RetryOffline hiện có trong verify-jdbc.ps1. Chạy đúng bản tích hợp; provider fixture dùng -UseFixtureProviders, live cần opt-in riêng. Mỗi fix phải được kiểm lại trên đúng integrated SHA.

Giữ layout/màu V1, nút phụ trắng, input/dropdown phân biệt, bảng có thể cuộn tới cột cuối, AI thu gọn mặc định. Kiểm draft/account isolation, consent/cancel/stale callback và thiếu khóa/E2EE chặn plaintext/AI; lưu ảnh không có secret hoặc dữ liệu thật không cần thiết.

## 3. SMTP/Gemini qua UI — opt-in có chủ đích

Chạy trong process thử riêng để secret được import chỉ sống trong process này. User/Admin launcher thật phải lọc secret; không chạy demo client trực tiếp từ terminal đã import secret.

```powershell
. ./release/server-secret-store.ps1
$null = Import-ChatServerSecrets -Required
./scripts/verify-jdbc.ps1 -PostgresBin <pg16> -Check LiveServicesUi -WithUi -AllowLiveServices -JavaFxModules <fx-modules> -JavaFxNative <fx-native>
```

Runner gọi Gemini2 lần, gửi một reset email tới inbox thử đã cấu hình, qua AUTH/TLS/PG16 và UserApp thật. Kiểm consent cancel không gọi provider, kết quả chỉ vào draft sau Apply và không SEND; reset form gửi thư, mật khẩu cũ dùng được trước kích hoạt, mật khẩu từ mail adapter thật kích hoạt qua UI, phiên cũ bị thu hồi và pending bị tiêu thụ. Không đọc inbox: ghi riêng xác nhận nhận thư của người dùng. Source test cùng một JVM không thay nhiều role JVM/ZIP cuối. Lỗi/quota không được tự tăng timeout/bỏ assertion; giữ log, ghi rõ số call đã thực hiện trước khi quyết định retest.

Nếu provider lỗi, runner vẫn kiểm nhóm SMTP riêng và kết thúc exit1; không biến kết quả SMTP riêng thành live UI toàn bộ PASS. Hai request AI của cùng actor phải cách nhau theo cooldown10s của server; runner chờ theo thời điểm provider được gọi, không đổi rate limit production.

Kiểm harness đầy đủ không gọi dịch vụ ngoài: dùng cùng lệnh với `-UseFixtureProviders` thay `-AllowLiveServices`, không cần import store. Output ghi rõ `providerMode=fixture`, SMTP/Gemini là doubles; AUTH/TLS/PG16/UserApp vẫn thật. Kết quả fixture chỉ kiểm luồng, không thay acceptance live.

## 4. Đóng gói và DB trên cùng RC

Sau gate220, Minh đóng gói vào output mới/có inventory sạch. Không đưa local config/store/secret vào ZIP. Bảo đảm README tối thiểu ở gốc gói nộp theo rules; role ZIP chạy chứa đúng JAR/lib/cert/config/launcher cần thiết. Ghi SHA256 của artifact đã kiểm, không lấy hash từ bản khác.

Chạy `verify-release-preflight.ps1 -PostgresBin <pg16> -SkipBuild` với bản source đã build ở cùng SHA. Đối chiếu script/schema được ghép tới001–007; bản tích hợp đã có001–007 và fix220; vẫn kiểm output đúng SHA cuối. Ghi rõ workaround nếu có, không dùng SkipUi để nhận full UI.

Khoa kiểm fresh, upgrade V1, rollback lỗi, rerun, V1/V2 backup/restore; so sánh ciphertext/sender device/key version/history/intervals/ledger/auth-version/reset state. Đổi DB/cổng ngoài JAR, giữ nguyên hash rồi chạy lại API. Kết quả DB từ Khoa phải có exact RC/hash và evidence, không chỉ ghi số assertions.

## 5. Nhiều process từ ZIP đã giải nén mới

Chạy Server, Admin và2–3 User qua launcher tương ứng, PID riêng. Kiểm từ dữ liệu fixture: account/profile/password/revocation; social/online/create group; Admin189/190; DIRECT/GROUP; search hit ngoài trang, CLEAR không đổi peer; offline/delivery/read; lost-response retry; restart Server/User; send/kick/leave/lock race; E2EE/fingerprint/rotation/rejoin sau mất cache/đổi mode; AI trong E2EE luôn bị chặn. Không dùng nhiều cửa sổ trong một JVM làm bằng chứng nhiều process.

Trên RC live UI dùng dịch vụ thật, xác nhận inbox riêng; không gửi key/password vào chat/evidence. Kiểm network/401/quota bằng test double có kiểm soát riêng, không cố tạo lỗi provider thật để chứng minh negative case.

## 6. Chốt kết quả

Mỗi hàng matrix có PASS/FAIL/BLOCKED theo phạm vi, không cộng assertions trùng thành scenarios. Fix thay SHA/hash phải build và retest phần ảnh hưởng; cập nhật review cho head mới. #202/#205/#135 còn mở khi thiếu gate. README/AI log/prompt/evidence và thông tin đóng góp do người phụ trách xác nhận; báo cáo/video theo RC đã chốt (PDF không bắt buộc slide) làm sau code.

## 7. E2EE UserApp nhiều JVM từ cùng ZIP candidate

- [x] Hai UserApp cùng lúc, member mở lại qua JVM mới; client classpath chỉ dùng ChatUser.jar/lib của ZIP, Server JAR riêng.
- [x] Fingerprint sai/đúng, key distribution, SEND/decrypt, kick/rejoin/gap, creator-left/same-store, backup/restore/rerun001–007 đạt.
- [ ] Independent review/kiểm chéo RC và bộ nộp cuối; live RC46 hiện có đã đạt.

Chạy `scripts/verify-e2ee-userapp-rc.ps1 -PostgresBin <PG16/bin> -UserZip <ZIP> -ServerZip <ZIP> -RuntimeRef <SHA>` trên Windows/JDK21; script tạo database fixture riêng, không gọi live. Đọc [báo cáo09/12](e2ee-userapp-rc-2026-12-09.md) để lấy exact ZIP/JAR hashes và phân biệt restore cùng endpoint với migration endpoint chưa kiểm. CI chỉ compile helper, không chạy desktop UI trong job này.

## Full RC tiếp tục09/12 và live cùng artifact

Chạy verify-full-rc.ps1 với ba role ZIP và RuntimeRef; đọc [full RC report](full-rc-progress-2026-12-09.md) để phân biệt UI/API, role process và Server test assembler. Report-lock B4d có verify-rc-admin-spam riêng. Lượt live46 đã được cho phép riêng và người dùng xác nhận email; không tự lặp live. Muốn kiểm wrapper không liên hệ provider, dùng verify-rc-services-standalone -UseFixtureProviders; thiếu/cùng bật hai mode bị từ chối. Helper service chỉ chạy qua private wrapper, chặn console trực tiếp để tránh vô tình log IPC. CI chỉ compile/guard.

## 8. Bàn giao review hiện hành

Head kiểm155141a CI4/4; chưa có review Minh/Khoa trên head đó. #95/#103 đã Done theo scope UI; checklist Final RC không tự tick. [Danh sách delta, bằng chứng và task còn lại](rc-review-handoff-2026-12-09.md) giúp reviewer chọn kiểm chéo; lưu SHA/hash/lệnh/actual và phạm vi review thực tế.

## P3 LiteralPath và shell tái lập

Các runner đọc input/hash/đọc kết quả theo LiteralPath; xem [regression/full run](literal-rc-paths-2026-12-09.md). Dùng pwsh7 cho full RC đã được kiểm; Windows PowerShell5.1 mới chứng nhận phần đường dẫn, full suite dừng ở native psql NOTICE của v2-db.ps1. Không gọi NOTICE đó là lỗi đường dẫn hoặc full5.1 PASS. Khoa đã COMMENTED delta b6a9bd5; còn independent203/fix P3 được chốt, Minh chưa review.
