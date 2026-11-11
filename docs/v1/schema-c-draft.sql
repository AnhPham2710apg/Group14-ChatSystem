-- De xuat cua Minh, cho #50; isolated draft #49, not a migration.
-- Disposable PostgreSQL 16 only. Existing schema/extension causes an error; no DROP.
\set ON_ERROR_STOP on
BEGIN;
CREATE SCHEMA v1_c_draft;
CREATE EXTENSION pg_trgm WITH SCHEMA v1_c_draft;
CREATE TABLE v1_c_draft.users_stub (user_id INTEGER PRIMARY KEY);
CREATE TABLE v1_c_draft.chat_groups_stub (group_id INTEGER PRIMARY KEY);

CREATE TABLE v1_c_draft.conversations (
    conversation_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type VARCHAR(6) NOT NULL CHECK (type IN ('DIRECT', 'GROUP')),
    user_low_id INTEGER REFERENCES v1_c_draft.users_stub(user_id) ON DELETE RESTRICT,
    user_high_id INTEGER REFERENCES v1_c_draft.users_stub(user_id) ON DELETE RESTRICT,
    group_id INTEGER UNIQUE REFERENCES v1_c_draft.chat_groups_stub(group_id) ON DELETE RESTRICT,
    UNIQUE (user_low_id, user_high_id),
    CHECK ((type = 'DIRECT' AND user_low_id IS NOT NULL AND user_high_id IS NOT NULL
            AND user_low_id < user_high_id AND group_id IS NULL)
        OR (type = 'GROUP' AND user_low_id IS NULL AND user_high_id IS NULL AND group_id IS NOT NULL))
);

CREATE TABLE v1_c_draft.conversation_participants (
    conversation_id BIGINT NOT NULL REFERENCES v1_c_draft.conversations(conversation_id) ON DELETE RESTRICT,
    user_id INTEGER NOT NULL REFERENCES v1_c_draft.users_stub(user_id) ON DELETE RESTRICT,
    last_read_message_id BIGINT,
    last_delivered_message_id BIGINT,
    cleared_before_message_id BIGINT,
    -- Inclusive numeric boundaries, not FKs: max ID + 1 may not exist yet.
    history_visible_from_message_id BIGINT NOT NULL DEFAULT 1 CHECK (history_visible_from_message_id > 0),
    history_visible_through_message_id BIGINT CHECK (history_visible_through_message_id >= 0),
    PRIMARY KEY (conversation_id, user_id),
    CHECK (COALESCE(last_read_message_id, 0) <= COALESCE(last_delivered_message_id, 0))
);

CREATE TABLE v1_c_draft.messages (
    message_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id BIGINT NOT NULL REFERENCES v1_c_draft.conversations(conversation_id) ON DELETE RESTRICT,
    sender_id INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    is_encrypted BOOLEAN NOT NULL DEFAULT FALSE,
    content TEXT,
    ciphertext BYTEA,
    key_version INTEGER,
    UNIQUE (conversation_id, message_id),
    FOREIGN KEY (conversation_id, sender_id)
        REFERENCES v1_c_draft.conversation_participants(conversation_id, user_id) ON DELETE RESTRICT,
    CHECK ((NOT is_encrypted AND content IS NOT NULL AND btrim(content) <> ''
            AND ciphertext IS NULL AND key_version IS NULL)
        OR (is_encrypted AND content IS NULL AND ciphertext IS NOT NULL
            AND octet_length(ciphertext) > 0 AND key_version IS NOT NULL AND key_version > 0))
);
CREATE INDEX idx_c_messages_history ON v1_c_draft.messages (conversation_id, message_id DESC);
CREATE INDEX idx_c_messages_substring ON v1_c_draft.messages
    USING gin (content v1_c_draft.gin_trgm_ops) WHERE NOT is_encrypted;

-- Composite FKs prevent a read/delivery/clear cursor from referring to another conversation.
ALTER TABLE v1_c_draft.conversation_participants
    ADD FOREIGN KEY (conversation_id, last_read_message_id)
        REFERENCES v1_c_draft.messages(conversation_id, message_id) ON DELETE RESTRICT,
    ADD FOREIGN KEY (conversation_id, last_delivered_message_id)
        REFERENCES v1_c_draft.messages(conversation_id, message_id) ON DELETE RESTRICT,
    ADD FOREIGN KEY (conversation_id, cleared_before_message_id)
        REFERENCES v1_c_draft.messages(conversation_id, message_id) ON DELETE RESTRICT;

CREATE TABLE v1_c_draft.message_hidden (
    user_id INTEGER NOT NULL REFERENCES v1_c_draft.users_stub(user_id) ON DELETE RESTRICT,
    message_id BIGINT NOT NULL REFERENCES v1_c_draft.messages(message_id) ON DELETE RESTRICT,
    PRIMARY KEY (user_id, message_id)
);
-- Membership authorization, monotone cursors and serialized ID allocation are service rules.
COMMIT;
SELECT 'PASS: schema C created in v1_c_draft; no shared tables changed.' AS result;
