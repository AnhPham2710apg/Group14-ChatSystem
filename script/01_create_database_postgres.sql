-- ==============================================================================
-- KỊCH BẢN TẠO CƠ SỞ DỮ LIỆU POSTGRESQL 16 - HỆ THỐNG CHAT (NHÓM 14)
-- Học phần: Lập trình ứng dụng Java - Khoa CNTT, Trường ĐH KHTN, ĐHQG-HCM
-- Giảng viên: ThS. Hồ Tuấn Thanh
-- ==============================================================================

-- 1. BẢNG NGƯỜI DÙNG (USERS)
DROP TABLE IF EXISTS messages CASCADE;
DROP TABLE IF EXISTS group_members CASCADE;
DROP TABLE IF EXISTS chat_groups CASCADE;
DROP TABLE IF EXISTS spam_reports CASCADE;
DROP TABLE IF EXISTS friendships CASCADE;
DROP TABLE IF EXISTS logins CASCADE;
DROP TABLE IF EXISTS users CASCADE;

CREATE TABLE users (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    dob DATE,
    gender VARCHAR(10) DEFAULT 'OTHER', -- MALE, FEMALE, OTHER
    address VARCHAR(255),
    status VARCHAR(20) DEFAULT 'ACTIVE', -- ACTIVE, LOCKED
    role VARCHAR(20) DEFAULT 'USER',     -- USER, ADMIN
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_fullname ON users(full_name);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_users_created_at ON users(created_at);

-- 2. BẢNG LỊCH SỬ ĐĂNG NHẬP (LOGINS)
CREATE TABLE logins (
    login_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    login_time TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(45) DEFAULT '127.0.0.1',
    status VARCHAR(20) DEFAULT 'SUCCESS'
);

CREATE INDEX idx_logins_user_time ON logins(user_id, login_time);
CREATE INDEX idx_logins_time ON logins(login_time);

-- 3. BẢNG QUAN HỆ BẠN BÈ (FRIENDSHIPS)
CREATE TABLE friendships (
    id SERIAL PRIMARY KEY,
    user_id1 INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    user_id2 INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    status VARCHAR(20) DEFAULT 'PENDING', -- PENDING, ACCEPTED, BLOCKED
    action_user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_friend_pair UNIQUE (user_id1, user_id2)
);

CREATE INDEX idx_friendships_status ON friendships(status);
CREATE INDEX idx_friendships_users ON friendships(user_id1, user_id2);

-- 4. BẢNG BÁO CÁO SPAM (SPAM_REPORTS)
CREATE TABLE spam_reports (
    report_id SERIAL PRIMARY KEY,
    reporter_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    reported_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    reason TEXT,
    status VARCHAR(20) DEFAULT 'PENDING', -- PENDING, PROCESSED, DISMISSED
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_spam_reported ON spam_reports(reported_id);
CREATE INDEX idx_spam_created ON spam_reports(created_at);

-- 5. BẢNG NHÓM TRÒ CHUYỆN (CHAT_GROUPS)
CREATE TABLE chat_groups (
    group_id SERIAL PRIMARY KEY,
    group_name VARCHAR(100) NOT NULL,
    created_by INT NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    is_encrypted BOOLEAN DEFAULT FALSE,
    encryption_key VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_groups_created_at ON chat_groups(created_at);

-- 6. BẢNG THÀNH VIÊN NHÓM (GROUP_MEMBERS)
CREATE TABLE group_members (
    id SERIAL PRIMARY KEY,
    group_id INT NOT NULL REFERENCES chat_groups(group_id) ON DELETE CASCADE,
    user_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role VARCHAR(20) DEFAULT 'MEMBER', -- ADMIN, MEMBER
    joined_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_group_user UNIQUE (group_id, user_id)
);

CREATE INDEX idx_group_members_role ON group_members(role);

-- 7. BẢNG TIN NHẮN (MESSAGES)
CREATE TABLE messages (
    message_id SERIAL PRIMARY KEY,
    sender_id INT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    receiver_id INT REFERENCES users(user_id) ON DELETE CASCADE, -- NULL nếu là tin nhóm
    group_id INT REFERENCES chat_groups(group_id) ON DELETE CASCADE,    -- NULL nếu là tin 1-1
    content TEXT NOT NULL,
    is_encrypted BOOLEAN DEFAULT FALSE,
    is_deleted_by_sender BOOLEAN DEFAULT FALSE,
    is_deleted_by_receiver BOOLEAN DEFAULT FALSE,
    sent_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_messages_sender ON messages(sender_id);
CREATE INDEX idx_messages_receiver ON messages(receiver_id);
CREATE INDEX idx_messages_group ON messages(group_id);
CREATE INDEX idx_messages_sent_at ON messages(sent_at);

-- CHỈ MỤC TÌM KIẾM TOÀN VĂN SIÊU TỐC TRONG POSTGRESQL (FULL-TEXT SEARCH)
CREATE INDEX idx_messages_content_fts ON messages USING gin(to_tsvector('simple', content));
