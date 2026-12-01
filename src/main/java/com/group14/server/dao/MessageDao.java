package com.group14.server.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Tin nhan. Service so huu connection/transaction duoc truyen vao. */
public final class MessageDao {

    /** Tin da luu. content null khi tin ma hoa (C02 chi gui tin thuong). */
    public record Message(long messageId, long conversationId, int senderUserId, UUID clientMessageId,
                          String content, boolean encrypted, OffsetDateTime createdAt) {}

    /** Hoi thoai ma actor la participant con quyen gui (chua bi chot ranh gioi lich su). */
    public record Target(long conversationId, String type, Integer userLowId, Integer userHighId) {}

    private static final String COLUMNS =
            "message_id, conversation_id, sender_id, client_message_id, content, is_encrypted, created_at";

    public Optional<Target> findTarget(Connection c, long conversationId, int actor) throws SQLException {
        String sql = "SELECT c.conversation_id, c.type, c.user_low_id, c.user_high_id FROM public.conversations c "
                + "JOIN public.conversation_participants p ON p.conversation_id = c.conversation_id "
                + "WHERE c.conversation_id=? AND p.user_id=? AND p.history_visible_through_message_id IS NULL";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setInt(2, actor);
            try (var r = s.executeQuery()) {
                return r.next() ? Optional.of(new Target(r.getLong(1), r.getString(2),
                        r.getObject(3, Integer.class), r.getObject(4, Integer.class))) : Optional.empty();
            }
        }
    }

    /**
     * Rong neu (sender, clientMessageId) da co: UNIQUE partial cua migration 002 chan ban thu hai,
     * ke ca khi hai lan gui lai chay song song (ban sau cho ban truoc commit roi DO NOTHING).
     */
    public Optional<Message> insert(Connection c, long conversationId, int sender, UUID clientMessageId, String content)
            throws SQLException {
        String sql = "INSERT INTO public.messages(conversation_id, sender_id, client_message_id, content) VALUES (?,?,?,?) "
                + "ON CONFLICT (sender_id, client_message_id) WHERE client_message_id IS NOT NULL DO NOTHING "
                + "RETURNING " + COLUMNS;
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setInt(2, sender);
            s.setObject(3, clientMessageId);
            s.setString(4, content);
            try (var r = s.executeQuery()) {
                return r.next() ? Optional.of(read(r)) : Optional.empty();
            }
        }
    }

    public Optional<Message> findByClientId(Connection c, int sender, UUID clientMessageId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM public.messages WHERE sender_id=? AND client_message_id=?";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, sender);
            s.setObject(2, clientMessageId);
            try (var r = s.executeQuery()) {
                return r.next() ? Optional.of(read(r)) : Optional.empty();
            }
        }
    }

    /** Participant con thay tin nay (cung predicate visible_messages): nguoi nhan event MESSAGE.CREATED. */
    public List<Integer> viewers(Connection c, long conversationId, long messageId) throws SQLException {
        String sql = "SELECT p.user_id FROM public.conversation_participants p "
                + "WHERE p.conversation_id=? AND EXISTS (SELECT 1 FROM public.visible_messages(p.user_id, p.conversation_id) v "
                + "WHERE v.message_id=?) ORDER BY p.user_id";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setLong(2, messageId);
            List<Integer> result = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) result.add(r.getInt(1));
            }
            return result;
        }
    }

    private static Message read(ResultSet r) throws SQLException {
        return new Message(r.getLong(1), r.getLong(2), r.getInt(3), r.getObject(4, UUID.class), r.getString(5),
                r.getBoolean(6), r.getObject(7, OffsetDateTime.class));
    }
}
