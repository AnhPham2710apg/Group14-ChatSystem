> Đây là snapshot audit ngày 07/12 trên e933836. Thay đổi khắc phục ngày 08/12 nằm ở [PR #207](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/207) và [hướng dẫn store Server](server-secret-store.md); không dùng tình trạng local của snapshot này làm trạng thái hiện tại.

# Audit API key và đối chiếu final V2 — 07/12/2026

## Phạm vi và kết luận

Kiểm trên Group14-ChatSystem, head `e9338365501dc6801fc0a0f40235294014b88b4a`, PR187 draft. CI đúng head 3/3 SUCCESS, chưa có review độc lập. Remote dev `0abb5ee36c1eb70032f34a0f7982c98e55a206b5`, main `ed975bf4a74d747fedcc751fb3ea31ea9c4734d1`; phần tích hợp chưa vào hai nhánh này.

**API key: chưa thấy rò rỉ trong phạm vi đã quét, nhưng cơ chế lưu secret local chưa được mã hóa và chưa tách secret theo tiến trình Server. Final V2: chưa hoàn tất, vẫn có các yêu cầu chức năng và bộ nộp còn thiếu/chưa nghiệm thu.** Không quy đổi số task board hoặc CI xanh thành tỷ lệ hoàn thành chức năng.

Lượt audit này đọc source, quét secret, đọc/render đề gốc và đối chiếu evidence đã có. Không gọi lại Gemini/SMTP, không thay key, không đổi Google Cloud/quota hoặc sửa Java nghiệp vụ. Ma trận được đính chính cục bộ; chưa commit/push báo cáo audit hay đổi phân công/Done.

## 1. Bảo vệ API key

### Kết quả quét

Đối chiếu chính key Gemini và App Password đang được cấu hình, không in chúng, không đưa vào command-line arguments, không ghi needle vào file. Quét UTF-8/UTF-16 và mẫu Google API key. Chỉ xuất loại kiểm/count/path khi cần, không xuất giá trị hoặc dòng chứa secret.

| Phạm vi | Số lượng | Kết quả |
|---|---:|---|
| Git blob từ local refs và reflogs | 2.129 blob, 50.339.441 byte | Không tìm thấy secret đang dùng hoặc Google-key-shaped candidate |
| File text/config/log đang có trong phạm vi working tree | 686 | Không tìm thấy |
| Đường dẫn artifact role JAR/ZIP | 28 | Không tìm thấy |
| Archive duy nhất, gồm nested libs | 25; 7.852 entry giải nén để kiểm | Không tìm thấy; không có entry bị bỏ vì limit |
| PowerShell command history có sẵn | 1 file | Không tìm thấy; không xuất các command khác |

[Scan summary](../ai-evidence/member1_24127014/key-final-audit-2026-12-07/scan-summary.json) ghi head, số lượng, zero matches và giới hạn. Đây không phải xác nhận toàn bộ máy/Internet, tất cả worktree khác, GitHub logs/artifacts hoặc các object remote đã xóa đều sạch. Không kết luận về encoding/obfuscation ngoài các dạng đã kiểm.

### Các lớp đã bảo vệ đúng

- `GeminiProvider.java:54`: key gửi bằng header `x-goog-api-key`; không đặt trong URL/query hoặc payload chat. HTTP client không theo redirects; HTTPS là mặc định production. Không in provider body khi lỗi; mapping lỗi trả thông báo chung.
- `LlmHandlers.java`: client chỉ được gửi conversation/draft/style/context/consent, không được truyền key hoặc endpoint. Response chỉ chứa kết quả/context được phép, không trả configuration/key. Auth/session/quyền/context được kiểm trước và sau provider.
- Provider nằm phía server; User/Admin role JAR loại server implementation. Quét cả archive/resource/class không phát hiện key thật được nhúng. Client source không đọc CHAT_LLM_KEY.
- Setup nhập secret ẩn, không dùng key literal làm tham số shell hoặc ghi vào config tracked. Các log live chỉ có model, độ dài output và trạng thái. Kiểm JAVA_TOOL_OPTIONS/JDK_JAVA_OPTIONS/_JAVA_OPTIONS hiện có không thấy flag debug HTTP headers/TLS.
- Có consent, giới hạn input/output/concurrency/cooldown; encrypted mode bị chặn LLM. Những guard này không đồng nghĩa runtime E2EE đã hoàn tất.

### Các giới hạn/rủi ro còn có căn cứ

| Mức | Finding | Bằng chứng và tác động | Hướng xử lý |
|---|---|---|---|
| Trung bình, local | Secret lưu plaintext trong User environment | configure-live-services.ps1:6–10 gọi SetEnvironmentVariable(...,'User'). Kiểm Registry type của CHAT_LLM_KEY/CHAT_SMTP_PASSWORD đều String; tài khoản hiện tại đọc được. Read-Host -AsSecureString chỉ bảo vệ lúc nhập, sau đó được chuyển thành String | Dùng secret store phù hợp môi trường, cấp secret riêng cho Server khi chạy; không tự xóa User env trước khi đã chuyển và kiểm lại |
| Trung bình, local/ops | Có thể kế thừa sang ứng dụng client khi parent có key | run-user.bat/run-admin.bat không xóa CHAT_LLM_KEY/CHAT_SMTP_PASSWORD. Future processes dưới user có thể đọc User env/Registry; không kết luận các client đang chạy hiện đã chứa key | Launcher Server nạp secret riêng; launcher User/Admin lọc secret khỏi environment để giảm lan truyền. Muốn cách ly mạnh phải dùng tài khoản/quyền OS riêng, không chỉ đổi vị trí file |
| Hardening cấu hình | Endpoint production chưa allowlist Google | GeminiProvider.fromConfig nhận CHAT_LLM_ENDPOINT/llm.api.endpoint. Constructor nhận bất kỳ HTTPS host và HTTP loopback phục vụ test. Key được gửi tới endpoint ban đầu đó; redirect NEVER không kiểm host ban đầu | Khóa factory production vào endpoint Google được duyệt; giữ local HTTP double ở đường test DI riêng. Chưa thấy override xấu hoặc bằng chứng exfiltration trong lượt này |
| Kiểm soát phòng ngừa | Chưa có bước secret scanning CI/.env ignore tương ứng | .gitignore không có mẫu .env/local-secret; Workflow CI không có job secret scanning; chưa xác minh thiết lập secret scanning/push protection tích hợp của GitHub. config.properties là file tracked có fallback llm.api.key, hiện vẫn placeholder | Bổ sung kiểm chống commit nhầm secret và template/local config rõ. Ignore không bảo vệ file đã tracked |
| Chưa xác minh | Quyền/ràng buộc/budget bên Google Cloud | Lời gọi thật thành công chỉ chứng minh key gọi được model, không chứng minh mọi API restriction/origin/quota/billing setting | Chủ project kiểm API restrictions, quyền cần thiết và quota/usage alerts; không tự đổi các setting này từ audit repo |

Các giới hạn cùng tài khoản Windows không được giải quyết hoàn toàn chỉ bằng mã hóa file: chương trình đã chạy dưới cùng quyền user có thể có quyền truy cập/decrypt. Không thấy dấu hiệu leak trong phạm vi kiểm nên không kết luận key đã bị lộ hoặc tự yêu cầu rotate.

Nguồn đối chiếu cơ chế lưu: [Microsoft Environment.SetEnvironmentVariable](https://learn.microsoft.com/en-us/dotnet/api/system.environment.setenvironmentvariable?view=net-10.0). Khuyến nghị server-side/secret store/restrictions: [Google API key security](https://aistudio.google.com/docs/api-key#security). Chưa truy cập trang quản lý project/key của người dùng.

## 2. Đối chiếu final V2 với đề gốc

Đã trích nội dung bằng pypdf và render/xem đầy đủ trang 2–5 bằng Poppler. Nguồn local: `C:/Users/admin/Downloads/LTUDJ/Final Project.pdf` (5 trang). PDF SHA256: eafc317912073fd4e1307f1ea69d776f54b2469cbb44a1cb670268acd220ddea. Trang 2 là Admin, trang 3 là User, trang 4–5 là cấu trúc và hồ sơ nộp V2. Không lấy checklist nội bộ thay đề.

### Đính chính nhận định trước

Trước đó đã coi filter login theo tên/thời gian là bắt buộc của B2. **Đề không yêu cầu các filter này.** Đề yêu cầu danh sách theo thứ tự thời gian và có thời gian, tên đăng nhập, họ tên. Khoảng thiếu thực tế là `AdminDao.LoginRow`, SQL và UI login chưa có `fullName`. Filter vẫn là scope nội bộ nhóm đã lập kế hoạch, không được dùng riêng nó làm bằng chứng thiếu yêu cầu gốc.

Cũng không coi GE/LE là tương đương GT/LT: đề B7c/B8c nói bằng/nhỏ hơn/lớn hơn, source hiện dùng `>=`/`<=` và nhãn UI nói rõ “hoặc bằng”. Cần giữ người đúng bằng ngưỡng ra khỏi tập kết quả nhỏ hơn/lớn hơn khi kiểm theo đề.

### Các điểm cần đóng trước final

| Yêu cầu gốc / phạm vi | Hiện trạng có căn cứ | Chủ trì |
|---|---|---|
| Admin B2: có họ tên trong danh sách login | AdminDao.LoginRow:11 và logins:112 chỉ có loginId/userId/attemptedUsername/status/loginTime; LiveAdminWorkspace:66 không có họ tên | Khoa #106 |
| Admin B7c: `=`, `<`, `>` số bạn trực tiếp | AdminDao.statistics:123 và UI chỉ EQ/GE/LE, thiếu LT/GT | Khoa #107 |
| Admin B8c: `=`, `<`, `>` số hoạt động | AdminDao.activity:160 và AdminM2Pane:98 chỉ EQ/GE/LE; cần kiểm đúng biên và quy ước metric | Khoa #109 |
| User U11g: global search rồi mở đoạn chat | LiveDirectPane.around:228 không mở hit nếu hội thoại chưa nằm trong danh sách đang tải | Minh #116 |
| User U11d: xóa toàn bộ lịch sử của mình | confirmClear:209 dùng rows.lastKey() đang hiển thị. Khi AROUND/trang cũ, watermark có thể không phải tin cuối toàn hội thoại; cần ca tái hiện/đối chiếu, chưa coi CLEAR toàn bộ đã đạt | Minh #115 |
| User U12g: mã hóa nhóm | GroupService:50 từ chối tạo encrypted, SendMessageService:90 chặn gửi, UI fail-closed. #173 có primitive riêng nhưng chưa ghép runtime | Khoa/Minh #125–#128 |
| User U8/U9 và task S04: online/search→tạo group | SocialPane có Chat, không có callback tạo group; UserWorkspace.showSocial chỉ truyền openLiveChat. Trang Nhóm/picker tạo được nhưng test riêng không chứng nhận lối đi từ người vừa chọn. Đây là luồng cần kiểm/ghép, không khẳng định đề bắt buộc một loại button cụ thể | Anh #103 + Khoa #122 |
| User U11e: xóa một/vài dòng | UI hiện ẩn một tin đã chọn; API nhận tối đa100. Cần nghiệm thu thao tác vài dòng thực tế, không tự đặt yêu cầu phải bulk trong cùng một click khi đề không nói vậy | Minh #115/#117 |
| Full UI/RC cuối | Pair UserApp/JVM, DB/restore và live backend đã có bằng chứng riêng, chưa có cùng RC cuối chứa E2EE/các fix trên và reviewer độc lập | Anh #135, cả nhóm |

### 42 nhóm yêu cầu chức năng trong matrix

Các trạng thái L/P/B là mức code/evidence, không phải Done: L có bằng chứng cục bộ; P một phần/luồng còn cần nghiệm thu; B còn thiếu hoặc ca chặn. Cột ca kiểm là tiêu chí, không phải tất cả vừa được chạy lại trong audit này. Lượt hiện tại chỉ quét key/source/PDF; kết quả nghiệp vụ lấy từ log đã lưu đúng source được dẫn trong matrix.

| Mã | Yêu cầu | Issue / chủ trì | API / màn hình | Mức hiện tại | Ca nghiệm thu tối thiểu |
|---|---|---|---|---|---|
| B1a | Danh sách, lọc tên/username/state, sort tên/ngày | #104 Khoa | ADMIN.USERS.LIST / Users | L: code/kiểm local; chờ review RC | Unicode, trạng thái, cursor/sort, không trùng/mất dòng |
| B1b | Thêm/sửa/xóa | #105 Khoa | ADMIN.USERS.CREATE/UPDATE/SET_STATE | L: AdminM1/Network; chờ review RC | Dữ liệu thật; trùng email/username; rollback; xóa mềm |
| B1c | Khóa/mở khóa | #105 Khoa + #99 Anh | ADMIN.USERS.SET_STATE / hai User | L: Revocation81/UI38 + packaged API | Revoke sau commit, no-op/unlock; UI và guard |
| B1d | Đặt mật khẩu | #105 Khoa + #99 Anh | ADMIN.USERS.SET_PASSWORD | L: Revocation81/UI38 + packaged API | Cũ sai/mới đúng, nhiều socket, rollback không revoke |
| B1e | Lịch sử theo user | #106 Khoa | ADMIN.LOGINS.LIST | L: targetUserId; thiếu B2 đầy đủ | userId không nhầm sau rename, thứ tự qua tháng/năm |
| B1f | Danh sách bạn theo user | #106 Khoa + #100 Anh | ADMIN.FRIENDS.LIST | L: code/kiểm local; chờ review RC | Account/quan hệ/block/deleted theo contract |
| B2 | Danh sách đăng nhập theo thời gian, có username/họ tên | #106 Khoa | ADMIN.LOGINS.LIST | B: thiếu họ tên trong API/UI | Đủ thời gian/username/họ tên và đúng thứ tự; filter là phần nội bộ thêm |
| B3 | Nhóm: sort/filter, thành viên/admin | #122 Khoa | ADMIN.GROUPS.LIST/GET | L: M2 trước đó + packaged; chưa full UI RC | Phân biệt ADMIN hệ thống/nhóm, metadata theo quyền |
| B4 | Spam: sort thời gian/username, filter, khóa | #110 Khoa | ADMIN.SPAM.LIST/RESOLVE | L: M2 trước đó + packaged; chờ RC | Reason cố định/processed_at, chu kỳ sau unlock |
| B5 | Người đăng ký mới theo khoảng, sort/filter | #108 Khoa | ADMIN.REGISTRATIONS.LIST | L: code/kiểm local; chờ RC | [from,until), timezone, Unicode |
| B6 | Biểu đồ đăng ký theo năm/12 tháng | #108 Khoa | ADMIN.STATS.MONTHLY | L: code/kiểm local; chờ RC | Đủ 12 tháng, tháng 0, ranh giới năm |
| B7 | Bạn trực tiếp/hai bước, sort/filter/comparator | #107 Khoa | ADMIN.FRIEND_STATS.LIST | P: thống kê có; thiếu LT/GT theo đề | Quy tắc 2A; `=`, `<`, `>` đúng biên, không đếm trùng/self/deleted |
| B8 | Hoạt động: mở app, chat người/nhóm, filter | #109 Khoa + #123 Minh | APP.OPEN, ADMIN.ACTIVITY.LIST | P: activity có; thiếu LT/GT theo đề | Launch không trùng, chat thật, thời gian và `=`, `<`, `>` đúng biên |
| B9 | Biểu đồ người mở app theo năm | #109 Khoa | ADMIN.STATS.MONTHLY | L: code/kiểm local; chờ RC | DISTINCT user theo tháng, đủ 12 tháng |
| U1 | Đăng ký | #93/#95 Anh | AUTH.REGISTER / Register | L: Registration97/AccountUi54 | RegistrationCheck, AccountUiCheck; lưu thật/validation |
| U2 | Cập nhật hồ sơ | #96 Anh | ACCOUNT.GET/UPDATE / Profile | L: Profile75/AccountUi54/packaged | ProfileCheck; lỗi/rollback; save/reopen; không sửa role |
| U3 | Random mật khẩu gửi email | #98 Anh | AUTH.RESET_PASSWORD + LOGIN | L: SMTP/backend live + nhận thư; chờ RC | Email thật; pending10phút; A hoạt động tới kích hoạt B |
| U4 | Đổi mật khẩu | #97 Anh | ACCOUNT.CHANGE_PASSWORD | L: Password50/AccountUi54/Revocation | PasswordChangeCheck, AccountUiCheck; current/confirm/revoke |
| U5 | Đăng nhập | #94/#95 Anh | AUTH.LOGIN/LOGOUT | L: Auth100/Network171/AccountUi54 | Audit commit, rename race, timeout/retry, role/version |
| U6a | Danh sách bạn/filter/online | #100/#103 Anh | FRIENDS.LIST / Social | L: Directory169/UI/pair-JVM presence | DB thật, filter/visibility/presence đúng quyền |
| U6b | Tìm và gửi yêu cầu kết bạn | #100/#101 Anh | USERS.SEARCH, FRIEND_REQUESTS.SEND | L: Directory169/Friendship138/UI | Không thấy người block mình; send hai chiều đồng thời |
| U6c | Hủy bạn | #101 Anh | FRIENDS.REMOVE | L: Friendship138/CompletionUi40 | Actor là một đầu; retry không lặp side effect |
| U6d | Block và hủy bạn, chặn yêu cầu mới | #102 Anh | BLOCKS.ADD/REMOVE/LIST | L: Block110/UI/packaged | Hai chiều độc lập; unblock không tự khôi phục |
| U7 | Lời mời: filter, accept/reject | #100/#101/#103 Anh | FRIEND_REQUESTS.* | L: Friendship138/CompletionUi40 | Người ngoài không accept, accept/block đồng thời |
| U8 | Bạn online/filter/chat/tạo nhóm | #103 Anh + #117 Minh/#120 Khoa | Social → DIRECT/GROUP | P: chat/presence có; luồng tạo group từ online chưa chứng nhận | ID thật, event first/last socket, điều hướng đúng |
| U9 | Tìm username/tên rồi chat/nhóm | #100/#103 Anh | USERS.SEARCH → open/create | P: search/chat có; luồng tạo group từ kết quả chưa chứng nhận | Block/deleted, lọc Unicode và actor phiên hiện tại |
| U10 | Báo spam người đã chat tới mình | #110 Khoa | SPAM.SUBMIT / dialog | L: M2 trước đó + packaged; chờ RC | Đã nhận DIRECT; không tự report; reason/detail |
| U11a | Chat online thời gian thực | #112/#113/#117/#118 Minh | MESSAGES.SEND / event | L: DIRECT API + hai UserApp/JVM | Hai client nhận sau commit, reconnect/retry giữ clientMessageId, trạng thái gửi đúng, không duplicate |
| U11b | Offline xem sau | #114/#117 Minh | LIST/ACK | L: DIRECT + restored; chờ full fault RC | Restart/login lại, không mất tin, cursor đơn điệu |
| U11c | Xem lịch sử | #114/#117 Minh | MESSAGES.LIST | L: DIRECT history/packaged; chờ RC | Keyset, visibility, thứ tự ID |
| U11d | Xóa toàn bộ lịch sử của mình | #115/#117 Minh | MESSAGES.CLEAR | B: cần kiểm CLEAR khi AROUND/trang cũ | Không xóa phía peer; giữ hội thoại từng có tin |
| U11e | Xóa một/vài dòng của mình | #115/#117 Minh | MESSAGES.HIDE | L: UI ẩn một tin/API≤100; kiểm vài dòng trên RC | Max100 ID, nguyên tử, quyền, retry |
| U11f | Tìm trong hội thoại và định vị | #116/#117 Minh | SEARCH/AROUND | L: API/UI; chờ RC | Đúng message/conversation; không thấy tin ẩn |
| U11g | Tìm toàn bộ và định vị | #116/#117 Minh | SEARCH/AROUND | B: hit ngoài danh sách chưa mở trực tiếp | Không vượt visibility, Unicode/wildcard/cursor |
| U11h | LLM sửa/gợi ý chat | #129–#131 Anh | LLM.CONTEXT/REWRITE/SUGGEST / composer | L: Gemini API thật + UI40 local; chờ E04/RC | Provider thật; timeout/quota; giữ draft; E2EE bị tắt |
| U12a | Tạo nhóm tối thiểu một người khác | #120 Khoa | GROUPS.CREATE | L: code/kiểm local; chờ RC | Nhóm/member/participant nguyên tử |
| U12b | Đổi tên | #120 Khoa | GROUPS.RENAME | L: code/kiểm local; chờ RC | Quyền, tên hợp lệ, event sau commit |
| U12c | Thêm thành viên | #121 Khoa | GROUPS.ADD_MEMBERS | L: interval005/packaged; chờ RC | Không trùng, ACTIVE, biên lịch sử khi vào lại |
| U12d | Gán admin nhóm | #121 Khoa | GROUPS.SET_ROLE | L: code/kiểm local; chờ RC | Không giả role/OWNER hoặc tự nâng quyền |
| U12e | Xóa thành viên đúng quyền | #121/#124 Khoa | GROUPS.REMOVE_MEMBER | L: quyền có; G06 WIP chưa tích hợp | MEMBER bị từ chối, send/kick race |
| U12f | Chat nhóm | #123 Minh + #122 Khoa | MESSAGES.SEND / group event | L: GROUP thường packaged; chờ RC | Membership/history, offline/broadcast, leave/kick |
| U12g | Mã hóa nhóm | #125–#128 Khoa + Minh | Epoch/envelope + encrypted SEND | B: schema/primitive riêng; runtime chưa ghép | Client crypto thật, key/nonce/signature, thiếu khóa fail closed |

### Cấu trúc và hồ sơ nộp bắt buộc (đề trang 4–5)

| Thành phần | Đối chiếu hiện tại |
|---|---|
| src chạy được của User/Admin | Có source và build/role JAR checks trên nhánh tích hợp; chưa phải ZIP nộp cuối từ cùng RC |
| release ít nhất hai JAR và config kết nối DB sửa được | Có Server/User/Admin, role ZIP và đổi DB/port không rebuild trong preflight. Kiến trúc dùng Server giữ DB config; client chỉ giữ kết nối Server. Cấu trúc release cuối phải được kiểm trong ZIP nộp |
| script tạo DB | Có schema, migrations001–005 và evidence fresh/upgrade/rerun/backup/restore; chạy lại nếu RC cuối đổi schema |
| git chứa ảnh commit từng thành viên; từng người có commit | Có Git provenance/AI log. Chưa có thư mục git của bộ nộp cuối trên nhánh này; ảnh/tự xác nhận của từng người cần chốt, không suy từ tác giả commit thành tỷ lệ đóng góp |
| Báo cáo: nhóm, phân công, đóng góp tổng100 | Có bản nháp/phân công; tỷ lệ/xác nhận của ba người chưa chốt |
| Chức năng/kỹ thuật nổi bật, thiết kế hệ thống và DB | Có bản nháp/sơ đồ class-sequence-DB; cần khớp RC cuối và phần mỗi thành viên xác nhận |
| Hướng dẫn có ảnh | Có ảnh UI source và packaged, hướng dẫn chạy; cần bộ ảnh theo RC cuối |
| YouTube demo + GitHub | GitHub có link; chưa xác minh video YouTube demo V2 cuối |
| Báo cáo tự đánh giá theo mẫu | Chưa xác minh bản V2 đầy đủ của từng thành viên; không tự điền thay |
| ZIP nộp cuối | Chưa có bộ src/release/script/git/report/self-evaluation đã nghiệm thu. ZIP role preflight không phải ZIP nộp toàn hệ thống |

Review độc lập, G06/fault/full RC, tag/hash/biên nhận là gate theo kế hoạch nhóm; đề được đọc yêu cầu chức năng và cấu trúc/hồ sơ, không tự gán mọi gate nội bộ là nguyên văn yêu cầu PDF. PR163 còn CHANGES_REQUESTED ở head 1ceae99; helper trong bản tích hợp đã có fix, không suy ra PR gốc tự được duyệt. G06 còn WIP riêng chưa nằm trong head này.

### Snapshot task và ưu tiên

Project có 52 task V2 gốc: Done3, In Review14, In progress14, Todo21. Không tính một task điều phối #186 (version Chung) thành chức năng V2 mới. PR187 còn draft, chưa có review độc lập; không coi CI3/3 là hoàn tất toàn bộ.

1. Khoa/Minh đóng E2EE và các thiếu bắt buộc B2/B7c/B8c/global search; Minh kiểm CLEAR với AROUND/trang cũ.
2. Anh/Khoa nghiệm thu lối tạo nhóm từ online/search theo task S04; xác nhận thao tác xóa vài dòng. Không đặt thêm ràng buộc UI không có trong đề.
3. Anh siết quản lý secret riêng Server/endpoint và prevention; chủ key kiểm hạn chế/quota trên Cloud. Chỉ chuyển/xóa secret local sau khi cách mới đã chạy được.
4. Review độc lập đúng head/dependency, chốt một RC; nghiệm thu toàn bộ User/Admin, live UI/LLM/reset, E2EE và DB từ ZIP đó.
5. Hoàn thiện thư mục git, báo cáo/xác nhận tổng100, YouTube, tự đánh giá đúng mẫu và ZIP cuối. Không bịa link/video/xác nhận/biên nhận.

Không có credential nào được đổi hoặc rotate trong audit này; các phát hiện là kết quả kiểm và hướng xử lý, không phải thông báo đã sửa xong các thiếu sót.
