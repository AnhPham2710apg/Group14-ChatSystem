import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.RegistrationException;
import com.group14.server.services.account.RegistrationRequest;
import com.group14.server.services.account.RegistrationService;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.mindrot.jbcrypt.BCrypt;

/** Integration scenarios for a disposable PostgreSQL16 cluster with the V1 schema/seed. */
public final class RegistrationCheck {
    private static int checks;
    private static JdbcDatabase database;
    private static RegistrationService service;

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static RegistrationRequest request(String username, String email, String password) {
        return new RegistrationRequest(username, password, "Người dùng kiểm tra", email, null, null, null);
    }

    private static int countUsers() throws SQLException {
        try (var connection = database.openConnection(); var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT count(*) FROM public.users")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static void expectFailure(RegistrationRequest request, RegistrationException.Code code, String field)
            throws Exception {
        int before = countUsers();
        try {
            service.register(request);
            throw new AssertionError("Expected " + code);
        } catch (RegistrationException expected) {
            check(expected.code() == code, "Service error code must match");
            check(field == null || expected.fieldErrors().containsKey(field), "Validation field must match");
        }
        check(countUsers() == before, "Rejected input must not create an account");
    }

    public static void main(String[] args) throws Exception {
        database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        service = new RegistrationService(database);
        verifyStoredAccount();
        verifyValidation();
        verifyConflicts();
        verifyPasswordBoundaries();
        verifyCalendarTimeZone();
        verifyUnexpectedDatabaseFailure();
        verifyConcurrentRegistration(false);
        verifyConcurrentRegistration(true);
        System.out.println("PASS RegistrationCheck: " + checks + " checks");
    }

    private static void verifyStoredAccount() throws Exception {
        String password = "  Original Password!  ";
        var input = new RegistrationRequest("  Reg.Case  ", password, "  Phạm Nhựt Anh  ",
                "  Reg.Case@example.test  ", "  TP. Hồ Chí Minh  ", LocalDate.of(2005, 6, 15), " female ");
        int id = service.register(input);
        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("SELECT * FROM public.users WHERE user_id=?")) {
            statement.setInt(1, id);
            try (var rows = statement.executeQuery()) {
                check(rows.next(), "Account persists on a new connection after registration");
                check(rows.getString("username").equals("Reg.Case"), "Trim identity and preserve display casing");
                check(rows.getString("email").equals("Reg.Case@example.test"), "Trim email");
                check(rows.getString("full_name").equals("Phạm Nhựt Anh"), "Trim full name");
                check(rows.getString("address").equals("TP. Hồ Chí Minh"), "Trim address");
                check(rows.getObject("dob", LocalDate.class).equals(input.dob()), "Birth date persists");
                check(rows.getString("gender").equals("FEMALE"), "Normalize gender");
                check(rows.getString("role").equals("USER") && rows.getString("status").equals("ACTIVE"),
                        "Server fixes initial role and account state");
                String hash = rows.getString("password_hash");
                check(hash.startsWith("$2a$12$") && BCrypt.checkpw(password, hash), "BCrypt with work factor 12");
                check(!BCrypt.checkpw(password.trim(), hash), "Password spaces must be preserved");
            }
        }
        check(!input.toString().contains(password), "RegistrationRequest must redact credentials");
        int optionalId = service.register(request("reg.optional", "reg.optional@example.test", "pw"));
        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("SELECT dob, address, gender FROM public.users WHERE user_id=?")) {
            statement.setInt(1, optionalId);
            try (var rows = statement.executeQuery()) {
                rows.next();
                check(rows.getObject("dob") == null && rows.getString("address") == null,
                        "Optional values stay nullable");
                check(rows.getString("gender").equals("OTHER"), "Missing gender defaults to OTHER");
            }
        }
        service.register(request("reg'); --", "sql.probe@example.test", "password"));
        check(countUsers() > 0, "SQL-looking input stays bound data");
        var unicode = new RegistrationRequest("😀".repeat(50), "pass", "😀".repeat(100),
                "unicode.boundary@example.test", "  ", LocalDate.of(1000, 1, 1), "OTHER");
        int unicodeId = service.register(unicode);
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "SELECT char_length(username), char_length(full_name), address, dob FROM users WHERE user_id=?")) {
            statement.setInt(1, unicodeId);
            try (var rows = statement.executeQuery()) {
                rows.next();
                check(rows.getInt(1) == 50 && rows.getInt(2) == 100, "VARCHAR limits count Unicode code points");
                check(rows.getString(3) == null, "Blank optional address maps to null");
                check(rows.getObject(4, LocalDate.class).equals(unicode.dob()), "No additional age restriction");
            }
        }
    }

    private static void verifyValidation() throws Exception {
        expectFailure(null, RegistrationException.Code.VALIDATION_ERROR, "request");
        expectFailure(request(null, "valid@example.test", "pass"), RegistrationException.Code.VALIDATION_ERROR, "username");
        expectFailure(request(" ", "valid@example.test", "pass"), RegistrationException.Code.VALIDATION_ERROR, "username");
        expectFailure(request("x".repeat(51), "valid@example.test", "pass"), RegistrationException.Code.VALIDATION_ERROR, "username");
        expectFailure(request("\0reg.nul", "valid@example.test", "pass"), RegistrationException.Code.VALIDATION_ERROR, "username");
        expectFailure(request("reg.null", "valid@example.test", null), RegistrationException.Code.VALIDATION_ERROR, "password");
        expectFailure(request("reg.blank", "valid@example.test", "  "), RegistrationException.Code.VALIDATION_ERROR, "password");
        expectFailure(request("reg.long", "valid@example.test", "x".repeat(73)), RegistrationException.Code.VALIDATION_ERROR, "password");
        expectFailure(request("reg.utf8", "valid@example.test", "é".repeat(37)), RegistrationException.Code.VALIDATION_ERROR, "password");
        expectFailure(request("reg.nul", "valid@example.test", "x\0y"), RegistrationException.Code.VALIDATION_ERROR, "password");
        expectFailure(request("reg.badunicode", "valid@example.test", "x\uD800"), RegistrationException.Code.VALIDATION_ERROR, "password");
        expectFailure(request("reg.email", "bad@email", "pass"), RegistrationException.Code.VALIDATION_ERROR, "email");
        expectFailure(request("reg.emailspace", "a b@example.test", "pass"), RegistrationException.Code.VALIDATION_ERROR, "email");
        expectFailure(request("reg.longemail", "a".repeat(90) + "@example.test", "pass"),
                RegistrationException.Code.VALIDATION_ERROR, "email");
        expectFailure(new RegistrationRequest("reg.name", "pass", " ", "valid@example.test", null, null, "OTHER"),
                RegistrationException.Code.VALIDATION_ERROR, "fullName");
        expectFailure(new RegistrationRequest("reg.name", "pass", "x".repeat(101), "valid@example.test", null, null, "OTHER"),
                RegistrationException.Code.VALIDATION_ERROR, "fullName");
        expectFailure(new RegistrationRequest("reg.address", "pass", "Name", "valid@example.test", "x".repeat(256), null, "OTHER"),
                RegistrationException.Code.VALIDATION_ERROR, "address");
        expectFailure(new RegistrationRequest("reg.gender", "pass", "Name", "valid@example.test", null, null, "INVALID"),
                RegistrationException.Code.VALIDATION_ERROR, "gender");
        expectFailure(new RegistrationRequest("reg.dob", "pass", "Name", "valid@example.test", null,
                LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1), "OTHER"),
                RegistrationException.Code.VALIDATION_ERROR, "dob");
    }

    private static void verifyConflicts() throws Exception {
        expectFailure(request("reg.case", "other.email@example.test", "pass"), RegistrationException.Code.CONFLICT, null);
        expectFailure(request("reg.other", "REG.CASE@EXAMPLE.TEST", "pass"), RegistrationException.Code.CONFLICT, null);
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "UPDATE public.users SET deleted_at=CURRENT_TIMESTAMP WHERE username=?")) {
            statement.setString(1, "reg.optional");
            statement.executeUpdate();
        }
        expectFailure(request("REG.OPTIONAL", "new.address@example.test", "pass"), RegistrationException.Code.CONFLICT, null);
        expectFailure(request("reg.fresh", "REG.OPTIONAL@EXAMPLE.TEST", "pass"), RegistrationException.Code.CONFLICT, null);
    }

    private static void verifyPasswordBoundaries() throws Exception {
        String password = "é".repeat(36);
        int id = service.register(request("reg.boundary", "reg.boundary@example.test", password));
        int otherId = service.register(request("reg.salt", "reg.salt@example.test", password));
        try (var connection = database.openConnection(); var statement = connection.prepareStatement(
                "SELECT password_hash FROM public.users WHERE user_id IN (?, ?) ORDER BY user_id")) {
            statement.setInt(1, id);
            statement.setInt(2, otherId);
            try (var rows = statement.executeQuery()) {
                rows.next();
                String first = rows.getString(1);
                rows.next();
                String second = rows.getString(1);
                check(BCrypt.checkpw(password, first) && BCrypt.checkpw(password, second), "72 UTF-8 bytes work");
                check(!first.equals(second), "Independent accounts must get independent BCrypt salts");
            }
        }
    }

    private static void verifyUnexpectedDatabaseFailure() throws Exception {
        try (var connection = database.openConnection(); var statement = connection.createStatement()) {
            statement.execute("CREATE FUNCTION registration_failure_probe() RETURNS trigger LANGUAGE plpgsql AS $$ "
                    + "BEGIN IF NEW.username='reg.db-failure' THEN RAISE EXCEPTION 'test constraint' USING ERRCODE='23514'; END IF; "
                    + "IF NEW.username='reg.pk-failure' THEN NEW.user_id=(SELECT min(user_id) FROM users); END IF; "
                    + "RETURN NEW; END $$");
            statement.execute("CREATE TRIGGER registration_failure_probe BEFORE INSERT ON users "
                    + "FOR EACH ROW EXECUTE FUNCTION registration_failure_probe()");
        }
        try {
            for (var entry : Map.of("reg.db-failure", "23514", "reg.pk-failure", "23505").entrySet()) {
                int before = countUsers();
                try {
                    service.register(request(entry.getKey(), entry.getKey() + "@example.test", "pass"));
                    throw new AssertionError("Unexpected DB failure swallowed");
                } catch (SQLException expected) {
                    check(entry.getValue().equals(expected.getSQLState()), "Preserve unexpected SQL failure");
                }
                check(countUsers() == before, "DB failure leaves no partial account");
            }
        } finally {
            try (var connection = database.openConnection(); var statement = connection.createStatement()) {
                statement.execute("DROP TRIGGER registration_failure_probe ON users");
                statement.execute("DROP FUNCTION registration_failure_probe()");
            }
        }
    }

    private static void verifyCalendarTimeZone() throws Exception {
        TimeZone previous = TimeZone.getDefault();
        try {
            // PostgreSQL JDBC inherits this JVM zone; DB validation must still use the service's zone.
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Honolulu"));
            LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
            int id = service.register(new RegistrationRequest("reg.timezone", "pass", "Name",
                    "reg.timezone@example.test", null, today, "OTHER"));
            check(id > 0, "Current Vietnam date remains valid under a different JDBC default zone");
        } finally {
            TimeZone.setDefault(previous);
        }
    }

    private static void verifyConcurrentRegistration(boolean sharedEmail) throws Exception {
        int before = countUsers();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> compete(ready, start, request(
                    sharedEmail ? "reg.emailrace1" : "reg.race",
                    sharedEmail ? "reg.shared-race@example.test" : "reg.race1@example.test", "pass")));
            var second = executor.submit(() -> compete(ready, start, request(
                    sharedEmail ? "reg.emailrace2" : "REG.RACE",
                    sharedEmail ? "REG.SHARED-RACE@EXAMPLE.TEST" : "reg.race2@example.test", "pass")));
            if (!ready.await(10, TimeUnit.SECONDS)) {
                start.countDown();
                throw new AssertionError("Registration workers did not become ready");
            }
            start.countDown();
            int successes = first.get(30, TimeUnit.SECONDS) + second.get(30, TimeUnit.SECONDS);
            check(successes == 1, "Exactly one concurrent registration must win");
        }
        check(countUsers() == before + 1, "Concurrent duplicate must create one persisted account");
    }

    private static int compete(CountDownLatch ready, CountDownLatch start, RegistrationRequest request) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new AssertionError("Start gate timed out");
        }
        try {
            service.register(request);
            return 1;
        } catch (RegistrationException expected) {
            if (expected.code() != RegistrationException.Code.CONFLICT) {
                throw expected;
            }
            return 0;
        }
    }
}
