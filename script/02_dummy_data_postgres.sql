-- DEMO DATA ONLY. New empty schema after 01. No real emails, plaintext passwords or E2EE keys.
-- All demo accounts use DemoV1!2026, hashed with BCrypt cost 10. Never deploy these credentials.
BEGIN;
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
DO $$
DECLARE a INTEGER; m INTEGER; k INTEGER; d INTEGER; l INTEGER; gone INTEGER; other_id INTEGER;
 g1 INTEGER; g2 INTEGER; g3 INTEGER; c1 BIGINT; c2 BIGINT; c3 BIGINT; c4 BIGINT; msg BIGINT;
BEGIN
 INSERT INTO users(username,password_hash,full_name,email,dob,gender,role,created_at)
 VALUES('admin','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Quan tri demo','admin@example.test',NULL,'OTHER','ADMIN','2026-01-10 08:00+07');
 INSERT INTO users(username,password_hash,full_name,email,dob,created_at)
 VALUES('anh.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Anh demo','anh@example.test','2005-06-15','2026-01-15 09:30+07') RETURNING user_id INTO a;
 INSERT INTO users(username,password_hash,full_name,email,created_at)
 VALUES('minh.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Minh demo','minh@example.test','2026-02-01 10:15+07') RETURNING user_id INTO m;
 INSERT INTO users(username,password_hash,full_name,email,created_at)
 VALUES('khoa.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Khoa demo','khoa@example.test','2026-02-14 14:20+07') RETURNING user_id INTO k;
 INSERT INTO users(username,password_hash,full_name,email,created_at)
 VALUES('dung.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Dung demo','dung@example.test','2026-03-01 09:00+07') RETURNING user_id INTO d;
 INSERT INTO users(username,password_hash,full_name,email,status,created_at)
 VALUES('locked.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Locked demo','locked@example.test','LOCKED','2026-03-02 09:00+07') RETURNING user_id INTO l;
 INSERT INTO users(username,password_hash,full_name,email,deleted_at,created_at)
 VALUES('deleted.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Deleted demo','deleted@example.test','2026-10-01 00:00+07','2026-03-03 09:00+07') RETURNING user_id INTO gone;
 INSERT INTO users(username,password_hash,full_name,email,created_at)
 VALUES('other.demo','$2a$10$3d36uHzt/U2wCfpq90yMYel8kA4/XbDNWybARbDWU8a/2lhG16jZ.','Other demo','other@example.test','2026-03-04 09:00+07') RETURNING user_id INTO other_id;
 INSERT INTO logins(user_id,attempted_username,status,login_time) VALUES
 (a,'anh.demo','SUCCESS','2026-11-01 09:00+07'),(l,'locked.demo','FAILED','2026-11-01 10:00+07'),(NULL,'unknown.demo','FAILED','2026-11-01 11:00+07');
 INSERT INTO friendships(user_id1,user_id2,requested_by,status) VALUES
 (LEAST(a,m),GREATEST(a,m),a,'ACCEPTED'),(LEAST(m,k),GREATEST(m,k),m,'ACCEPTED'),
 (LEAST(m,l),GREATEST(m,l),m,'ACCEPTED'),(LEAST(a,gone),GREATEST(a,gone),a,'ACCEPTED'),
 (LEAST(k,other_id),GREATEST(k,other_id),k,'PENDING');
 INSERT INTO user_blocks(blocker_id,blocked_id) VALUES(a,k);
 INSERT INTO chat_groups(group_name) VALUES('Java demo') RETURNING group_id INTO g1;
 INSERT INTO chat_groups(group_name,is_encrypted) VALUES('Encrypted demo',TRUE) RETURNING group_id INTO g2;
 INSERT INTO chat_groups(group_name) VALUES('Closed demo') RETURNING group_id INTO g3;
 INSERT INTO group_members(group_id,user_id,role,joined_at) VALUES
 (g1,a,'OWNER','2026-09-01 08:00+07'),(g1,m,'ADMIN','2026-09-02 08:00+07'),(g1,k,'MEMBER','2026-09-03 08:00+07'),
 (g1,l,'MEMBER','2026-09-01 08:00+07'),(g2,m,'OWNER','2026-09-01 08:00+07'),(g2,k,'ADMIN','2026-09-02 08:00+07'),(g3,gone,'OWNER','2026-09-01 08:00+07');
 UPDATE chat_groups SET closed_at='2026-10-01 00:00+07' WHERE group_id=g3;
 INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',LEAST(a,m),GREATEST(a,m)) RETURNING conversation_id INTO c1;
 INSERT INTO conversations(type,group_id) VALUES('GROUP',g1) RETURNING conversation_id INTO c2;
 INSERT INTO conversations(type,group_id) VALUES('GROUP',g2) RETURNING conversation_id INTO c3;
 INSERT INTO conversations(type,group_id) VALUES('GROUP',g3) RETURNING conversation_id INTO c4;
 INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(c1,a,1),(c1,m,1),(c2,a,1),(c2,m,1),(c2,k,1),(c2,l,1),(c3,m,1),(c3,k,1),(c4,gone,1);
 INSERT INTO messages(conversation_id,sender_id,content,created_at) VALUES(c1,a,'Xin chao demo','2026-11-01 09:01+07') RETURNING message_id INTO msg;
 INSERT INTO messages(conversation_id,sender_id,content,created_at) VALUES(c1,m,'Da nhan','2026-11-01 09:02+07'),(c2,a,'Nhom Java demo','2026-11-01 09:03+07');
 INSERT INTO messages(conversation_id,sender_id,is_encrypted,ciphertext,key_version,created_at)
 VALUES(c3,m,TRUE,decode('010203','hex'),1,'2026-11-01 09:04+07');
 UPDATE conversation_participants SET last_read_message_id=msg,last_delivered_message_id=msg WHERE conversation_id=c1 AND user_id=m;
 INSERT INTO message_hidden(user_id,message_id) VALUES(m,msg);
 INSERT INTO spam_reports(reporter_id,reported_id,reason_code,status,created_at,processed_at) VALUES
 (m,a,'SPAM','PENDING','2026-11-01 09:05+07',NULL),
 (a,l,'HARASSMENT','PROCESSED','2026-10-01 10:00+07','2026-10-01 10:01+07'),
 (k,a,'SCAM','DISMISSED','2026-10-02 10:00+07','2026-10-02 10:01+07');
 INSERT INTO app_open_events(user_id,launch_id,opened_at) VALUES
 (a,'00000000-0000-0000-0000-000000000001','2026-11-01 08:59+07'),
 (a,'00000000-0000-0000-0000-000000000002','2026-11-02 08:59+07'),
 (a,'00000000-0000-0000-0000-000000000003','2026-11-02 09:59+07'),
 (m,'00000000-0000-0000-0000-000000000004','2026-11-01 08:59+07');
END $$;
SET CONSTRAINTS ALL IMMEDIATE;
COMMIT;
