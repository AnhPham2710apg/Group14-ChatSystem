-- PostgreSQL 16, V2 upgrade after V1 schema and seed. Re-runnable, transactional.
BEGIN;
ALTER TABLE public.users ADD COLUMN IF NOT EXISTS auth_version bigint NOT NULL DEFAULT 1;
CREATE OR REPLACE FUNCTION public.advance_account_auth_version() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.password_hash, NEW.status, NEW.deleted_at, NEW.role)
       IS DISTINCT FROM ROW(OLD.password_hash, OLD.status, OLD.deleted_at, OLD.role) THEN
        NEW.auth_version := OLD.auth_version + 1;
    ELSE
        NEW.auth_version := OLD.auth_version;
    END IF;
    RETURN NEW;
END;
$$;
DROP TRIGGER IF EXISTS trg_account_auth_version ON public.users;
CREATE TRIGGER trg_account_auth_version BEFORE UPDATE ON public.users
FOR EACH ROW EXECUTE FUNCTION public.advance_account_auth_version();
COMMIT;
