-- Run only after khoa-schema-b-draft.sql, in a disposable DB. No permanent test rows.
BEGIN;
INSERT INTO v1_b_draft.users_stub (user_id) VALUES (101), (102), (103);
INSERT INTO v1_b_draft.chat_groups (group_id, group_name) VALUES (101, 'Nhom test');
INSERT INTO v1_b_draft.group_members (group_id, user_id, role)
VALUES (101, 101, 'OWNER'), (101, 102, 'ADMIN'), (101, 103, 'MEMBER');
SET CONSTRAINTS ALL IMMEDIATE;
SET CONSTRAINTS ALL DEFERRED;

DO $$
BEGIN
    BEGIN
        INSERT INTO v1_b_draft.group_members VALUES (101, 102, 'OWNER', CURRENT_TIMESTAMP);
        RAISE EXCEPTION 'duplicate group member was accepted';
    EXCEPTION WHEN unique_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.chat_groups (group_id, group_name) VALUES (102, 'Nhom 2');
        INSERT INTO v1_b_draft.group_members (group_id, user_id, role)
            VALUES (102, 101, 'OWNER'), (102, 102, 'OWNER');
        RAISE EXCEPTION 'second owner was accepted';
    EXCEPTION WHEN unique_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.group_members (group_id, user_id, role) VALUES (101, 999, 'MEMBER');
        RAISE EXCEPTION 'unknown user was accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.spam_reports (reporter_id, reported_id, reason_code) VALUES (101, 101, 'SPAM');
        RAISE EXCEPTION 'self-report was accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.spam_reports (reporter_id, reported_id, reason_code, status)
            VALUES (101, 102, 'SPAM', 'INVALID');
        RAISE EXCEPTION 'invalid status was accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.spam_reports (reporter_id, reported_id) VALUES (101, 102);
        RAISE EXCEPTION 'missing reason was accepted';
    EXCEPTION WHEN not_null_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.spam_reports (reporter_id, reported_id, reason_code) VALUES (101, 102, '   ');
        RAISE EXCEPTION 'blank reason was accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        INSERT INTO v1_b_draft.chat_groups (group_id, group_name) VALUES (103, 'Ownerless');
        SET CONSTRAINTS ALL IMMEDIATE;
        RAISE EXCEPTION 'group without owner was accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        DELETE FROM v1_b_draft.group_members WHERE group_id = 101 AND user_id = 101;
        SET CONSTRAINTS ALL IMMEDIATE;
        RAISE EXCEPTION 'deleting last owner was accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN
        UPDATE v1_b_draft.group_members SET role = 'MEMBER' WHERE group_id = 101 AND user_id = 101;
        SET CONSTRAINTS ALL IMMEDIATE;
        RAISE EXCEPTION 'demoting last owner was accepted';
    EXCEPTION WHEN check_violation THEN NULL; END;
END $$;

-- Transfer is a single transaction: demote existing OWNER before promoting another.
UPDATE v1_b_draft.group_members SET role = 'ADMIN' WHERE group_id = 101 AND user_id = 101;
UPDATE v1_b_draft.group_members SET role = 'OWNER' WHERE group_id = 101 AND user_id = 102;
SET CONSTRAINTS ALL IMMEDIATE;
SET CONSTRAINTS ALL DEFERRED;
INSERT INTO v1_b_draft.spam_reports (reporter_id, reported_id, reason_code, reason_detail)
VALUES (101, 102, 'SPAM', NULL);
-- Deleting an entire group is allowed even though the member rows cascade.
DELETE FROM v1_b_draft.chat_groups WHERE group_id = 101;
SET CONSTRAINTS ALL IMMEDIATE;
SET CONSTRAINTS ALL DEFERRED;

INSERT INTO v1_b_draft.app_open_events (user_id, launch_id, opened_at) VALUES
    (101, '00000000-0000-0000-0000-000000000001', '2026-11-01 08:00:00+07'),
    (101, '00000000-0000-0000-0000-000000000002', '2026-11-02 08:00:00+07'),
    (102, '00000000-0000-0000-0000-000000000003', '2026-11-03 08:00:00+07');
DO $$
DECLARE open_count INTEGER; user_count INTEGER;
BEGIN
    SELECT count(*), count(DISTINCT user_id) INTO open_count, user_count
    FROM v1_b_draft.app_open_events
    WHERE opened_at >= '2026-11-01 00:00:00+07'::timestamptz
      AND opened_at <  '2026-12-01 00:00:00+07'::timestamptz;
    IF open_count <> 3 OR user_count <> 2 THEN
        RAISE EXCEPTION 'expected 3 opens and 2 distinct users, got % and %', open_count, user_count;
    END IF;
    BEGIN
        INSERT INTO v1_b_draft.app_open_events (user_id, launch_id, opened_at)
        VALUES (101, '00000000-0000-0000-0000-000000000001', CURRENT_TIMESTAMP);
        RAISE EXCEPTION 'duplicate launch for user was accepted';
    EXCEPTION WHEN unique_violation THEN NULL; END;
END $$;
ROLLBACK;
