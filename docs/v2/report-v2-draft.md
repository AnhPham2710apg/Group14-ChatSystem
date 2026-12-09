<!-- CURRENT-P3-LITERAL-20261209 -->
> Review mới: Khoa COMMENTED đúng b6a9bd5 (recovery/multi-HIDE/Gson/CI); P3 LiteralPath đã sửa và kiểm354 trên mỗi PowerShell7/5.1, full RC PowerShell7 với3 ZIP [RC] đạt. [Fix/log/giới hạn](literal-rc-paths-2026-12-09.md). Khoa còn chờ independent RC203 để chốt; Minh chưa review. Lượt full legacy5.1 dừng ở native psql NOTICE, giữ FAIL riêng. Không thêm live/đổi runtime; task tổng chưa Done.
<!-- /CURRENT-P3-LITERAL-20261209 -->
> Tiếp tục #131 ngày09/12: [callback chậm trên ZIP RC](llm-composer-rc-2026-12-09.md) đạt135 assertions/5 ca âm bằng fixture, default fixture46 vẫn đạt; không thêm live, không đổi ứng dụng/ZIP. #131 chuyển In Review, chưa Done; tổng task chi tiết Anh6 Done/15 In Review/6 In progress. Các snapshot review/CI/count trước đó giữ đúng head/lượt đã ghi.
# Báo cáo V2 — bản nháp kỹ thuật cập nhật 09/12/2026

Phục vụ #136, theo [kế hoạch hoàn tất 08/12](v2-finish-plan-2026-12-08.md). Đây là tài liệu theo source tích hợp và kiểm tự động, chưa phải báo cáo nghiệm thu RC cuối hoặc tự đánh giá có xác nhận của sinh viên.

## Thông tin nhóm

Nhóm14, lớp24KTPM2, học phần Lập trình ứng dụng Java, Trường Đại học Khoa học Tự nhiên, ĐHQG-HCM. Thông tin đối chiếu README của repo.

| Thành viên | MSSV |
|---|---|
| Phạm Nhựt Anh |24127014|
| Nguyễn Tiến Minh |24127079|
| Bùi Nguyễn Đăng Khoa |24127421|

## Phạm vi và phiên bản

Ứng dụng chat JavaFX có User/Admin và Server riêng, kết nối TLS tới PostgreSQL16 qua server. Bản tích hợp hiện tại là PR222: runtime sau merge8ebf847, recovery/multi-HIDEbc47212 và dependency909f852. Các bản185/39677a7/515a5bc là lịch sử, không đại diện source mới. dev/main chưa nhận toàn bộ chuỗi tích hợp. [Kết quả kiểm thực tế](anh-completion-status.md) ghi lệnh, log, mức đạt và phần chưa nghiệm thu.

Chat DIRECT và GROUP thường, account/social, Admin và activity/spam đã có trong nhánh tích hợp. Không tiếp tục mô tả C07 là preview chưa nối server. Runtime E2EE đã được ghép, kiểm source/UI gồm gửi/giải mã/rotation/rejoin và recovery historical signer. Full RC09/12 và live RC46 trên cùng bộ role ZIP/hash đã đạt tự động; người dùng đã xác nhận nhận email RC. Head kiểm155141a CI4/4; reviewer khác tác giả và bộ nộp cuối còn mở. [Kết quả/SHA/giới hạn](e2ee-integration-progress-2026-12-08.md).

## Kiến trúc, class và luồng thực thi

[Sơ đồ hệ thống hiện tại](system-design-current.md) gồm phân tầng, quan hệ lớp, sequence gửi tin, sequence LLM và quan hệ dữ liệu. [Kiến trúc/giao thức](architecture-and-protocol.md) mô tả request/response/event, action/DTO/lỗi, quyền và ranh giới sở hữu file.

- JavaFX gọi typed client services qua AccountClient/ClientTransport. I/O, JDBC, BCrypt, SMTP và HTTP provider ở ngoài JavaFX thread; callback UI được đưa về JavaFX thread.
- ServerMain.createDispatcher ghép account, profile/password, Admin, social/block, nhóm, activity/spam, hội thoại/tin nhắn và LLM. Identity/quyền lấy từ session server; client không tự quyết role.
- Service giữ transaction và gọi DAO với cùng Connection. JdbcDatabase commit/rollback; event chỉ phát sau commit. Khóa liên miền theo users → chat_groups → conversations → participants.
- PostgreSQL có ledger migrations001–007 trên bản tích hợp. History/search/LLM context dùng predicate visible_messages. Nhiều khoảng group_history_intervals giữ tin từng được thấy và ẩn tin lúc vắng mặt khi rời/vào lại nhóm.

## Phần tài khoản, social và LLM của Anh

Đăng ký lưu BCrypt; đăng nhập ghi audit, bind session có authVersion. Đổi mật khẩu/khóa/xóa thu hồi phiên sau commit; no-op/unlock không khôi phục phiên cũ. UI dùng đăng nhập thật để vào workspace, có loading/lỗi/logout và giữ dữ liệu theo tài khoản.

Social đọc danh bạ và quan hệ từ DB, hỗ trợ lời mời/hủy bạn/block. Presence chỉ chia sẻ giữa bạn bè còn hợp lệ, theo socket đầu/cuối; dữ liệu directory vẫn là nguồn xác định khi event bị bỏ lỡ. Các thao tác dùng user_id thật, không gán online từ một nhãn UI giả.

Reset dùng mật khẩu chờ B lưu hash có hạn 10 phút; A còn hiệu lực trước khi kích hoạt B. SMTP chạy ngoài transaction, lỗi gửi không thay A; tài khoản/email/password thay đổi làm vô hiệu pending tương ứng. Lượt live đã kiểm gửi SMTP và kích hoạt qua API bằng B giữ trong RAM; người dùng đã xác nhận nhận thư, live RC46 sau đó đã kiểm form/reset/kích hoạt qua UserApp cùng ZIP; #98 vẫn chờ review backend; [setup và checklist live](live-services-setup.md) mô tả cách thực hiện.

LLM có rewrite/suggest qua Gemini REST, giới hạn input/output, timeout/quota và mapping lỗi. Người dùng xem context và xác nhận trước khi gửi; server kiểm quyền/context trước và sau provider. UI không tự gửi tin và không áp callback cũ khi draft/view/session đổi. Chat encrypted bị chặn LLM ở UI/server. Các kiểm double cũ không chứng nhận provider thật. [Lượt live mới](live-services-acceptance-2026-12-07.md) đã gọi rewrite/suggest thật với gemini-3.5-flash-lite; live RC46 sau đó đã kiểm consent/cancel/rewrite/suggest/Apply/no SEND từ User JAR. Callback chậm/cũ đã kiểm thêm5 ca trên ZIP bằng fixture135; #131 chờ review.

## Phần nhóm, Admin và chat cần thành viên xác nhận

Nguồn server chat C01–C06 của Minh, Admin/M2/GROUP và crypto/schema của Khoa được giữ provenance; phần ghép UI, GROUP send/rejoin mới và các runner do trợ lý thực hiện theo yêu cầu Anh được ghi riêng. Giao task tiếp tục cho Minh/Khoa không thay đổi tác giả phần đã viết trước đây.

Minh bổ sung/xác nhận mục mạng/chat/triển khai, Khoa bổ sung/xác nhận Admin/nhóm/mã hóa/DB theo bản cuối đã review. B2/LT-GT/global search/CLEAR đã sửa và kiểm; runtime E2EE/source UI đã ghép và đạt các ca ghi trong report mới, vẫn chờ review/RC. Không gọi source/UI tự động là full acceptance. [Matrix](acceptance-matrix.md) ghi rõ owner, ca nghiệm thu và blocker.

[Hướng dẫn có ảnh: tài khoản/social, nhóm mã hóa/thiết bị, AI/reset và Admin spam](user-guide-rc-2026-12-09.md).

## Hướng dẫn chạy

1. Chuẩn bị JDK21, PostgreSQL16; dùng script DB theo [release-database.md](release-database.md), schema/seed và migrations001–007. Dùng DB thử riêng cho acceptance; không chạy runner vào DB đang sử dụng.
2. Build release theo [release.md](release.md), chọn ZIP Server/User/Admin và giữ JAR/lib/certs/config cùng role. Dùng bộ artifact của cùng một SHA/hash.
3. Sửa config.properties ngoài JAR: Server dùng DB và server host/port; client dùng host/port/truststore. Không chuyển cấu hình DB hoặc server private keystore cho client. Chạy run-server.bat trước rồi run-user.bat/run-admin.bat.
4. Đăng ký/đăng nhập thật, cập nhật hồ sơ/đổi mật khẩu, bạn bè/lời mời/block; mở DIRECT từ người được chọn hoặc GROUP thường. Admin đăng nhập đúng role để quản lý và xem dữ liệu DB.
5. Muốn thử reset/LLM thật, cấu hình local theo live-services-setup.md rồi khởi động lại Server với đúng environment. Không dùng email/model placeholder trong config làm bằng chứng hoạt động.
6. Muốn tái lập kiểm tự động, dùng lệnh trong anh-completion-status.md. Preflight giải nén role ZIP, chạy Server và client từ các thư mục riêng, kiểm DB upgrade/restore và đổi cấu hình không rebuild.

## Ảnh và kết quả kiểm

Ảnh source UI theo thiết kế V1 trước lượt mới: [ui-unification.md](ui-unification.md). Các ảnh dưới đây được chụp trong preflight đạt trên User/Admin JAR giải nén, với AUTH/TLS/PG16 thật và dữ liệu thử. Đây là kiểm tự động do trợ lý, không phải xác nhận kiểm tay của thành viên hay toàn bộ RC.

![DIRECT từ User JAR, hai UserApp/JVM trao đổi thật](../ai-evidence/member1_24127014/anh-execution-2026-12-07/pair-sender-chat.png)

![Presence offline sau khi JVM của bạn đóng](../ai-evidence/member1_24127014/anh-execution-2026-12-07/pair-sender-social-offline.png)

![Admin JAR tải danh sách user thật](../ai-evidence/member1_24127014/anh-execution-2026-12-07/Admin.png)

Kết quả runner và hash chính xác xem anh-completion-status.md và thư mục docs/ai-evidence/member1_24127014/anh-execution-2026-12-07. Giữ cả lượt preflight thất bại do fixture đếm lượt mở app giả định baseline0; không chỉ chọn log xanh để báo cáo.

## Phân công và đóng góp cần xác nhận

| Thành viên | Phần trách nhiệm theo kế hoạch | Tỷ lệ đóng góp / xác nhận |
|---|---|---|
| AnhPham2710apg | Account/social/AI, điều phối tích hợp, matrix, acceptance, báo cáo | Chờ Anh xác nhận; chưa tự điền tỷ lệ |
| NguyenTienMinh2510 | Mạng/chat, retry/search/CLEAR, đóng gói | Chờ Minh xác nhận; chưa tự điền tỷ lệ |
| buikhoa130406 | Admin/GROUP/E2EE/DB, hồ sơ/video | Chờ Khoa xác nhận; chưa tự điền tỷ lệ |

Tổng tỷ lệ cuối phải 100% sau khi cả ba xác nhận. Từng người cung cấp tự đánh giá/phần học được/hạn chế và Git/AI evidence có thật. Nhật ký AI ghi riêng phần trợ lý làm, nguồn code và kiểm tự động; không nhận là tự code hoặc tự kiểm tay.

## Cửa cần đóng trước nộp

- Các chức năng còn thiếu và E2EE phải có kiểm trên cùng bản tích hợp cuối; SMTP đã có xác nhận nhận thư, luồng reset/LLM trên UI cùng RC đã kiểm live46 và inbox xác nhận; còn reviewer/kiểm chéo và các ca callback chậm mang scope source.
- Review độc lập và full RC #135 sau mọi dependency; ảnh/video/báo cáo theo đúng RC đó.
- Link GitHub: [repo](https://github.com/AnhPham2710apg/Group14-ChatSystem), [Project](https://github.com/users/AnhPham2710apg/projects/2), [điều phối](https://github.com/AnhPham2710apg/Group14-ChatSystem/issues/186).
- Link YouTube/video, bản tự đánh giá có xác nhận và biên nhận nộp: chưa xác minh đầy đủ; không tạo link hoặc kết luận giả.
- #138 đóng ZIP/tag/hash sau khi cả ba đối chiếu; artifact preflight không tự trở thành bộ nộp cuối.

## Phần Anh bổ sung theo artifact09/12

Đã kiểm bằng bộ ZIP role cố định, không dùng application target/classes. [Bảng expected/actual và hash](full-rc-progress-2026-12-09.md) ghi riêng UserApp/GUI/API peer, live/fixture, production executable/test assembler; không nhận nghiệm thu tay thay thành viên.

### Tài khoản và hồ sơ

Tạo tài khoản từ form Đăng ký, kiểm xác nhận mật khẩu và phản hồi lỗi. Login thành công mới vào workspace; logout xóa session/draft theo quy tắc. Chọn avatar mở hồ sơ, sửa dữ liệu rồi Lưu thông tin; Hủy không ghi thay đổi. Email trùng bị từ chối và giá trị đã lưu không bị ghi đè. Đổi mật khẩu cần mật khẩu hiện tại và xác nhận, sau commit phiên cũ bị thu hồi và dùng mật khẩu mới để đăng nhập. Khi mất kết nối, UserApp về login với giải thích.

![Hồ sơ từ User JAR, dữ liệu giả](../ai-evidence/member1_24127014/full-rc-2026-12-09/account-profile.png)

### Social, lịch sử và giao diện Admin

Bạn bè có lọc/online, mời/đồng ý/từ chối/hủy bạn, block/unblock và mở chat/tạo nhóm bằng user_id thực. Block làm server từ chối lời mời tiếp theo; bỏ block không tự khôi phục quan hệ cũ. Search có thể định vị tin ngoài trang hiện tại; CLEAR từ AROUND vẫn xóa toàn bộ lịch sử phía mình, HIDE hai dòng giữ dòng giữa và lịch sử peer.

![Social sau nhiều mutation, chỉ một kết quả đúng](../ai-evidence/member1_24127014/full-rc-2026-12-09/social-mutations.png)

Admin quản lý user qua form thật, xem audit/fullname, thống kê, nhóm/thành viên/OWNER và biểu đồ12 tháng. Khóa từ báo spam có xác nhận, đổi state/report và revoke sau commit; mở khóa không khôi phục session/report cũ. Các sort/filter/count biên được kiểm thêm qua API artifact, không gọi mọi API check là thao tác UI.

![Admin sau xử lý report-lock và mở khóa](../ai-evidence/member1_24127014/full-rc-2026-12-09/spam-target-unlocked.png)

### Reset/LLM trên RC

Server giữ secret; User/Admin chỉ có host/port/truststore. AI chỉ gửi nội dung sau consent, rewrite/suggest không tự SEND; Dùng gợi ý mới chép vào draft. Nhóm E2EE chặn AI. Lượt live09/12 dùng đúng2 yêu cầu Gemini với câu giả và1 email reset sau phép riêng. UserApp kiểm A trước activation, B kích hoạt rồi A bị từ chối/phiên cũ revoke/pending bị tiêu thụ; người dùng xác nhận nhận email RC. Password reset chỉ đi qua pipe riêng trong RAM của test assembler, không xuất bằng chứng. Đây là cách quan sát test, không phải cơ chế của sản phẩm cho người dùng đọc mật khẩu nội bộ.

![AI từ User JAR trước khi gửi câu thử](../ai-evidence/member1_24127014/full-rc-2026-12-09/live-ai.png)

### Kiến trúc và giới hạn bàn giao

JavaFX → typed client/transport TLS → dispatcher/session → service/DAO/JDBC giữ như thiết kế hiện hành. E2EE ký/trao khóa và giải mã phía client, lưu ciphertext/device/version; lịch sử dùng khoảng được phép. Role JAR/lib lấy từ cùng RC, config DB/port ngoài JAR, restart/restore giữ hash. Full tự động mới bổ sung được evidence; reviewer khác tác giả, đóng góp100%, video/tự đánh giá và bộ nộp cuối vẫn cần các thành viên xác nhận. Các phần Khoa/Minh giữ nguồn và cần họ đối chiếu, không tự ghi sinh viên đã hiểu bài/nghiệm thu tay.

## Đối chiếu hồ sơ cuối cho #136

[Checklist Final V2](final-v2-checklist.md) giữ17 cửa hồ sơ: bản nháp đã có thông tin nhóm, phân công, kỹ thuật, thiết kế hệ thống/DB, hướng dẫn và ảnh artifact. [Bàn giao09/12](rc-review-handoff-2026-12-09.md) ghi rõ nội dung đã làm và phần cần thành viên xác nhận. Chưa có tỷ lệ đóng góp100%, link video V2, tự đánh giá đúng mẫu, báo cáo được nhóm chốt hoặc ZIP nộp. Những nội dung này không được suy từ số assertions/commits.

## Kiểm runner theo review09/12

Khoa đã đọc recovery/multi-HIDE/Gson/CI tại b6a9bd5; finding P3 đường dẫn ZIP đã được sửa bằng LiteralPath. [Regression và full RC cùng3 ZIP [RC]](literal-rc-paths-2026-12-09.md) giữ hash application/ZIP, không đổi hành vi sản phẩm hoặc thêm live. Phân biệt354 checks đường dẫn ở mỗi shell với full RC7 và failure native NOTICE của full5.1. Review chốt và hồ sơ xác nhận của nhóm còn riêng.

## Phụ lục: Ghi chú sử dụng AI (Tuyên bố B)

*(Tuân thủ Quy định sử dụng AI của Khoa CNTT — Trường ĐH KHTN, ĐHQG-HCM và thông báo của ThS. Hồ Tuấn Thanh: bản báo cáo cuối bắt buộc có mục này và file `README.md` ở gốc ZIP nộp bài.)*

Nhóm 14 thực hiện đồ án theo **Tuyên bố B (Có sử dụng công cụ AI minh bạch và có trách nhiệm)**. Mọi phần mã nguồn, SQL, kiểm thử và tài liệu có AI hỗ trợ đều được lưu prompt/minh chứng trong `docs/ai-logs/` và `docs/ai-evidence/`; các thành viên chịu trách nhiệm đọc hiểu và giải thích khi vấn đáp, không tự nhận kết quả chạy tự động của trợ lý là nghiệm thu thủ công của sinh viên.

| Thành viên | Công cụ & nền tảng | Phạm vi AI hỗ trợ | Phần sinh viên tự thực hiện / kiểm chứng | Nhật ký & minh chứng chi tiết |
|---|---|---|---|---|
| **Phạm Nhựt Anh** (`24127014`) | OpenAI Codex / ChatGPT (Codex Desktop) cho V1–V2 (`#001–#045`); Antigravity (Google DeepMind) cho rà soát & điều phối tối 09/12 (`#046`) | Gợi ý kiến trúc phân tầng, DAO/service/handler Account/Social/LLM, runner kiểm thử tự động, review/tích hợp `#222`, rà soát Project #2 và nháp tài liệu | Lựa chọn thiết kế (pending reset 10 phút, E2EE 1 thiết bị, tắt AI trong E2EE), đọc hiểu code/SQL/UI, kiểm chứng thao tác tay V1 & xác nhận điều phối/live email RC. *(Mục Tự đánh giá V2 chờ Anh tự điền & xác nhận trước khi xuất bản nộp cuối.)* | [member1_24127014_anh-ai-log.md](../ai-logs/member1_24127014_anh-ai-log.md), [ai-evidence/member1_24127014/](../ai-evidence/member1_24127014/) |
| **Nguyễn Tiến Minh** (`24127079`) | Claude Code (Opus 5.5) điều phối + Codex CLI (`gpt-6.1-terra`, `gpt-6.1-sol`, `gpt-6.2-sol`) qua Orca (`#001–#028`) | Nền TLS/Server/Transport (`F03–F05`), chat server `C01–C06`, `G05`, `CODE-04/05/09/10/14/17`, đóng gói role JAR/ZIP và kiểm hồi quy | Chốt contract API, đọc diff trước khi push, tự chạy lại `verify-jdbc.ps1`, `mvn clean verify`, chạy thử app/JAR thực tế, review chéo PR và điền mục Tự đánh giá V1–V2 | [member2_24127079_minh-ai-log.md](../ai-logs/member2_24127079_minh-ai-log.md), [ai-evidence/member2_24127079/](../ai-evidence/member2_24127079/) *(cần ghép chuỗi PR `#219` vào bản cuối để đủ `#017–#028`)* |
| **Bùi Nguyễn Đăng Khoa** (`24127421`) | OpenAI Codex (ứng dụng desktop Windows) | Prototype UI V1 Admin/Social, thiết kế DB miền B, M1 Admin `B01–B05`, `G01/G02`, `E01`, các PR M2/R03/E2EE (`#165`, `#168`, `#173`, `#211`, `#213`, `#214`, `#223`) và hỗ trợ chạy kiểm khi review `#222` | Đối chiếu phân công/quy tắc OWNER/spam/thống kê, tự chạy script DB miền B, review delta `b6a9bd5`/`848f421` và điền Tự đánh giá V1 (20/11). *(Cần Khoa bổ sung nhật ký + prompt minh chứng giai đoạn `02–09/12/2026` và Tự đánh giá V2 trước khi chốt nộp.)* | [member3_24127421_khoa-ai-log.md](../ai-logs/member3_24127421_khoa-ai-log.md), [ai-evidence/member3_24127421/](../ai-evidence/member3_24127421/) |

### Tình trạng chốt Phụ lục AI trước khi xuất báo cáo cuối
- [x] Đã chuẩn hóa bảng phiên `#001–#046` và cấu trúc 7 trường trong log của Anh, đồng bộ `README.md` mục 4.1.
- [x] Log AI của Minh (`#001–#028`) + Tự đánh giá V2 đã hoàn thiện và được duyệt tại PR `#219` (chờ ghép vào nhánh cuối).
- [ ] **Anh** tự điền & xác nhận mục **PHẦN TỰ ĐÁNH GIÁ V2** ở cuối `member1_24127014_anh-ai-log.md`.
- [ ] **Khoa** bổ sung nhật ký AI, prompt minh chứng giai đoạn `02–09/12/2026` (M2, R03, E2EE, review `#222`), Tự đánh giá V2 vào `member3_24127421_khoa-ai-log.md` và cập nhật `README.md` mục 4.3.
