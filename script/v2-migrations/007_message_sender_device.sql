\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
DO $$ BEGIN
 IF NOT EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=6 AND name='group_epoch_lifecycle') THEN
  RAISE EXCEPTION 'Migration006 group_epoch_lifecycle required';
 END IF;
 IF EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=7 AND name<>'message_sender_device') THEN
  RAISE EXCEPTION 'Migration007 allocation conflict';
 END IF;
END $$;
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=7 AND name='message_sender_device') AS applied \gset
\if :applied
 \echo Migration 007 already recorded; skipping.
\else
 ALTER TABLE public.messages
  ADD COLUMN sender_device_id uuid REFERENCES public.key_devices(device_id),
  ADD CONSTRAINT messages_encrypted_sender_device CHECK (NOT is_encrypted OR sender_device_id IS NOT NULL) NOT VALID;
 ALTER TABLE public.group_key_epochs
  ADD COLUMN messages_sent bigint NOT NULL DEFAULT 0 CHECK (messages_sent BETWEEN 0 AND 4294967296);
 INSERT INTO public.v2_schema_migrations(version,name) VALUES(7,'message_sender_device');
\endif
COMMIT;
