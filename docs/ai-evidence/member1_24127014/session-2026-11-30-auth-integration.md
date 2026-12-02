# Evidence tích hợp V2 ngày 30/11/2026

Phiên/chuyên đề tổng hợp #015 của Anh, OpenAI Codex/ChatGPT trong Codex Desktop. Ngày theo ngữ cảnh hội thoại; không suy giờ prompt từ commit hoặc giờ chạy lệnh. Tài liệu này trích chọn yêu cầu và tổng hợp việc thực hiện, không phải full transcript.

## Prompt nguyên văn trích chọn

> Xem task hiện tại của tôi và lập kế hoạch thực hiện chính xác và phù hợp

> ok làm đi

> tiếp tục

## AI thực hiện

- Rà các PR mở trên repo, ghép local #142 và #145 vào nhánh `feature/v2-auth-integration`, trong worktree riêng. Không ghi đè local cũ hoặc merge dev.
- Cập nhật #139 bằng commit `8096409`, chọn reconnect → login lại, giữ draft, không giữ password. Làm rõ heartbeat, giới hạn ID, Gson, dedup message và lỗi LOGIN.
- Phản hồi #142 về INVALID_CREDENTIALS, hash không hỗ trợ vẫn có audit FAILED và cổng session dùng version thay vì ACTIVE đơn thuần.
- Review #143/#146 và đăng APPROVED tại các head b7ebab8/7dd09aa. Review #144/#145 và đăng CHANGES_REQUESTED tại 658f2c8/580ca48 về registry/guard concurrency và writer queue không giới hạn/write cũ.
- Migration V2 riêng, UserDao access state, VerifiedAccount proof, handler JSON, rate-limit IP, bind/guard/session revocation và normal ServerMain wiring.
- AccountClient tách UI/transport, form Submission, loading/error, UserApp dùng login thật và profile đúng account. Mất phiên giữ draft theo userId; logout chủ động xóa draft. Gallery V1 giữ constructor riêng.
- Sửa script SDK/server để có BCrypt ở runtime, kèm JAR 0.4 và ISC license từ Maven source artifact. SHA256 JAR `e183f6f59404fc1e12073cfea4ace7ea103c900463cd21fb609a7c617ecdf624`.
- Bổ sung regression TLS/DB/UI và CI backend cho PR có base nhánh tính năng. Tài liệu [account-session-integration.md](../../v2/account-session-integration.md) mô tả chạy và phạm vi.

## Kiểm chứng và các lỗi đã sửa trong lúc thực hiện

Các lệnh do Codex chạy trên JDK 21, JavaFX 21.0.2 và PostgreSQL 16 Windows. Log local lưu ở `temp/v2-task-creation`, runner DB lưu dưới `target/jdbc-check-*` trong worktree; các thư mục đó không phải evidence nộp vào repo.

- Build Maven và compile SDK đạt. Bộ kiểm UI thực thi riêng, không gán kết quả compile là kết quả UI.
- Baseline Minh được chạy độc lập trên checkout ghép hai chuỗi PR, TLS 11, server 45 và client transport 418 đạt.
- JDBC 23, registration 97, authentication 86 đạt sau migration.
- AccountNetworkCheck chạy real TLS/PG16, bao gồm late bind proof cũ sau password change và bind/revoke cạnh tranh; bảng kết quả cuối tại tài liệu tích hợp.
- AccountUiCheck chạy UserApp với server TLS và DB thật, 21 ca đạt ở lượt có migration chạy hai lần. Bao gồm đăng ký/đăng nhập sai/đúng, loading, profile đúng identity, revoke/draft/reauth, logout/draft clear và mất kết nối.
- ApplicationFlowCheck 40 ca đạt, gồm gallery V1 và xác nhận entry V2 không có nút demo bypass. Snapshot regression được ghi vào target để không sửa ảnh báo cáo V1.
- Check mới ban đầu dùng sai phép so sánh ip_address VARCHAR với inet trong SQL fixture. Đã sửa fixture so sánh chuỗi đúng schema, chạy lại đạt.
- Bản guard đầu tiên tuần tự hóa mọi request; ClientTransportCheck timeout ở thử đồng thời. Đổi sang read/write lock, giữ guard+handler dưới read lock và AUTH dưới write lock. Sau sửa, client transport 418 và server 45 đạt lại.
- UI wrapper mới ban đầu làm token CSS không áp dụng ở scene root, có cảnh báo lookup màu. Đã nạp application stylesheet ở root ngoài; lượt UI sau sửa đạt không còn các cảnh báo đó.
- Một lệnh kiểm tra GitHub bị automatic approval review từ chối chạy do giới hạn sử dụng của hệ thống xét duyệt, không phải kết luận lệnh nguy hiểm. Không dùng đường khác để vượt kiểm duyệt. Sau yêu cầu tiếp tục, lần gọi lại cùng cơ chế xét duyệt đã được chấp nhận, nhánh được push và [PR draft #147](https://github.com/AnhPham2710apg/Group14-ChatSystem/pull/147) đã tạo, request review Minh/Khoa. Task #95 chuyển In progress, #94 giữ In progress và cả hai có comment liên kết kiểm chứng. Không merge.
- Kết quả cuối local gồm AccountNetworkCheck 166, AccountUiCheck 21 không có CSS warning/error, ApplicationFlowCheck 40 và SharedUiCheck 32. SDK compile 51 Java source và Maven verify đạt. Hai check CI của PR #147 được theo dõi riêng sau publish.

## Phần Anh tự thực hiện và trách nhiệm

Anh duyệt kế hoạch và yêu cầu tiếp tục. Lượt này không có xác nhận Anh tự chạy lệnh/test UI mới, tự viết source hoặc tự học thêm kiến thức cụ thể. Không viết các hoạt động của Codex thành thành tích tự kiểm chứng của sinh viên. Cần reviewer khác tác giả kiểm migration/session/UI trước merge, và vẫn hỏi Anh trước merge.
