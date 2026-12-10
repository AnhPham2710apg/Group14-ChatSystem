package com.group14.server.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** SQL for membership changes after the user, group and conversation locks are held. */
public final class GroupMembershipDao {
    public record Account(boolean active, long version) {}
    public record Recipient(int userId, long version, String role) {}

    public Map<Integer, Account> lockUsers(Connection connection, Collection<Integer> ids) throws SQLException {
        return lockUsers(connection, ids, false);
    }

    public Map<Integer, Account> lockUsers(Connection connection, Collection<Integer> ids, boolean readOnly)
            throws SQLException {
        String sql = """
                SELECT user_id, status='ACTIVE' AND deleted_at IS NULL, auth_version
                FROM public.users WHERE user_id=ANY(?) ORDER BY user_id
                """ + (readOnly ? "FOR SHARE" : "FOR UPDATE");
        var array = connection.createArrayOf("integer", ids.toArray());
        try (var statement = connection.prepareStatement(sql)) {
            statement.setArray(1, array);
            try (var rows = statement.executeQuery()) {
                Map<Integer, Account> result = new LinkedHashMap<>();
                while (rows.next()) {
                    result.put(rows.getInt(1), new Account(rows.getBoolean(2), rows.getLong(3)));
                }
                return result;
            }
        } finally {
            array.free();
        }
    }

    public boolean lockGroup(Connection connection, int groupId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT group_id FROM public.chat_groups WHERE group_id=? FOR UPDATE")) {
            statement.setInt(1, groupId);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public long lockConversation(Connection connection, int groupId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT conversation_id FROM public.conversations WHERE group_id=? FOR UPDATE")) {
            statement.setInt(1, groupId);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("Group conversation is missing");
                }
                return rows.getLong(1);
            }
        }
    }

    public Map<Integer, String> roles(Connection connection, int groupId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT user_id,role FROM public.group_members WHERE group_id=? ORDER BY user_id")) {
            statement.setInt(1, groupId);
            try (var rows = statement.executeQuery()) {
                Map<Integer, String> result = new LinkedHashMap<>();
                while (rows.next()) {
                    result.put(rows.getInt(1), rows.getString(2));
                }
                return result;
            }
        }
    }

    public boolean isParticipant(Connection connection, long conversationId, int userId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT 1 FROM public.conversation_participants WHERE conversation_id=? AND user_id=?")) {
            statement.setLong(1, conversationId);
            statement.setInt(2, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public void join(Connection connection, int groupId, long conversationId, int userId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO public.group_members(group_id,user_id,role,joined_at)
                VALUES (?,?,'MEMBER',clock_timestamp())
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, userId);
            statement.executeUpdate();
        }
        try (var statement = connection.prepareStatement("""
                INSERT INTO public.conversation_participants
                    (conversation_id,user_id,history_visible_from_message_id)
                VALUES (?, ?, (SELECT COALESCE(max(message_id),0)+1 FROM public.messages WHERE conversation_id=?))
                ON CONFLICT (conversation_id,user_id) DO UPDATE SET
                    history_visible_from_message_id=excluded.history_visible_from_message_id,
                    history_visible_through_message_id=NULL
                """)) {
            statement.setLong(1, conversationId);
            statement.setInt(2, userId);
            statement.setLong(3, conversationId);
            statement.executeUpdate();
        }
    }

    public void depart(Connection connection, int groupId, long conversationId, int userId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE public.conversation_participants SET history_visible_through_message_id=
                    (SELECT COALESCE(max(message_id),0) FROM public.messages WHERE conversation_id=?)
                WHERE conversation_id=? AND user_id=?
                """)) {
            statement.setLong(1, conversationId);
            statement.setLong(2, conversationId);
            statement.setInt(3, userId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Participant row is missing for group member");
            }
        }
        try (var statement = connection.prepareStatement(
                "DELETE FROM public.group_members WHERE group_id=? AND user_id=?")) {
            statement.setInt(1, groupId);
            statement.setInt(2, userId);
            statement.executeUpdate();
        }
    }

    public void setRole(Connection connection, int groupId, int userId, String role) throws SQLException {
        try (var statement = connection.prepareStatement(
                "UPDATE public.group_members SET role=? WHERE group_id=? AND user_id=?")) {
            statement.setString(1, role);
            statement.setInt(2, groupId);
            statement.setInt(3, userId);
            statement.executeUpdate();
        }
    }

    public void leaveAsOwner(Connection connection, int groupId, int userId, Integer successor) throws SQLException {
        try (var statement = connection.prepareStatement("SELECT public.resolve_group_owner(?,?,?,true)")) {
            statement.setInt(1, groupId);
            statement.setInt(2, userId);
            statement.setObject(3, successor, Types.INTEGER);
            statement.execute();
        }
    }

    public List<Recipient> eventRecipients(Connection connection, int groupId, Integer departed) throws SQLException {
        String sql = """
                SELECT user_id,auth_version,role FROM public.users
                WHERE status='ACTIVE' AND deleted_at IS NULL AND user_id IS DISTINCT FROM ?
                  AND (role='ADMIN' OR EXISTS (SELECT 1 FROM public.group_members
                        WHERE group_id=? AND user_id=users.user_id))
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, departed, Types.INTEGER);
            statement.setInt(2, groupId);
            return recipients(statement);
        }
    }

    public List<Recipient> keyEventRecipients(Connection connection, int groupId, int keyVersion) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT u.user_id,u.auth_version,u.role FROM public.users u
                JOIN public.group_members m USING(user_id)
                JOIN public.group_key_epochs e USING(group_id)
                WHERE m.group_id=? AND e.key_version=? AND e.state='ACTIVE'
                  AND u.status='ACTIVE' AND u.deleted_at IS NULL
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, keyVersion);
            return recipients(statement);
        }
    }

    private static List<Recipient> recipients(java.sql.PreparedStatement statement) throws SQLException {
        try (var rows = statement.executeQuery()) {
            var result = new ArrayList<Recipient>();
            while (rows.next()) {
                result.add(new Recipient(rows.getInt(1), rows.getLong(2), rows.getString(3)));
            }
            return result;
        }
    }

    public Recipient activeRecipient(Connection connection, int userId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT auth_version,role FROM public.users
                WHERE user_id=? AND status='ACTIVE' AND deleted_at IS NULL
                """)) {
            statement.setInt(1, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? new Recipient(userId, rows.getLong(1), rows.getString(2)) : null;
            }
        }
    }

    public List<Integer> groupsForAccount(Connection connection, int userId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT group_id FROM public.group_members WHERE user_id=? ORDER BY group_id")) {
            statement.setInt(1, userId);
            return ids(statement);
        }
    }

    private static List<Integer> ids(java.sql.PreparedStatement statement) throws SQLException {
        try (var rows = statement.executeQuery()) {
            List<Integer> ids = new ArrayList<>();
            while (rows.next()) {
                ids.add(rows.getInt(1));
            }
            return ids;
        }
    }
}
