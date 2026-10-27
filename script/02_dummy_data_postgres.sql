-- ==============================================================================
-- DỮ LIỆU KIỂM THỬ MẪU (POSTGRESQL 16) - HỆ THỐNG CHAT (NHÓM 14)
-- Mật khẩu mặc định của tất cả tài khoản: 123456
-- ==============================================================================

-- 1. Thêm người dùng mẫu
INSERT INTO users (username, password_hash, full_name, email, dob, gender, address, status, role, created_at) VALUES
('admin', '123456', 'Quản Trị Viên Hệ Thống', 'admin@group14.hcmus.edu.vn', '1995-01-01', 'OTHER', 'Khoa CNTT, ĐH KHTN', 'ACTIVE', 'ADMIN', '2026-01-10 08:00:00+07'),
('phamnhutanh', '123456', 'Phạm Nhựt Anh', 'anh.pham@gmail.com', '2004-03-15', 'MALE', 'Quận 5, TP.HCM', 'ACTIVE', 'USER', '2026-01-15 09:30:00+07'),
('nguyentienminh', '123456', 'Nguyễn Tiến Minh', 'minh.nguyen@gmail.com', '2004-07-22', 'MALE', 'Quận 1, TP.HCM', 'ACTIVE', 'USER', '2026-02-01 10:15:00+07'),
('buinguyendangkhoa', '123456', 'Bùi Nguyễn Đăng Khoa', 'khoa.bui@gmail.com', '2004-11-05', 'MALE', 'Thành phố Thủ Đức', 'ACTIVE', 'USER', '2026-02-14 14:20:00+07'),
('phamthid', '123456', 'Phạm Thị Dung', 'dung.pham@gmail.com', '2004-09-30', 'FEMALE', 'Quận 10, TP.HCM', 'ACTIVE', 'USER', '2026-03-05 16:45:00+07'),
('hoangvane', '123456', 'Hoàng Văn Em', 'em.hoang@gmail.com', '2005-02-18', 'MALE', 'Quận Bình Thạnh', 'ACTIVE', 'USER', '2026-03-20 11:00:00+07'),
('spammer01', '123456', 'Tài Khoản Spam Quảng Cáo', 'spam01@badmail.com', '2000-01-01', 'OTHER', 'Unknown', 'LOCKED', 'USER', '2026-04-01 12:00:00+07');

-- 2. Thêm lịch sử đăng nhập
INSERT INTO logins (user_id, login_time, ip_address, status) VALUES
(1, '2026-10-24 08:30:00+07', '127.0.0.1', 'SUCCESS'),
(2, '2026-10-24 09:15:00+07', '127.0.0.1', 'SUCCESS'),
(3, '2026-10-24 09:20:00+07', '127.0.0.1', 'SUCCESS'),
(4, '2026-10-24 10:00:00+07', '127.0.0.1', 'SUCCESS'),
(2, '2026-10-25 08:00:00+07', '127.0.0.1', 'SUCCESS'),
(5, '2026-10-25 09:00:00+07', '127.0.0.1', 'SUCCESS'),
(7, '2026-10-25 09:10:00+07', '192.168.1.105', 'FAILED');

-- 3. Thêm quan hệ bạn bè (Kiểm thử Friends of Friends)
INSERT INTO friendships (user_id1, user_id2, status, action_user_id) VALUES
(2, 3, 'ACCEPTED', 2), -- Anh <-> Minh (Bạn trực tiếp)
(2, 4, 'ACCEPTED', 2), -- Anh <-> Khoa (Bạn trực tiếp)
(3, 5, 'ACCEPTED', 3), -- Minh <-> Dung (Dung là "Bạn của bạn" của Anh qua Minh)
(4, 6, 'PENDING', 4),  -- Khoa gửi kết bạn cho Em (Đang chờ)
(3, 7, 'BLOCKED', 3);  -- Minh đã block Spammer

-- 4. Báo cáo spam
INSERT INTO spam_reports (reporter_id, reported_id, reason, status) VALUES
(3, 7, 'Người này liên tục gửi link quảng cáo cờ bạc làm phiền', 'PROCESSED'),
(2, 7, 'Gửi tin nhắn mời mọc tham gia nhóm lạ không quen biết', 'PENDING');

-- 5. Nhóm chat
INSERT INTO chat_groups (group_name, created_by, is_encrypted, encryption_key) VALUES
('Nhóm Học Tập Java - 24KTPM2', 2, FALSE, NULL),
('Nhóm Đồ Án Cuối Kỳ - Nhóm 14', 2, TRUE, 'AES_SECRET_KEY_GROUP_14_SECURE');

-- 6. Thành viên nhóm
INSERT INTO group_members (group_id, user_id, role) VALUES
(1, 2, 'ADMIN'),
(1, 3, 'MEMBER'),
(1, 4, 'MEMBER'),
(2, 2, 'ADMIN'),
(2, 3, 'ADMIN'),
(2, 5, 'MEMBER');

-- 7. Tin nhắn mẫu
INSERT INTO messages (sender_id, receiver_id, group_id, content, is_encrypted, sent_at) VALUES
(2, 3, NULL, 'Chào Minh, cậu đã đọc tài liệu đồ án cuối kỳ môn Java chưa?', FALSE, '2026-10-24 09:25:00+07'),
(3, 2, NULL, 'Chào Anh! Mình vừa đọc xong sáng nay, đề yêu cầu làm hệ thống chat 2 phân hệ.', FALSE, '2026-10-24 09:26:00+07'),
(2, 3, NULL, 'Ừ, nhóm mình chọn JavaFX, PostgreSQL và Socket TCP có TLS đấy.', FALSE, '2026-10-24 09:27:00+07'),
(3, 2, NULL, 'Tuyệt vời, bảo mật đường truyền TLS và dùng PostgreSQL là chuẩn công nghệ phần mềm rồi!', FALSE, '2026-10-24 09:28:00+07'),
(2, NULL, 1, 'Chào cả nhóm, mình tạo nhóm để thảo luận đồ án môn Java nhé.', FALSE, '2026-10-24 10:05:00+07'),
(4, NULL, 1, 'Ok Anh ơi, mình có mặt!', FALSE, '2026-10-24 10:06:00+07');
