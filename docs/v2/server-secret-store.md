# Cấu hình secret riêng cho Server trên Windows

Chạy `./scripts/configure-live-services.ps1` tại checkout. Nhập key và App Password qua ô nhập ẩn; không truyền qua tham số lệnh, properties, commit hay chat. Cấu hình được ghi vào `%LOCALAPPDATA%/Group14Chat/ServerSecrets/server-secrets.json`: key/App Password mã hóa bằng Windows DPAPI CurrentUser; thư mục/file chỉ cấp quyền current user và SYSTEM. Metadata như model/email không mã hóa. Không đưa thư mục này vào ZIP.

Máy đã có cấu hình User environment từ công cụ cũ: `./scripts/configure-live-services.ps1 -MigrateUserSettings` sao chép vào store; **không tự xóa cấu hình cũ**. Chỉ bỏ `CHAT_LLM_KEY` và `CHAT_SMTP_PASSWORD` ở User environment sau khi store import, launcher và live SMTP/Gemini đã đạt. Server đang chạy phải khởi động lại. Không ghi key vào log khi kiểm tra.

Trong thư mục Server của role ZIP đã giải nén, `run-server.bat` → `run-server.ps1` (checkout cần build/package JAR trước) nạp store vào riêng tiến trình con Java, rồi khôi phục môi trường PowerShell khi kết thúc. Store chưa tồn tại: Server vẫn có thể chạy chức năng cơ bản và nhận secret được operator cấp ở Process environment; SMTP/LLM chưa cấu hình sẽ không khả dụng. Store tồn tại nhưng sai/corrupt/khác tài khoản: fail closed. Linux hoặc service runner dùng secret manager để cấp environment trực tiếp cho Server.

`run-user.bat`/`run-admin.bat` lọc các biến SMTP/LLM/store path trước khi tạo JVM, có setlocal để không sửa môi trường cha. Chạy client trực tiếp bằng java từ terminal có secret sẽ bỏ qua bảo vệ launcher; cần terminal sạch. Code client/JAR không đọc provider key. Production Gemini chỉ chấp nhận đúng Google HTTPS generateContent route của model, không userinfo/query/fragment/custom host; test injection cho localhost vẫn riêng.

DPAPI bảo vệ dữ liệu lúc lưu, gắn với tài khoản Windows; chương trình chạy dưới cùng tài khoản vẫn có thể giải mã và đọc bộ nhớ/process environment. Đây không phải cách ly trước malware cùng user. Store không thay thế giới hạn API/project/quota trong Google AI Studio; chưa có bằng chứng kiểm cấu hình cloud. Không sao chép store sang tài khoản/máy khác để kỳ vọng tự giải mã được.

Kiểm tra không dùng secret thật: `./scripts/checks/ServerSecretCheck.ps1`; provider boundary nằm trong `verify-jdbc.ps1 -Check CodeA`; tracked-file gate `py scripts/checks/check-secret-boundaries.py`. Live acceptance chỉ opt-in `-Check LiveServices -AllowLiveServices` sau khi import store, gửi một reset email và hai generation requests. Test không đọc inbox; xác nhận người nhận là bước riêng.
