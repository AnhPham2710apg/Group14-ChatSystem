-- De xuat cua Minh, cho #50. Run after schema-c-draft.sql on disposable PostgreSQL 16.
-- Explicit IDs are deterministic fixtures only; production uses server-generated identity IDs.
\set ON_ERROR_STOP on
BEGIN;
SET LOCAL search_path = v1_c_draft, pg_catalog;
INSERT INTO users_stub VALUES (10), (20), (30), (99);
INSERT INTO chat_groups_stub VALUES (7);
INSERT INTO conversations (conversation_id, type, user_low_id, user_high_id, group_id)
OVERRIDING SYSTEM VALUE VALUES (1, 'DIRECT', 10, 20, NULL), (2, 'GROUP', NULL, NULL, 7);

SELECT setval(pg_get_serial_sequence('v1_c_draft.conversations','conversation_id'),1000,FALSE);

DO $$ BEGIN
    BEGIN
        INSERT INTO conversations(type, user_low_id, user_high_id) VALUES ('DIRECT', 10, 20);
        RAISE EXCEPTION 'FAIL: duplicate direct accepted';
    EXCEPTION WHEN unique_violation THEN NULL; END;
    BEGIN
        INSERT INTO conversations(type, user_low_id, user_high_id) VALUES ('DIRECT', 20, 10);
        RAISE EXCEPTION 'FAIL: reversed direct accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO conversations(type, user_low_id, user_high_id) VALUES ('DIRECT', LEAST(20,10), GREATEST(20,10));
        RAISE EXCEPTION 'FAIL: normalized reversed duplicate accepted';
    EXCEPTION WHEN unique_violation THEN NULL; END;
    BEGIN
        INSERT INTO conversations(type, user_low_id, user_high_id) VALUES ('DIRECT', 10, 10);
        RAISE EXCEPTION 'FAIL: self chat accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO conversations(type, user_low_id, user_high_id, group_id) VALUES ('DIRECT', 10, 30, 7);
        RAISE EXCEPTION 'FAIL: two targets accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO conversations(type) VALUES ('GROUP');
        RAISE EXCEPTION 'FAIL: missing group target accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO conversations(type, group_id) VALUES ('GROUP', 7);
        RAISE EXCEPTION 'FAIL: duplicate group conversation accepted';
    EXCEPTION WHEN unique_violation THEN NULL; END;
    RAISE NOTICE 'PASS: direct duplicate/reverse/self and target constraints';
END $$;
INSERT INTO conversation_participants(conversation_id, user_id) VALUES (1,10),(1,20),(2,10),(2,20),(2,30);
INSERT INTO messages(message_id, conversation_id, sender_id, content, created_at)
OVERRIDING SYSTEM VALUE VALUES
 (101,1,20,'Alpha hello','2026-11-09 08:00:00+07'),
 (102,1,20,'beta','2026-11-09 08:00:00+07'),
 (103,1,20,'hello hidden','2026-11-09 08:00:00+07'),
 (104,1,20,'other','2026-11-09 08:00:00+07'),
 (105,1,10,'my Hello 100%_done','2026-11-09 08:00:00+07'),
 (106,1,20,'HELLO end','2026-11-09 08:00:00+07'),
 (201,2,10,'before joining','2026-11-09 09:00:00+07'),
 (202,2,20,'also before joining','2026-11-09 09:01:00+07'),
 (203,2,30,'cleared','2026-11-09 09:02:00+07'),
 (204,2,20,'hidden','2026-11-09 09:03:00+07'),
 (205,2,10,'visible group','2026-11-09 09:04:00+07'),
 (206,2,10,'after leaving','2026-11-09 09:05:00+07');
INSERT INTO messages(message_id,conversation_id,sender_id,is_encrypted,ciphertext,key_version)
OVERRIDING SYSTEM VALUE VALUES (207,2,10,TRUE,decode('aabb','hex'),1);

SELECT setval(pg_get_serial_sequence('v1_c_draft.messages','message_id'),1000,FALSE);

DO $$ BEGIN
    BEGIN
        INSERT INTO messages(conversation_id,sender_id,is_encrypted,content,ciphertext,key_version)
        VALUES (2,10,TRUE,'leaked plaintext',decode('aa','hex'),1);
        RAISE EXCEPTION 'FAIL: mixed encrypted/plain form accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO messages(conversation_id,sender_id,is_encrypted,ciphertext) VALUES (2,10,TRUE,decode('aa','hex'));
        RAISE EXCEPTION 'FAIL: missing key version accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO messages(conversation_id,sender_id,is_encrypted,ciphertext,key_version)
        VALUES (2,10,TRUE,decode('','hex'),1);
        RAISE EXCEPTION 'FAIL: empty ciphertext accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO messages(conversation_id,sender_id,content,key_version) VALUES (1,10,'plain',1);
        RAISE EXCEPTION 'FAIL: plaintext with key version accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO messages(conversation_id,sender_id,content) VALUES (1,10,'   ');
        RAISE EXCEPTION 'FAIL: blank plaintext accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO messages(conversation_id,sender_id,content) VALUES (1,99,'outsider');
        RAISE EXCEPTION 'FAIL: sender without participant row accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    BEGIN
        UPDATE conversation_participants SET cleared_before_message_id=205 WHERE conversation_id=1 AND user_id=10;
        RAISE EXCEPTION 'FAIL: cross-conversation cursor accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    BEGIN
        UPDATE conversation_participants SET last_read_message_id=102 WHERE conversation_id=1 AND user_id=10;
        RAISE EXCEPTION 'FAIL: read beyond delivery accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    RAISE NOTICE 'PASS: encryption forms, sender membership and cursor integrity';
END $$;
UPDATE conversation_participants SET last_read_message_id=102,last_delivered_message_id=103,cleared_before_message_id=101
WHERE conversation_id=1 AND user_id=10;
UPDATE conversation_participants SET history_visible_from_message_id=203,history_visible_through_message_id=205,
    cleared_before_message_id=203 WHERE conversation_id=2 AND user_id=30;
INSERT INTO message_hidden VALUES (10,103),(30,204);

-- Test-local query, not a production view or an authorization boundary.
CREATE TEMP VIEW visible_history AS
SELECT p.user_id, p.last_read_message_id, p.last_delivered_message_id, m.*
FROM conversation_participants p JOIN messages m USING (conversation_id)
WHERE m.message_id > COALESCE(p.cleared_before_message_id,0)
  AND m.message_id >= p.history_visible_from_message_id
  AND (p.history_visible_through_message_id IS NULL OR m.message_id <= p.history_visible_through_message_id)
  AND NOT EXISTS (SELECT 1 FROM message_hidden h WHERE h.user_id=p.user_id AND h.message_id=m.message_id);

DO $$
DECLARE ids BIGINT[]; n INTEGER;
BEGIN
    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM visible_history WHERE conversation_id=1 AND user_id=10;
    IF ids IS DISTINCT FROM ARRAY[102,104,105,106]::bigint[] THEN RAISE EXCEPTION 'FAIL: direct visible history %',ids; END IF;
    -- Remove clear temporarily so it cannot mask a missing join-boundary predicate.
    UPDATE conversation_participants SET cleared_before_message_id=NULL WHERE conversation_id=2 AND user_id=30;
    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM visible_history WHERE conversation_id=2 AND user_id=30;
    IF ids IS DISTINCT FROM ARRAY[203,205]::bigint[] THEN RAISE EXCEPTION 'FAIL: independent join/leave boundaries %',ids; END IF;
    UPDATE conversation_participants SET cleared_before_message_id=203 WHERE conversation_id=2 AND user_id=30;
    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM visible_history WHERE conversation_id=2 AND user_id=30;
    IF ids IS DISTINCT FROM ARRAY[205]::bigint[] THEN RAISE EXCEPTION 'FAIL: group visibility %',ids; END IF;
    SELECT count(*) INTO n FROM visible_history WHERE user_id=99;
    IF n <> 0 THEN RAISE EXCEPTION 'FAIL: outsider can read'; END IF;
    SELECT count(*) INTO n FROM visible_history WHERE conversation_id=1 AND user_id=20;
    IF n <> 6 THEN RAISE EXCEPTION 'FAIL: personal clear/hide affected other user'; END IF;
    SELECT count(*) INTO n FROM messages;
    IF n <> 13 THEN RAISE EXCEPTION 'FAIL: personal deletion destroyed messages'; END IF;
    RAISE NOTICE 'PASS: clear + hide + group join/leave boundaries; other users unchanged';

    SELECT array_agg(message_id ORDER BY message_id DESC) INTO ids FROM
      (SELECT message_id FROM visible_history WHERE conversation_id=1 AND user_id=10 ORDER BY message_id DESC LIMIT 2) q;
    IF ids IS DISTINCT FROM ARRAY[106,105]::bigint[] THEN RAISE EXCEPTION 'FAIL: first keyset page %',ids; END IF;
    SELECT array_agg(message_id ORDER BY message_id DESC) INTO ids FROM
      (SELECT message_id FROM visible_history WHERE conversation_id=1 AND user_id=10 AND message_id<105 ORDER BY message_id DESC LIMIT 2) q;
    IF ids IS DISTINCT FROM ARRAY[104,102]::bigint[] THEN RAISE EXCEPTION 'FAIL: next keyset page %',ids; END IF;
    RAISE NOTICE 'PASS: keyset pages with equal timestamps and hidden gaps';

    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM visible_history
    WHERE user_id=10 AND conversation_id=1 AND NOT is_encrypted AND content ILIKE '%ell%';
    IF ids IS DISTINCT FROM ARRAY[105,106]::bigint[] THEN RAISE EXCEPTION 'FAIL: case-insensitive substring %',ids; END IF;
    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM visible_history
    WHERE user_id=10 AND conversation_id=1 AND NOT is_encrypted AND content ILIKE '%\%\_%' ESCAPE '\';
    IF ids IS DISTINCT FROM ARRAY[105]::bigint[] THEN RAISE EXCEPTION 'FAIL: literal percent/underscore substring %',ids; END IF;
    SELECT count(*) INTO n FROM visible_history WHERE user_id=10 AND NOT is_encrypted AND content ILIKE '%aabb%';
    IF n <> 0 THEN RAISE EXCEPTION 'FAIL: ciphertext searched as text'; END IF;
    RAISE NOTICE 'PASS: case-insensitive substring respects visibility; ciphertext excluded';

    -- Anchor must itself be visible before returning surrounding messages.
    WITH anchor AS (SELECT message_id FROM visible_history WHERE conversation_id=1 AND user_id=10 AND message_id=104),
    before_hit AS (SELECT h.message_id FROM visible_history h, anchor a WHERE h.conversation_id=1 AND h.user_id=10
                  AND h.message_id<a.message_id ORDER BY h.message_id DESC LIMIT 1),
    after_hit AS (SELECT h.message_id FROM visible_history h, anchor a WHERE h.conversation_id=1 AND h.user_id=10
                 AND h.message_id>a.message_id ORDER BY h.message_id LIMIT 1)
    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM
      (SELECT * FROM before_hit UNION ALL SELECT * FROM anchor UNION ALL SELECT * FROM after_hit) q;
    IF ids IS DISTINCT FROM ARRAY[102,104,105]::bigint[] THEN RAISE EXCEPTION 'FAIL: search anchor context %',ids; END IF;
    RAISE NOTICE 'PASS: locate message_id with one visible message before and after';

    SELECT count(*) INTO n FROM visible_history WHERE conversation_id=1 AND user_id=10 AND sender_id<>10
      AND message_id>COALESCE(last_read_message_id,0);
    IF n <> 2 THEN RAISE EXCEPTION 'FAIL: expected 2 unread, got %',n; END IF;
    SELECT array_agg(message_id ORDER BY message_id) INTO ids FROM visible_history WHERE conversation_id=1 AND user_id=10
      AND sender_id<>10 AND message_id>COALESCE(last_delivered_message_id,0);
    IF ids IS DISTINCT FROM ARRAY[104,106]::bigint[] THEN RAISE EXCEPTION 'FAIL: offline undelivered %',ids; END IF;
    RAISE NOTICE 'PASS: unread count and offline undelivered IDs exclude own/hidden/cleared messages';
END $$;
ROLLBACK;
DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM v1_c_draft.messages) OR EXISTS (SELECT 1 FROM v1_c_draft.users_stub) THEN
        RAISE EXCEPTION 'FAIL: fixtures survived rollback';
    END IF;
    RAISE NOTICE 'PASS: test data rolled back (identity sequences may advance)';
END $$;
