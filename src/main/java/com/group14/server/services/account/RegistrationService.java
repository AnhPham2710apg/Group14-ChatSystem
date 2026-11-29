package com.group14.server.services.account;

import com.group14.server.dao.UserDao;
import com.group14.server.persistence.JdbcDatabase;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;
import org.postgresql.util.PSQLException;

public final class RegistrationService {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+",
            Pattern.UNICODE_CHARACTER_CLASS);
    private static final Set<String> GENDERS = Set.of("MALE", "FEMALE", "OTHER");
    private final JdbcDatabase database;
    private final Clock clock;
    private final UserDao users = new UserDao();

    public RegistrationService(JdbcDatabase database) {
        this(database, Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    public RegistrationService(JdbcDatabase database, Clock clock) {
        this.database = Objects.requireNonNull(database);
        this.clock = Objects.requireNonNull(clock);
    }

    public int register(RegistrationRequest request) throws RegistrationException, SQLException {
        if (request == null) {
            throw new RegistrationException(RegistrationException.Code.VALIDATION_ERROR,
                    "Thông tin đăng ký không hợp lệ.", Map.of("request", "Vui lòng cung cấp thông tin đăng ký."));
        }
        Map<String, String> errors = new LinkedHashMap<>();
        String username = requiredText(request.username(), "username", 50, errors);
        String fullName = requiredText(request.fullName(), "fullName", 100, errors);
        String email = requiredText(request.email(), "email", 100, errors);
        String address = optionalText(request.address(), "address", 255, errors);
        if (!EMAIL.matcher(email).matches()) {
            errors.put("email", "Vui lòng nhập email hợp lệ.");
        }
        String gender = request.gender() == null || request.gender().isBlank()
                ? "OTHER" : request.gender().trim().toUpperCase(Locale.ROOT);
        if (!GENDERS.contains(gender)) {
            errors.put("gender", "Giới tính không hợp lệ.");
        }
        if (request.dob() != null && request.dob().isAfter(LocalDate.now(clock))) {
            errors.put("dob", "Ngày sinh không được ở tương lai.");
        }
        String password = request.password();
        if (password == null || password.isBlank() || hasInvalidCharacters(password)) {
            errors.put("password", "Vui lòng nhập mật khẩu hợp lệ.");
        } else if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            errors.put("password", "Mật khẩu không được vượt quá 72 byte UTF-8 khi dùng BCrypt.");
        }
        if (!errors.isEmpty()) {
            throw new RegistrationException(RegistrationException.Code.VALIDATION_ERROR,
                    "Vui lòng kiểm tra thông tin đăng ký.", errors);
        }

        // Hash before opening a transaction so BCrypt does not occupy a DB connection.
        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt(12));
        var user = new UserDao.NewUser(username, passwordHash, fullName, email, address,
                request.dob(), gender);
        try {
            return database.inTransaction(connection -> users.insert(connection, user));
        } catch (SQLException failure) {
            if (failure instanceof PSQLException postgres && "23505".equals(failure.getSQLState())
                    && postgres.getServerErrorMessage() != null
                    && ("uq_a_username_ci".equals(postgres.getServerErrorMessage().getConstraint())
                        || "uq_a_email_ci".equals(postgres.getServerErrorMessage().getConstraint()))) {
                throw new RegistrationException(RegistrationException.Code.CONFLICT,
                        "Tên đăng nhập hoặc email đã được sử dụng.", Map.of());
            }
            throw failure;
        }
    }

    private static String requiredText(String value, String field, int maxLength, Map<String, String> errors) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isBlank()) {
            errors.put(field, "Thông tin này không được để trống.");
        } else {
            validateText(normalized, field, maxLength, errors);
        }
        return normalized;
    }

    private static String optionalText(String value, String field, int maxLength, Map<String, String> errors) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.strip();
        validateText(normalized, field, maxLength, errors);
        return normalized;
    }

    private static void validateText(String value, String field, int maxLength, Map<String, String> errors) {
        if (hasInvalidCharacters(value) || value.codePointCount(0, value.length()) > maxLength) {
            errors.put(field, "Thông tin vượt giới hạn hoặc chứa ký tự không hợp lệ.");
        }
    }

    private static boolean hasInvalidCharacters(String value) {
        return value.codePoints().anyMatch(character -> character == 0
                || character >= Character.MIN_SURROGATE && character <= Character.MAX_SURROGATE);
    }
}
