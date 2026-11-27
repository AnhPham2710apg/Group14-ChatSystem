import com.group14.server.persistence.JdbcDatabase;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Runs only against a disposable PostgreSQL database selected by JDBC_CHECK_* variables. */
public final class JdbcFoundationCheck {
    private static int checks;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Set " + name + " to a disposable test database.");
        }
        return value;
    }

    private static int rowCount(JdbcDatabase database) throws SQLException {
        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("SELECT count(*) FROM jdbc_foundation_probe");
             var rows = statement.executeQuery()) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static void insert(Connection connection, int id) throws SQLException {
        try (var statement = connection.prepareStatement("INSERT INTO jdbc_foundation_probe(id) VALUES (?)")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    public static void main(String[] args) throws Exception {
        var database = new JdbcDatabase(required("JDBC_CHECK_URL"), required("JDBC_CHECK_USER"),
                required("JDBC_CHECK_PASSWORD"));
        try (var connection = database.openConnection(); var statement = connection.createStatement()) {
            try (var rows = statement.executeQuery("SHOW server_version_num")) {
                rows.next();
                check(rows.getInt(1) >= 160000 && rows.getInt(1) < 170000, "PostgreSQL 16 required");
            }
            try (var rows = statement.executeQuery("SELECT user_id, full_name, created_at FROM users ORDER BY user_id LIMIT 1")) {
                check(rows.next() && rows.getInt("user_id") > 0 && !rows.getString("full_name").isBlank(),
                        "Read a real account from the integrated seed");
                check(rows.getObject("created_at", OffsetDateTime.class) != null, "Map seeded account timestamp");
            }
            // CREATE fails if this name already exists, protecting an unrelated database from reuse.
            statement.execute("CREATE TABLE jdbc_foundation_probe(id INTEGER PRIMARY KEY)");
        }
        try {
            verifyTransactions(database);
            verifyIsolation(database);
            verifyMapping(database);
            verifyConfiguration();
            var wrongCredentials = new JdbcDatabase(required("JDBC_CHECK_URL"), required("JDBC_CHECK_USER"),
                    "intentionally-wrong-check-password");
            try (var ignored = wrongCredentials.openConnection()) {
                throw new AssertionError("Wrong password accepted");
            } catch (SQLException expected) {
                check("28P01".equals(expected.getSQLState()), "Authentication failure must be propagated");
            }
            System.out.println("PASS JdbcFoundationCheck: " + checks + " checks");
        } finally {
            try (var connection = database.openConnection(); var statement = connection.createStatement()) {
                statement.execute("DROP TABLE jdbc_foundation_probe");
            }
        }
    }

    private static void verifyTransactions(JdbcDatabase database) throws SQLException {
        var used = new AtomicReference<Connection>();
        int result = database.inTransaction(connection -> {
            used.set(connection);
            check(!connection.getAutoCommit(), "Service must run inside a transaction");
            insert(connection, 1);
            return 17;
        });
        check(result == 17 && rowCount(database) == 1, "Commit and callback result");
        check(used.get().isClosed(), "Committed connection must close");
        try {
            database.inTransaction(connection -> {
                used.set(connection);
                insert(connection, 2);
                insert(connection, 1);
                return null;
            });
            throw new AssertionError("Duplicate primary key accepted");
        } catch (SQLException expected) {
            check("23505".equals(expected.getSQLState()), "Preserve SQLState for service error mapping");
        }
        check(rowCount(database) == 1, "SQL failure must roll back earlier writes");
        check(used.get().isClosed(), "Failed connection must close");
        var marker = new IllegalStateException("Deliberate service failure");
        try {
            database.inTransaction(connection -> {
                insert(connection, 3);
                throw marker;
            });
            throw new AssertionError("Runtime failure swallowed");
        } catch (IllegalStateException expected) {
            check(expected == marker, "Preserve original service exception");
        }
        check(rowCount(database) == 1, "Runtime failure must roll back");
    }

    private static void verifyIsolation(JdbcDatabase database) throws Exception {
        try (var first = database.openConnection(); var second = database.openConnection()) {
            check(first != second, "Each operation needs an independent connection");
            first.setAutoCommit(false);
            insert(first, 4);
            try (var statement = second.prepareStatement("SELECT count(*) FROM jdbc_foundation_probe WHERE id=4");
                 var rows = statement.executeQuery()) {
                rows.next();
                check(rows.getInt(1) == 0, "Uncommitted writes must stay private to their connection");
            }
            first.rollback();
        }
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> database.inTransaction(connection -> {
                insert(connection, 5);
                return 5;
            }));
            var second = executor.submit(() -> database.inTransaction(connection -> {
                insert(connection, 6);
                return 6;
            }));
            check(first.get(10, TimeUnit.SECONDS) == 5 && second.get(10, TimeUnit.SECONDS) == 6,
                    "Concurrent service transactions must both complete");
        }
        check(rowCount(database) == 3, "Concurrent transactions commit independently");
    }

    private static void verifyMapping(JdbcDatabase database) throws SQLException {
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "SELECT DATE '2005-06-15' AS dob, TIMESTAMPTZ '2026-11-27 08:00:00+00' AS created_at, "
                        + "NULL::DATE AS optional_dob, 9007199254740993::BIGINT AS message_id");
             var rows = statement.executeQuery()) {
            rows.next();
            check(LocalDate.of(2005, 6, 15).equals(rows.getObject("dob", LocalDate.class)), "DATE mapping");
            check(rows.getObject("optional_dob", LocalDate.class) == null, "Nullable birth date mapping");
            check(rows.getObject("created_at", OffsetDateTime.class).toInstant().toString()
                    .equals("2026-11-27T08:00:00Z"), "TIMESTAMPTZ preserves instant");
            check(rows.getLong("message_id") == 9007199254740993L, "BIGINT retains exact precision");
        }
    }

    private static void verifyConfiguration() {
        check(JdbcDatabase.fromConfig() != null, "Reuse the existing AppConfig entry point");
        try {
            new JdbcDatabase("not-a-jdbc-url", "user", "password");
            throw new AssertionError("Invalid URL accepted");
        } catch (IllegalArgumentException expected) {
            check(true, "Invalid URL rejected before connecting");
        }
        try {
            new JdbcDatabase("jdbc:postgresql://localhost/test", " ", "password");
            throw new AssertionError("Blank user accepted");
        } catch (IllegalArgumentException expected) {
            check(true, "Blank user rejected before connecting");
        }
    }
}
