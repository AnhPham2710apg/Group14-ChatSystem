package com.group14.server.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

/** Account persistence. The service owns the supplied connection and its transaction. */
public final class UserDao {
    public record NewUser(String username, String passwordHash, String fullName, String email,
                          String address, LocalDate dateOfBirth, String gender) {
        @Override
        public String toString() {
            return "NewUser[redacted]";
        }
    }

    public int insert(Connection connection, NewUser user) throws SQLException {
        // Match the service's calendar date when the JDBC client's default time zone differs.
        try (var settings = connection.createStatement()) {
            settings.execute("SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh'");
        }
        String sql = "INSERT INTO public.users "
                + "(username, password_hash, full_name, email, address, dob, gender, status, role) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE', 'USER') RETURNING user_id";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.username());
            statement.setString(2, user.passwordHash());
            statement.setString(3, user.fullName());
            statement.setString(4, user.email());
            statement.setString(5, user.address());
            statement.setObject(6, user.dateOfBirth(), Types.DATE);
            statement.setString(7, user.gender());
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("Account insert did not return a user ID.");
                }
                return rows.getInt("user_id");
            }
        }
    }
}
