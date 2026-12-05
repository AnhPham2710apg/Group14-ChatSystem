package com.group14.server.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.group14.server.dao.ConversationDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.ConversationService;
import com.group14.server.services.chat.ConversationService.ConversationException;
import java.sql.SQLException;
import java.util.Set;

/** Ranh gioi JSON cho CONVERSATIONS.LIST / OPEN_DIRECT (contract muc 6). Actor lay tu session. */
public final class ConversationHandlers {
    private ConversationHandlers() {}

    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new ConversationService(database);
        dispatcher.on("CONVERSATIONS.OPEN_DIRECT", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, Set.of("targetUserId"));
            int target = positiveInt(payload, "targetUserId");
            JsonObject result = new JsonObject();
            result.addProperty("conversationId", Long.toString(call(() -> service.openDirect(proof.userId(), proof.authVersion(), target))));
            return result;
        });
        dispatcher.on("CONVERSATIONS.LIST", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, Set.of("cursor", "pageSize"));
            String cursor = optionalString(payload, "cursor");
            Integer pageSize = payload.has("pageSize") && !payload.get("pageSize").isJsonNull()
                    ? positiveInt(payload, "pageSize") : null;
            var page = call(() -> service.list(proof.userId(), proof.authVersion(), cursor, pageSize));
            JsonArray items = new JsonArray();
            page.items().forEach(s -> items.add(toJson(s)));
            JsonObject result = new JsonObject();
            result.add("items", items);
            result.addProperty("hasMore", page.hasMore());
            result.addProperty("nextCursor", page.nextCursor());
            return result;
        });
        return dispatcher;
    }

    private static JsonObject toJson(ConversationDao.Summary s) {
        JsonObject o = new JsonObject();
        o.addProperty("conversationId", Long.toString(s.conversationId()));
        o.addProperty("type", s.type());
        o.addProperty("title", s.title());
        o.addProperty("groupId", s.groupId());
        if (s.peerUserId() != null) {
            JsonObject peer = new JsonObject();
            peer.addProperty("userId", s.peerUserId());
            peer.addProperty("username", s.peerUsername());
            peer.addProperty("fullName", s.title());
            o.add("peer", peer);
        }
        o.addProperty("lastReadMessageId", s.lastReadMessageId() == null ? null : s.lastReadMessageId().toString());
        o.addProperty("lastDeliveredMessageId",
                s.lastDeliveredMessageId() == null ? null : s.lastDeliveredMessageId().toString());
        o.addProperty("unreadCount", s.unreadCount());
        var last = s.lastMessage();
        if (last != null) {
            JsonObject m = new JsonObject();
            m.addProperty("messageId", Long.toString(last.messageId()));
            m.addProperty("senderUserId", last.senderUserId());
            m.addProperty("encrypted", last.encrypted());
            m.addProperty("preview", last.preview());
            m.addProperty("createdAt", last.createdAt().toInstant().toString());
            o.add("lastMessage", m);
        } else {
            o.add("lastMessage", null);
        }
        return o;
    }

    private interface Work<T> {
        T run() throws SQLException, ConversationException;
    }

    private static <T> T call(Work<T> work) throws ProtocolException {
        try {
            return work.run();
        } catch (com.group14.server.services.chat.ChatAccess.Denied e) {
                throw new ProtocolException("SESSION_REVOKED", e.getMessage());
            } catch (ConversationException e) {
            throw new ProtocolException(e.code(), e.getMessage());
        } catch (SQLException e) {
            System.err.println("[ERROR] conversation DB access failed, SQLState=" + e.getSQLState());
            throw new ProtocolException("DEPENDENCY_UNAVAILABLE", "Không thể tải hội thoại. Vui lòng thử lại.");
        }
    }

    private static void only(JsonObject payload, Set<String> allowed) throws ProtocolException {
        if (!allowed.containsAll(payload.keySet())) {
            throw new ProtocolException("VALIDATION_ERROR", "Yêu cầu chứa trường không được phép.");
        }
    }

    private static int positiveInt(JsonObject payload, String field) throws ProtocolException {
        JsonElement v = payload.get(field);
        if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
            double d = v.getAsDouble();
            if (d == Math.rint(d) && d >= 1 && d <= Integer.MAX_VALUE) {
                return (int) d;
            }
        }
        throw new ProtocolException("VALIDATION_ERROR", field + " phải là số nguyên dương.");
    }

    private static String optionalString(JsonObject payload, String field) throws ProtocolException {
        JsonElement v = payload.get(field);
        if (v == null || v.isJsonNull()) return null;
        if (!v.isJsonPrimitive() || !v.getAsJsonPrimitive().isString()) {
            throw new ProtocolException("VALIDATION_ERROR", field + " phải là chuỗi.");
        }
        return v.getAsString();
    }
}
