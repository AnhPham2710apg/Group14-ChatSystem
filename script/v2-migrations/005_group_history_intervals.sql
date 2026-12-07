-- Preserve every authorized membership interval, excluding messages sent during absences.
\set ON_ERROR_STOP on
BEGIN;
SELECT pg_advisory_xact_lock(140092);
DO $$ BEGIN
 IF current_setting('server_version_num')::int/10000<>16 THEN RAISE EXCEPTION 'PostgreSQL16 required'; END IF;
 IF NOT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=4 AND name='password_reset_pending') THEN RAISE EXCEPTION 'Migration004 required'; END IF;
 IF EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=5 AND name<>'group_history_intervals') THEN RAISE EXCEPTION 'Migration005 allocation conflict'; END IF;
END $$;
SELECT EXISTS(SELECT 1 FROM public.v2_schema_migrations WHERE version=5 AND name='group_history_intervals') AS applied \gset
\if :applied
 \echo Migration005 already recorded; skipping.
\else
 LOCK TABLE public.conversation_participants IN SHARE ROW EXCLUSIVE MODE;
 CREATE TABLE public.group_history_intervals (
  conversation_id bigint NOT NULL,
  user_id integer NOT NULL,
  from_message_id bigint NOT NULL CHECK(from_message_id>0),
  through_message_id bigint CHECK(through_message_id>=0),
  PRIMARY KEY(conversation_id,user_id,from_message_id),
  FOREIGN KEY(conversation_id,user_id) REFERENCES public.conversation_participants(conversation_id,user_id) ON DELETE CASCADE
 );
 CREATE UNIQUE INDEX group_history_one_open ON public.group_history_intervals(conversation_id,user_id) WHERE through_message_id IS NULL;
 INSERT INTO public.group_history_intervals
 SELECT p.conversation_id,p.user_id,p.history_visible_from_message_id,p.history_visible_through_message_id
 FROM public.conversation_participants p JOIN public.conversations c USING(conversation_id) WHERE c.type='GROUP';
 CREATE FUNCTION public.track_group_history_interval() RETURNS trigger LANGUAGE plpgsql AS $$
 BEGIN
  IF NOT EXISTS(SELECT 1 FROM public.conversations WHERE conversation_id=NEW.conversation_id AND type='GROUP') THEN RETURN NEW; END IF;
  IF TG_OP='UPDATE' THEN
   IF NEW.history_visible_from_message_id IS NOT DISTINCT FROM OLD.history_visible_from_message_id
     AND NEW.history_visible_through_message_id IS NOT DISTINCT FROM OLD.history_visible_through_message_id THEN RETURN NEW; END IF;
   IF NEW.history_visible_from_message_id<>OLD.history_visible_from_message_id THEN
    UPDATE public.group_history_intervals SET through_message_id=COALESCE(OLD.history_visible_through_message_id,
     (SELECT COALESCE(max(message_id),0) FROM public.messages WHERE conversation_id=NEW.conversation_id))
    WHERE conversation_id=OLD.conversation_id AND user_id=OLD.user_id AND through_message_id IS NULL;
   END IF;
  END IF;
  INSERT INTO public.group_history_intervals(conversation_id,user_id,from_message_id,through_message_id)
  VALUES(NEW.conversation_id,NEW.user_id,NEW.history_visible_from_message_id,NEW.history_visible_through_message_id)
  ON CONFLICT(conversation_id,user_id,from_message_id) DO UPDATE SET through_message_id=EXCLUDED.through_message_id;
  RETURN NEW;
 END $$;
 CREATE TRIGGER group_history_interval_tracking AFTER INSERT OR UPDATE ON public.conversation_participants
 FOR EACH ROW EXECUTE FUNCTION public.track_group_history_interval();
 CREATE OR REPLACE FUNCTION public.visible_messages(p_user integer,p_conversation bigint DEFAULT NULL)
 RETURNS SETOF public.messages LANGUAGE SQL STABLE AS $$
 SELECT m.* FROM public.messages m JOIN public.conversation_participants p USING(conversation_id)
 JOIN public.conversations c USING(conversation_id) JOIN public.users u ON u.user_id=p.user_id
 WHERE p.user_id=p_user AND u.status='ACTIVE' AND u.deleted_at IS NULL
 AND (p_conversation IS NULL OR m.conversation_id=p_conversation)
 AND ((c.type='DIRECT' AND m.message_id>=p.history_visible_from_message_id
   AND (p.history_visible_through_message_id IS NULL OR m.message_id<=p.history_visible_through_message_id))
  OR (c.type='GROUP' AND EXISTS(SELECT 1 FROM public.group_history_intervals i
   WHERE i.conversation_id=p.conversation_id AND i.user_id=p.user_id AND m.message_id>=i.from_message_id
   AND (i.through_message_id IS NULL OR m.message_id<=i.through_message_id))))
 AND m.message_id>COALESCE(p.cleared_before_message_id,0)
 AND NOT EXISTS(SELECT 1 FROM public.message_hidden h WHERE h.user_id=p_user AND h.message_id=m.message_id);
 $$;
 INSERT INTO public.v2_schema_migrations(version,name) VALUES(5,'group_history_intervals');
\endif
COMMIT;
