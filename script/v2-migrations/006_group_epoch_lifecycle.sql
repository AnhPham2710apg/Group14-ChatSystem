\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
DO $$ BEGIN
 IF NOT EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=3 AND name='group_key_epochs') THEN
  RAISE EXCEPTION 'E01 migration missing';
 END IF;
 IF NOT EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=5 AND name='group_history_intervals') THEN
  RAISE EXCEPTION 'Migration005 group_history_intervals required';
 END IF;
 IF EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=6 AND name<>'group_epoch_lifecycle') THEN
  RAISE EXCEPTION 'Migration006 allocation conflict';
 END IF;
END $$;
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=6 AND name='group_epoch_lifecycle') AS applied \gset
\if :applied
 \echo Migration 006 already recorded; skipping.
\else
 -- Serialize the legacy cleanup with writes until the unique index is in place.
 LOCK TABLE public.group_key_epochs IN SHARE ROW EXCLUSIVE MODE;
 WITH legacy_duplicates AS (
  SELECT group_id, max(key_version) AS latest_version
  FROM public.group_key_epochs
  GROUP BY group_id
  HAVING count(*) FILTER (WHERE state='PENDING') > 1
 )
 UPDATE public.group_key_epochs AS epoch
 SET state='RETIRED'
 FROM legacy_duplicates AS legacy
 WHERE epoch.group_id=legacy.group_id AND epoch.state='PENDING'
  AND epoch.key_version < legacy.latest_version;
 CREATE UNIQUE INDEX uq_group_pending_epoch
  ON public.group_key_epochs(group_id) WHERE state='PENDING';

 -- The group row is also the lock used by epoch publication and G05 send.
 CREATE FUNCTION public.retire_group_epochs(affected_groups INTEGER[]) RETURNS void
 LANGUAGE plpgsql AS $$
 BEGIN
  PERFORM 1 FROM public.chat_groups WHERE group_id=ANY(affected_groups)
   ORDER BY group_id FOR UPDATE;
  UPDATE public.group_key_epochs SET state='RETIRED'
   WHERE group_id=ANY(affected_groups) AND state IN ('PENDING', 'ACTIVE');
 END $$;

 CREATE FUNCTION public.retire_epochs_on_membership_change() RETURNS trigger
 LANGUAGE plpgsql AS $$
 BEGIN
  IF TG_OP='INSERT' THEN
   PERFORM public.retire_group_epochs(ARRAY[NEW.group_id]);
  ELSIF TG_OP='DELETE' THEN
   PERFORM public.retire_group_epochs(ARRAY[OLD.group_id]);
  ELSIF (OLD.group_id, OLD.user_id) IS DISTINCT FROM (NEW.group_id, NEW.user_id) THEN
   PERFORM public.retire_group_epochs(ARRAY[OLD.group_id, NEW.group_id]);
  END IF;
  RETURN NULL;
 END $$;
 CREATE TRIGGER retire_epochs_on_membership_change
  AFTER INSERT OR DELETE OR UPDATE OF group_id,user_id ON public.group_members
  FOR EACH ROW EXECUTE FUNCTION public.retire_epochs_on_membership_change();

 CREATE FUNCTION public.retire_epochs_for_account_device() RETURNS trigger
 LANGUAGE plpgsql AS $$
 BEGIN
  PERFORM public.retire_group_epochs(ARRAY(
   SELECT group_id FROM public.group_members WHERE user_id=NEW.user_id
  ));
  RETURN NULL;
 END $$;
 CREATE TRIGGER retire_epochs_on_account_eligibility
  AFTER UPDATE OF status,deleted_at ON public.users FOR EACH ROW
  WHEN ((OLD.status='ACTIVE' AND OLD.deleted_at IS NULL) IS DISTINCT FROM
        (NEW.status='ACTIVE' AND NEW.deleted_at IS NULL))
  EXECUTE FUNCTION public.retire_epochs_for_account_device();
 CREATE TRIGGER retire_epochs_on_device_registration
  AFTER INSERT ON public.key_devices FOR EACH ROW EXECUTE FUNCTION public.retire_epochs_for_account_device();
 CREATE TRIGGER retire_epochs_on_device_revocation
  AFTER UPDATE OF revoked_at ON public.key_devices FOR EACH ROW
  WHEN (OLD.revoked_at IS DISTINCT FROM NEW.revoked_at) EXECUTE FUNCTION public.retire_epochs_for_account_device();

 CREATE FUNCTION public.retire_epochs_on_group_mode_change() RETURNS trigger
 LANGUAGE plpgsql AS $$
 BEGIN
  PERFORM public.retire_group_epochs(ARRAY[NEW.group_id]);
  RETURN NULL;
 END $$;
 CREATE TRIGGER retire_epochs_on_group_mode_change
  AFTER UPDATE OF is_encrypted,closed_at ON public.chat_groups FOR EACH ROW
  WHEN ((OLD.is_encrypted, OLD.closed_at) IS DISTINCT FROM (NEW.is_encrypted, NEW.closed_at))
  EXECUTE FUNCTION public.retire_epochs_on_group_mode_change();

 INSERT INTO public.v2_schema_migrations(version,name) VALUES(6,'group_epoch_lifecycle');
\endif
COMMIT;
