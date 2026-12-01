package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.ActivityService;
import com.group14.server.services.account.SpamService;
import com.group14.server.services.admin.AdminService.Failure;
import java.util.Set;
import java.util.UUID;

public final class ActivitySpamHandlers {
    private ActivitySpamHandlers() {}

    public static void install(Dispatcher dispatcher, JdbcDatabase database) {
        var activity = new ActivityService(database);
        var spam = new SpamService(database);
        dispatcher.on("APP.OPEN", (connection, payload) -> {
            int actor = actor(connection);
            try {
                only(payload, "launchId");
                String launchId = text(payload, "launchId");
                if (launchId == null) {
                    throw new IllegalArgumentException("Thiếu mã lượt mở ứng dụng.");
                }
                UUID id = UUID.fromString(launchId);
                if (!id.toString().equalsIgnoreCase(launchId)) {
                    throw new IllegalArgumentException("Mã lượt mở ứng dụng không hợp lệ.");
                }
                if (!activity.recordOpen(actor, connection.authVersion(), id, connection.acceptedAt())) {
                    throw new ProtocolException("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
                }
                var result = new JsonObject();
                result.addProperty("recorded", true);
                return result;
            } catch (IllegalArgumentException invalid) {
                throw new ProtocolException("VALIDATION_ERROR", "Mã lượt mở ứng dụng không hợp lệ.");
            }
        });
        dispatcher.on("SPAM.SUBMIT", (connection, payload) -> {
            int actor = actor(connection);
            try {
                only(payload, "targetUserId", "reasonCode", "reasonDetail");
                var target = payload.get("targetUserId");
                if (target == null || !target.isJsonPrimitive() || !target.getAsJsonPrimitive().isNumber()) {
                    throw new IllegalArgumentException("Tài khoản được báo cáo không hợp lệ.");
                }
                int id = target.getAsBigDecimal().intValueExact();
                if (id <= 0) {
                    throw new IllegalArgumentException("Tài khoản được báo cáo không hợp lệ.");
                }
                var result = new JsonObject();
                result.addProperty("reportId", spam.submit(actor, connection.authVersion(), id,
                        text(payload, "reasonCode"), text(payload, "reasonDetail")));
                return result;
            } catch (Failure failure) {
                throw new ProtocolException(failure.code(), failure.getMessage());
            } catch (ArithmeticException | IllegalArgumentException invalid) {
                throw new ProtocolException("VALIDATION_ERROR", "Thông tin báo cáo không hợp lệ.");
            }
        });
    }

    private static int actor(ClientConnection connection) throws ProtocolException {
        Integer actor = connection.userId();
        if (actor == null) {
            throw new ProtocolException("UNAUTHENTICATED", "Vui lòng đăng nhập.");
        }
        return actor;
    }

    private static void only(JsonObject payload, String... keys) {
        if (!Set.of(keys).containsAll(payload.keySet())) {
            throw new IllegalArgumentException("Trường không được phép.");
        }
    }

    private static String text(JsonObject payload, String key) {
        var value = payload.get(key);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Dữ liệu không hợp lệ.");
        }
        return value.getAsString();
    }
}
