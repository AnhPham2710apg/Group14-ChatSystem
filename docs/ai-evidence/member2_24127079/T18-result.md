# T18 · Review rotation và race trên PR #222

Head `1881ae380dfb2cd95f754a00447073016f372398` (`origin/integration/v2-reviewed-code-20261208`). Review `1f654e1`, `4565fc2` và các caller tại head. Hai finding deadlock đến từ đọc source. Hai lịch thực thi đó chưa được chạy riêng.

## Findings

1. **P2 — SEND có thể deadlock với khóa tài khoản OWNER.** SEND lấy `FOR SHARE` trên các user theo ID tăng dần. Admin khóa trước tài khoản đích bằng `FOR UPDATE` rồi mới gọi hàm khóa toàn bộ thành viên nhóm của OWNER. Nếu ID thành viên nhỏ hơn ID OWNER, SEND có thể giữ khóa thành viên và chờ OWNER, trong khi Admin giữ OWNER và chờ thành viên. PostgreSQL có thể trả `40P01`. SEND retry tối đa ba lần, nhưng đường `changeState` không retry nếu giao dịch Admin bị hủy. Fixture E2eeRace cấp ID OWNER trước member nên lượt PASS không loại trừ vòng chờ với thứ tự ID ngược. Nên gom đủ tập user và khóa theo một thứ tự, kèm recheck tập quyền trước khi ghi.
   [SendMessageService.java:84](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/chat/SendMessageService.java#L84) · [GroupDao.java:13](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/GroupDao.java#L13) · [AdminService.java:38](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/admin/AdminService.java#L38) · [AdminService.java:51](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/admin/AdminService.java#L51) · [AdminDao.java:102](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/AdminDao.java#L102) · [01_create_database_postgres.sql:311](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/01_create_database_postgres.sql#L311) · [E2eeMembershipRaceCheck.java:42](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/E2eeMembershipRaceCheck.java#L42)

2. **P2 — PREPARE có thể deadlock với đổi trạng thái của thành viên khác hoặc thao tác device của thành viên đó.** PREPARE khóa user OWNER rồi khóa group `FOR UPDATE`. Insert snapshot sau đó cần khóa FK `FOR KEY SHARE` trên user người nhận. Trong lúc đó, giao dịch khóa tài khoản thành viên hoặc REGISTER/REVOKE device giữ user đó `FOR UPDATE` và trigger 006 chờ khóa group. Cả hai giao dịch có thể thấy member còn hợp lệ theo dữ liệu đã commit và chờ nhau khi ghi. Nên lấy trước các khóa user mà snapshot cần, theo cùng thứ tự với membership và SEND, rồi đọc lại roster dưới group lock.
   [GroupEpochService.java:79](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupEpochService.java#L79) · [GroupEpochService.java:197](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupEpochService.java#L197) · [GroupEpochDao.java:122](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/GroupEpochDao.java#L122) · [003_group_key_epochs.sql:35](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/003_group_key_epochs.sql#L35) · [DeviceHandlers.java:29](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/DeviceHandlers.java#L29) · [DeviceHandlers.java:62](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/DeviceHandlers.java#L62) · [006_group_epoch_lifecycle.sql:23](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/006_group_epoch_lifecycle.sql#L23) · [006_group_epoch_lifecycle.sql:48](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/006_group_epoch_lifecycle.sql#L48)

3. **P2 — Client đang mở nhóm không được báo khi OWNER đổi mode.** `SET_ENCRYPTION` commit rồi chỉ trả group cho OWNER. Peer dùng `GROUP.CHANGED` để tải lại quyền và mode. Sau khi OWNER bật mã hóa, peer còn ở mode thường có thể gửi field `content` qua TLS tới server. Server trả `CONFLICT` và không lưu tin, nhưng ứng dụng chỉ tự tải lại khi request lỗi có frame mã hóa. Peer có thể giữ UI cũ và gặp lỗi lặp lại cho đến khi refresh hoặc nhận event khác. Nên phát `GROUP.CHANGED` sau commit cho lần đổi thật và tải lại mode khi SEND trả xung đột mode.
   [GroupKeyHandlers.java:25](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/GroupKeyHandlers.java#L25) · [LiveDirectPane.java:166](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/user/LiveDirectPane.java#L166) · [LiveDirectPane.java:490](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/user/LiveDirectPane.java#L490) · [LiveDirectPane.java:510](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/user/LiveDirectPane.java#L510) · [ChatClient.java:45](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/user/services/ChatClient.java#L45) · [SendMessageService.java:102](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/chat/SendMessageService.java#L102)

4. **P3 — Một trạng thái hợp lệ dưới schema 005 có thể chặn nâng cấp 006.** 003 giới hạn mỗi nhóm một epoch `ACTIVE` nhưng cho phép nhiều `PENDING`. DB thử ở 005 với hai `PENDING` cùng nhóm trả `23505` khi tạo index. 006 rollback, giữ dữ liệu và không để lại ledger/index/function. Runbook nên có bước kiểm tra và xử lý các pending nếu nâng cấp DB từng dùng bảng epoch.
   [003_group_key_epochs.sql:25](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/003_group_key_epochs.sql#L25) · [006_group_epoch_lifecycle.sql:15](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/006_group_epoch_lifecycle.sql#L15) · [release-database.md:21](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/docs/v2/release-database.md#L21)

## Trả lời điều kiện bàn giao

1. **Mất quyền và epoch cũ.** Sau khi kick/leave, user ra khỏi roster. User bị khóa/xóa và device bị revoke bị loại ở truy vấn recipient. PUBLISH so lại roster với snapshot và bắt buộc tập envelope khớp đúng. MINE kiểm account/session và membership hiện tại, đồng thời lọc device đã revoke. MINE vẫn có thể trả envelope lịch sử cho device hiện còn đủ quyền. SEND mới cần epoch `ACTIVE`, đúng sender/device, và đủ quyền trong nhóm. Retry của tin đã commit có thể trả bản ghi cũ nếu sender vẫn có quyền, chẳng hạn người kế nhiệm OWNER, và không tăng counter.
   [GroupEpochDao.java:16](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/GroupEpochDao.java#L16) · [GroupEpochDao.java:48](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/GroupEpochDao.java#L48) · [GroupEpochDao.java:185](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/GroupEpochDao.java#L185) · [GroupEpochService.java:113](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupEpochService.java#L113) · [SendMessageService.java:89](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/chat/SendMessageService.java#L89)

2. **Transaction và event.** Join/kick/leave, đổi mode, khóa account và đổi device chạy mutation và retire epoch cũ trong cùng transaction nhờ trigger 006. Rollback khôi phục cả hai. PREPARE và PUBLISH là giao dịch riêng sau đó vì client cần bọc key, nên có khoảng thời gian nhóm mã hóa chưa có epoch `ACTIVE`. Handler phát `GROUP.CHANGED`, event account và `GROUP_KEYS.CHANGED` sau khi service commit. SET_ENCRYPTION thiếu event refresh cho peer như finding 3.
   [006_group_epoch_lifecycle.sql:23](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/006_group_epoch_lifecycle.sql#L23) · [GroupMembershipService.java:159](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupMembershipService.java#L159) · [GroupEpochService.java:47](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupEpochService.java#L47) · [JdbcDatabase.java:40](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/persistence/JdbcDatabase.java#L40) · [GroupHandlers.java:39](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/GroupHandlers.java#L39) · [GroupHandlers.java:141](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/GroupHandlers.java#L141) · [GroupKeyHandlers.java:36](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/GroupKeyHandlers.java#L36) · [AdminHandlers.java:36](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/network/AdminHandlers.java#L36)

3. **Thứ tự khóa.** SEND giữ users `SHARE` theo ID, group `SHARE`, conversation `SHARE`, rồi ghi counter/insert message. Membership giữ users, group, conversation theo cùng thứ tự với `UPDATE`. Đổi mode cập nhật group dưới `UPDATE`. SEND không nâng group lock, nên với riêng cặp SEND/đổi mode, thao tác lấy group lock sau thấy trạng thái sau khi thao tác trước commit. Hai vòng chờ ở findings 1–2 vẫn có thể xảy ra. `E03EpochCheck` gọi `requireSendEpoch` trực tiếp, có lock mạnh hơn luồng SEND thật, nên dùng E2eeRace/G06 để đánh giá đường production.
   [GroupMessageDao.java:12](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/dao/GroupMessageDao.java#L12) · [SendMessageService.java:89](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/chat/SendMessageService.java#L89) · [GroupMembershipService.java:159](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupMembershipService.java#L159) · [GroupEpochService.java:60](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupEpochService.java#L60) · [GroupEpochService.java:163](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/group/GroupEpochService.java#L163) · [E03EpochCheck.java:56](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/E03EpochCheck.java#L56)

4. **Migration.** 006 chạy lại an toàn khi ledger có đúng tên và các điều kiện trước đó còn đủ. Advisory transaction lock tuần tự hóa 006 giữa hai lượt chạy. Lượt đầu thêm index/trigger/function và ledger. R03 xác nhận backup/restore và giữ nguyên dữ liệu V1, với ca rollback cố ý ở 003. Check bổ sung trên 005 có dữ liệu xác nhận lỗi ở 006 rollback và lượt chạy thành công giữ fingerprint của chín bảng. Runbook yêu cầu dừng ghi, backup custom-format, thử restore trên DB khác và dùng backup để quay về V1.
   [006_group_epoch_lifecycle.sql:1](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/006_group_epoch_lifecycle.sql#L1) · [006_group_epoch_lifecycle.sql:78](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/script/v2-migrations/006_group_epoch_lifecycle.sql#L78) · [ci.yml:81](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/.github/workflows/ci.yml#L81) · [verify-v2-release-db.ps1:94](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/verify-v2-release-db.ps1#L94) · [release-database.md:21](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/docs/v2/release-database.md#L21)

5. **Thiếu key.** Khi client biết nhóm đang mã hóa, nó chặn gửi nếu thiếu key hoặc mã hóa lỗi. Retry giữ nguyên frame. Server từ chối tin mới sai mode, sai epoch hoặc sai sender/device trước khi ghi. Finding 3 mô tả rủi ro mode cũ phía client, vẫn bị chặn tại DB.
   [LiveDirectPane.java:490](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/user/LiveDirectPane.java#L490) · [SendMessageService.java:102](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/src/main/java/com/group14/server/services/chat/SendMessageService.java#L102)

6. **Hai ca #200 còn thiếu.** G06 chạy SEND/kick, kick/leave và OWNER lock/leave. E2eeRace chạy SEND song song với kick, leave và OWNER lock. E2eeSend đổi mode tuần tự. E03 rollback bằng JDBC trực tiếp và kiểm DB. G06 kiểm event sau một SEND đã commit. Không suite nào trong các suite trên thử SEND song song với đổi mode hoặc kiểm group event khi commit lỗi.
   [G06NetworkCheck.java:58](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/G06NetworkCheck.java#L58) · [G06NetworkCheck.java:101](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/G06NetworkCheck.java#L101) · [E2eeMembershipRaceCheck.java:49](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/E2eeMembershipRaceCheck.java#L49) · [E2eeSendCheck.java:191](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/E2eeSendCheck.java#L191) · [E03EpochCheck.java:81](https://github.com/AnhPham2710apg/Group14-ChatSystem/blob/1881ae380dfb2cd95f754a00447073016f372398/scripts/checks/E03EpochCheck.java#L81)

## Phác ca test cho #200

**SEND và đổi mode.** Dùng hai TLS client và điểm chờ DB xác nhận transaction nào lấy group lock trước. Thử cả hai thứ tự commit trên nhóm đang mã hóa để kiểm SEND ciphertext khi tắt mã hóa. Lặp lại trên nhóm thường với SEND thường khi bật mã hóa. Dùng nonce mới, và đối chiếu DB sau mỗi lượt.

```java
// Phác thảo. Dùng fixture và barrier của runner, mỗi lượt lấy một group mới.
var result = contendAtGroupLock(sendNewFrame, changeMode, firstOperation);
assertSuccessful(result.modeChange());
if (firstOperation == SEND) {
    assertSuccessful(result.send());
    assertOneMessageWithOriginalFormatAndExpectedCounter();
} else {
    assertCode("CONFLICT", result.send());
    assertNoMessageForNonceAndUnchangedCounter();
}
assertCommittedModeAndRetiredPriorEpochIfPresent();
```

**Rollback và event.** Trên DB tạm, đặt deferred constraint fixture cho đúng group thử để cho phép membership mutation chạy qua trigger retire rồi ép lỗi lúc commit. Gọi kick qua TLS. Làm tương tự với PUBLISH bằng fixture chặn activation lúc commit. Đăng ký từ các session liên quan trước request, lọc event theo group. Chạy lại khi bỏ lỗi fixture làm positive control cho subscriber.

```java
// Phác thảo. Chạy riêng cho kick và PUBLISH.
var before = readMembershipEpochAndEnvelopes(group);
try (var fixture = rejectCommitForThisGroup(group);
     var events = subscribeGroupAndKeyEvents(clientSessions, group)) {
    assertRequestFailed(awaitMutationResponse());
    assertEquals(before, readMembershipEpochAndEnvelopes(group));
    assertNoMatchingEvents(events, boundedTimeout);
    fixture.allowCommit();
    assertSuccessful(awaitMutationResponse());
    assertExpectedCommittedEvent(events, boundedTimeout);
}
```

## Giải thích cho vấn đáp

Epoch là số phiên bản khóa của nhóm. Khi roster, device, account hoặc mode đổi, DB retire khóa cũ cùng giao dịch đổi quyền. Sau commit, OWNER chuẩn bị roster mới, client bọc key riêng cho từng device còn quyền và server kích hoạt khi nhận đủ envelope. Trong thời gian chờ, nhóm mã hóa từ chối gửi tin mới.

SEND khóa users theo ID, rồi group, rồi conversation. Dùng chung thứ tự và giữ khóa tới commit để kiểm quyền và ghi tin cùng nhìn một trạng thái. Ví dụ một transaction giữ member và chờ OWNER, còn transaction khác giữ OWNER và chờ member, PostgreSQL phải hủy một trong hai để phá vòng chờ.

## Lệnh và kết quả thực tế

```powershell
git switch --detach origin/integration/v2-reviewed-code-20261208
$env:JAVA_HOME='C:/Users/Minh/AppData/Local/Temp/chatserver-test-jdk21/jdk-21.0.13+9'
$env:PGOPTIONS='-c client_min_messages=warning'
$pg='C:/Users/Minh/AppData/Local/Temp/chatserver-t8-edb-16.16/pgsql/bin'
$mount=@('--rm','--mount',"type=bind,source=$((Get-Location).Path),target=/app",'--mount',"type=bind,source=$env:USERPROFILE/.m2,target=/root/.m2",'-w','/app','maven:3.9-eclipse-temurin-21')
docker run @mount mvn --batch-mode --no-transfer-progress clean verify
docker run @mount mvn --batch-mode --no-transfer-progress dependency:copy-dependencies '-DexcludeGroupIds=org.openjfx' '-DoutputDirectory=target/dependency'
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jdbc.ps1 -PostgresBin $pg
foreach($case in 'E03Epoch','G06','E2eeRace','E2eeDevice','E2eeSend') {
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify-jdbc.ps1 -PostgresBin $pg -Check $case
}
```

Maven trên Windows không có trong PATH. Hai lệnh Maven chạy trong Docker image có sẵn và exit 0. `clean verify` in `BUILD SUCCESS`, biên dịch 142 source và Surefire in `No tests to run.` Có warning về effective model của OpenJFX. JDBC dùng JDK 21 trên Windows và mỗi lượt dùng PG16 tạm riêng.

| Runner | Output PASS, tất cả exit 0 | Log local |
| --- | --- | --- |
| Mặc định | `JdbcFoundationCheck: 23 checks` | `target/t18-JdbcFoundation.log` |
| E03Epoch | JDBC 23, `E03 group epoch lifecycle: 33 checks` | `target/t18-E03Epoch.log` |
| G06 | JDBC 23, E03 33, `G06NetworkCheck: 29 regular-group checks via TLS` | `target/t18-G06.log` |
| E2eeRace | JDBC 23, `E2eeMembershipRaceCheck: 31 checks` | `target/t18-E2eeRace.log` |
| E2eeDevice | JDBC 23, `E2eeDevice (59 checks, TLS + PostgreSQL 16)` | `target/t18-E2eeDevice.log` |
| E2eeSend | JDBC 23, `E2eeSend (46 checks, TLS + PostgreSQL 16)` | `target/t18-E2eeSend.log` |

E2eeRace in `rows/counter` bằng `0/0` cho kick, `1/1` cho leave, `1/1` cho OWNER lock. Các số runner là assertions, có lượt lặp lại suite nền.

**R03 trên PostgreSQL tạm.** Sau khi đặt `PGHOST`, `PGPORT`, `PGUSER`, `PGDATABASE` và mật khẩu của cluster tạm, chạy lệnh sau và hai SQL assertions bổ sung trên DB `t18_upgrade`. Exit 0.

```powershell
& scripts/verify-v2-release-db.ps1 -DatabasePrefix t18 -EvidenceDir $work -Psql "$pg/psql.exe" -PgDump "$pg/pg_dump.exe" -PgRestore "$pg/pg_restore.exe"
$env:PGDATABASE='t18_upgrade'
& "$pg/psql.exe" -X -w -v ON_ERROR_STOP=1 -f scripts/checks/release-migration-check.sql
& "$pg/psql.exe" -X -w -v ON_ERROR_STOP=1 -f scripts/checks/group-history-interval-check.sql
```

Output PASS cho fresh, demo/rerun và từ chối fresh trên DB đã có dữ liệu, V1 backup/restore, migration rollback/retry và giữ dữ liệu V1. Runner in `Migration 006 already recorded; skipping.` trên lượt chạy lại. Log `target/t18-r03-61fb5da99c6a43e88244193cfa8c3eb3/verify.log`.

**006 trên DB đã chạy đến 005.** Dùng cluster PG16 tạm khác với V1 demo, chạy migrations 001–005 và seed device, hai epoch pending, snapshot và envelope cùng nhóm. Chạy `psql -X -w -v VERBOSITY=verbose -f script/v2-migrations/006_group_epoch_lifecycle.sql` và kiểm lỗi `23505`, fingerprint trước/sau và DDL/ledger. Đặt một epoch fixture thành `RETIRED`, lấy lại fingerprint và chạy cùng file hai lần với `ON_ERROR_STOP=1`. Exit 0 cho toàn bộ check với hai dòng `PASS 006 rolls back on duplicate PENDING already stored in 005` và `PASS 006 preserves populated 005 and reruns`. Log `target/t18-v005-db5b071fb6af4dd29b314bab61228a86/verify.log`.
