-- C02 (#112): chong gui trung khi client gui lai. Contract muc 5: khoa chong trung gan actor + clientMessageId.
-- Theo format runner F06 (#152): psql, transaction, advisory lock, ledger v2_schema_migrations.
-- Tin V1 giu client_message_id NULL; index partial nen khong dung toi du lieu cu.
\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
CREATE TABLE IF NOT EXISTS public.v2_schema_migrations (
  version integer PRIMARY KEY CHECK (version > 0),
  name text NOT NULL,
  applied_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=2 AND name='message_client_id') AS applied \gset
\if :applied
  \echo Migration 002 already recorded; skipping.
\else
  ALTER TABLE public.messages ADD COLUMN client_message_id uuid;
  CREATE UNIQUE INDEX ux_c_messages_sender_client ON public.messages (sender_id, client_message_id)
    WHERE client_message_id IS NOT NULL;
  INSERT INTO public.v2_schema_migrations(version,name) VALUES(2,'message_client_id');
\endif
COMMIT;
