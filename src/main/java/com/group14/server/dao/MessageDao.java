package com.group14.server.dao;

import com.group14.common.protocol.EncryptedContent;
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

    /** Tin da luu. content null khi tin ma hoa. */
    public record Message(long messageId, long conversationId, int senderUserId, UUID clientMessageId,
                          String content, boolean encrypted, OffsetDateTime createdAt,
                          EncryptedContent encryptedContent) {}

    /** Hoi thoai ma actor la participant con quyen gui (chua bi chot ranh gioi lich su). */
    public record Target(long conversationId, String type, Integer userLowId, Integer userHighId) {}

    private static final String COLUMNS =
            "message_id, conversation_id, sender_id, client_message_id, content, is_encrypted, created_at, "
                    + "ciphertext, key_version, sender_device_id";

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
    public Optional<Message> insert(Connection c, long conversationId, int sender, UUID clientMessageId, String content,
                                    EncryptedContent encrypted)
            throws SQLException {
        String sql = "INSERT INTO public.messages(conversation_id, sender_id, client_message_id, content, "
                + "is_encrypted, ciphertext, key_version, sender_device_id) VALUES (?,?,?,?,?,?,?,?) "
                + "ON CONFLICT (sender_id, client_message_id) WHERE client_message_id IS NOT NULL DO NOTHING "
                + "RETURNING " + COLUMNS;
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setInt(2, sender);
            s.setObject(3, clientMessageId);
            s.setString(4, content);
            s.setBoolean(5, encrypted != null);
            s.setBytes(6, encrypted == null ? null : encrypted.ciphertext());
            s.setObject(7, encrypted == null ? null : encrypted.keyVersion(), java.sql.Types.INTEGER);
            s.setObject(8, encrypted == null ? null : encrypted.senderDeviceId());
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
                + "JOIN public.conversations cv ON cv.conversation_id=p.conversation_id "
                + "WHERE p.conversation_id=? AND (cv.type='DIRECT' OR EXISTS(SELECT 1 FROM public.group_members gm WHERE gm.group_id=cv.group_id AND gm.user_id=p.user_id)) AND EXISTS (SELECT 1 FROM public.visible_messages(p.user_id, p.conversation_id) v "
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

    public boolean isParticipant(Connection c, long conversationId, int userId) throws SQLException {
        String sql = "SELECT 1 FROM public.conversation_participants WHERE conversation_id=? AND user_id=?";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setInt(2, userId);
            try (var r = s.executeQuery()) {
                return r.next();
            }
        }
    }

    /**
     * Mot trang tin actor con thay, tra theo messageId tang dan (thu tu hien thi).
     * after != null: tin moi hon after (dong bo offline); nguoc lai tin cu hon before.
     */
    public List<Message> page(Connection c, int actor, long conversationId, long before, Long after, int limit)
            throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM public.visible_messages(?, ?) WHERE "
                + (after != null ? "message_id > ? ORDER BY message_id ASC" : "message_id < ? ORDER BY message_id DESC")
                + " LIMIT ?";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, actor);
            s.setLong(2, conversationId);
            s.setLong(3, after != null ? after : before);
            s.setInt(4, limit);
            List<Message> result = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) result.add(read(r));
            }
            if (after == null) java.util.Collections.reverse(result);
            return result;
        }
    }

    /** Con tro sau ACK. old* la gia tri truoc, de biet co doi hay khong. */
    public record Cursors(Long lastRead, Long lastDelivered, Long oldRead, Long oldDelivered) {
        public boolean changed() {
            return !java.util.Objects.equals(lastRead, oldRead) || !java.util.Objects.equals(lastDelivered, oldDelivered);
        }
    }

    /**
     * ACK chi tang: GREATEST voi gia tri cu, mot cau lenh tren dong participant da khoa.
     * read=true day ca delivered (CHECK read <= delivered). Rong neu tin khong thuoc phan actor thay.
     */
    public Optional<Cursors> ack(Connection c, int actor, long conversationId, long messageId, boolean read)
            throws SQLException {
        String sql = """
                WITH old AS (SELECT last_read_message_id AS r, last_delivered_message_id AS d
                             FROM public.conversation_participants WHERE conversation_id=? AND user_id=? FOR UPDATE)
                UPDATE public.conversation_participants p
                SET last_delivered_message_id = GREATEST(COALESCE(old.d, 0), ?),
                    last_read_message_id = CASE WHEN ? THEN GREATEST(COALESCE(old.r, 0), ?) ELSE old.r END
                FROM old
                WHERE p.conversation_id=? AND p.user_id=?
                  AND EXISTS (SELECT 1 FROM public.visible_messages(?, ?) v WHERE v.message_id=?)
                RETURNING p.last_read_message_id, p.last_delivered_message_id, old.r, old.d""";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setInt(2, actor);
            s.setLong(3, messageId);
            s.setBoolean(4, read);
            s.setLong(5, messageId);
            s.setLong(6, conversationId);
            s.setInt(7, actor);
            s.setInt(8, actor);
            s.setLong(9, conversationId);
            s.setLong(10, messageId);
            try (var r = s.executeQuery()) {
                return r.next() ? Optional.of(new Cursors(r.getObject(1, Long.class), r.getObject(2, Long.class),
                        r.getObject(3, Long.class), r.getObject(4, Long.class))) : Optional.empty();
            }
        }
    }

    /**
     * So ID (trong ids) thuoc phan actor duoc thay cua hoi thoai: dang thay, hoac chinh actor da an
     * (an lai la retry hop le). ID cua hoi thoai khac khong duoc dem.
     */
    public int countHideable(Connection c, int actor, long conversationId, Long[] ids) throws SQLException {
        String sql = """
                SELECT count(*) FROM unnest(?::bigint[]) AS t(id)
                WHERE EXISTS (SELECT 1 FROM public.visible_messages(?, ?) v WHERE v.message_id = t.id)
                   OR EXISTS (SELECT 1 FROM public.message_hidden h JOIN public.messages m ON m.message_id = h.message_id
                              WHERE h.user_id = ? AND h.message_id = t.id AND m.conversation_id = ?)""";
        try (var s = c.prepareStatement(sql)) {
            s.setArray(1, c.createArrayOf("bigint", ids));
            s.setInt(2, actor);
            s.setLong(3, conversationId);
            s.setInt(4, actor);
            s.setLong(5, conversationId);
            try (var r = s.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    public void hide(Connection c, int actor, Long[] ids) throws SQLException {
        String sql = "INSERT INTO public.message_hidden(user_id, message_id) SELECT ?, unnest(?::bigint[]) ON CONFLICT DO NOTHING";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, actor);
            s.setArray(2, c.createArrayOf("bigint", ids));
            s.executeUpdate();
        }
    }

    /**
     * Xoa lich su phia actor: cleared_before chi tang (GREATEST tren dong dang khoa boi UPDATE).
     * Tin moc phai thuoc hoi thoai va nam trong ranh gioi lich su cua actor. Rong neu khong hop le.
     */
    public Optional<Long> clear(Connection c, int actor, long conversationId, long throughMessageId) throws SQLException {
        String sql = """
                UPDATE public.conversation_participants p
                SET cleared_before_message_id = GREATEST(COALESCE(p.cleared_before_message_id, 0), ?)
                WHERE p.conversation_id = ? AND p.user_id = ?
                  AND EXISTS (SELECT 1 FROM public.messages m WHERE m.message_id = ? AND m.conversation_id = p.conversation_id
                              AND ((EXISTS(SELECT 1 FROM public.conversations cv WHERE cv.conversation_id=p.conversation_id AND cv.type='DIRECT')
                                AND m.message_id>=p.history_visible_from_message_id AND (p.history_visible_through_message_id IS NULL OR m.message_id<=p.history_visible_through_message_id))
                               OR EXISTS(SELECT 1 FROM public.group_history_intervals i WHERE i.conversation_id=p.conversation_id AND i.user_id=p.user_id
                                 AND m.message_id>=i.from_message_id AND (i.through_message_id IS NULL OR m.message_id<=i.through_message_id))))
                RETURNING p.cleared_before_message_id""";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, throughMessageId);
            s.setLong(2, conversationId);
            s.setInt(3, actor);
            s.setLong(4, throughMessageId);
            try (var r = s.executeQuery()) {
                return r.next() ? Optional.of(r.getLong(1)) : Optional.empty();
            }
        }
    }

    public Optional<Long> clearCurrent(Connection c, int actor, long conversationId) throws SQLException {
        try (var s = c.prepareStatement("""
                SELECT 1 FROM public.conversation_participants
                WHERE conversation_id=? AND user_id=? FOR UPDATE""")) {
            s.setLong(1, conversationId);
            s.setInt(2, actor);
            try (var r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
            }
        }
        // Take the visibility snapshot after acquiring the participant lock.
        try (var s = c.prepareStatement("""
                UPDATE public.conversation_participants p
                SET cleared_before_message_id = GREATEST(p.cleared_before_message_id,
                    (SELECT max(message_id) FROM public.visible_messages(p.user_id, p.conversation_id)))
                WHERE p.conversation_id=? AND p.user_id=?
                RETURNING COALESCE(p.cleared_before_message_id, 0)""")) {
            s.setLong(1, conversationId);
            s.setInt(2, actor);
            try (var r = s.executeQuery()) {
                return r.next() ? Optional.of(r.getLong(1)) : Optional.empty();
            }
        }
    }

    /** Ket qua tim: snippet 120 ky tu quanh cho khop dau tien. */
    public record Hit(long conversationId, long messageId, int senderUserId, String snippet, OffsetDateTime createdAt) {}

    /**
     * Tim trong cac hoi thoai actor duoc thay (conversationId null = moi hoi thoai) qua search_messages:
     * cung predicate visible_messages, bo tin ma hoa, escape % _ \ trong DB. Moi nhat truoc, keyset theo messageId.
     */
    public List<Hit> search(Connection c, int actor, String query, Long conversationId, long before, int limit)
            throws SQLException {
        String sql = "SELECT conversation_id, message_id, sender_id, "
                + "substr(content, greatest(1, strpos(lower(content), lower(?)) - 40), 120), created_at "
                + "FROM public.search_messages(?, ?, ?) WHERE message_id < ? ORDER BY message_id DESC LIMIT ?";
        try (var s = c.prepareStatement(sql)) {
            s.setString(1, query);
            s.setInt(2, actor);
            s.setString(3, query);
            s.setObject(4, conversationId, java.sql.Types.BIGINT);
            s.setLong(5, before);
            s.setInt(6, limit);
            List<Hit> result = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) {
                    result.add(new Hit(r.getLong(1), r.getLong(2), r.getInt(3), r.getString(4),
                            r.getObject(5, OffsetDateTime.class)));
                }
            }
            return result;
        }
    }

    /** Participant con trong hoi thoai (chua bi chot ranh gioi): nhan MESSAGE.DELIVERY_CHANGED. */
    public List<Integer> currentParticipants(Connection c, long conversationId) throws SQLException {
        String sql = "SELECT p.user_id FROM public.conversation_participants p JOIN public.conversations cv USING(conversation_id) JOIN public.users u ON u.user_id=p.user_id WHERE p.conversation_id=? "
                + "AND u.status='ACTIVE' AND u.deleted_at IS NULL AND p.history_visible_through_message_id IS NULL AND (cv.type='DIRECT' OR EXISTS(SELECT 1 FROM public.group_members gm WHERE gm.group_id=cv.group_id AND gm.user_id=p.user_id)) ORDER BY p.user_id";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            List<Integer> result = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) result.add(r.getInt(1));
            }
            return result;
        }
    }

    private static Message read(ResultSet r) throws SQLException {
        boolean encrypted = r.getBoolean(6);
        EncryptedContent frame = encrypted
                ? new EncryptedContent(r.getBytes(8), r.getInt(9), r.getObject(10, UUID.class)) : null;
        return new Message(r.getLong(1), r.getLong(2), r.getInt(3), r.getObject(4, UUID.class), r.getString(5),
                encrypted, r.getObject(7, OffsetDateTime.class), frame);
    }
}
