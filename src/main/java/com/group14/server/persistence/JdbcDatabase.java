package com.group14.server.persistence;

import com.group14.common.config.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

/** Opens independent connections and owns the transaction boundary for a service operation. */
public final class JdbcDatabase {
    private final String url;
    private final Properties connectionProperties;

    public JdbcDatabase(String url, String user, String password) {
        if (url == null || !url.startsWith("jdbc:postgresql:")) {
            throw new IllegalArgumentException("A PostgreSQL JDBC URL is required.");
        }
        if (user == null || user.isBlank()) {
            throw new IllegalArgumentException("A database user is required.");
        }
        Objects.requireNonNull(password, "A database password is required.");
        this.url = url;
        connectionProperties = new Properties();
        connectionProperties.setProperty("user", user);
        connectionProperties.setProperty("password", password);
        connectionProperties.setProperty("connectTimeout", "5");
        connectionProperties.setProperty("socketTimeout", "30");
    }

    public static JdbcDatabase fromConfig() {
        return new JdbcDatabase(AppConfig.getDbUrl(), AppConfig.getDbUser(), AppConfig.getDbPassword());
    }

    /** The caller owns this connection and must close it with try-with-resources. */
    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, connectionProperties);
    }

    /** DAO calls in work share this connection. Only this method commits or rolls back. */
    public <T> T inTransaction(SqlWork<T> work) throws SQLException {
        Objects.requireNonNull(work, "Transaction work is required.");
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException | Error failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}
