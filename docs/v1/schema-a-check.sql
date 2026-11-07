-- Run ONLY after schema-a-draft.sql in a new disposable PostgreSQL cluster.
-- All test data rolls back. Expected constraint errors are caught in subtransactions.
\set ON_ERROR_STOP on
BEGIN;
INSERT INTO v1_a_draft.users(user_id,username,password_hash,full_name,email) VALUES
 (10,'review_a','test-only-placeholder','Review A','a@example.test'),
 (20,'review_b','test-only-placeholder','Review B','b@example.test'),
 (30,'review_c','test-only-placeholder','Review C','c@example.test'),
 (40,'review_d','test-only-placeholder','Review D','d@example.test');
DO $$
BEGIN
  BEGIN
    INSERT INTO v1_a_draft.users(username,password_hash,full_name,email) VALUES ('REVIEW_A','test','Case duplicate','case@example.test');
    RAISE EXCEPTION 'FAIL: case variant username accepted';
  EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.users(username,password_hash,full_name,email) VALUES ('email_case','test','Case duplicate','A@EXAMPLE.TEST');
    RAISE EXCEPTION 'FAIL: case variant email accepted';
  EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.users(username,password_hash,full_name,email) VALUES (' padded','test','Whitespace','space@example.test');
    RAISE EXCEPTION 'FAIL: padded username accepted';
  EXCEPTION WHEN check_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.users(username,password_hash,full_name,email) VALUES ('review_a','test','Duplicate','dup@example.test');
    RAISE EXCEPTION 'FAIL: duplicate username accepted';
  EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.users(username,password_hash,full_name,email,status) VALUES ('invalid_status','test','Bad status','bad@example.test','UNKNOWN');
    RAISE EXCEPTION 'FAIL: invalid user status accepted';
  EXCEPTION WHEN check_violation THEN NULL; END;
END $$;
INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by,status) VALUES (10,20,20,'ACCEPTED');
-- Raw graph semantics: direct friends UNION two-hop friends, excluding self/duplicates.
INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by,status)
VALUES (20,30,20,'ACCEPTED'),(10,30,10,'ACCEPTED'),
       (20,40,20,'ACCEPTED'),(30,40,30,'ACCEPTED');
DO $$ DECLARE direct_count INTEGER; extended_count INTEGER;
BEGIN
  WITH edges AS (
    SELECT user_id1 a,user_id2 b FROM v1_a_draft.friendships WHERE status='ACCEPTED'
    UNION ALL SELECT user_id2,user_id1 FROM v1_a_draft.friendships WHERE status='ACCEPTED'
  ), direct AS (SELECT b FROM edges WHERE a=10), extended AS (
    SELECT b FROM direct UNION SELECT e.b FROM edges e JOIN direct d ON e.a=d.b WHERE e.b<>10
  ) SELECT (SELECT count(*) FROM direct),(SELECT count(*) FROM extended) INTO direct_count,extended_count;
  IF direct_count<>2 OR extended_count<>3 THEN RAISE EXCEPTION 'FAIL: friend graph missed a second-hop friend or double-counted/self-counted'; END IF;
  BEGIN
    DELETE FROM v1_a_draft.users WHERE user_id=10;
    RAISE EXCEPTION 'FAIL: hard delete with friendship accepted';
  EXCEPTION WHEN foreign_key_violation THEN NULL; END;
END $$;
DELETE FROM v1_a_draft.friendships WHERE user_id2=30;
DO $$
BEGIN
  BEGIN
    INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by) VALUES (20,10,20);
    RAISE EXCEPTION 'FAIL: reversed pair accepted';
  EXCEPTION WHEN check_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by) VALUES (10,10,10);
    RAISE EXCEPTION 'FAIL: self friendship accepted';
  EXCEPTION WHEN check_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by) VALUES (10,30,20);
    RAISE EXCEPTION 'FAIL: outsider requester accepted';
  EXCEPTION WHEN check_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by) VALUES (10,20,10);
    RAISE EXCEPTION 'FAIL: duplicate friendship accepted';
  EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN
    INSERT INTO v1_a_draft.friendships(user_id1,user_id2,requested_by) VALUES (10,99,10);
    RAISE EXCEPTION 'FAIL: missing user FK accepted';
  EXCEPTION WHEN foreign_key_violation THEN NULL; END;
END $$;
-- A and B independently block one another; remove friendship per proposed service contract.
DELETE FROM v1_a_draft.friendships WHERE user_id1=10 AND user_id2=20;
INSERT INTO v1_a_draft.user_blocks(blocker_id,blocked_id) VALUES (10,20),(20,10);
DELETE FROM v1_a_draft.user_blocks WHERE blocker_id=10 AND blocked_id=20;
DO $$ BEGIN
  IF (SELECT count(*) FROM v1_a_draft.user_blocks WHERE blocker_id=20 AND blocked_id=10) <> 1
    THEN RAISE EXCEPTION 'FAIL: removing one direction lost the other block'; END IF;
  BEGIN
    INSERT INTO v1_a_draft.user_blocks(blocker_id,blocked_id) VALUES (10,10);
    RAISE EXCEPTION 'FAIL: self block accepted';
  EXCEPTION WHEN check_violation THEN NULL; END;
END $$;
INSERT INTO v1_a_draft.logins(user_id,attempted_username,status) VALUES
 (10,'review_a','SUCCESS'),(NULL,'unknown_user','FAILED');
-- Soft deletion preserves login history, directed blocks and identity reservation.
UPDATE v1_a_draft.users SET deleted_at=CURRENT_TIMESTAMP,updated_at=CURRENT_TIMESTAMP WHERE user_id=10;
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM v1_a_draft.logins WHERE user_id=10 AND status='SUCCESS')
    OR NOT EXISTS (SELECT 1 FROM v1_a_draft.user_blocks WHERE blocked_id=10)
    THEN RAISE EXCEPTION 'FAIL: soft delete removed dependent data'; END IF;
  BEGIN
    INSERT INTO v1_a_draft.users(username,password_hash,full_name,email) VALUES ('Review_A','test','Reuse','reuse@example.test');
    RAISE EXCEPTION 'FAIL: deleted username reused';
  EXCEPTION WHEN unique_violation THEN NULL; END;
  BEGIN
    DELETE FROM v1_a_draft.users WHERE user_id=10;
    RAISE EXCEPTION 'FAIL: hard delete with block accepted';
  EXCEPTION WHEN foreign_key_violation THEN NULL; END;
END $$;
-- A separate, explicit purge may remove relationships; it is not the user delete flow.
DELETE FROM v1_a_draft.user_blocks WHERE blocker_id=10 OR blocked_id=10;
DELETE FROM v1_a_draft.users WHERE user_id=10;
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM v1_a_draft.logins WHERE attempted_username='review_a' AND user_id IS NULL AND status='SUCCESS')
    THEN RAISE EXCEPTION 'FAIL: historical login lost after user deletion'; END IF;
  IF EXISTS (SELECT 1 FROM v1_a_draft.user_blocks WHERE blocker_id=10 OR blocked_id=10)
    THEN RAISE EXCEPTION 'FAIL: explicit relationship cleanup failed'; END IF;
  IF NOT EXISTS (SELECT 1 FROM v1_a_draft.logins WHERE attempted_username='unknown_user' AND user_id IS NULL AND status='FAILED')
    THEN RAISE EXCEPTION 'FAIL: failed unknown login not preserved'; END IF;
END $$;
ROLLBACK;
SELECT 'PASS: schema A identities, soft delete, RESTRICT, graph counts, directed blocks and preserved logins; test data rolled back.' AS result;
