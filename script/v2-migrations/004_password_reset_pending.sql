-- Additive migration; 002/003 belong to chat/crypto and are not replaced here.
\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
DO $$ BEGIN
 IF current_setting('server_version_num')::int / 10000 <> 16 THEN RAISE EXCEPTION 'PostgreSQL 16 required'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=1 AND name='auth_version') THEN
  RAISE EXCEPTION 'Migration 001 required';
 END IF;
 IF EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=4 AND name<>'password_reset_pending') THEN
  RAISE EXCEPTION 'Migration 004 already allocated to another change';
 END IF;
END $$;
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=4 AND name='password_reset_pending') AS applied \gset
\if :applied
 \echo Migration 004 already recorded; skipping.
\else
 CREATE TABLE public.password_reset_pending (
  user_id integer PRIMARY KEY REFERENCES public.users(user_id) ON DELETE CASCADE,
  request_id uuid NOT NULL UNIQUE,
  password_hash text NOT NULL,
  auth_version bigint NOT NULL,
  expires_at timestamptz NOT NULL,
  delivered boolean NOT NULL DEFAULT false
 );
 CREATE FUNCTION public.invalidate_password_reset() RETURNS trigger LANGUAGE plpgsql AS $$
 BEGIN
  IF NEW.auth_version IS DISTINCT FROM OLD.auth_version
     OR NEW.email IS DISTINCT FROM OLD.email OR NEW.username IS DISTINCT FROM OLD.username THEN
   DELETE FROM public.password_reset_pending WHERE user_id=NEW.user_id;
  END IF;
  RETURN NEW;
 END $$;
 CREATE TRIGGER users_reset_invalidated AFTER UPDATE ON public.users
  FOR EACH ROW EXECUTE FUNCTION public.invalidate_password_reset();
 INSERT INTO public.v2_schema_migrations(version,name) VALUES(4,'password_reset_pending');
\endif
COMMIT;
