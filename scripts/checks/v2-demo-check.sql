-- Only run against disposable seeded DBs; all changes roll back.
\set ON_ERROR_STOP on
BEGIN;
DO $$ DECLARE uid integer; old_version bigint; current_version bigint;
BEGIN
 IF NOT EXISTS (SELECT 1 FROM public.users WHERE username='admin' AND role='ADMIN' AND status='ACTIVE' AND deleted_at IS NULL)
 OR NOT EXISTS (SELECT 1 FROM public.users WHERE username='locked.demo' AND status='LOCKED')
 OR NOT EXISTS (SELECT 1 FROM public.users WHERE username='deleted.demo' AND deleted_at IS NOT NULL)
 OR (SELECT count(DISTINCT role) FROM public.group_members gm JOIN public.chat_groups g USING(group_id) WHERE g.group_name='Java demo') <> 3 THEN
   RAISE EXCEPTION 'Missing expected demo roles';
 END IF;
 SELECT user_id, auth_version INTO STRICT uid, old_version FROM public.users WHERE username='other.demo';
 UPDATE public.users SET full_name='Updated demo' WHERE user_id=uid RETURNING auth_version INTO current_version;
 IF current_version <> old_version THEN RAISE EXCEPTION 'Profile update must not change auth_version'; END IF;
 UPDATE public.users SET role='ADMIN' WHERE user_id=uid RETURNING auth_version INTO current_version;
 IF current_version <> old_version + 1 THEN RAISE EXCEPTION 'Role change must increment auth_version'; END IF;
 UPDATE public.users SET role=role WHERE user_id=uid RETURNING auth_version INTO current_version;
 IF current_version <> old_version + 1 THEN RAISE EXCEPTION 'No-op update must not increment auth_version'; END IF;
 UPDATE public.users SET status='LOCKED' WHERE user_id=uid RETURNING auth_version INTO current_version;
 IF current_version <> old_version + 2 THEN RAISE EXCEPTION 'Status change must increment auth_version'; END IF;
END $$;
SET CONSTRAINTS ALL IMMEDIATE;
ROLLBACK;
