package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

/** Actor comes from the authenticated socket; no target ID or version is accepted from JSON. */
public final class PasswordHandlers {
    private PasswordHandlers() {}
    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new PasswordChangeService(database);
        var limiter = new AuthRateLimiter();
        dispatcher.on("ACCOUNT.CHANGE_PASSWORD", (connection, payload) -> {
            limiter.acquire(connection.socket().getInetAddress());
            if (!Set.of("currentPassword", "newPassword").containsAll(payload.keySet()))
                throw new ProtocolException("VALIDATION_ERROR", "Yêu cầu chứa trường không được phép.");
            Integer actor = connection.userId();
            if (actor == null) throw new ProtocolException("UNAUTHENTICATED", "Vui lòng đăng nhập.");
            try {
                long version = service.change(actor, connection.authVersion(),
                        new PasswordChangeRequest(text(payload, "currentPassword"), text(payload, "newPassword")));
                // change() has committed. DB version guard also rejects sessions that miss this event.
                dispatcher.registry().revokeOlderThan(actor, version, "PASSWORD_CHANGED");
                var result = new JsonObject(); result.addProperty("changed", true); return result;
            } catch (PasswordChangeException e) {
                if (e.code() == PasswordChangeException.Code.SESSION_REVOKED)
                    dispatcher.registry().revoke(connection, "ACCOUNT_UNAVAILABLE");
                throw new ProtocolException(e.code().name(), e.getMessage(), e.fieldErrors());
            } catch (SQLException e) {
                System.err.println("[ERROR] password DB access failed, SQLState=" + e.getSQLState());
                throw new ProtocolException("DEPENDENCY_UNAVAILABLE", "Không thể đổi mật khẩu. Vui lòng thử lại.");
            }
        });
        return dispatcher;
    }
    private static String text(JsonObject payload, String name) throws ProtocolException {
        var value = payload.get(name);
        if (value == null || value.isJsonNull()) return null;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
            throw new ProtocolException("VALIDATION_ERROR", "Dữ liệu nhập không hợp lệ.", Map.of(name, "Trường này cần là chuỗi."));
        return value.getAsString();
    }
}
