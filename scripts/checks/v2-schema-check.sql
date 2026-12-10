\set ON_ERROR_STOP on
BEGIN;
DO $$ BEGIN
 IF NOT EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=1 AND name='auth_version') THEN
   RAISE EXCEPTION 'Migration 001 not recorded';
 END IF;
 IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema='public' AND table_name='users'
               AND column_name='auth_version' AND data_type='bigint' AND is_nullable='NO') THEN
   RAISE EXCEPTION 'Missing auth_version bigint NOT NULL';
 END IF;
 IF EXISTS (SELECT 1 FROM public.users WHERE auth_version IS NULL OR auth_version < 1) THEN
   RAISE EXCEPTION 'Invalid auth_version rows';
 END IF;
 IF NOT EXISTS (SELECT 1 FROM pg_trigger WHERE tgrelid='public.users'::regclass
               AND tgname='users_auth_version' AND tgenabled='O') THEN
   RAISE EXCEPTION 'Missing enabled auth-version trigger';
 END IF;
END $$;
ROLLBACK;
