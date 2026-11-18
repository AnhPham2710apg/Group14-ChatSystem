# Quyết định V1 được nhóm xác nhận ngày 15/11/2026

Nguồn xác nhận: Anh cho biết Minh và Khoa đã đồng ý trong hội thoại làm việc với Codex. Đây là bản ghi quyết định được Anh chuyển lại; không giả là comment hoặc chữ ký trực tiếp của hai thành viên trên GitHub. Triển khai ban đầu trên nhánh feature/v1-db-integration, nền dev cccec2b; sau review Khoa/Minh, #68 đã merge vào dev tại d5a6bbb. Các trạng thái task cần đối chiếu bằng chứng nghiệm thu, không tự đổi từ biên bản này.

## Nhóm và OWNER

- Nhóm hoạt động có đúng một OWNER là thành viên ACTIVE, chưa xóa mềm.
- OWNER tự rời được chọn một thành viên hợp lệ làm người kế nhiệm. Không chọn thì tự chọn ADMIN hợp lệ có joined_at sớm nhất; không có ADMIN thì chọn MEMBER hợp lệ sớm nhất. Trùng joined_at dùng user_id tăng dần. joined_at là thời điểm tham gia hiện tại, không khôi phục lượt tham gia cũ.
- Admin hệ thống khóa/xóa OWNER thì tự kế nhiệm theo cùng thứ tự; không cản trở việc khóa tài khoản vì thiếu người kế nhiệm. Mở khóa không tự trả OWNER cũ.
- Không có người hợp lệ: đặt closed_at, giữ nhóm/hội thoại/tin cũ, ngừng gửi và thay đổi thành viên. Không thêm enum lưu trữ. Nhóm đóng được phép không có OWNER hợp lệ; vẫn tối đa một row OWNER. Không xóa cứng để tránh mất lịch sử.
- Rời nhóm xóa group_members nhưng giữ conversation_participants và chốt history_visible_through_message_id; vào lại là lượt mới, service V2 phải cập nhật đồng thời quyền B và khoảng lịch sử C.

## Bạn bè và định danh

- 2A: ACCEPTED tính cả LOCKED, loại deleted; block đồng thời hủy friendship, bỏ chặn không tự kết bạn lại. Hướng block độc lập hai phía.
- Hai bước là DISTINCT hợp người cách một hoặc hai bước, loại bản thân, deleted và người bị block với tài khoản đang xem; không cộng trùng số đường đi. LOCKED vẫn được tính cả ở bước trung gian.
- user_id INTEGER ổn định; username/email trim và lower-unique, không tái sử dụng sau xóa mềm. Họ tên/email bắt buộc; địa chỉ/ngày sinh tùy chọn, ngày sinh không tương lai, không thêm giới hạn tuổi. Tài khoản khóa/xóa không đăng nhập/gửi/tải tin; giữ lịch sử cho người còn quyền.
- Reset theo 5A: username + email, đối chiếu cặp và gửi mật khẩu ngẫu nhiên tới email đã lưu. Phản hồi chung, giới hạn yêu cầu và BCrypt thuộc V2; không lưu mật khẩu thô hoặc tự nhận preview đã gửi email.

## Spam

- Mã cố định SPAM, HARASSMENT, SCAM, OTHER; OTHER bắt buộc mô tả. PENDING chưa xử lý; PROCESSED khi xử lý bằng khóa; DISMISSED khi bỏ qua.
- Chỉ lưu processed_at, không có processed_by. PENDING có processed_at NULL; hai trạng thái kết thúc có processed_at >= created_at. Không truy vết được Admin xử lý là đánh đổi đã chọn.
- Khi khóa/xóa tài khoản, kết thúc các PENDING liên quan thành PROCESSED; giữ DISMISSED. Mở khóa không mở lại báo cáo cũ, ghi last_unlocked_at khi chuyển LOCKED → ACTIVE thật sự.
- Một lần xử lý mới chỉ xét PENDING có created_at >= last_unlocked_at. Report và unlock dùng timestamp server, khóa tài khoản mục tiêu để tuần tự hóa tại ranh giới. ACTIVE → ACTIVE không đổi mốc.
- Không nhận report mới khi tài khoản người báo/người bị báo bị khóa/xóa. Phải có tin DIRECT từ người bị báo tới người báo; gửi lại report và chống lạm dụng là service V2. Lịch sử cũ không bị xóa.

## Activity, tìm kiếm và dữ liệu chung

- 4A: lọc số hoạt động = số lượt mở. Ba cột độc lập: lượt mở, số người khác nhau đã gửi tin, số nhóm khác nhau đã gửi tin trong khoảng chọn. Clear/hidden/xóa mềm không làm giảm lịch sử thống kê.
- UUID launch_id giữ nguyên khi retry; UNIQUE(user_id, launch_id). Mỗi tài khoản chỉ ghi một lượt trong cùng lần khởi chạy; đổi tài khoản có thể ghi một lượt cho tài khoản mới. Lưu opened_at lúc mở, gắn user sau xác thực; không ghi lượt ẩn danh hoặc đếm lại login cùng tài khoản.
- Giờ báo cáo Asia/Ho_Chi_Minh, khoảng [from, until). Biểu đồ đủ 12 tháng; đăng ký đếm bản ghi tạo mới, hoạt động đếm DISTINCT user_id có mở app, không phải tổng lượt mở. Mốc tháng được chuyển sang timestamptz theo múi giờ Việt Nam trước khi cộng/trừ khoảng.
- C giữ membership/state tách biệt, ACK theo tài khoản, cursor cùng conversation, đọc nâng đồng thời mốc giao. Tìm chuỗi dùng tham số bind/escape ký tự đặc biệt và pg_trgm cho nội dung thường. updated_at dùng trigger DB chung. Khóa users theo ID → nhóm → conversation → participant; lỗi deadlock/serialization phải retry cả transaction.

## Bàn giao V1

- Tỷ lệ đóng góp: Minh 34%, Anh 33%, Khoa 33%, tổng 100%, theo xác nhận nhóm được Anh chuyển lại ngày 15/11.
- UI dùng luồng ứng dụng Admin/User sau #64/#69/#72/#73; gallery phần A dùng chung view ứng dụng theo #78. Mã màn hình giữ A01–A13, B01–B10, C01–C08.
- DB tích hợp qua #68 và bàn giao theo #71: PostgreSQL16, 12 bảng, 76 kiểm tra SQL và 3 ca hai kết nối. Nguồn miền A: data-contract-a.md. Quyết định nhóm về định danh, xóa mềm, OWNER, spam và thống kê là cơ sở viết báo cáo V1.
- Ảnh Git Anh ghi nhận 53 commit tại dev8228b13. Nội dung sử dụng AI có nhật ký, chỉ mục và evidence theo từng nhóm phiên. Quy trình review PR và đóng gói thuộc hồ sơ giao nộp riêng.
