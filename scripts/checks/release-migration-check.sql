\set ON_ERROR_STOP on
DO $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=4 AND name='password_reset_pending') THEN
  RAISE EXCEPTION 'Release requires reset migration004';
 END IF;
 IF to_regclass('public.password_reset_pending') IS NULL THEN RAISE EXCEPTION 'Pending reset table missing'; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_trigger WHERE tgrelid='public.users'::regclass AND tgname='users_reset_invalidated' AND tgenabled='O') THEN
  RAISE EXCEPTION 'Reset invalidation trigger missing';
 END IF;
 IF (SELECT string_agg(version::text,',' ORDER BY version) FROM public.v2_schema_migrations) IS DISTINCT FROM '1,2,3,4,5,6' THEN
  RAISE EXCEPTION 'Preflight ledger must contain canonical001-006';
 END IF;
 IF NOT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=5 AND name='group_history_intervals') OR to_regclass('public.group_history_intervals') IS NULL THEN RAISE EXCEPTION 'Release requires history migration005'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=6 AND name='group_epoch_lifecycle')
    OR to_regclass('public.uq_group_pending_epoch') IS NULL
    OR to_regprocedure('public.retire_group_epochs(integer[])') IS NULL THEN
   RAISE EXCEPTION 'Release requires group epoch lifecycle migration006';
 END IF;
 RAISE NOTICE 'PASS release migration001-006, group epoch lifecycle and reset invalidation structure';
END $$;
