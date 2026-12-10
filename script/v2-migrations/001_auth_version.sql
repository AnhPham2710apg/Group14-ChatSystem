-- F06 initial V2 migration candidate, based on F01 PR #139.
-- Apply to the integrated V1 schema only. No data reset.
\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
DO $$ BEGIN
  IF current_setting('server_version_num')::int / 10000 <> 16 THEN
    RAISE EXCEPTION 'PostgreSQL server 16 required';
  END IF;
  IF to_regclass('public.users') IS NULL OR to_regclass('public.group_members') IS NULL
     OR to_regclass('public.conversation_participants') IS NULL OR to_regclass('public.messages') IS NULL THEN
    RAISE EXCEPTION 'Integrated V1 schema required (not the original starter schema)';
  END IF;
END $$;
CREATE TABLE IF NOT EXISTS public.v2_schema_migrations (
  version integer PRIMARY KEY CHECK (version > 0),
  name text NOT NULL,
  applied_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=1 AND name='auth_version') AS applied \gset
\if :applied
  \echo Migration 001 already recorded; skipping.
\else
  ALTER TABLE public.users ADD COLUMN auth_version bigint NOT NULL DEFAULT 1 CHECK (auth_version > 0);
  CREATE FUNCTION public.bump_user_auth_version() RETURNS trigger LANGUAGE plpgsql AS $$
  BEGIN
    IF OLD.password_hash IS DISTINCT FROM NEW.password_hash
       OR OLD.status IS DISTINCT FROM NEW.status
       OR OLD.deleted_at IS DISTINCT FROM NEW.deleted_at
       OR OLD.role IS DISTINCT FROM NEW.role THEN
      NEW.auth_version := OLD.auth_version + 1;
    ELSE
      NEW.auth_version := OLD.auth_version;
    END IF;
    RETURN NEW;
  END $$;
  CREATE TRIGGER users_auth_version BEFORE UPDATE ON public.users
    FOR EACH ROW EXECUTE FUNCTION public.bump_user_auth_version();
  INSERT INTO public.v2_schema_migrations(version,name) VALUES(1,'auth_version');
\endif
COMMIT;
