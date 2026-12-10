# Kế hoạch tích hợp V2 theo lý thuyết Java — 02/12/2026

Anh đã duyệt triển khai kế hoạch cho cả ba thành viên trong hội thoại. Tài liệu này điều phối các issue hiện có, không tạo lại backlog và không tự cho phép merge dev/main. Chủ repo xác nhận trước mỗi đợt merge; reviewer khác tác giả.

## 1. Căn cứ và nguyên tắc

Đối chiếu bộ PDF tuần 1–10 trong workspace LTUDJ, trọng tâm Packages/Interfaces, Generics/Collection, Swing/event, Java I/O, Exception Handling, JDBC, Multithreading và Networking; yêu cầu sản phẩm/nộp bài theo Final Project.pdf trang 2–5. Assignment-JDBC-3-layer.pdf là bài cá nhân của lớp ghi trong tài liệu, không lấy thang điểm của bài đó áp vào Final Project.

- FXML/controller là tổ chức presentation; nghiệp vụ và truy cập dữ liệu vẫn phải tách service/DAO.
- UI → client service → transport → handler → business service → DAO/JDBC → PG16. DTO Java thuần, backend không phụ thuộc JavaFX/client. Chỉ DAO/persistence thực thi JDBC.
- Giữ JDK21/JavaFX. Slide đa luồng có ExecutorService, CompletableFuture và virtual threads; không hạ công nghệ chỉ để giống ví dụ Thread cơ bản.
- I/O/BCrypt/mail/LLM ngoài FX thread; cập nhật UI bằng Platform.runLater. Event listener có vòng đời và hủy khi rời view/đổi phiên; callback cũ không sửa actor mới.
- Service trả kết quả nghiệp vụ/version sau transaction; handler phát event sau commit. Service không gọi SessionRegistry hoặc lớp network. Áp dụng cho thu hồi phiên, tin nhắn và broadcast nhóm.
- Một reader/writer queue mỗi socket, executor/pending/queue có giới hạn. Correlation theo requestId, không lấy thứ tự response làm thứ tự transaction. Shutdown đóng tài nguyên thực, không chờ GC.
- Transaction ở service, cùng connection tới DAO; PreparedStatement, NULL/date mapping, rollback và try-with-resources. Không giữ khóa hàng/transaction trong lúc chờ mail/LLM/BCrypt.
- Dùng interface nơi có implementation thay thế hoặc cần thử lỗi (SMTP/LLM/connector), không tạo lớp cha/generic DAO hàng loạt.

## 2. Các quyết định Anh vừa xác nhận

### Reset SMTP (#98)

Đề yêu cầu mật khẩu ngẫu nhiên gửi email. Mật khẩu B được lưu hash ở trạng thái chờ, có **10 phút để kích hoạt**; mật khẩu A vẫn hoạt động. Đăng nhập đúng B kiểm state/auth_version, đổi hash, tiêu thụ pending và ghi audit trong transaction; thu hồi phiên cũ sau commit, bind login mới bằng proof version mới. Không để revokeAll làm hủy nhầm login mới vừa kích hoạt reset: xử lý thứ tự hoặc chỉ thu hồi proof version cũ.

Chủ động đổi password hoặc thay state/role/deleted_at làm pending cũ mất hiệu lực. Không lưu/log B rõ, không giữ transaction chờ SMTP. Phản hồi reset chung cho username/email, giới hạn theo IP/tài khoản; email cũ đến muộn không được khôi phục mật khẩu cũ. Migration `004_password_reset_pending.sql` dự kiến do Anh thực hiện, Khoa review thứ tự/ledger (remote hiện có 001–003). Đây là lựa chọn của Anh; Minh/Khoa review thiết kế và tích hợp, không tự ghi hai bạn đã đồng ý.

### E2EE (#119/#125–#128)

Anh chọn phạm vi #151: OWNER bật/tắt cho tin mới; một thiết bị giữ khóa/tài khoản, nhiều socket vẫn được; server không phục hồi khóa cũ. Không thay ciphertext/plaintext của tin cũ khi đổi chế độ. Client thiếu khóa không fallback plaintext. Mất thiết bị cần đăng ký/xác minh lại và chỉ cấp quyền theo epoch mới. **V2 tắt LLM trong chat E2EE**, LLM vẫn hoạt động ở chat thường.

Khoa hoàn thiện thiết kế HPKE/Ed25519/AES-GCM theo #156, chọn thư viện chuẩn Tink Java và pin dependency sau kiểm Java21, không tự ghép primitive. Kho khóa local phải mã hóa, mật khẩu kho độc lập với account password. Test fingerprint/signature/AAD/recipient/epoch và nonce; state PENDING chặn gửi tới khi đủ envelope. Minh tích hợp chat/history; Anh kiểm ranh giới session/LLM. Metadata vẫn thấy ở server; không tuyên bố thu hồi được plaintext/khóa người nhận đã lưu hoặc bảo vệ thiết bị bị chiếm quyền.

## 3. Thứ tự thực hiện và đầu ra

| Đợt | Anh | Minh | Khoa | Điều kiện đạt |
|---|---|---|---|---|
| 0 — nền | #87/#88/#133, matrix và architecture gate, chuẩn bị chuỗi PR account | Interface/event, đối chiếu #89–#91 với merge thực tế | Rà 001–003, #92, G01/E01 | Có tiêu chí chung, không cập nhật Done chỉ vì có PR |
| 1 — account/Admin | #93–#97 xử lý review, #99 ghép Admin và nhiều User | Review session/network lifecycle | #104–#108, #154 service/API/UI thật | Commit rồi revoke; rollback không revoke; UI/cache không lộ tài khoản khác |
| 2 — social/DIRECT | #100 → #101 → #102 → #103 | #111–#118, re-review #149/#153/#157–#159, nối chat UI #117 | Đối chiếu friend/count Admin | Danh sách/quan hệ/block/presence/chat thật, offline và retry không nhân bản |
| 3 — nhóm/nghiệp vụ | Review account/social và matrix | #123 group send/offline/visibility | #109/#110, #119–#122/#124; #155/#165 | Quyền/OWNER, spam/hoạt động đúng quyết định; send/kick/leave có race check |
| 4 — dịch vụ ngoài/E2EE | #98 SMTP, #129 → #130 → #131 | Ciphertext/event/history tích hợp E04 | #125–#128, epoch/keys/client crypto | Email/provider thật, E2EE từ hai client và fail-closed |
| 5 — nộp | #133/#135/#136 | #132/#138, #163 JAR/ZIP/hash/receipt | #134/#137, #168 DB/backup/hồ sơ/video | Chạy từ ZIP giải nén, đủ artifact và bằng chứng cùng RC |

SMTP/LLM spike bắt đầu từ đợt 0; không đợi đợt 4 mới kiểm cấu hình. #100 làm độc lập từ nền account nếu #154 còn chờ. Không dành cả đợt chỉ refactor hoặc viết lại tính năng đã đạt kiểm.

### Những đầu việc cụ thể khi bắt đầu

1. **#99:** ghép #154 vào nhánh riêng từ nền account, rà source/DB/role; chuẩn hóa reason ACCOUNT_LOCKED/ACCOUNT_DELETED/PASSWORD_CHANGED, kiểm no-op/unlock và login mới xen revoke. Một Admin + hai User cùng tài khoản + một tài khoản khác; thiếu event vẫn bị version guard từ chối. Không coi PasswordChangeCheck riêng là đủ toàn #99.
2. **#100–#103:** DAO/service/API trước, typed client adapter/UI sau. ID thật, visibility không thấy người block mình/deleted, phân trang; send/accept/remove/block nguyên tử cùng thứ tự khóa với chat. Không tự khôi phục bạn khi unblock.
3. **Minh chat:** giữ rule A mở trống chỉ A thấy; B thấy sau tin đầu commit hoặc B chủ động mở. Hide/CLEAR không làm mất hội thoại từng có tin. C01–C06 có PR server không có nghĩa C07 UI đã nối thật. Retry giữ clientMessageId; lịch sử/search/around/ACK dùng cùng visibility.
4. **Khoa Admin/nhóm:** giảm việc dựng UI và diễn giải raw JSON trong cùng workspace bằng adapter/view theo nghiệp vụ; quyền nằm ở server. APP.OPEN chống đếm trùng; OWNER/kế nhiệm/đóng nhóm theo quyết định 15/11; không thêm đường kế nhiệm thứ hai. Native UI và đồng thời là tiêu chí trước ready.
5. **Release:** script fresh/upgrade/rerun/backup/restore theo #168 và migration canonical; đóng lại #163 sau ghép account/chat/Admin. Cấu hình ngoài JAR, client không nhận secret server. Không dùng ping/IDE để thay nghiệm thu chức năng từ ZIP.

## 4. Cửa kiểm và review

`java scripts/checks/ArchitectureCheck.java target/classes --self-test` sau Maven verify kiểm phụ thuộc bytecode: client không JDBC/server/hash, backend không UI, service không network/session, JDBC execution chỉ DAO/persistence. Negative fixture dùng JDBC viết fully-qualified để chứng minh check không chỉ đọc import. Job DB biên dịch toàn backend không có JavaFX trên classpath là kiểm độc lập.

Mỗi PR cần: head chính xác, lệnh/kết quả kiểm thực, quyền và transaction phù hợp, UI loading/error/cancel, callback/session cũ, shutdown và evidence AI. Chạy lại check chịu ảnh hưởng; mở rộng khi có lỗi/rủi ro mới. Kiểm tay bàn phím/resize và hai cửa sổ do Anh xác nhận, không gán test tự động của trợ lý cho cá nhân.

Chuỗi account #139 → #140 → #141 → #142 → #147 → #161 → #166 → #169. Cập nhật GitHub04/12: #142/#147/#169 đã APPROVED, cùng các PR account/foundation còn lại; không tiếp tục ghi chúng là blocker review cũ. Approved không đồng nghĩa đã merge hoặc bản ghép đã nghiệm thu. #170 approved nhưng kế thừa Admin #154 draft; chỉ ghép thử ở nhánh tích hợp riêng cho tới khi dependency được duyệt. Không merge dev/main trước xác nhận của Anh.

Mục tiêu issue đang ghi 12/12/2026, nhóm đối chiếu hạn chính thức. Không tự sửa deadline để che dependency; kiểm lại lịch sau đợt tích hợp đầu. Báo cáo dùng code/ảnh/evidence cùng release candidate, tự đánh giá do từng người xác nhận.
