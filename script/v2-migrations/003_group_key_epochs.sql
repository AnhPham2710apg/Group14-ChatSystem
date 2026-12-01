-- E01 proposal; do not deploy before review of G01/F03/C02/F06.
\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
DO $$ BEGIN
 IF NOT EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=1 AND name='auth_version') THEN
   RAISE EXCEPTION 'F06 migration missing';
 END IF;
END $$;
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=3 AND name='group_key_epochs') AS applied \gset
\if :applied
 \echo Migration 003 already recorded; skipping.
\else
 CREATE TABLE public.key_devices (
   device_id uuid PRIMARY KEY,
   user_id integer NOT NULL REFERENCES public.users(user_id) ON DELETE RESTRICT,
   identity_public_key bytea NOT NULL, signing_public_key bytea NOT NULL,
   fingerprint bytea NOT NULL UNIQUE CHECK(octet_length(fingerprint)=32),
   created_at timestamptz NOT NULL DEFAULT clock_timestamp(), revoked_at timestamptz,
   UNIQUE(device_id,user_id),
   CHECK(octet_length(identity_public_key)=32 AND octet_length(signing_public_key)=32),
   CHECK(revoked_at IS NULL OR revoked_at>=created_at)
 );
 CREATE UNIQUE INDEX uq_one_active_key_device ON public.key_devices(user_id) WHERE revoked_at IS NULL;
 CREATE TABLE public.group_key_epochs (
   group_id integer NOT NULL REFERENCES public.chat_groups(group_id) ON DELETE RESTRICT,
   key_version integer NOT NULL CHECK(key_version>0),
   state text NOT NULL DEFAULT 'PENDING' CHECK(state IN ('PENDING','ACTIVE','RETIRED')),
   created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
   creator_device_id uuid NOT NULL REFERENCES public.key_devices(device_id) ON DELETE RESTRICT,
   PRIMARY KEY(group_id,key_version)
 );
 CREATE UNIQUE INDEX uq_group_active_epoch ON public.group_key_epochs(group_id) WHERE state='ACTIVE';
 CREATE TABLE public.group_epoch_members (
   group_id integer NOT NULL, key_version integer NOT NULL,
   user_id integer NOT NULL REFERENCES public.users(user_id) ON DELETE RESTRICT,
   device_id uuid NOT NULL,
   PRIMARY KEY(group_id,key_version,user_id), UNIQUE(group_id,key_version,user_id,device_id),
   FOREIGN KEY(group_id,key_version) REFERENCES public.group_key_epochs(group_id,key_version) ON DELETE RESTRICT,
   FOREIGN KEY(device_id,user_id) REFERENCES public.key_devices(device_id,user_id) ON DELETE RESTRICT
 );
 CREATE TABLE public.group_key_envelopes (
   group_id integer NOT NULL, key_version integer NOT NULL, user_id integer NOT NULL, device_id uuid NOT NULL,
   suite_version smallint NOT NULL DEFAULT 1 CHECK(suite_version=1),
   encapsulated_key bytea NOT NULL CHECK(octet_length(encapsulated_key)=32),
   wrapped_key bytea NOT NULL CHECK(octet_length(wrapped_key)=48),
   signature bytea NOT NULL CHECK(octet_length(signature)=64),
   PRIMARY KEY(group_id,key_version,user_id),
   FOREIGN KEY(group_id,key_version,user_id,device_id) REFERENCES public.group_epoch_members(group_id,key_version,user_id,device_id) ON DELETE RESTRICT
 );
 -- V1 placeholder encrypted seed has no real key metadata. Preserve it, do not fabricate keys.
 -- New ciphertext validation and atomic membership/epoch state changes belong to E02/E03/E04.
 INSERT INTO public.v2_schema_migrations(version,name) VALUES(3,'group_key_epochs');
\endif
COMMIT;
