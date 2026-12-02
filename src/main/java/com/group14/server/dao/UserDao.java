package com.group14.server.dao;

import com.group14.server.models.AccountIdentity;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

/** Account persistence. The service owns the supplied connection and its transaction. */
public final class UserDao {
    private static final String AUTH_COLUMNS = "user_id, username, password_hash, full_name, email, "
            + "address, dob, gender, status, role, created_at, deleted_at, auth_version";

    /** Internal authentication material, kept on the server and excluded from profile responses. */
    public record Credentials(AccountIdentity identity, String passwordHash, boolean deleted, long authVersion) {
        @Override
        public String toString() {
            return "Credentials[redacted]";
        }
    }

    public record NewUser(String username, String passwordHash, String fullName, String email,
                          String address, LocalDate dateOfBirth, String gender) {
        @Override
        public String toString() {
            return "NewUser[redacted]";
        }
    }

    public int insert(Connection connection, NewUser user) throws SQLException {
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

    public Optional<Credentials> findByUsername(Connection connection, String username) throws SQLException {
        String sql = "SELECT " + AUTH_COLUMNS + " FROM public.users WHERE lower(username)=lower(?)";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readCredentials(rows)) : Optional.empty();
            }
        }
    }

    /** Rechecks account state and password under a lock shared with other authentication reads. */
    public Optional<Credentials> findForAuthentication(Connection connection, int userId) throws SQLException {
        String sql = "SELECT " + AUTH_COLUMNS + " FROM public.users WHERE user_id=? FOR SHARE";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readCredentials(rows)) : Optional.empty();
            }
        }
    }

    /** Called while the service holds the account row lock; use the lookup's PostgreSQL collation. */
    public boolean matchesUsername(Connection connection, int userId, String username) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT lower(username)=lower(?) FROM public.users WHERE user_id=?")) {
            statement.setString(1, username);
            statement.setInt(2, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next() && rows.getBoolean(1);
            }
        }
    }

    /** Server-only credential snapshot; the final password update requires an exclusive row lock. */
    public Optional<Credentials> findForPasswordChange(Connection connection, int userId, boolean lock) throws SQLException {
        try (var statement = connection.prepareStatement("SELECT " + AUTH_COLUMNS
                + " FROM public.users WHERE user_id=?" + (lock ? " FOR UPDATE" : ""))) {
            statement.setInt(1, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readCredentials(rows)) : Optional.empty();
            }
        }
    }

    /** Caller owns the account row lock and commits before notifying sessions. */
    public long updatePassword(Connection connection, int userId, String hash) throws SQLException {
        try (var statement = connection.prepareStatement("UPDATE public.users SET password_hash=? WHERE user_id=? RETURNING auth_version")) {
            statement.setString(1, hash); statement.setInt(2, userId);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) throw new SQLException("Locked account disappeared during password update.");
                return rows.getLong(1);
            }
        }
    }

    private static Credentials readCredentials(ResultSet rows) throws SQLException {
        return new Credentials(readIdentity(rows), rows.getString("password_hash"), rows.getObject("deleted_at") != null,
                rows.getLong("auth_version"));
    }

    private static AccountIdentity readIdentity(ResultSet rows) throws SQLException {
        return new AccountIdentity(rows.getInt("user_id"), rows.getString("username"),
                rows.getString("full_name"), rows.getString("email"), rows.getString("address"),
                rows.getObject("dob", LocalDate.class), rows.getString("gender"), rows.getString("status"),
                rows.getString("role"), rows.getObject("created_at", OffsetDateTime.class));
    }

    public record AccessState(boolean active, String role, long authVersion) {}

    /** Safe profile snapshot. Never loads password material for profile operations. */
    public record ProfileSnapshot(AccountIdentity identity, boolean deleted, long authVersion) {}

    public Optional<ProfileSnapshot> lockProfile(Connection connection, int userId, boolean update) throws SQLException {
        String sql = "SELECT user_id, username, full_name, email, address, dob, gender, status, role, "
                + "created_at, deleted_at, auth_version FROM public.users WHERE user_id=? "
                + (update ? "FOR UPDATE" : "FOR SHARE");
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(new ProfileSnapshot(readIdentity(rows),
                        rows.getObject("deleted_at") != null, rows.getLong("auth_version"))) : Optional.empty();
            }
        }
    }

    public AccountIdentity updateProfile(Connection connection, int userId, String fullName, String email,
            String address, LocalDate dob, String gender) throws SQLException {
        try (var statement = connection.prepareStatement("UPDATE public.users SET full_name=?, email=?, address=?, dob=?, gender=? "
                + "WHERE user_id=? RETURNING user_id, username, full_name, email, address, dob, gender, status, role, created_at")) {
            statement.setString(1, fullName); statement.setString(2, email); statement.setString(3, address);
            statement.setObject(4, dob, Types.DATE); statement.setString(5, gender); statement.setInt(6, userId);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) throw new SQLException("Locked account disappeared during profile update.");
                return readIdentity(rows);
            }
        }
    }

    /** Minimal authorization read, never loads credential hashes. */
    public Optional<AccessState> findAccessState(Connection connection, int userId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT status, deleted_at, role, auth_version FROM public.users WHERE user_id=?")) {
            statement.setInt(1, userId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(new AccessState("ACTIVE".equals(rows.getString("status"))
                        && rows.getObject("deleted_at") == null, rows.getString("role"),
                        rows.getLong("auth_version"))) : Optional.empty();
            }
        }
    }
}
