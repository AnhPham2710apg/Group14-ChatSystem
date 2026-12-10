# Code handoff: native psql và negative services — 09/12/2026

Theo chỉ đạo **hoàn thành code V2 trước**, báo cáo học phần/YouTube/tự đánh giá/slide được hoãn và không dùng làm gate Done của task code. File này chỉ là lệnh/actual/evidence cần cho reviewer. Không thay Java application, SQL hoặc role ZIP/JAR, không gọi thêm Gemini/SMTP thật.

## Fix native psql

`scripts/psql-native.ps1` là boundary chung cho v2-db, R03 và các runner RC. `Continue` chỉ bao quanh native invocation; stderr/NOTICE giữ riêng và nhìn thấy, stdout scalar không lẫn NOTICE, preference được khôi phục. Native exit khác0 luôn throw, executable thiếu fail trước gọi, ON_ERROR_STOP giữ nguyên. Fresh vẫn từ chối schema đã có dữ liệu. Khi tách các runner/installer khỏi checkout phải kèm helper cùng thư mục scripts.

| Kiểm | Actual | Scope |
|---|---|---|
| PsqlNativeExitCheck |37 checks/12 child scenarios PASS trên PS7/5.1|Native C# process stub: NOTICE success, scalar42, exit17/23, executable thiếu, schema nonempty; không phải SQL schema acceptance|
| Full RC Windows PowerShell5.1 |PASS|PG16 thật; R03 fresh/demo/upgrade/rollback SQL lỗi/rerun/backup/restore; User/Admin/E2EE/fault/services fixture từ cùng3 ZIP [RC]|
| R03 lỗi SQL thật |PASS rollback/retry/data preservation|Migration003 cố ý gặp table conflict; lỗi vẫn làm runner throw và ledger/data/DDL được kiểm lại; không nuốt lỗi|
| LiteralPath regression |354 checks trên mỗi PS7/5.1 PASS|87 actual runner commands/87 wildcard negative controls; giữ fix P3|

Full5.1 đạt Account53, Social103, History156, Admin427/API43, E2EE owner46/member24/reopen17/creator-left27/restored22, fault6 và services fixture46. Crypto restore giữ endpoint; đổi port được kiểm API riêng. Chỉ xác nhận lượt chạy đã ghi, không biến thành nghiệm thu độc lập của Khoa/Minh. Lượt FAIL psql NOTICE và history timing ở commit4dcd711 giữ nguyên lịch sử; fix mới không tăng watchdog hoặc bỏ assertion.

## Ca SMTP lỗi từ đúng JAR

Flag mới `-CheckMailFailure` chỉ hợp lệ cùng `-UseFixtureProviders`, bị chặn với live trước setup/import secret. Helper Server test assembler gọi production PasswordResetService từ ChatServer.jar; ResetMailer double ném IOException cho một actor thử riêng. Password B thử chỉ truyền qua private OS pipe trong RAM và bị xóa sau kiểm, không ghi log/evidence.

UserApp từ ChatUser.jar mở reset form thật: disabled pending vẫn1, accepted-mail event0 ở lượt lỗi, B chưa được gửi bị Server từ chối, A còn đăng nhập được qua UI và session cũ vẫn có quyền. Pending không bị gọi là đã xóa: nó bị vô hiệu với delivered=false. Positive reset/activation/revoke của actor khác tiếp tục đạt.

- Combined stale+mail failure: **150 assertions/6 ca âm PASS**,7 fixture generations (1 provider failure),1 failed fixture delivery và1 accepted fixture reset.
- Mail-failure-only: **61 PASS**; default fixture: **46 PASS**, budget mặc định2 generations/1 accepted reset giữ nguyên.
- 4 tổ hợp mail-failure+live bị từ chối trước setup; CI compile helpers đúng role và kiểm guard, không chạy desktop hoặc dịch vụ thật.

Đây là lỗi adapter fixture để kiểm business behavior trên JAR, không nhận là lỗi SMTP provider thật hoặc gửi thêm email. Source adapter/network error checks trước đó giữ scope riêng. Hash ZIP/JAR không đổi; raw results ghi đầy đủ.

```powershell
./scripts/checks/PsqlNativeExitCheck.ps1
./scripts/verify-rc-services-standalone.ps1 -PostgresBin '<PG16>/bin' -UserZip '<User ZIP>' -ServerZip '<Server ZIP>' -UseFixtureProviders -CheckStaleCallbacks -CheckMailFailure -RuntimeRef 4dcd711dab0251eb1f44a4dc284bd6339cb5bfc4
# Bỏ CheckStaleCallbacks để kiểm riêng SMTP failure; bỏ cả hai flag để kiểm default46.
```

[Raw log/metadata/fixture failure/manifest](../ai-evidence/member1_24127014/anh-scope-native-2026-12-09/) · [Scope Done131](anh-scope-done-2026-12-09.md). Stub compiler ban đầu vướng Add-Type output wildcard; sửa riêng compiler fixture sang CodeDom. Lượt combined đầu được dừng có chủ ý khi thấy fixture đọc sai shape ACCOUNT.GET; assertion đổi sang typed ProfileClient, không đổi production hoặc bỏ kiểm. Các log/thông tin đó được giữ riêng, không gọi là PASS.

Code bundle206 cần kèm psql-native.ps1 bên cạnh v2-db/R03/RC scripts. #131 Done scope L03; #133/#135/#202/#205 chuyển In Review, cần peer chốt trên head mới. #136 ưu tiên P2/sau code; Final V2 vẫn cần hồ sơ khi nộp, nhưng hồ sơ không chặn đóng task code. Không merge dev/main hoặc tự approve222.
