# AI evidence — thực hiện phần việc Anh theo #186

Ngày 07/12/2026, Asia/Bangkok. Chủ repo yêu cầu thực hiện các task giao Anh, kiểm kỹ và báo cáo kết quả thực tế. Trợ lý thực hiện trong chat của Anh, không dùng sub-agent và không nhận là các thành viên đã tự kiểm tay.

## Phạm vi và nguồn

- Base ứng dụng PR185 `0e65f9ad4776b9d0e87ab671703fe2fb39290e1d`; giữ nguyên dev/main và WIP của các worktree khác.
- Nhánh mới `integration/v2-anh-execution-20261207`, worktree riêng dưới C:/Users/admin/.codex/worktrees/v2-anh-execution/Group14-ChatSystem, đã gắn vào chat.
- 19 issue Anh: #87/#88/#93–#103/#129–#131/#133/#135/#136; giữ nguồn account/social/LLM trước đó và nguồn chat Minh, Admin/M2/GROUP/crypto Khoa. Không làm thay E2EE, global search hoặc Admin login filter rồi gán thành phần của người khác.
- Commit `39677a7`: mở rộng preflight kiểm hai UserApp/JVM từ ZIP và script setup tương tác SMTP/Gemini; `515a5bc`: sửa fixture M2 đo tăng lượt mở app so với baseline và marker preflight. Không thay src/main/java hoặc pom.xml trong hai commit này.

## Thao tác và kiểm thực tế

1. Fetch/đọc PR185, kế hoạch #186, 19 issue gốc, source/factory/DAO và các runner. Xác nhận task #15 đã ghi ciphertext BYTEA/key_version/content NULL, không sửa lại cho có thay đổi.
2. Kiểm cấu hình chỉ in configured=true/false, không in credentials. Process/User environment chưa có SMTP user/password, Gemini key/model hoặc inbox thử. Không gửi email hoặc gọi Gemini generation.
3. Build verify và resolve dependencies đạt; ArchitectureCheck 5129 + fixture âm đạt. Không gọi Maven verify là bộ JUnit nghiệp vụ.
4. Backend Acceptance trên PG16 tạm/TLS đạt: Jdbc23, Registration97, Authentication100, Lifecycle18, Network171, Profile75, PasswordChange50, AdminM1 21, AdminNetwork6, SessionRevocation81, Directory169, Friendship138, Block110, Completion79, Acceptance18. SMTP/LLM là double; auth/quyền/DB không bypass.
5. Source UI: Revocation38/Completion40 và lượt riêng AccountUi54. Phát hiện UiOnly không tự chạy AccountUi trong mode Acceptance; chạy bổ sung, không nhận lượt đầu đã bao phủ account.
6. Build profile release đạt, rồi preflight SkipBuild dùng đúng các JAR vừa build; không clean target khi DB tạm của runner đang dùng target. Client chỉ có role JAR/lib, không dùng source classes/resources.
7. Lượt preflight đầu: pair UI sender11/peer7 đạt, nhưng M2 FAIL vì kiểm openCount==1 sau khi hai app mới đã APP.OPEN. Giữ packaged-first-failed.log/m2-first-failed.err. Sửa fixture baseline→baseline+1 sau hai request cùng launchId; không đổi sản phẩm.
8. Lượt sau chạy lại toàn bộ preflight: role boundaries/jdeps/ZIP/hash, DB fresh/upgrade/rerun/rollback/retry/backup/restore, API12/restored3, DIRECT sender6/peer3, pair UserApp sender11/peer7, M2 10/restored4, GROUP7/restored5, User smoke5/Admin3, đổi DB/port không rebuild JAR đều đạt, exit0. Pair kiểm hai PID khác nhau, UI send/receive, draft và online→offline.
9. Chụp ảnh tự động, mở xem ảnh chat và Admin để đối chiếu layout; không gán thành người dùng kiểm tay keyboard/resize. Lưu raw log/hash và metadata, không chỉnh nội dung để bỏ dòng FAIL/WARN.
10. Cập nhật acceptance matrix, đủ 19 task và blocker, bản nháp báo cáo/sơ đồ class-sequence-DB, hướng dẫn cấu hình. Sao lưu snapshot audit52 và kế hoạch đã giao lên repo để reviewer truy cập.

## Cấu hình người dùng hỏi

Người dùng hỏi cách cấu hình. Đã kiểm source SmtpResetMailer/GeminiProvider và tài liệu Google hiện hành; cung cấp scripts/configure-live-services.ps1 nhập secret ẩn, lưu User environment ngoài Git. Script liệt kê model hỗ trợ generateContent bằng API đọc, không tự chọn model hay gửi prompt. Trợ lý chỉ kiểm cú pháp script, chưa tự chạy tương tác. Tài liệu nguồn/ca live ở docs/v2/live-services-setup.md.

## Giới hạn và bàn giao

- Raw evidence: [anh-execution-2026-12-07](anh-execution-2026-12-07); tổng hợp từng task/lệnh: [anh-completion-status.md](../../v2/anh-completion-status.md).
- Các SQLState42501, lỗi SMTP double và notification skipped được giữ. Cuối Acceptance có WARN Presence refresh skipped; exit0 không đồng nghĩa đã xác định nguyên nhân mọi WARN.
- Các client pair được launch qua runner/role JAR classpath, có `java -jar` startup smoke riêng. Không nhận là đã kiểm toàn bộ flow thủ công từ launcher.
- Chưa có live SMTP/Gemini, runtime E2EE, full fault/G06 cuối, reviewer độc lập hoặc RC cuối. #135/#136 chưa thể đóng nghiệm thu; tỷ lệ đóng góp/video/tự đánh giá/biên nhận chờ xác nhận thật.
- Không merge/đóng PR gốc hoặc tự approve PR của Anh; không tự đánh Done task từ log local. Những dữ liệu test đều thuộc DB tạm; DB/server kiểm đã dừng trong finally.
