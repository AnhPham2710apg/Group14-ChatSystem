package com.group14.server.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Hoi thoai va participant. Service so huu connection/transaction duoc truyen vao. */
public final class ConversationDao {

    /** Mot dong danh sach hoi thoai, chi chua du lieu actor duoc thay. */
    public record Summary(long conversationId, String type, Integer groupId, String title,
                          Integer peerUserId, String peerUsername, Long lastReadMessageId,
                          Long lastDeliveredMessageId, LastMessage lastMessage, int unreadCount, long sortKey) {}

    /** Tin cuoi actor con thay (sau an/xoa lich su). preview null khi tin ma hoa. */
    public record LastMessage(long messageId, int senderUserId, boolean encrypted, String preview,
                              OffsetDateTime createdAt) {}

    public record Account(int userId, boolean available, long authVersion) {}

    /**
     * Khoa hai tai khoan theo ID tang dan (thu tu khoa lien mien: users truoc conversations).
     * FOR SHARE: hai lan mo cung cap van chay song song, nhung cho block_user (FOR UPDATE) commit truoc.
     */
    public List<Account> lockPair(Connection c, int a, int b) throws SQLException {
        String sql = "SELECT user_id, status='ACTIVE' AND deleted_at IS NULL AS available, auth_version FROM public.users "
                + "WHERE user_id IN (?, ?) ORDER BY user_id FOR SHARE";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, a);
            s.setInt(2, b);
            List<Account> result = new ArrayList<>();
            try (var rows = s.executeQuery()) {
                while (rows.next()) {
                    result.add(new Account(rows.getInt(1), rows.getBoolean(2), rows.getLong(3)));
                }
            }
            return result;
        }
    }

    public boolean blockedEitherWay(Connection c, int a, int b) throws SQLException {
        String sql = "SELECT 1 FROM public.user_blocks WHERE (blocker_id=? AND blocked_id=?) OR (blocker_id=? AND blocked_id=?)";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, a);
            s.setInt(2, b);
            s.setInt(3, b);
            s.setInt(4, a);
            try (var rows = s.executeQuery()) {
                return rows.next();
            }
        }
    }

    public Optional<Long> findDirect(Connection c, int low, int high) throws SQLException {
        String sql = "SELECT conversation_id FROM public.conversations WHERE user_low_id=? AND user_high_id=?";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, low);
            s.setInt(2, high);
            try (var rows = s.executeQuery()) {
                return rows.next() ? Optional.of(rows.getLong(1)) : Optional.empty();
            }
        }
    }

    /** Rong neu cap da co conversation (UNIQUE(user_low_id,user_high_id) chan ban thu hai). */
    public Optional<Long> insertDirect(Connection c, int low, int high) throws SQLException {
        String sql = "INSERT INTO public.conversations(type, user_low_id, user_high_id) VALUES ('DIRECT', ?, ?) "
                + "ON CONFLICT (user_low_id, user_high_id) DO NOTHING RETURNING conversation_id";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, low);
            s.setInt(2, high);
            try (var rows = s.executeQuery()) {
                return rows.next() ? Optional.of(rows.getLong(1)) : Optional.empty();
            }
        }
    }

    /**
     * DIRECT: thay toan bo lich su (visible_from=1, through=NULL). Message ID bat dau tu 1 nen
     * ranh gioi 1 bao ca tin dau tien.
     */
    public void insertParticipant(Connection c, long conversationId, int userId) throws SQLException {
        String sql = "INSERT INTO public.conversation_participants(conversation_id, user_id, history_visible_from_message_id) "
                + "VALUES (?, ?, 1) ON CONFLICT DO NOTHING";
        try (var s = c.prepareStatement(sql)) {
            s.setLong(1, conversationId);
            s.setInt(2, userId);
            s.executeUpdate();
        }
    }

    /**
     * Hoi thoai actor la participant, moi nhat truoc. Keyset (sortKey, conversationId) giam dan;
     * sortKey = ID tin cuoi actor thay, 0 neu chua co.
     * ponytail: dem chua doc bang subquery moi dong; them cot dem neu danh sach lon thanh cham.
     */
    public List<Summary> listForUser(Connection c, int actor, long beforeSortKey, long beforeId, int limit)
            throws SQLException {
        String sql = """
                SELECT x.*,
                  (SELECT count(*) FROM public.visible_messages(?, x.conversation_id) v
                    WHERE v.message_id > COALESCE(x.last_read_message_id, 0) AND v.sender_id <> ?) AS unread
                FROM (
                  SELECT p.conversation_id, p.last_read_message_id, p.last_delivered_message_id,
                    c.type, c.group_id, g.group_name, peer.user_id AS peer_id, peer.username AS peer_username,
                    peer.full_name AS peer_name, lm.message_id AS last_id, lm.sender_id, lm.is_encrypted,
                    lm.preview, lm.created_at, COALESCE(lm.message_id, 0) AS sort_key
                  FROM public.conversation_participants p
                  JOIN public.conversations c ON c.conversation_id = p.conversation_id
                  LEFT JOIN public.chat_groups g ON g.group_id = c.group_id
                  LEFT JOIN public.users peer ON c.type = 'DIRECT'
                    AND peer.user_id = CASE WHEN c.user_low_id = p.user_id THEN c.user_high_id ELSE c.user_low_id END
                  LEFT JOIN LATERAL (
                    SELECT m.message_id, m.sender_id, m.is_encrypted, left(m.content, 120) AS preview, m.created_at
                    FROM public.visible_messages(p.user_id, p.conversation_id) m
                    ORDER BY m.message_id DESC LIMIT 1) lm ON TRUE
                  WHERE p.user_id = ?
                ) x
                WHERE (x.sort_key, x.conversation_id) < (?, ?)
                ORDER BY x.sort_key DESC, x.conversation_id DESC
                LIMIT ?""";
        try (var s = c.prepareStatement(sql)) {
            s.setInt(1, actor);
            s.setInt(2, actor);
            s.setInt(3, actor);
            s.setLong(4, beforeSortKey);
            s.setLong(5, beforeId);
            s.setInt(6, limit);
            List<Summary> result = new ArrayList<>();
            try (var rows = s.executeQuery()) {
                while (rows.next()) {
                    result.add(read(rows));
                }
            }
            return result;
        }
    }

    private static Summary read(ResultSet r) throws SQLException {
        boolean direct = "DIRECT".equals(r.getString("type"));
        Long lastId = r.getObject("last_id", Long.class);
        LastMessage last = lastId == null ? null : new LastMessage(lastId, r.getInt("sender_id"),
                r.getBoolean("is_encrypted"), r.getString("preview"), r.getObject("created_at", OffsetDateTime.class));
        return new Summary(r.getLong("conversation_id"), r.getString("type"), r.getObject("group_id", Integer.class),
                direct ? r.getString("peer_name") : r.getString("group_name"),
                direct ? r.getObject("peer_id", Integer.class) : null,
                direct ? r.getString("peer_username") : null,
                r.getObject("last_read_message_id", Long.class), r.getObject("last_delivered_message_id", Long.class),
                last, r.getInt("unread"), r.getLong("sort_key"));
    }
}
