# Cấu hình và nghiệm thu SMTP/Gemini thật

Phục vụ #98, #129–#131. Cấu hình thành công không đồng nghĩa đã nghiệm thu gửi thư hoặc sinh nội dung. Không đưa credentials vào Git, issue, ảnh, log hoặc chat.

## Cấu hình local Windows

1. Dùng tài khoản Gmail thử do người thực hiện kiểm soát. Bật xác minh hai bước và tạo App Password: [Google Account Help](https://support.google.com/accounts/answer/185833?hl=vi). App yêu cầu STARTTLS, kiểm hostname và port 587.
2. Tạo API key trong [Google AI Studio](https://aistudio.google.com/apikey), theo [hướng dẫn API key](https://aistudio.google.com/docs/api-key). Chọn project/quota phù hợp cho dữ liệu thử.
3. Mở PowerShell của chính bạn và chạy `scripts/configure-live-services.ps1`. Nếu policy chặn file local, có thể chạy `powershell -NoProfile -ExecutionPolicy Bypass -File "C:\path\to\repo\scripts\configure-live-services.ps1"`; tùy chọn chỉ áp dụng cho tiến trình đó.
4. Nhập email gửi, App Password, inbox nhận thư thử và API key. Secret được nhập ẩn. Script lưu biến môi trường User của Windows và tiến trình setup, không ghi file trong repo. Đây là biến môi trường local, không phải kho mã hóa secrets.
5. Script gọi API chỉ đọc để [liệt kê model](https://aistudio.google.com/api-reference/models) mà key truy cập được, lọc model hỗ trợ `generateContent`. Nhập ID model text còn hoạt động, không thêm `models/`. Việc liệt kê không chứng nhận quota hoặc khả năng sinh nội dung; cần kiểm generation riêng.

Các biến: `CHAT_SMTP_HOST`, `CHAT_SMTP_PORT`, `CHAT_SMTP_USER`, `CHAT_SMTP_PASSWORD`, `CHAT_TEST_INBOX`, `CHAT_LLM_KEY`, `CHAT_LLM_MODEL`. `CHAT_TEST_INBOX` chỉ ghi lựa chọn inbox cho nghiệm thu; server không tự dùng biến này làm recipient. Email nhận reset lấy từ hồ sơ tài khoản thử đã đăng ký.

Server chỉ đọc biến môi trường của tiến trình nó. Với terminal/Codex đã mở trước khi setup, cần nạp biến User vào tiến trình chạy kiểm, rồi khởi động lại Server. Không in giá trị:

```powershell
foreach ($name in @('CHAT_SMTP_HOST','CHAT_SMTP_PORT','CHAT_SMTP_USER','CHAT_SMTP_PASSWORD','CHAT_TEST_INBOX','CHAT_LLM_KEY','CHAT_LLM_MODEL')) {
    $value = [Environment]::GetEnvironmentVariable($name, 'User')
    if (-not [string]::IsNullOrWhiteSpace($value)) {
        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}
$value = $null
# Chạy Server hoặc live runner trong chính terminal này.
```

Không dùng giá trị model cũ trong config.properties làm bằng chứng model đang hoạt động. Không cấu hình CHAT_LLM_ENDPOINT nếu không cần; mặc định adapter dùng HTTPS Google và truyền key trong header.

## Ca nghiệm thu thật còn phải chạy

### #98 SMTP/reset

- Dùng DB/tài khoản thử, email hồ sơ chính xác là inbox đã chọn. Ghi SHA Server/User, thời điểm, command và người kiểm.
- Yêu cầu reset từ UI; kiểm thư thực sự tới đúng inbox (kể cả spam). Không chụp/in mật khẩu chờ.
- Kiểm mật khẩu A còn hoạt động trước khi kích hoạt B; nhập B nhận từ email trong 10 phút; kiểm A bị thay thế sau kích hoạt, các phiên cũ bị thu hồi và đăng nhập lại được.
- Kiểm email sai/không tồn tại không tiết lộ danh tính; SMTP lỗi có kiểm soát không thay mật khẩu đang hoạt động. Các ca race/expiry đã có double vẫn ghi rõ là double.

### #129–#131 Gemini/composer

- Chọn DIRECT/GROUP thường với dữ liệu giả, xem preview và xác nhận nội dung chia sẻ rồi gọi rewrite và suggest thật.
- Kiểm kết quả hiển thị và chỉ áp vào draft khi người dùng chọn; chưa tự gửi tin. Ghi model ID, kết quả thành công/thất bại, không ghi key hoặc chat riêng tư.
- Kiểm cancel/đổi chat/logout không áp callback cũ; E2EE chặn LLM cả UI và server. Phần E2EE đầu cuối phụ thuộc #125–#128, không suy ra hoàn tất từ guard.
- Phân biệt lỗi quota/quyền/model/network. Không lặp gọi provider vô hạn để tìm một lượt pass.

Full RC vẫn phải chạy lại sau khi tích hợp các thay đổi còn thiếu của Minh/Khoa; script preflight tự động hiện không thay thế các bước live trên.

## Kết quả đã chạy sau setup

Ngày 07/12, người dùng đã chạy setup local và chọn gemini-3.5-flash-lite. [Lượt live backend](live-services-acceptance-2026-12-07.md) đạt 10/10 với SMTP/Gemini thật. Người dùng đã xác nhận nhận email. Giữ các ca UI/RC chưa chạy là phần còn chờ; không dùng kết quả backend thay toàn bộ checklist ở trên.
