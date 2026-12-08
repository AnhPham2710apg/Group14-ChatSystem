# Runbook nghiệm thu code V2 — #133/#135/#205

Base hiện tại222/a6a9642, runtime7a47181. Đây là chuẩn bị nghiệm thu; chưa có full E2EE RC. Ghi lại SHA, hash JAR/ZIP, môi trường, lệnh, expected/actual, người kiểm và link evidence ở mỗi bước. Không dùng CI hoặc các lượt test source thay cho cùng artifact cuối.

## 1. Gate trước RC

- Minh sửa217 rejoin/relogin cùng active device lấy lại key từng có quyền; giữ khoảng vắng/revoked/outsider bị chặn.
- Kiểm thêm MINE/PREPARE đồng thời: user/group/FK lock order không có40P01. Rejoin57 hoặc UI88 đơn lẻ không thay regression có barrier; đối chiếu PG log deadlock thay vì chỉ nhìn tổng PASS.
- Minh sửa218 retry cùng id/frame sau đổi mode cả hai chiều và epoch; guards quyền trước duplicate, không tăng rows/events/counter lần nữa. Insert mới sai mode vẫn bị từ chối.
- Minh sửa220 output cũ/store lạ và containment/reparse; không tự xóa private store của người dùng.
- Khoa bàn giao213/214/acceptance thành PR với base/source rõ; kiểm UI gửi/giải mã/fingerprint/rotation thật, không chỉ giữ khóa trong RAM của fixture.
- Review đúng head, ghép theo device/crypto/epoch → send/history → UI → fault221; kiểm xung đột quanh LiveDirectPane, ChatClient, CI và migration. Cần reviewer khác tác giả trước merge dev theo CONTRIBUTING.

Thiếu gate nào ghi BLOCKED, owner và head cần nhận. Không gọi bản chỉ chat thường là full E2EE RC.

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

Sau khi ghép E2EE, đối chiếu selector của verify-jdbc.ps1 và chạy E2eeDevice/E2eeSend/E03/G06/RetryOffline cùng regression. Trên base hiện tại các selector đó chưa đủ; không bỏ lỗi compile hoặc tự chép parent đang bị chặn để chạy xanh. Mỗi fix phải được kiểm lại trên đúng integrated SHA.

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

Chạy `verify-release-preflight.ps1 -PostgresBin <pg16> -SkipBuild` với bản source đã build ở cùng SHA. Đối chiếu script/schema được ghép tới001–007; baseline hiện tại chỉ001–005 và có thể thiếu fix fixture budget của220. Ghi rõ workaround nếu có, không dùng SkipUi để nhận full UI.

Khoa kiểm fresh, upgrade V1, rollback lỗi, rerun, V1/V2 backup/restore; so sánh ciphertext/sender device/key version/history/intervals/ledger/auth-version/reset state. Đổi DB/cổng ngoài JAR, giữ nguyên hash rồi chạy lại API. Kết quả DB từ Khoa phải có exact RC/hash và evidence, không chỉ ghi số assertions.

## 5. Nhiều process từ ZIP đã giải nén mới

Chạy Server, Admin và2–3 User qua launcher tương ứng, PID riêng. Kiểm từ dữ liệu fixture: account/profile/password/revocation; social/online/create group; Admin189/190; DIRECT/GROUP; search hit ngoài trang, CLEAR không đổi peer; offline/delivery/read; lost-response retry; restart Server/User; send/kick/leave/lock race; E2EE/fingerprint/rotation/rejoin sau mất cache/đổi mode; AI trong E2EE luôn bị chặn. Không dùng nhiều cửa sổ trong một JVM làm bằng chứng nhiều process.

Trên RC live UI dùng dịch vụ thật, xác nhận inbox riêng; không gửi key/password vào chat/evidence. Kiểm network/401/quota bằng test double có kiểm soát riêng, không cố tạo lỗi provider thật để chứng minh negative case.

## 6. Chốt kết quả

Mỗi hàng matrix có PASS/FAIL/BLOCKED theo phạm vi, không cộng assertions trùng thành scenarios. Fix thay SHA/hash phải build và retest phần ảnh hưởng; cập nhật review cho head mới. #202/#205/#135 còn mở khi thiếu gate. README/AI log/prompt/evidence và thông tin đóng góp do người phụ trách xác nhận; báo cáo/video/slide theo RC đã chốt làm sau code.
