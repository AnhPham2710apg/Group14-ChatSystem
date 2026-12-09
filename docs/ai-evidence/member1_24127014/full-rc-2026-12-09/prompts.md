# Prompt và provenance09/12

Người dùng yêu cầu kiểm Minh/Khoa đã review222 trên735dfc3 chưa, tiếp tục full RC và các task Anh, chỉ Done khi đủ điều kiện. Kết quả đầu lượt: chưa ai review735dfc3; Khoa còn review head cũ, CI735 xanh4/4.

Codex chuyển các ca AccountUi/CodeAUi và RetryOffline sang test helper chỉ nạp application classes từ role JAR/lib đã giải nén. Giữ nguồn kịch bản RetryOffline của Minh/PR221; coordinator có SQL barrier, User/Server child có role-specific classpath. Bổ sung semantic Admin filters/paging, social mutations, search/AROUND/CLEAR/multi-HIDE và report-lock27. Không sửa application code, build hoặc bytes của ZIP/JAR. Fixture-failures.json giữ sáu lượt FAIL khi chuyển harness, không đổi thành product failure hoặc che bỏ log.

Người dùng trả lời riêng “Cho phép 1 lượt live RC” cho tối đa2 Gemini synthetic requests và1 email reset. Đã chạy đúng1 lượt live bằng hai role JVM từ cùng ZIP; provider adapter thật nằm trong Server helper test assembler. Reset password đi thẳng Server stdout→User stdin qua OS process pipes trong RAM; private stdout không được ghi vào evidence, User stdout chỉ ghi log công khai. Không import secret vào User/Admin. Sau đó người dùng trả lời “Đã nhận email RC”; không yêu cầu hoặc lưu nội dung/mật khẩu email. Không lặp live.

Ảnh chứa dữ liệu giả/.test; live-ai chụp trước reset, không có inbox thật. Không đưa DB cluster/dump, config fixture, keystore/private password hay role ZIP vào Git. Báo cáo phân biệt UI/API peer, source/artifact, fixture/live và test assembler/production executable. Không tự approve222/merge dev/main/nghiệm thu tay/điền tỷ lệ đóng góp thay thành viên.
