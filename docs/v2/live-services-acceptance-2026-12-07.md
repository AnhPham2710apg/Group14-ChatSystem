# Nghiệm thu live SMTP/Gemini — 07/12/2026

Người dùng đã chọn `gemini-3.5-flash-lite`, tự chạy script setup và xác nhận cấu hình local đã lưu. Trợ lý nạp các biến User vào tiến trình kiểm mới, không in secret hoặc sửa cấu hình các server đang chạy. Base ứng dụng #185; runner mới tại `15752ea09e089ca6377738a740dae3b9fbff2095`, không thay Java production. Giá trị model ví dụ trong config.properties cũng được cập nhật theo lựa chọn đã kiểm thực tế; key vẫn là placeholder trong Git.

## Cách chạy và môi trường

Windows, JDK21, PostgreSQL16 DB tạm mới, TLS loopback; production `ServerMain.createDispatcher`, dịch vụ account/chat/LLM và DAO thật. Provider là GeminiProvider thật; mailer là SmtpResetMailer thật. Không dùng HTTP/mail double trong lượt live này. Dữ liệu chat là hai tài khoản thử và một câu giả; recipient lấy từ inbox thử người dùng đã cấu hình, không ghi địa chỉ vào evidence.

```powershell
# Nạp đúng các biến User đã cấu hình vào process; không in giá trị.
foreach ($name in @('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_SMTP_PASSWORD','CHAT_TEST_INBOX','CHAT_LLM_KEY','CHAT_LLM_MODEL')) {
    [Environment]::SetEnvironmentVariable($name, [Environment]::GetEnvironmentVariable($name,'User'), 'Process')
}
$env:CHAT_LLM_ENDPOINT = 'https://generativelanguage.googleapis.com/v1beta/models/' + $env:CHAT_LLM_MODEL + ':generateContent'
./scripts/verify-jdbc.ps1 -PostgresBin <PG16/bin> -Check LiveServices -AllowLiveServices
```

Runner cần opt-in rõ `-AllowLiveServices`; không được thêm vào CI hoặc các mode mặc định vì gửi một email thật và gọi hai lần generation. Bỏ switch phải bị từ chối trước khi tạo DB hoặc gọi ngoài. Các regression/packaged preflight trước đó vẫn dùng double hoặc không gọi dịch vụ ngoài.

## Kết quả thực tế

Exit **0**. JdbcFoundation23 đạt; bộ live **10 kiểm tra đạt, 0 lỗi**:

| Ca kiểm | Actual |
|---|---|
| LLM.REWRITE qua AUTH/TLS/service tới Gemini thật | Có kết quả không rỗng, 105 ký tự |
| LLM.SUGGEST với message đã commit/được quyền thấy | Có kết quả không rỗng, 27 ký tự |
| Số lần gọi provider | Đúng hai lần, không retry vô hạn |
| SMTP | Server SMTP chấp nhận gửi; người dùng xác nhận “Đã nhận email” trong chat sau lượt kiểm |
| Password A trước kích hoạt | Đăng nhập được sau khi gửi reset |
| Password B sau SMTP | Kích hoạt được qua AUTH.LOGIN |
| Phiên xác thực cũ | ACCOUNT.GET bị từ chối sau kích hoạt |
| Password A sau kích hoạt | INVALID_CREDENTIALS |
| Password B sau kích hoạt | Đăng nhập mới và ACCOUNT.GET được |
| Pending reservation | Đã tiêu thụ, không còn dòng chờ |

Log chỉ ghi độ dài kết quả và trạng thái, không ghi key, email, mật khẩu, prompt hoặc response text. Guard thiếu opt-in cũng đã được chạy và đạt. DB/server tạm đã dừng trong finally.

## Giới hạn cần giữ nguyên

1. **SMTP submission không phải bằng chứng thư đã vào inbox.** Người dùng đã xác nhận “Đã nhận email” sau lượt kiểm. Đây là xác nhận nhận thư, không phải xác nhận nhập B qua UI. Dòng PENDING HUMAN trong raw log được giữ vì được in trước khi có câu trả lời của người dùng.
2. B được quan sát trong RAM sau khi adapter SMTP thật gửi thành công rồi dùng để kiểm kích hoạt tự động; không đọc B từ inbox. Không nhận đây là thao tác người dùng nhập mật khẩu nhận qua email. Không cần gửi B hoặc key vào chat.
3. Đây là source backend integration với factory production, không phải full packaged UI/RC. Composer/cancel/đổi draft và lỗi provider có bằng chứng double riêng; chưa nhận các thao tác đó đều vừa chạy với provider thật.
4. Hai actor khác nhau thực hiện rewrite/suggest để giữ nguyên cooldown của sản phẩm. Không tắt rate limit, authVersion, membership hoặc consent guard để làm test qua.
5. E2EE, các phụ thuộc chưa ghép và review độc lập vẫn cần cho #131/#135/#136. Không tự đóng #98/#129/#130 hoặc duyệt PR chỉ từ lượt live này.

## Evidence

- [live.log](../ai-evidence/member1_24127014/live-services-2026-12-07/live.log): log nguyên bản gồm PASS, summary và DB shutdown.
- [guard.log](../ai-evidence/member1_24127014/live-services-2026-12-07/guard.log): từ chối gọi ngoài khi thiếu opt-in.
- [run-metadata.json](../ai-evidence/member1_24127014/live-services-2026-12-07/run-metadata.json): SHA/phạm vi và trạng thái xác nhận inbox.
- [SHA256SUMS.txt](../ai-evidence/member1_24127014/live-services-2026-12-07/SHA256SUMS.txt): hash bằng chứng; không chứa artifact có credentials.

Tổng hợp task được cập nhật tại [anh-completion-status.md](anh-completion-status.md) và [acceptance-matrix.md](acceptance-matrix.md). Không xóa bằng chứng lịch sử “chưa cấu hình”; snapshot đó mô tả đúng lượt kiểm trước khi người dùng setup.
