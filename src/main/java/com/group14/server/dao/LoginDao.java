package com.group14.server.dao;

import java.net.InetAddress;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;

/** Persists an authentication outcome in the transaction selected by the service. */
public final class LoginDao {
    public void insert(Connection connection, Integer userId, String attemptedUsername,
                       InetAddress remoteAddress, boolean success) throws SQLException {
        String sql = "INSERT INTO public.logins(user_id, attempted_username, ip_address, status) VALUES (?, ?, ?, ?)";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, userId, Types.INTEGER);
            statement.setString(2, attemptedUsername);
            statement.setString(3, numericAddress(remoteAddress));
            statement.setString(4, success ? "SUCCESS" : "FAILED");
            statement.executeUpdate();
        }
    }

    private static String numericAddress(InetAddress remoteAddress) {
        if (remoteAddress == null) {
            return null;
        }
        String address = remoteAddress.getHostAddress();
        int scope = address.indexOf('%');
        return scope < 0 ? address : address.substring(0, scope);
    }
}
