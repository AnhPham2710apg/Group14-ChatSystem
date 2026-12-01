\set ON_ERROR_STOP on
BEGIN;
DO $$ DECLARE uid integer; other_uid integer; gid integer; device uuid:='10000000-0000-0000-0000-000000000001'; other_device uuid:='10000000-0000-0000-0000-000000000002'; BEGIN
 IF NOT EXISTS (SELECT 1 FROM public.v2_schema_migrations WHERE version=3 AND name='group_key_epochs') THEN
   RAISE EXCEPTION 'E01 migration must be recorded as version 003';
 END IF;
 SELECT user_id INTO STRICT uid FROM users WHERE username='anh.demo';
 SELECT user_id INTO STRICT other_uid FROM users WHERE username='minh.demo';
 SELECT group_id INTO STRICT gid FROM chat_groups WHERE group_name='Java demo';
 INSERT INTO key_devices(device_id,user_id,identity_public_key,signing_public_key,fingerprint) VALUES(device,uid,decode(repeat('01',32),'hex'),decode(repeat('02',32),'hex'),decode(repeat('03',32),'hex')),(other_device,other_uid,decode(repeat('04',32),'hex'),decode(repeat('05',32),'hex'),decode(repeat('06',32),'hex'));
 INSERT INTO group_key_epochs(group_id,key_version,state,creator_device_id) VALUES(gid,1,'ACTIVE',device);
 INSERT INTO group_epoch_members(group_id,key_version,user_id,device_id) VALUES(gid,1,uid,device);
 INSERT INTO group_key_envelopes(group_id,key_version,user_id,device_id,encapsulated_key,wrapped_key,signature) VALUES(gid,1,uid,device,decode(repeat('09',32),'hex'),decode(repeat('08',48),'hex'),decode(repeat('07',64),'hex'));
 BEGIN INSERT INTO group_key_epochs(group_id,key_version,state,creator_device_id) VALUES(gid,2,'ACTIVE',device); RAISE EXCEPTION 'two ACTIVE epochs'; EXCEPTION WHEN unique_violation THEN NULL; END;
 BEGIN INSERT INTO group_epoch_members(group_id,key_version,user_id,device_id) VALUES(gid,1,other_uid,device); RAISE EXCEPTION 'wrong device owner'; EXCEPTION WHEN foreign_key_violation THEN NULL; END;
 BEGIN INSERT INTO group_key_envelopes(group_id,key_version,user_id,device_id,encapsulated_key,wrapped_key,signature) VALUES(gid,1,other_uid,other_device,decode(repeat('09',32),'hex'),decode(repeat('08',48),'hex'),decode(repeat('07',64),'hex')); RAISE EXCEPTION 'recipient outside epoch'; EXCEPTION WHEN foreign_key_violation THEN NULL; END;
 RAISE NOTICE 'PASS key schema: migration 003, metadata, active epoch uniqueness, device ownership, recipient FK';
END $$;
ROLLBACK;
