package com.group14.server.dao;

import com.group14.server.models.SocialDirectory.*;
import java.sql.*;
import java.util.*;

/** One statement applies visibility, relationship, online filter and keyset before LIMIT. */
public final class SocialDirectoryDao {
    public List<User> list(Connection connection, int actor, Kind kind, String query,
                           boolean onlineOnly, int after, int limit,
                           Map<Integer, Set<Long>> versions) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        List<Long> proofs = new ArrayList<>();
        versions.forEach((id, values) -> values.forEach(version -> { ids.add(id); proofs.add(version); }));
        String relation = switch (kind) {
            case USERS -> "TRUE";
            case FRIENDS -> "f.status='ACCEPTED'";
            case REQUESTS -> "f.status='PENDING' AND f.requested_by<>?";
        };
        String sql = """
            WITH sessions AS (SELECT * FROM unnest(?::integer[],?::bigint[]) AS s(user_id,auth_version)),
            directory AS (
              SELECT u.user_id,u.username,u.full_name,f.id AS friendship_id,
                CASE WHEN f.status='ACCEPTED' THEN 'FRIEND'
                     WHEN f.status='PENDING' AND f.requested_by=? THEN 'PENDING_OUT'
                     WHEN f.status='PENDING' THEN 'PENDING_IN' ELSE 'NONE' END AS relationship,
                (COALESCE(f.status='ACCEPTED',false) AND u.status='ACTIVE' AND EXISTS(SELECT 1 FROM sessions s
                  WHERE s.user_id=u.user_id AND s.auth_version=u.auth_version)) AS online
              FROM public.users u
              LEFT JOIN public.friendships f ON f.user_id1=LEAST(?,u.user_id)
                 AND f.user_id2=GREATEST(?,u.user_id)
              WHERE u.user_id<>? AND u.user_id>? AND u.deleted_at IS NULL
                AND NOT EXISTS(SELECT 1 FROM public.user_blocks b
                   WHERE (b.blocker_id=? AND b.blocked_id=u.user_id)
                      OR (b.blocker_id=u.user_id AND b.blocked_id=?))
                AND (strpos(lower(u.username),lower(?))>0 OR strpos(lower(u.full_name),lower(?))>0)
                AND (
            """ + relation + ") ) SELECT * FROM directory WHERE (NOT ? OR online) ORDER BY user_id LIMIT ?";
        var idArray = connection.createArrayOf("integer", ids.toArray());
        var proofArray = connection.createArrayOf("bigint", proofs.toArray());
        try (var statement = connection.prepareStatement(sql)) {
            int p = 1;
            statement.setArray(p++, idArray); statement.setArray(p++, proofArray);
            statement.setInt(p++, actor); statement.setInt(p++, actor); statement.setInt(p++, actor);
            statement.setInt(p++, actor); statement.setInt(p++, after);
            statement.setInt(p++, actor); statement.setInt(p++, actor);
            statement.setString(p++, query); statement.setString(p++, query);
            if (kind == Kind.REQUESTS) statement.setInt(p++, actor);
            statement.setBoolean(p++, onlineOnly); statement.setInt(p, limit);
            List<User> users = new ArrayList<>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) users.add(new User(rows.getInt("user_id"), rows.getString("username"),
                        rows.getString("full_name"), rows.getObject("friendship_id", Integer.class),
                        rows.getString("relationship"), rows.getBoolean("online")));
            }
            return users;
        } finally { try { idArray.free(); } finally { proofArray.free(); } }
    }
}
