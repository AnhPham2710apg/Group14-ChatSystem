\set ON_ERROR_STOP on
DO $$
BEGIN
    IF (SELECT count(*) FROM public.v2_schema_migrations WHERE (version,name) IN
            ((1,'auth_version'),(2,'message_client_id'),(3,'group_key_epochs'))) <> 3 THEN
        RAISE EXCEPTION 'Missing an expected V2 migration';
    END IF;
    IF NOT EXISTS (
        SELECT FROM public.messages m JOIN public.conversations c USING(conversation_id)
        JOIN public.chat_groups g USING(group_id)
        WHERE g.group_name='Encrypted demo' AND m.is_encrypted
          AND m.content IS NULL AND m.ciphertext IS NOT NULL
          AND NOT EXISTS (SELECT FROM public.group_key_epochs e
                          WHERE e.group_id=g.group_id AND e.key_version=m.key_version)
    ) THEN
        RAISE EXCEPTION 'Legacy demo ciphertext must remain an unreadable placeholder without provisioned keys';
    END IF;
END $$;
