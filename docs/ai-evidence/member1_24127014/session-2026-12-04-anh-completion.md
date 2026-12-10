# Phiên triển khai Anh V2 — 04/12/2026

Nguồn yêu cầu là hội thoại Codex Desktop. Trích nguyên văn: “Please implement the plan.” Sau đó Anh yêu cầu “chưa chốt, báo cáo thật kĩ trước khi tiếp tục, và dừng lại check lại để đỡ không bị hallucinate”; trợ lý dừng sửa và đối chiếu Git/log. Anh tiếp tục bằng “ok thực hiện theo đúng kế hoạch đi”. Các lựa chọn trước đó là phạm vi Anh, hoàn thành V2, mốc làm việc12/12; không suy đây là xác nhận deadline chính thức.

Trợ lý bảo toàn checkout main có thay đổi và blocking WIP, kiểm rồi commit S03, mở PR176. Tạo worktree anh-v2-completion, bổ sung social UI/client/presence, pending SMTP reset, LLM context/adapter/composer, runner và tài liệu. Tách commit theo session/account/social/LLM và wiring/test. Không merge dev/main, gửi comment/review hoặc tự approve PR của người khác.

Kiểm tự động local: Completion79, CompletionUi40, BlockChat25; SDK95; Architecture3153 + fixtures âm; các lượt regression ghi ở docs/v2/anh-completion-status.md. Các số này là kết quả runner, không phải số test JUnit của Maven hoặc thao tác tay của Anh. Mail/provider trong các ca mới là dependency double, TLS/PostgreSQL16 là thật. Chưa chốt cấu hình và chưa có email/Gemini thật.

Đã giữ phân biệt lỗi và kết quả: fixture schema ban đầu sai; group race test trước fix fail; UI runner có lượt treo/watchdog/native crash và một lỗi lookup trước CSS. Sau sửa, lượt cuối79/40 đạt. Source giữ các kiểm negative này và docs ghi giới hạn. Không dùng một lần build hoặc số check để tuyên bố toàn sản phẩm hoàn tất.

Phần Anh đã xác nhận: yêu cầu triển khai, tạm dừng kiểm lại, rồi tiếp tục. Phần còn cần Anh tự xác nhận: thao tác tay/giải thích mã nguồn, trải nghiệm học tập, inbox/model, đóng góp/báo cáo và quyết định merge riêng. Không tự viết lời tự đánh giá hoặc nhận kiểm thử trợ lý là công việc tự thực hiện của sinh viên.
