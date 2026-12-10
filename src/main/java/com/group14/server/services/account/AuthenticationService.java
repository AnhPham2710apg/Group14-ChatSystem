package com.group14.server.services.account;

import com.group14.server.dao.LoginDao;
import com.group14.server.dao.PasswordResetDao;
import com.group14.server.dao.UserDao;
import com.group14.server.models.AccountIdentity;
import com.group14.server.persistence.JdbcDatabase;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;

/** Verifies credentials and commits a login audit row before returning an account identity. */
public final class AuthenticationService {
    private static final String DUMMY_HASH = BCrypt.hashpw("authentication-work-placeholder", BCrypt.gensalt(12));
    private static final Pattern BCRYPT_HASH = Pattern.compile("\\$2a?\\$[0-9]{2}\\$[./A-Za-z0-9]{53}");
    private final JdbcDatabase database;
    private final UserDao users = new UserDao();
    private final LoginDao logins = new LoginDao();
    private final boolean resetEnabled;
    private final PasswordResetDao resets = new PasswordResetDao();

    public AuthenticationService(JdbcDatabase database) {
        this(database, false);
    }
    public AuthenticationService(JdbcDatabase database, boolean resetEnabled) {
        this.database = Objects.requireNonNull(database); this.resetEnabled = resetEnabled;
    }

    /** remoteAddress comes from the accepted server socket, never the client JSON payload. */
    public AccountIdentity authenticate(LoginRequest request, InetAddress remoteAddress)
            throws AuthenticationException, SQLException {
        return authenticateVerified(request, remoteAddress).identity();
    }

    /** Server-only proof read under the same lock as the committed successful login audit. */
    public record VerifiedAccount(AccountIdentity identity, long authVersion, boolean resetActivated) {
        public VerifiedAccount(AccountIdentity identity, long authVersion) { this(identity,authVersion,false); }
    }

    public VerifiedAccount authenticateVerified(LoginRequest request, InetAddress remoteAddress)
            throws AuthenticationException, SQLException {
        String username = validate(request);
        UserDao.Credentials snapshot;
        PasswordResetDao.Pending pending;
        try (var connection = database.openConnection()) {
            snapshot = users.findByUsername(connection, username).orElse(null);
            pending = resetEnabled && snapshot != null ? resets.find(connection,snapshot.identity().userId()) : null;
        }
        // BCrypt runs after the read connection closes and before taking the account row lock.
        boolean passwordMatches = matchesPassword(request.password(), snapshot == null ? DUMMY_HASH : snapshot.passwordHash());
        boolean pendingMatches = resetEnabled && matchesPassword(request.password(), pending == null ? DUMMY_HASH : pending.hash());
        VerifiedAccount identity = database.inTransaction(connection -> {
            UserDao.Credentials current = snapshot == null ? null
                    : (resetEnabled ? users.findForPasswordChange(connection,snapshot.identity().userId(),true)
                        : users.findForAuthentication(connection, snapshot.identity().userId())).orElse(null);
            var latest = resetEnabled && current != null ? resets.find(connection,current.identity().userId()) : null;
            boolean activate = pendingMatches && latest != null && pending != null
                    && latest.requestId().equals(pending.requestId()) && latest.delivered()
                    && latest.expiresAt().isAfter(java.time.Instant.now()) && current.authVersion()==latest.version();
            boolean success = current != null && (passwordMatches || activate)
                    && users.matchesUsername(connection, current.identity().userId(), username)
                    && current.passwordHash().equals(snapshot.passwordHash())
                    && !current.deleted() && "ACTIVE".equals(current.identity().status());
            if(success && activate) {
                users.updatePassword(connection,current.identity().userId(),latest.hash());
                current=users.findForPasswordChange(connection,current.identity().userId(),true).orElseThrow();
            }
            Integer userId = current == null ? null : current.identity().userId();
            logins.insert(connection, userId, username, remoteAddress, success);
            return success ? new VerifiedAccount(current.identity(), current.authVersion(),activate) : null;
        });
        if (identity == null) {
            throw new AuthenticationException(AuthenticationException.Code.INVALID_CREDENTIALS,
                    "Thông tin đăng nhập không hợp lệ.", Map.of());
        }
        return identity;
    }

    private static boolean matchesPassword(String password, String hash) {
        if (!BCRYPT_HASH.matcher(hash).matches()) {
            BCrypt.checkpw(password, DUMMY_HASH);
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException invalidStoredHash) {
            BCrypt.checkpw(password, DUMMY_HASH);
            return false;
        }
    }

    private static String validate(LoginRequest request) throws AuthenticationException {
        if (request == null) {
            throw new AuthenticationException(AuthenticationException.Code.VALIDATION_ERROR,
                    "Thông tin đăng nhập không hợp lệ.", Map.of("request", "Vui lòng cung cấp thông tin đăng nhập."));
        }
        Map<String, String> errors = new LinkedHashMap<>();
        String username = request.username() == null ? "" : request.username().strip();
        if (username.isBlank() || username.codePointCount(0, username.length()) > 50 || invalidUnicode(username)) {
            errors.put("username", "Vui lòng nhập tên đăng nhập hợp lệ.");
        }
        String password = request.password();
        if (password == null || password.isBlank() || invalidUnicode(password)
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            errors.put("password", "Vui lòng nhập mật khẩu hợp lệ, tối đa 72 byte UTF-8.");
        }
        if (!errors.isEmpty()) {
            throw new AuthenticationException(AuthenticationException.Code.VALIDATION_ERROR,
                    "Vui lòng kiểm tra thông tin đăng nhập.", errors);
        }
        return username;
    }

    private static boolean invalidUnicode(String value) {
        return value.codePoints().anyMatch(character -> character == 0
                || character >= Character.MIN_SURROGATE && character <= Character.MAX_SURROGATE);
    }
}
