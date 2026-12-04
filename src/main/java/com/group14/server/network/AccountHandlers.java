package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;

/** JSON boundary only. Validation, hashing, transactions and authorization remain in services. */
public final class AccountHandlers {
    private AccountHandlers() {}

    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        return install(dispatcher,database,null);
    }
    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database, PasswordResetService reset) {
        var registration = new RegistrationService(database);
        var authentication = new AuthenticationService(database,reset != null);
        var access = new AccountAccessService(database);
        var limiter = new AuthRateLimiter();
        dispatcher.withSessionCheck(c -> access.isValid(c.userId(), c.role(), c.authVersion()));
        if(reset != null) dispatcher.on("AUTH.RESET_PASSWORD",(connection,payload) -> {
            limiter.acquire(connection.socket().getInetAddress());
            rejectExtra(payload,Set.of("username","email"));
            try { reset.request(text(payload,"username"),text(payload,"email")); }
            catch(IllegalArgumentException e) { throw new ProtocolException("VALIDATION_ERROR","Vui lòng kiểm tra tên đăng nhập và email."); }
            catch(SQLException e) { throw unavailable(); }
            var result=new JsonObject(); result.addProperty("accepted",true); return result;
        });
        dispatcher.on("AUTH.REGISTER", (connection, payload) -> {
            limiter.acquire(connection.socket().getInetAddress());
            rejectExtra(payload, Set.of("username", "password", "fullName", "email", "address", "dob", "gender"));
            try {
                String dob = text(payload, "dob");
                LocalDate birth;
                try { birth = dob == null || dob.isBlank() ? null : LocalDate.parse(dob); }
                catch (DateTimeParseException e) {
                    throw new ProtocolException("VALIDATION_ERROR", "Ngày sinh không hợp lệ.",
                            Map.of("dob", "Ngày sinh cần theo dạng yyyy-MM-dd."));
                }
                int id = registration.register(new RegistrationRequest(text(payload, "username"),
                        text(payload, "password"), text(payload, "fullName"), text(payload, "email"),
                        text(payload, "address"), birth, text(payload, "gender")));
                JsonObject result = new JsonObject();
                result.addProperty("userId", id);
                return result;
            } catch (RegistrationException e) {
                throw new ProtocolException(e.code().name(), e.getMessage(), e.fieldErrors());
            } catch (SQLException e) { throw unavailable(); }
        });
        dispatcher.on("AUTH.LOGIN", (connection, payload) -> {
            limiter.acquire(connection.socket().getInetAddress());
            if (connection.userId() != null) throw new ProtocolException("CONFLICT", "Vui lòng đăng xuất trước.");
            rejectExtra(payload, Set.of("username", "password"));
            try {
                var verified = authentication.authenticateVerified(new LoginRequest(text(payload, "username"),
                        text(payload, "password")), connection.socket().getInetAddress());
                var identity = verified.identity();
                if(verified.resetActivated()) dispatcher.registry().revokeOlderThan(identity.userId(),verified.authVersion(),"PASSWORD_CHANGED");
                if (!dispatcher.registry().bind(identity.userId(), identity.role(), verified.authVersion(), connection)) {
                    throw new ProtocolException("CONFLICT", "Không thể gắn phiên đăng nhập.");
                }
                // A change committed after authentication but before bind must invalidate this proof.
                try {
                    if (!access.isValid(connection.userId(), connection.role(), connection.authVersion())) {
                        dispatcher.registry().unbind(connection);
                        throw new ProtocolException("INVALID_CREDENTIALS", "Thông tin đăng nhập không hợp lệ.");
                    }
                } catch (SQLException e) {
                    dispatcher.registry().unbind(connection);
                    throw e;
                }
                JsonObject result = new JsonObject();
                result.add("user", Protocol.GSON.toJsonTree(identity));
                result.addProperty("sessionId", connection.sessionId());
                return result;
            } catch (AuthenticationException e) {
                throw new ProtocolException(e.code().name(), e.getMessage(), e.fieldErrors());
            } catch (SQLException e) { throw unavailable(); }
        });
        dispatcher.on("AUTH.LOGOUT", (connection, payload) -> {
            dispatcher.registry().unbind(connection);
            JsonObject result = new JsonObject();
            result.addProperty("loggedOut", true);
            return result;
        });
        return dispatcher;
    }

    private static ProtocolException unavailable() {
        return new ProtocolException("DEPENDENCY_UNAVAILABLE", "Không thể truy cập dữ liệu tài khoản. Vui lòng thử lại.");
    }

    private static String text(JsonObject payload, String field) throws ProtocolException {
        var value = payload.get(field);
        if (value == null || value.isJsonNull()) return null;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new ProtocolException("VALIDATION_ERROR", "Dữ liệu nhập không hợp lệ.",
                    Map.of(field, "Trường này cần là chuỗi."));
        }
        return value.getAsString();
    }

    private static void rejectExtra(JsonObject payload, Set<String> allowed) throws ProtocolException {
        if (!allowed.containsAll(payload.keySet())) {
            throw new ProtocolException("VALIDATION_ERROR", "Yêu cầu chứa trường không được phép.");
        }
    }
}
