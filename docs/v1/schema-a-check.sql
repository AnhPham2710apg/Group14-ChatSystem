-- Run ONLY after schema-a-draft.sql in a new disposable PostgreSQL cluster.
-- All test data rolls back. Expected constraint errors are caught in subtransactions.
\set ON_ERROR_STOP on
BEGIN;
INSERT INTO v1_a_draft.users(user_id,username,password_hash,full_name,email) VALUES
 (10,'review_a','test-only-placeholder','Review A','a@example.test'),
 (20,'review_b','test-only-placeholder','Review B','b@example.test'),
 (30,'review_c','test-only-placeholder','Review C','c@example.test');
DO $$
BEGIN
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
DELETE FROM v1_a_draft.users WHERE user_id=10;
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM v1_a_draft.logins WHERE attempted_username='review_a' AND user_id IS NULL AND status='SUCCESS')
    THEN RAISE EXCEPTION 'FAIL: historical login lost after user deletion'; END IF;
  IF EXISTS (SELECT 1 FROM v1_a_draft.user_blocks WHERE blocker_id=10 OR blocked_id=10)
    THEN RAISE EXCEPTION 'FAIL: block FK cascade failed'; END IF;
  IF NOT EXISTS (SELECT 1 FROM v1_a_draft.logins WHERE attempted_username='unknown_user' AND user_id IS NULL AND status='FAILED')
    THEN RAISE EXCEPTION 'FAIL: failed unknown login not preserved'; END IF;
END $$;
ROLLBACK;
SELECT 'PASS: schema A constraints, directed blocks and preserved login history; test data rolled back.' AS result;
