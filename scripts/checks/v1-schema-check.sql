\set ON_ERROR_STOP on
BEGIN;
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
CREATE TEMP TABLE checks(n INTEGER NOT NULL);
INSERT INTO checks VALUES(0);
CREATE FUNCTION pg_temp.ok(value BOOLEAN,label TEXT) RETURNS VOID LANGUAGE plpgsql AS $$
BEGIN
 IF value IS DISTINCT FROM TRUE THEN RAISE EXCEPTION 'FAIL: %',label; END IF;
 UPDATE checks SET n=n+1;
 RAISE NOTICE 'PASS: %',label;
END $$;
CREATE FUNCTION pg_temp.reject(statement TEXT,code TEXT,label TEXT) RETURNS VOID LANGUAGE plpgsql AS $$
DECLARE caught TEXT;
BEGIN
 BEGIN EXECUTE statement; EXCEPTION WHEN OTHERS THEN GET STACKED DIAGNOSTICS caught=RETURNED_SQLSTATE; END;
 PERFORM pg_temp.ok(caught=code,label||' expected '||code||', actual '||COALESCE(caught,'accepted'));
END $$;
DO $$
DECLARE a INTEGER; m INTEGER; k INTEGER; l INTEGER; gone INTEGER; other_id INTEGER;
 g INTEGER; c BIGINT; g2 INTEGER; c2 BIGINT; before_count BIGINT; t TIMESTAMPTZ; r INTEGER; owner_id INTEGER; search_id BIGINT;
BEGIN
 SELECT user_id INTO a FROM users WHERE username='anh.demo';
 SELECT user_id INTO m FROM users WHERE username='minh.demo';
 SELECT user_id INTO k FROM users WHERE username='khoa.demo';
 SELECT user_id INTO l FROM users WHERE username='locked.demo';
 SELECT user_id INTO gone FROM users WHERE username='deleted.demo';
 SELECT user_id INTO other_id FROM users WHERE username='other.demo';
 SELECT group_id INTO g FROM chat_groups WHERE group_name='Java demo';
 SELECT conversation_id INTO c FROM conversations WHERE group_id=g;
 PERFORM pg_temp.ok((SELECT count(*)=12 FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE'),'12 real shared tables');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema='public' AND table_name LIKE '%stub%'),'no stub tables');
 PERFORM pg_temp.reject(format('UPDATE users SET username=%L WHERE user_id=%s','ANH.DEMO',m),'23505','case insensitive username');
 PERFORM pg_temp.reject(format('UPDATE users SET email=%L WHERE user_id=%s','ANH@EXAMPLE.TEST',m),'23505','case insensitive email');
 PERFORM pg_temp.reject(format('UPDATE users SET username=%L WHERE user_id=%s','deleted.demo',m),'23505','deleted username reserved');
 PERFORM pg_temp.reject(format('UPDATE users SET dob=CURRENT_DATE+1 WHERE user_id=%s',a),'23514','future birthday rejected');
 UPDATE users SET dob=NULL WHERE user_id=a;
 PERFORM pg_temp.ok((SELECT dob IS NULL FROM users WHERE user_id=a),'birthday optional');
 t='2000-01-01'; UPDATE users SET updated_at=t WHERE user_id=a;
 PERFORM pg_temp.ok((SELECT updated_at>t FROM users WHERE user_id=a),'updated_at trigger');
 PERFORM pg_temp.reject(format('INSERT INTO friendships(user_id1,user_id2,requested_by) VALUES(%s,%s,%s)',a,a,a),'23514','self friendship rejected');
 PERFORM pg_temp.reject(format('INSERT INTO friendships(user_id1,user_id2,requested_by) VALUES(%s,%s,%s)',m,a,m),'23514','reversed pair rejected');
 PERFORM pg_temp.reject(format('UPDATE friendships SET requested_by=%s WHERE user_id1=%s AND user_id2=%s',other_id,a,m),'23514','requester belongs to pair');
 PERFORM pg_temp.reject(format('INSERT INTO user_blocks(blocker_id,blocked_id) VALUES(%s,%s)',a,a),'23514','self block rejected');
 PERFORM pg_temp.ok((SELECT direct_friends=3 FROM friend_statistics WHERE user_id=m),'LOCKED friend counts, no deleted');
 PERFORM pg_temp.ok((SELECT direct_friends=1 AND friends_with_two_hops=2 FROM friend_statistics WHERE user_id=a),'distinct two-hop union, excludes self/deleted/blocked');
 PERFORM block_user(a,m);
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM friendships WHERE user_id1=a AND user_id2=m),'block cancels friendship');
 PERFORM block_user(m,a);
 PERFORM pg_temp.ok((SELECT count(*)=2 FROM user_blocks WHERE blocker_id IN(a,m) AND blocked_id IN(a,m)),'directed blocks independent');
 PERFORM pg_temp.reject('UPDATE spam_reports SET reason_code=''INVALID''','23514','fixed reason codes');
 PERFORM pg_temp.reject('UPDATE spam_reports SET reason_code=''OTHER'',reason_detail=NULL','23514','OTHER requires details');
 PERFORM pg_temp.reject('UPDATE spam_reports SET status=''PROCESSED'',processed_at=NULL','23514','processed timestamp required');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM information_schema.columns WHERE table_name='spam_reports' AND column_name='processed_by'),'no processed_by');
 SELECT count(*) INTO before_count FROM spam_reports WHERE reported_id=a AND status='DISMISSED';
 PERFORM change_account_state(a,'LOCKED');
 PERFORM pg_temp.ok((SELECT count(*)=before_count FROM spam_reports WHERE reported_id=a AND status='DISMISSED'),'lock preserves dismissed reports');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM spam_reports WHERE reported_id=a AND status='PENDING'),'lock finalizes pending');
 PERFORM pg_temp.ok((SELECT user_id=m FROM group_members WHERE group_id=g AND role='OWNER'),'system lock selects eligible earliest ADMIN');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM eligible_senders WHERE user_id=a),'locked account cannot send');
 PERFORM pg_temp.reject(format('SELECT submit_spam(%s,%s,''SPAM'')',m,a),'23514','cannot report locked account');
 PERFORM change_account_state(a,'ACTIVE');
 SELECT last_unlocked_at INTO t FROM users WHERE user_id=a;
 PERFORM pg_temp.ok(t IS NOT NULL,'unlock records boundary');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM pending_spam_current_cycle WHERE reported_id=a),'unlock does not reopen reports');
 r=submit_spam(m,a,'SPAM');
 PERFORM pg_temp.ok(EXISTS(SELECT 1 FROM pending_spam_current_cycle WHERE report_id=r AND created_at>=t),'new report eligible after unlock');
 PERFORM change_account_state(a,'ACTIVE');
 PERFORM pg_temp.ok((SELECT last_unlocked_at=t FROM users WHERE user_id=a),'ACTIVE no-op does not reset spam cycle');
 -- Historical pending data cannot leak into the latest review cycle.
 INSERT INTO spam_reports(reporter_id,reported_id,reason_code,created_at) VALUES(k,a,'SPAM',t-interval '1 second') RETURNING report_id INTO r;
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM pending_spam_current_cycle WHERE report_id=r),'old pending report excluded by time boundary');
 PERFORM pg_temp.reject(format('SELECT submit_spam(%s,%s,''SPAM'')',other_id,k),'23514','report requires received direct message');
 PERFORM pg_temp.reject('INSERT INTO chat_groups(group_name) VALUES(''No owner''); SET CONSTRAINTS ALL IMMEDIATE','23514','open group needs owner');
 PERFORM pg_temp.reject(format('UPDATE group_members SET role=''OWNER'' WHERE group_id=%s AND user_id=%s',g,k),'23505','second owner rejected');
 PERFORM pg_temp.reject(format('UPDATE users SET status=''LOCKED'' WHERE user_id=%s; SET CONSTRAINTS ALL IMMEDIATE',m),'23514','raw lock cannot strand active group owner');
 INSERT INTO chat_groups(group_name) VALUES('Admin ordering') RETURNING group_id INTO g2;
 INSERT INTO group_members(group_id,user_id,role,joined_at) VALUES
 (g2,a,'OWNER','2026-01-01'),(g2,m,'ADMIN','2026-03-01'),(g2,k,'ADMIN','2026-02-01'),(g2,l,'ADMIN','2025-01-01');
 PERFORM pg_temp.ok(resolve_group_owner(g2,a)=k,'earliest eligible ADMIN wins over lower id');
 -- Explicit selection beats automatic role/join ordering.
 PERFORM pg_temp.ok(resolve_group_owner(g,m,k)=k,'manual successor takes priority');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM group_members WHERE group_id=g AND user_id=m),'voluntary leave removes membership');
 PERFORM pg_temp.ok(EXISTS(SELECT 1 FROM conversation_participants WHERE conversation_id=c AND user_id=m AND history_visible_through_message_id IS NOT NULL),'leave retains bounded history');
 PERFORM pg_temp.reject(format('SELECT resolve_group_owner(%s,%s,%s)',g,k,l),'23514','locked successor rejected');
 PERFORM pg_temp.reject(format('SELECT resolve_group_owner(%s,%s,%s)',g,k,other_id),'23514','nonmember successor rejected');
 -- Earliest MEMBER fallback; equal timestamps broken by user_id, LOCKED earlier member ignored.
 INSERT INTO chat_groups(group_name) VALUES('Test fallback') RETURNING group_id INTO g2;
 INSERT INTO group_members(group_id,user_id,role,joined_at) VALUES
 (g2,k,'OWNER','2026-01-01'),(g2,a,'MEMBER','2026-02-01'),(g2,m,'MEMBER','2026-02-01'),(g2,l,'ADMIN','2025-01-01');
 PERFORM pg_temp.ok(resolve_group_owner(g2,k)=LEAST(a,m),'MEMBER fallback and deterministic tie');
 -- Sole eligible owner leaves: group closes, conversation/history stays.
 INSERT INTO chat_groups(group_name) VALUES('Test closure') RETURNING group_id INTO g2;
 INSERT INTO group_members(group_id,user_id,role) VALUES(g2,a,'OWNER'),(g2,l,'ADMIN');
 INSERT INTO conversations(type,group_id) VALUES('GROUP',g2) RETURNING conversation_id INTO c2;
 INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(c2,a,1),(c2,l,1);
 INSERT INTO messages(conversation_id,sender_id,content,created_at) VALUES(c2,a,'Keep this history','2026-10-01 00:00+07');
 PERFORM pg_temp.ok(resolve_group_owner(g2,a) IS NULL,'no eligible successor closes group');
 PERFORM pg_temp.ok((SELECT closed_at IS NOT NULL FROM chat_groups WHERE group_id=g2),'closed_at set');
 PERFORM pg_temp.ok(EXISTS(SELECT 1 FROM messages WHERE conversation_id=c2),'closure preserves messages');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM eligible_senders WHERE conversation_id=c2),'closed group cannot send');
 PERFORM pg_temp.reject(format('DELETE FROM chat_groups WHERE group_id=%s',g2),'23503','hard delete cannot destroy history');
 -- Soft delete an OWNER with no successor: close, retaining identity and FK.
 INSERT INTO chat_groups(group_name) VALUES('Delete owner') RETURNING group_id INTO g2;
 INSERT INTO group_members(group_id,user_id,role) VALUES(g2,other_id,'OWNER');
 PERFORM change_account_state(other_id,'LOCKED',TRUE);
 PERFORM pg_temp.ok((SELECT closed_at IS NOT NULL FROM chat_groups WHERE group_id=g2),'owner deletion closes empty group');
 PERFORM pg_temp.ok((SELECT deleted_at IS NOT NULL FROM users WHERE user_id=other_id),'soft delete retains account');
 PERFORM pg_temp.ok((SELECT open_count=3 AND people_chatted=1 AND groups_chatted=1 FROM activity_statistics('2026-11-01 00:00+07','2026-12-01 00:00+07') WHERE user_id=a),'activity count independent metrics/history');
 INSERT INTO app_open_events(user_id,launch_id,opened_at)
 VALUES(a,'00000000-0000-0000-0000-000000000001','2026-11-01 08:59+07') ON CONFLICT(user_id,launch_id) DO NOTHING;
 PERFORM pg_temp.ok((SELECT open_count=3 FROM activity_statistics('2026-11-01 00:00+07','2026-12-01 00:00+07') WHERE user_id=a),'launch retry idempotent');
 PERFORM pg_temp.ok((SELECT count(*)=12 FROM monthly_statistics(2026)),'chart contains 12 months');
 PERFORM pg_temp.ok((SELECT active_users=2 FROM monthly_statistics(2026) WHERE month=11),'chart counts people not launches');
 INSERT INTO app_open_events(user_id,launch_id,opened_at) VALUES
 (a,'00000000-0000-0000-0000-000000000010','2026-03-31 23:59+07'),
 (m,'00000000-0000-0000-0000-000000000011','2026-04-01 00:00+07');
 PERFORM set_config('TimeZone','UTC',TRUE);
 PERFORM pg_temp.ok((SELECT active_users=1 FROM monthly_statistics(2026) WHERE month=3),'Vietnam month boundaries independent of session timezone');
 PERFORM set_config('TimeZone','Asia/Ho_Chi_Minh',TRUE);

 PERFORM pg_temp.ok((SELECT open_count=1 FROM activity_statistics('2026-11-01 00:00+07','2026-11-02 00:00+07') WHERE user_id=a),'half-open date range');
 SELECT conversation_id INTO c2 FROM conversations WHERE group_id IS NULL AND user_low_id=LEAST(a,m) AND user_high_id=GREATEST(a,m);
 PERFORM pg_temp.reject(format('INSERT INTO conversations(type,user_low_id,user_high_id) VALUES(''DIRECT'',%s,%s)',LEAST(a,m),GREATEST(a,m)),'23505','DIRECT unique pair');
 PERFORM pg_temp.reject(format('INSERT INTO messages(conversation_id,sender_id,content) VALUES(%s,%s,''bad'')',c2,other_id),'23503','sender must be participant');
 PERFORM pg_temp.reject(format('INSERT INTO messages(conversation_id,sender_id,is_encrypted,content,ciphertext,key_version) VALUES(%s,%s,TRUE,''plaintext'',decode(''01'',''hex''),1)',c2,a),'23514','ciphertext excludes plaintext');
 PERFORM pg_temp.reject(format('UPDATE conversation_participants SET last_read_message_id=999999 WHERE conversation_id=%s AND user_id=%s',c2,a),'23514','read cannot exceed delivered');
 PERFORM pg_temp.reject(format('UPDATE conversation_participants SET last_read_message_id=(SELECT max(message_id) FROM messages WHERE conversation_id=%s),last_delivered_message_id=(SELECT max(message_id) FROM messages WHERE conversation_id=%s) WHERE conversation_id=%s AND user_id=%s',c,c,c2,a),'23503','cursor belongs to same conversation');
 UPDATE conversation_participants SET last_read_message_id=(SELECT max(message_id) FROM messages WHERE conversation_id=c2),last_delivered_message_id=(SELECT max(message_id) FROM messages WHERE conversation_id=c2) WHERE conversation_id=c2 AND user_id=a;
 PERFORM pg_temp.ok((SELECT last_read_message_id=last_delivered_message_id FROM conversation_participants WHERE conversation_id=c2 AND user_id=a),'atomic read/delivered update accepted');
 INSERT INTO messages(conversation_id,sender_id,content) VALUES(c2,a,'100%_literal'||chr(92)||'done') RETURNING message_id INTO search_id;
 INSERT INTO messages(conversation_id,sender_id,content) VALUES(c2,m,'100XXliteralXXdone');
 PERFORM pg_temp.ok((SELECT count(*)=1 FROM search_messages(a,'100%_literal'||chr(92)||'done',c2)),'search escapes percent underscore backslash');
 INSERT INTO message_hidden(user_id,message_id) VALUES(a,search_id);
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM search_messages(a,'100%_literal',c2)),'hidden message excluded from search');
 PERFORM pg_temp.ok((SELECT count(*)=1 FROM search_messages(m,'100%_literal',c2)),'hiding is private to one user');
 UPDATE conversation_participants SET cleared_before_message_id=search_id WHERE conversation_id=c2 AND user_id=m;
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM visible_messages(m,c2) WHERE message_id<=search_id),'clear applies same visibility predicate');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM visible_messages(l,NULL)),'locked account cannot load history');
 SELECT group_id INTO g2 FROM chat_groups WHERE group_name='Closed demo';
 PERFORM pg_temp.reject(format('INSERT INTO group_members(group_id,user_id,role) VALUES(%s,%s,''MEMBER'')',g2,k),'23514','closed group rejects new member');
 PERFORM pg_temp.reject(format('UPDATE group_members SET role=''MEMBER'' WHERE group_id=%s',g2),'23514','closed group rejects membership update');
 PERFORM pg_temp.reject(format('DELETE FROM group_members WHERE group_id=%s',g2),'23514','closed group rejects membership delete');
 PERFORM pg_temp.reject(format('INSERT INTO conversation_participants(conversation_id,user_id) VALUES(%s,%s)',c2,k),'23502','history boundary must be explicit');
 PERFORM pg_temp.ok(EXISTS(SELECT 1 FROM pg_indexes WHERE schemaname='public' AND indexname='idx_c_participants_user'),'participant user index exists');
 -- Joining after old messages must not reveal those messages; a rejoin starts a new range.
 SELECT group_id INTO g2 FROM chat_groups WHERE group_name='Java demo';
 SELECT conversation_id INTO c FROM conversations WHERE group_id=g2;
 SELECT COALESCE(max(message_id),0)+1 INTO search_id FROM messages WHERE conversation_id=c;
 INSERT INTO group_members(group_id,user_id,role) VALUES(g2,m,'MEMBER');
 UPDATE conversation_participants SET history_visible_from_message_id=search_id,history_visible_through_message_id=NULL WHERE conversation_id=c AND user_id=m;
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM visible_messages(m,c)),'rejoin hides earlier history');
 INSERT INTO messages(conversation_id,sender_id,content) VALUES(c,k,'After rejoin') RETURNING message_id INTO search_id;
 PERFORM pg_temp.ok(EXISTS(SELECT 1 FROM visible_messages(m,c) WHERE message_id=search_id),'rejoined member sees new message');
 UPDATE conversation_participants SET history_visible_through_message_id=search_id WHERE conversation_id=c AND user_id=m;
 DELETE FROM group_members WHERE group_id=g2 AND user_id=m;
 INSERT INTO messages(conversation_id,sender_id,content) VALUES(c,k,'After departure') RETURNING message_id INTO search_id;
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM visible_messages(m,c) WHERE message_id=search_id),'departed member cannot see later message');
 PERFORM pg_temp.ok(NOT EXISTS(SELECT 1 FROM eligible_senders WHERE conversation_id=c AND user_id=m),'departed member not eligible to send');
 INSERT INTO messages(conversation_id,sender_id,content,created_at) VALUES(c2,a,'Still running on November 30','2026-11-30 10:00+07');
 PERFORM pg_temp.ok((SELECT open_count=0 AND people_chatted=1 FROM activity_statistics('2026-11-30 00:00+07','2026-12-01 00:00+07') WHERE user_id=a),'chat-only activity remains with zero opens');
 SET CONSTRAINTS ALL IMMEDIATE;
 PERFORM pg_temp.ok(TRUE,'deferred owner constraints hold for final state');
END $$;
SELECT 'PASS: '||n||' integrated schema assertions' AS result FROM checks;
ROLLBACK;
