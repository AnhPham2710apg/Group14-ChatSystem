import com.group14.server.models.AccountIdentity;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.AuthenticationException;
import com.group14.server.services.account.AuthenticationService;
import com.group14.server.services.account.LoginRequest;
import com.group14.server.services.account.RegistrationRequest;
import com.group14.server.services.account.RegistrationService;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.mindrot.jbcrypt.BCrypt;

/** Uses a disposable PostgreSQL16 database. SQL/password fixtures are test-only. */
public final class AuthenticationCheck {
    private static int checks;
    private static JdbcDatabase database;
    private static RegistrationService registration;
    private static AuthenticationService authentication;
    private static final String PASSWORD = "  Auth Password!  ";
    private static InetAddress source;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static int create(String username) throws Exception {
        return registration.register(new RegistrationRequest(username, PASSWORD, "Authentication check",
                username + "@example.test", null, null, "OTHER"));
    }

    private static int auditCount() throws SQLException {
        try (var connection = database.openConnection(); var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT count(*) FROM logins")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static void latestAudit(String attempted, Integer userId, String status, String ip) throws SQLException {
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "SELECT user_id,status,ip_address,login_time FROM logins WHERE attempted_username=? ORDER BY login_id DESC LIMIT 1")) {
            statement.setString(1, attempted);
            try (var rows = statement.executeQuery()) {
                check(rows.next(), "Authentication attempt must create an audit row");
                check(Objects.equals(rows.getObject("user_id", Integer.class), userId), "Audit identity must match");
                check(status.equals(rows.getString("status")), "Audit outcome must match");
                check(Objects.equals(rows.getString("ip_address"), ip), "Store the server-observed numeric IP");
                check(!rows.getObject("login_time", OffsetDateTime.class).toInstant().isAfter(Instant.now().plusSeconds(1)),
                        "Audit timestamp comes from DB");
            }
        }
    }

    private static String reject(LoginRequest request) throws Exception {
        try {
            authentication.authenticate(request, source);
            throw new AssertionError("Credentials should be rejected");
        } catch (AuthenticationException expected) {
            check(expected.code() == AuthenticationException.Code.INVALID_CREDENTIALS, "Use a generic auth error");
            return expected.getMessage();
        }
    }

    public static void main(String[] args) throws Exception {
        database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        registration = new RegistrationService(database);
        authentication = new AuthenticationService(database);
        source = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
        verifySuccessAndLegacy();
        verifyRejections();
        verifyInvalidInput();
        verifyScopedAddress();
        verifyAuditCommitFailure();
        verifyConcurrentChange("lock");
        verifyConcurrentChange("password");
        verifyConcurrentChange("rename");
        verifyConcurrentChange("case");
        System.out.println("PASS AuthenticationCheck: " + checks + " checks");
    }

    private static void verifySuccessAndLegacy() throws Exception {
        int id = create("auth.user");
        int before = auditCount();
        AccountIdentity identity = authentication.authenticate(new LoginRequest(" AUTH.USER ", PASSWORD), source);
        check(identity.userId() == id && identity.username().equals("auth.user"), "Normalize login but retain stored identity");
        check(identity.role().equals("USER") && identity.status().equals("ACTIVE"), "Return server account role/state");
        check(identity.dob() == null && identity.address() == null && identity.createdAt() != null, "Map optional profile fields");
        check(auditCount() == before + 1, "One successful login creates one audit event");
        latestAudit("AUTH.USER", id, "SUCCESS", "127.0.0.1");
        check(Arrays.stream(AccountIdentity.class.getRecordComponents()).noneMatch(component ->
                component.getName().toLowerCase().contains("password") || component.getName().toLowerCase().contains("hash")),
                "Public identity must not expose password material");
        check(!new LoginRequest("auth.user", PASSWORD).toString().contains(PASSWORD), "Redact login input");
        AccountIdentity admin = authentication.authenticate(new LoginRequest("admin", "DemoV1!2026"), null);
        check(admin.role().equals("ADMIN"), "Existing cost10 seed credentials and ADMIN role still work");
        latestAudit("admin", admin.userId(), "SUCCESS", null);
    }

    private static void verifyRejections() throws Exception {
        String wrong = reject(new LoginRequest("auth.user", PASSWORD.trim()));
        latestAudit("auth.user", findId("auth.user"), "FAILED", "127.0.0.1");
        String missing = reject(new LoginRequest("auth.missing", PASSWORD));
        latestAudit("auth.missing", null, "FAILED", "127.0.0.1");
        String locked = reject(new LoginRequest("locked.demo", "DemoV1!2026"));
        latestAudit("locked.demo", findId("locked.demo"), "FAILED", "127.0.0.1");
        int deletedId = create("auth.deleted");
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "UPDATE users SET deleted_at=CURRENT_TIMESTAMP WHERE user_id=?")) {
            statement.setInt(1, deletedId);
            statement.executeUpdate();
        }
        String deleted = reject(new LoginRequest("auth.deleted", PASSWORD));
        latestAudit("auth.deleted", deletedId, "FAILED", "127.0.0.1");
        check(wrong.equals(missing) && wrong.equals(locked) && wrong.equals(deleted), "Do not disclose account state via auth message");
        int brokenId = create("auth.brokenhash");
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "UPDATE users SET password_hash='$2a$' WHERE user_id=?")) {
            statement.setInt(1, brokenId);
            statement.executeUpdate();
        }
        reject(new LoginRequest("auth.brokenhash", PASSWORD));
        latestAudit("auth.brokenhash", brokenId, "FAILED", "127.0.0.1");
        reject(new LoginRequest("' OR true --", PASSWORD));
        latestAudit("' OR true --", null, "FAILED", "127.0.0.1");
    }

    private static int findId(String username) throws SQLException {
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "SELECT user_id FROM users WHERE username=?")) {
            statement.setString(1, username);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new AssertionError("Missing fixture account");
                }
                return rows.getInt(1);
            }
        }
    }

    private static void verifyInvalidInput() throws Exception {
        var invalid = new LoginRequest[] {
                null, new LoginRequest(null, PASSWORD), new LoginRequest(" ", PASSWORD),
                new LoginRequest("x".repeat(51), PASSWORD), new LoginRequest("user\0", PASSWORD),
                new LoginRequest("user", null), new LoginRequest("user", " "),
                new LoginRequest("user", "x".repeat(73)), new LoginRequest("user", "é".repeat(37)),
                new LoginRequest("user", "x\0"), new LoginRequest("user", "x\uD800")
        };
        int before = auditCount();
        for (var input : invalid) {
            try {
                authentication.authenticate(input, source);
                throw new AssertionError("Invalid input accepted");
            } catch (AuthenticationException expected) {
                check(expected.code() == AuthenticationException.Code.VALIDATION_ERROR && !expected.fieldErrors().isEmpty(),
                        "Malformed login payload must be validated");
            }
        }
        check(auditCount() == before, "Malformed input does not enter authentication audit flow");
    }

    private static void verifyScopedAddress() throws Exception {
        byte[] bytes = new byte[16];
        bytes[15] = 1;
        InetAddress ipv6 = Inet6Address.getByAddress(null, bytes, 9);
        AccountIdentity identity = authentication.authenticate(new LoginRequest("auth.user", PASSWORD), ipv6);
        latestAudit("auth.user", identity.userId(), "SUCCESS", "0:0:0:0:0:0:0:1");
    }

    private static void verifyAuditCommitFailure() throws Exception {
        create("auth.audit-failure");
        try (var connection = database.openConnection(); var statement = connection.createStatement()) {
            statement.execute("CREATE FUNCTION auth_audit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN "
                    + "IF NEW.attempted_username='auth.audit-failure' THEN RAISE EXCEPTION 'audit test' USING ERRCODE='42501'; "
                    + "END IF; RETURN NEW; END $$");
            statement.execute("CREATE CONSTRAINT TRIGGER auth_audit_failure AFTER INSERT ON logins "
                    + "DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION auth_audit_failure()");
        }
        int before = auditCount();
        try {
            try {
                authentication.authenticate(new LoginRequest("auth.audit-failure", PASSWORD), source);
                throw new AssertionError("Login returned success before its audit transaction committed");
            } catch (SQLException expected) {
                check("42501".equals(expected.getSQLState()), "Preserve audit/commit failure for server error mapping");
            }
            check(auditCount() == before, "Commit failure rolls the audit row back");
        } finally {
            try (var connection = database.openConnection(); var statement = connection.createStatement()) {
                statement.execute("DROP TRIGGER auth_audit_failure ON logins");
                statement.execute("DROP FUNCTION auth_audit_failure()");
            }
        }
    }

    private static void verifyConcurrentChange(String change) throws Exception {
        boolean passwordChange = change.equals("password");
        boolean rename = change.equals("rename") || change.equals("case");
        String username = "auth.race-" + change;
        String renamed = change.equals("case") ? username.toUpperCase(java.util.Locale.ROOT) : username + "-new";
        int id = create(username);
        String replacementHash = BCrypt.hashpw("Replacement Password!", BCrypt.gensalt(10));
        String url = System.getenv("JDBC_CHECK_URL");
        var raceDatabase = new JdbcDatabase(url + (url.contains("?") ? "&" : "?") + "ApplicationName=auth_check_race",
                System.getenv("JDBC_CHECK_USER"), System.getenv("JDBC_CHECK_PASSWORD"));
        var raceService = new AuthenticationService(raceDatabase);
        // Close the row-lock connection before the executor on failure, so its worker can finish.
        try (var executor = Executors.newSingleThreadExecutor()) {
            try (var blocker = database.openConnection()) {
                blocker.setAutoCommit(false);
                try (var statement = blocker.prepareStatement("SELECT user_id FROM users WHERE user_id=? FOR UPDATE")) {
                    statement.setInt(1, id);
                    statement.executeQuery().close();
                }
                var result = executor.submit(() -> raceService.authenticate(new LoginRequest(username, PASSWORD), source));
                waitForAuthenticationLock();
                String sql = rename ? "UPDATE users SET username=? WHERE user_id=?"
                        : passwordChange ? "UPDATE users SET password_hash=? WHERE user_id=?"
                        : "UPDATE users SET status=? WHERE user_id=?";
                try (var statement = blocker.prepareStatement(sql)) {
                    statement.setString(1, rename ? renamed : passwordChange ? replacementHash : "LOCKED");
                    statement.setInt(2, id);
                    statement.executeUpdate();
                }
                blocker.commit();
                if (change.equals("case")) {
                    check(result.get(30, TimeUnit.SECONDS).userId() == id,
                            "Case-only rename retains case-insensitive login under the row lock");
                    latestAudit(username, id, "SUCCESS", "127.0.0.1");
                    return;
                }
                try {
                    result.get(30, TimeUnit.SECONDS);
                    throw new AssertionError("Account changed after verification but login still succeeded");
                } catch (ExecutionException expected) {
                    check(expected.getCause() instanceof AuthenticationException failure
                            && failure.code() == AuthenticationException.Code.INVALID_CREDENTIALS,
                            "Concurrent state/password change must invalidate the verified snapshot");
                }
            }
        }
        latestAudit(username, id, "FAILED", "127.0.0.1");
        if (passwordChange) {
            AccountIdentity identity = authentication.authenticate(new LoginRequest(username, "Replacement Password!"), source);
            check(identity.userId() == id, "Replacement password works after the rejected stale attempt");
        }
        if (rename) {
            reject(new LoginRequest(username, PASSWORD));
            check(authentication.authenticate(new LoginRequest(renamed, PASSWORD), source).userId() == id,
                    "Renamed username works while the old name is rejected");
        }
    }

    private static void waitForAuthenticationLock() throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "SELECT count(*) FROM pg_stat_activity WHERE application_name='auth_check_race' AND wait_event_type='Lock'")) {
            while (System.nanoTime() < deadline) {
                try (var rows = statement.executeQuery()) {
                    rows.next();
                    if (rows.getInt(1) > 0) {
                        return;
                    }
                }
                Thread.sleep(50);
            }
        }
        throw new AssertionError("Authentication did not reach its locked recheck");
    }
}
