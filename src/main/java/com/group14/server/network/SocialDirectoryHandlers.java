package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.models.SocialDirectory.Kind;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.*;
import java.util.Set;

/** Protocol/registry adapter; SQL and business visibility stay in DAO/service. */
public final class SocialDirectoryHandlers {
    private SocialDirectoryHandlers() {}
    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new SocialDirectoryService(database);
        register(dispatcher,service,"USERS.SEARCH",Kind.USERS);
        register(dispatcher,service,"FRIENDS.LIST",Kind.FRIENDS);
        register(dispatcher,service,"FRIEND_REQUESTS.LIST",Kind.REQUESTS);
        return dispatcher;
    }
    private static void register(Dispatcher dispatcher, SocialDirectoryService service, String action, Kind kind) {
        dispatcher.on(action,(connection,payload) -> {
            Set<String> fields = kind == Kind.FRIENDS ? Set.of("query","cursor","pageSize","onlineOnly") : Set.of("query","cursor","pageSize");
            if (!fields.containsAll(payload.keySet())) throw invalid();
            Integer actor = connection.userId();
            if (actor == null) throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập.");
            try {
                var page = service.list(actor,connection.authVersion(),kind,text(payload,"query"),online(payload),
                        text(payload,"cursor"),size(payload),dispatcher.registry().authenticatedVersions());
                return Protocol.GSON.toJsonTree(page).getAsJsonObject();
            } catch (SocialDirectoryException e) {
                if (e.code() == SocialDirectoryException.Code.SESSION_REVOKED)
                    dispatcher.registry().revoke(connection,"ACCOUNT_UNAVAILABLE");
                throw new ProtocolException(e.code().name(),e.getMessage());
            }
        });
    }
    private static ProtocolException invalid() { return new ProtocolException("VALIDATION_ERROR","Bộ lọc hoặc phân trang không hợp lệ."); }
    private static String text(JsonObject payload, String key) throws ProtocolException {
        var value = payload.get(key);
        if (value == null || value.isJsonNull()) return null;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw invalid();
        return value.getAsString();
    }
    private static boolean online(JsonObject payload) throws ProtocolException {
        var value = payload.get("onlineOnly");
        if (value == null) return false;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) throw invalid();
        return value.getAsBoolean();
    }
    private static int size(JsonObject payload) throws ProtocolException {
        var value = payload.get("pageSize");
        if (value == null) return 50;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || !value.getAsString().matches("[1-9][0-9]{0,2}")) throw invalid();
        int size = value.getAsInt();
        if (size > 100) throw invalid();
        return size;
    }
}
