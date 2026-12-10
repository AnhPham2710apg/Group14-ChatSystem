> Cập nhật09/12: account/social/history/Admin/fault/restore từ cùng ZIP đã đạt; live RC46 đạt một lượt riêng cùng hash và người dùng đã nhận email. [Báo cáo full RC và scope/review](full-rc-progress-2026-12-09.md). Còn review độc lập222 và hồ sơ/kiểm chéo chung.

# Nghiệm thu E2EE UserApp từ cùng ZIP — 09/12/2026

**Đã đạt lượt tự động với hai UserApp JVM đồng thời từ cùng ZIP candidate**, Server JAR riêng và PostgreSQL16 fixture. Runtime tương ứng #222/ebe5e00 (code ứng dụng sau909f852); lượt này chỉ thêm helper/CI/evidence, không sửa runtime hoặc rebuild ZIP. Đây là bước nghiệm thu E2EE của #205/#135, chưa là toàn bộ Final V2 được reviewer độc lập duyệt.

## Review hiện tại

Minh chưa có review trên #222. Khoa COMMENTED tại a6a9642 và CHANGES_REQUESTED tại1075755, yêu cầu ghép220/35c4d4a. Bản sửa đó đã ghép và kiểm22 ca trước lượt này; chưa có review của Khoa trên ebe5e00. Cả hai review request còn pending, PR chưa đủ merge. #223 gốc vẫn65825ed, chưa có bản sửa mới; recovery được Anh sửa tại222/bc47212, cần người khác review.

## Actual

| Phase | PASS checks | Process PID | Nội dung |
|---|---:|---:|---|
| owner |46|28124|UserApp bật E2EE, mở kho khóa, xác minh fingerprint B, cấp epoch, gửi/nhận giải mã; tạo gap/rejoin, nhường OWNER/rời, MINE bị từ chối sau rời |
| member1 |24|24280|UserApp riêng, fingerprint A sai bị chặn/đúng được nhận, unwrap, gửi/nhận, giữ nháp, kick khóa gửi/clear view, rejoin thấy lịch sử được phép |
| member2 |17|3108|JVM mới cùng kho khóa B, fingerprint không đổi; xác minh lại A, giải mã lịch sử và gửi được |
| member3 |27|5760|JVM mới sau A rời; không auto-trust signer, fingerprint sai/đúng, đọc lịch sử có quyền, không đọc gap; epoch cũ khóa gửi; cấp epoch mới/gửi |
| restored |22|12908|JVM mới sau backup/restore DB và rerun migrations001–007; cùng kho khóa/endpoint, xác minh historical signer; giải mã cả5 tin hợp lệ, không trả row gap |

Đây là số assertions của từng phase, không phải số chức năng riêng. Các member process tuần tự, owner chạy đồng thời với mỗi member đến hết member3: **hai UserApp cùng lúc**, không nhận ba account hay ba client đồng thời. Setup và membership kick/add/leave dùng API fixture authenticated; mở khóa, chọn fingerprint, cấp khóa, SEND và đọc bản giải mã đi qua control của UserApp thật. Fingerprint công khai được trao ngoài kênh qua fixture sync; không chia sẻ khóa bí mật. Helper kiểm không có Server classes trong client classpath, UserApp CodeSource là ChatUser.jar và DTO mã hóa không có content plaintext.

Backup/restore đối chiếu fingerprint của19 bảng gồm ciphertext/devices/epochs/recipients/envelopes/history intervals trước login/ACK mới. Giữ cùng host:port do kho khóa local gắn endpoint; **không nhận đã kiểm di chuyển endpoint E2EE UI**. DB/cluster/store fixture lưu local để debug, không đưa Git.

## Artifact đã dùng

- User ZIP SHA256 `f305ee8b942e845097cbc47cd4365269ad1af86afba5f8711bd627ea8eaa8d1e`
- Server ZIP SHA256 `598b0a39df71f0cfa4829de658ca3bda5b8536b02cd3e4b24a853c0f368c92ae`
- User JAR SHA256 `d5e61c639c21876c4b7d5511da17b41fb52f917c38935027741eddb20c01581c`
- Server JAR SHA256 `934aae85c327fac41e3487758f30bcb24be2892f267d1053ed317f805b5b8d61`

ZIP từ preflight-5eb94b261c59460399a072dd81f0bb15; hash khớp metadata của lượt packaged crypto trước. Kiểm lại ZIP/JAR sau chạy: không đổi. Evidence local lượt đạt: dist/e2ee-userapp-rc-a09da004d127434a9fcb16f5886e9cff. Lượt đầu3aac579... fail ở kiểm viewport restore; đã giữ log/ảnh và sửa riêng fixture cuộn qua từng ô ảo hóa. Các tin nhìn thấy trong ảnh lỗi đã giải mã; chỉ sau lượt sửa đủ assertion mới ghi PASS.

## Tái lập

Windows/JDK21/JavaFX21 classifier trong ZIP/PostgreSQL16.16. Chạy tại checkout, Server/User làm việc trong thư mục ZIP giải nén, không dùng IDE hoặc application target/classes:

```powershell
./scripts/verify-e2ee-userapp-rc.ps1 `
  -PostgresBin '<PG16>/bin' `
  -UserZip '<candidate>/Group14-User-preflight.zip' `
  -ServerZip '<candidate>/Group14-Server-preflight.zip' `
  -RuntimeRef 'ebe5e0004a8174402b0949826f819cca664409b6'
```

Runner tạo cluster riêng, ghi config fixture trong bản giải nén rồi khôi phục template, dừng đúng children của lượt chạy. Child Java không nhận PG/JDBC/provider/JVM injection env. Không import DPAPI hoặc gọi SMTP/Gemini. CI chỉ compile helper bằng client-only JAR, **không giả định CI chạy desktop nghiệm thu này**.

## Hướng dẫn E2EE để kiểm chéo

1. OWNER tạo nhóm có thành viên và bật mã hóa. Mỗi người mở khóa kho thiết bị bằng mật khẩu local của mình.
2. Lấy fingerprint thiết bị, đối chiếu qua kênh độc lập; nhập fingerprint của đối phương trong Xác minh thiết bị. Không dùng fingerprint chưa đối chiếu làm bằng chứng danh tính.
3. OWNER cấp khóa nhóm. Chỉ gửi khi trạng thái đã nhận khóa; AI bị vô hiệu hóa trong nhóm mã hóa.
4. Sau kick/rejoin/đổi OWNER, chờ epoch mới và cấp khóa theo quyền. Người bị kick không thấy tin của khoảng vắng mặt. Mở lại ứng dụng phải dùng đúng kho khóa và xác minh signer; không tự tin historical signer.
5. Sau restore database, dùng đúng endpoint và kho khóa người nhận cũ; đối chiếu fingerprint độc lập để đọc lịch sử người cấp đã rời nhóm.

![Người nhận sau restore](../ai-evidence/member1_24127014/e2ee-userapp-rc-2026-12-09/member-restored.png)

## Checklist và điều kiện chưa đủ Done

- [x] Hai UserApp JVM E2EE đồng thời từ cùng User ZIP và Server ZIP/JAR cố định.
- [x] Trao/unwrap khóa, gửi/giải mã/giữ nháp; AI disabled; DTO không có plaintext.
- [x] Kick/rejoin/epoch mới, giữ khoảng lịch sử được phép và ẩn gap.
- [x] Mở JVM mới bằng kho khóa cũ; creator-left/historical signer có fingerprint độc lập.
- [x] Backup/restore/rerun001–007 và giải mã lại bằng UserApp mới; ZIP/JAR không đổi.
- [ ] Review khác tác giả cho recovery/multi-HIDE/Gson/CI/runner mới trên #222.
- [ ] Full chức năng Admin/social/fault/live UI trên RC được chốt và đúng artifact/hash; live source40 trước đây không biến thành final packaged live. Không lặp dịch vụ thật từ permission một lượt đã dùng.
- [ ] Báo cáo/ảnh đầy đủ, đóng góp100% do thành viên xác nhận, video/tự đánh giá và ZIP nộp đúng cấu trúc.

#202/#205/#135/#133/#136 giữ mở. Không có task toàn phần mới đủ điều kiện Done; #193/#194 của Anh và #195/#197/#201 vẫn Done theo scope đã được review trước đó. Không self-approve222, merge dev/main hoặc xác nhận nghiệm thu tay thay thành viên.

[Raw logs/ảnh/hash/provenance](../ai-evidence/member1_24127014/e2ee-userapp-rc-2026-12-09/) · [Checklist Final V2](final-v2-checklist.md)

## CI follow-up: expectation của race sau khóa OWNER

CI run48219019363 trên c8e5426 đạt build/release-boundary/Windows-store, nhưng fail E2eeMembershipRaceCheck ở assertion buộc mọi retry sau OWNER-lock phải bị chặn. Device59/Send46/RetryOffline6, epoch33/G06 regular30 và kick/leave contention đã đạt trước assertion này. Giữ excerpt lỗi trong evidence; không gọi cả lượt CI này xanh.

Đối chiếu SQL change_account_state/resolve_group_owner và SendMessageService: khóa A chuyển OWNER cho B còn hoạt động. B còn membership nên được nhận duplicate của tin đã commit trước lock, không phải gửi tin mới. Fixture cũ chỉ tình cờ đạt nếu SEND thua race; assertion sai khi SEND đã commit. Đã sửa fixture: thêm một tin chắc chắn commit trước OWNER-lock, kiểm duplicate=true/đúng ID/ciphertext/content=null; kiểm B là successor OWNER; nonce mới với epoch retired luôn bị từ chối; mọi retry giữ nguyên row/quota. Kick/leave vẫn chặn retry do mất membership. Không sửa runtime hoặc ZIP, không nới timeout.

Lượt sửa local PG16/TLS đạt32 assertions/3 contention scenarios: kick0/0, leave0/0, owner-lock1/1 (owner-lock có baseline1 tin precommitted; SEND tranh chấp chưa commit trong lượt này). Seed precommitted và fresh-nonce đảm bảo cả hai semantics được kiểm ở mỗi lượt, độc lập việc SEND thắng/thua. [Log sửa](../ai-evidence/member1_24127014/e2ee-userapp-rc-2026-12-09/race-owner-retry-fixed.log). CI của head sửa phải được theo dõi riêng; không lấy green của ebe5e00 hoặc UserApp acceptance thay CI head mới.
