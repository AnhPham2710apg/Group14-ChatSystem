# AI evidence — nghiệm thu dịch vụ thật sau setup

Người dùng chọn Gemini 3.5 Flash-Lite, tự tạo App Password và API key rồi chạy configure-live-services.ps1. Sau khi người dùng báo đã lưu cấu hình, trợ lý nạp biến User vào tiến trình kiểm mới để thực hiện phần live còn thiếu của các task Anh. Không đọc/in key/password/email và không thay server đang chạy của người dùng.

- Thêm mode LiveServices vào verify-jdbc.ps1 với opt-in bắt buộc -AllowLiveServices. Không đưa live runner vào CI hoặc mode mặc định. Bỏ opt-in đã được kiểm và bị từ chối trước DB/network.
- Runner source tại 15752ea; dùng production factory, auth/session/chat/LLM/DAO, PG16 tạm và TLS thật. Chỉ wrapper quan sát count và mật khẩu pending trong RAM sau khi SMTP adapter thật gửi thành công; không thay provider/mailer bằng double.
- Hai call Gemini thật: rewrite 105 ký tự, suggest27 ký tự; không lưu output text. Hai actor thử khác nhau giữ nguyên cooldown, không bypass quyền/consent. Một SMTP submission thật tới inbox đã cấu hình.
- Live10/10, exit0: SMTP accepted, A còn hợp lệ trước kích hoạt, B kích hoạt AUTH.LOGIN, phiên cũ bị từ chối, A sai sau kích hoạt, B đăng nhập mới và pending consumed. Jdbc23 đạt. DB/server tạm dừng, không giữ server kiểm chạy nền.
- B được quan sát trong RAM để kích hoạt tự động; chưa phải đọc B từ inbox hoặc người dùng nhập B qua UI. Đã hỏi người dùng xác nhận nhận thư (Inbox/Spam) bằng câu trả lời không chứa mật khẩu; sau đó người dùng đã trả lời “Đã nhận email”. Chỉ xác nhận nhận thư, không nhận là đã nhập B qua UI.
- Model ví dụ config.properties đổi từ gemini-1.5-flash sang lựa chọn đã kiểm thật gemini-3.5-flash-lite. Không ghi key vào config hoặc Git. Java production giữ nguyên, không dùng lượt live này để nhận full packaged UI/RC/E2EE đã nghiệm thu.
- Cập nhật kết quả hiện tại trong matrix/report/task, giữ snapshot và log double trước đó như lịch sử. Review độc lập và các phụ thuộc khác vẫn còn.

[Báo cáo live và giới hạn](../../v2/live-services-acceptance-2026-12-07.md), [raw evidence](live-services-2026-12-07).
