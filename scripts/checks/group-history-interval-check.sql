\set ON_ERROR_STOP on
DO $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=5 AND name='group_history_intervals') THEN RAISE EXCEPTION 'Migration005 missing'; END IF;
 IF EXISTS(SELECT 1 FROM public.conversation_participants p JOIN public.conversations c USING(conversation_id)
  WHERE c.type='GROUP' AND NOT EXISTS(SELECT 1 FROM public.group_history_intervals i
    WHERE i.conversation_id=p.conversation_id AND i.user_id=p.user_id
      AND i.from_message_id=p.history_visible_from_message_id
      AND i.through_message_id IS NOT DISTINCT FROM p.history_visible_through_message_id)) THEN
  RAISE EXCEPTION 'Current membership interval was not captured';
 END IF;
 IF EXISTS(SELECT 1 FROM public.group_history_intervals i JOIN public.conversations c USING(conversation_id) WHERE c.type<>'GROUP') THEN RAISE EXCEPTION 'Non-group interval found'; END IF;
 RAISE NOTICE 'PASS group interval ledger/backfill and scope';
END $$;
