package com.group14.server.services.account;

import com.group14.server.dao.UserDao;
import com.group14.server.persistence.JdbcDatabase;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;

/** Verify outside DB locks, recheck credential/version under FOR UPDATE, return after commit. */
public final class PasswordChangeService {
    private static final Pattern HASH = Pattern.compile("\\$2a?\\$[0-9]{2}\\$[./A-Za-z0-9]{53}");
    private final JdbcDatabase database;
    private final UserDao users = new UserDao();
    public PasswordChangeService(JdbcDatabase database) { this.database = Objects.requireNonNull(database); }

    public void change(int actor, long authVersion, PasswordChangeRequest request) throws SQLException {
        validate(request);
        UserDao.Credentials snapshot;
        try (var connection = database.openConnection()) {
            snapshot = valid(users.findForPasswordChange(connection, actor, false).orElse(null), authVersion);
        }
        boolean matches = false;
        if (HASH.matcher(snapshot.passwordHash()).matches()) {
            try { matches = BCrypt.checkpw(request.currentPassword(), snapshot.passwordHash()); }
            catch (IllegalArgumentException ignored) { /* unsupported/malformed stored hash */ }
        }
        if (!matches) throw new PasswordChangeException(PasswordChangeException.Code.INVALID_CREDENTIALS,
                "Mật khẩu hiện tại không đúng.", Map.of("currentPassword", "Vui lòng kiểm tra mật khẩu hiện tại."));
        String replacement = BCrypt.hashpw(request.newPassword(), BCrypt.gensalt(12));
        database.inTransaction(connection -> {
            var current = valid(users.findForPasswordChange(connection, actor, true).orElse(null), authVersion);
            if (!current.passwordHash().equals(snapshot.passwordHash())) throw revoked();
            users.updatePassword(connection, actor, replacement);
            return null;
        });
    }

    private static UserDao.Credentials valid(UserDao.Credentials account, long version) {
        if (account == null || account.deleted() || !"ACTIVE".equals(account.identity().status())
                || account.authVersion() != version) throw revoked();
        return account;
    }
    private static PasswordChangeException revoked() {
        return new PasswordChangeException(PasswordChangeException.Code.SESSION_REVOKED,
                "Phiên đăng nhập đã kết thúc. Vui lòng đăng nhập lại.", Map.of());
    }
    private static void validate(PasswordChangeRequest request) {
        var errors = new LinkedHashMap<String, String>();
        if (request == null) throw new PasswordChangeException(PasswordChangeException.Code.VALIDATION_ERROR,
                "Thiếu thông tin đổi mật khẩu.", Map.of("request", "Vui lòng nhập thông tin."));
        password(request.currentPassword(), "currentPassword", errors);
        password(request.newPassword(), "newPassword", errors);
        if (request.currentPassword() != null && request.currentPassword().equals(request.newPassword()))
            errors.put("newPassword", "Mật khẩu mới phải khác mật khẩu hiện tại.");
        if (!errors.isEmpty()) throw new PasswordChangeException(PasswordChangeException.Code.VALIDATION_ERROR,
                "Vui lòng kiểm tra thông tin đổi mật khẩu.", errors);
    }
    private static void password(String value, String field, Map<String, String> errors) {
        if (value == null || value.isBlank() || value.getBytes(StandardCharsets.UTF_8).length > 72
                || value.codePoints().anyMatch(c -> c == 0 || c >= 0xD800 && c <= 0xDFFF))
            errors.put(field, "Mật khẩu cần có nội dung hợp lệ và tối đa 72 byte UTF-8.");
    }
}
