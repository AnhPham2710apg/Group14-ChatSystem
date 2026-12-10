package com.group14.server.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class ActivityDao {
    public void recordOpen(Connection connection, int userId, UUID launchId, OffsetDateTime openedAt)
            throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO public.app_open_events(user_id,launch_id,opened_at)
                VALUES (?,?,?) ON CONFLICT (user_id,launch_id) DO NOTHING
                """)) {
            statement.setInt(1, userId);
            statement.setObject(2, launchId);
            statement.setObject(3, openedAt);
            statement.executeUpdate();
        }
    }
}
