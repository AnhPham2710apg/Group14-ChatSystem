package com.group14.server.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.group14.common.protocol.EncryptedContent;
import com.group14.common.protocol.Protocol;
import com.group14.server.dao.MessageDao.Message;
import com.group14.server.persistence.JdbcDatabase;
import com.google.gson.JsonArray;
import com.group14.server.dao.MessageDao.Cursors;
import com.group14.server.services.chat.ConversationService.ConversationException;
import com.group14.server.services.chat.MessageHistoryService;
import com.group14.server.services.chat.SendMessageService;
import java.sql.SQLException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Ranh gioi JSON cho MESSAGES.* (contract muc 6) va event MESSAGE.CREATED / DELIVERY_CHANGED (muc 7). */
public final class MessageHandlers {
    private static final int MAX_CIPHERTEXT_BYTES = 4 * SendMessageService.MAX_CONTENT + 29;

    private MessageHandlers() {}

    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new SendMessageService(database);
        var history = new MessageHistoryService(database);
        dispatcher.on("MESSAGES.SEND", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, "conversationId", "clientMessageId", "content", "encryptedContent");
            boolean encrypted = payload.has("encryptedContent");
            if (encrypted == payload.has("content")) {
                throw new ProtocolException("VALIDATION_ERROR", "Cần đúng một trong content hoặc encryptedContent.");
            }
            long conversationId = positiveId(payload.get("conversationId"), "conversationId");
            UUID clientMessageId = uuid(payload.get("clientMessageId"));
            String content = encrypted ? null : string(payload.get("content"), "content");
            EncryptedContent frame = encrypted ? encryptedContent(payload.get("encryptedContent")) : null;
            SendMessageService.Sent sent;
            try {
                sent = service.send(proof.userId(), proof.authVersion(), conversationId, clientMessageId, content, frame);
            } catch (com.group14.server.services.chat.ChatAccess.Denied e) {
                throw new ProtocolException("SESSION_REVOKED", e.getMessage());
            } catch (ConversationException e) {
                throw new ProtocolException(e.code(), e.getMessage());
            } catch (SQLException e) {
                // Loi truoc/khi commit: khong bao thanh cong. Client gui lai cung clientMessageId la an toan.
                System.err.println("[ERROR] send message failed, SQLState=" + e.getSQLState());
                throw new ProtocolException("DEPENDENCY_UNAVAILABLE", "Chưa gửi được tin nhắn. Vui lòng thử lại.");
            }
            if (sent.created()) {
                publish(dispatcher, service, sent.message());
            }
            JsonObject result = new JsonObject();
            result.add("message", toJson(sent.message()));
            result.addProperty("duplicate", !sent.created());
            return result;
        });
        dispatcher.on("MESSAGES.LIST", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, "conversationId", "beforeMessageId", "afterMessageId", "pageSize");
            long conversationId = positiveId(payload.get("conversationId"), "conversationId");
            Long before = optionalId(payload, "beforeMessageId");
            Long after = optionalId(payload, "afterMessageId");
            Integer pageSize = optionalPageSize(payload);
            var page = call(() -> history.list(proof.userId(), proof.authVersion(), conversationId, before, after, pageSize));
            JsonArray items = new JsonArray();
            page.items().forEach(m -> items.add(toJson(m)));
            JsonObject result = new JsonObject();
            result.add("items", items);
            result.addProperty("hasMore", page.hasMore());
            result.addProperty("nextCursor", idString(page.nextCursor()));
            return result;
        });
        dispatcher.on("MESSAGES.SEARCH", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, "query", "conversationId", "cursor", "pageSize");
            String query = string(payload.get("query"), "query");
            Long conversationId = optionalId(payload, "conversationId");
            Long cursor = optionalId(payload, "cursor");
            Integer pageSize = optionalPageSize(payload);
            var page = call(() -> history.search(proof.userId(), proof.authVersion(), query, conversationId, cursor, pageSize));
            JsonArray items = new JsonArray();
            for (var hit : page.items()) {
                JsonObject o = new JsonObject();
                o.addProperty("conversationId", Long.toString(hit.conversationId()));
                o.addProperty("messageId", Long.toString(hit.messageId()));
                o.addProperty("senderUserId", hit.senderUserId());
                o.addProperty("snippet", hit.snippet());
                o.addProperty("createdAt", hit.createdAt().toInstant().toString());
                items.add(o);
            }
            JsonObject result = new JsonObject();
            result.add("items", items);
            result.addProperty("hasMore", page.hasMore());
            result.addProperty("nextCursor", idString(page.nextCursor()));
            return result;
        });
        dispatcher.on("MESSAGES.AROUND", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, "conversationId", "messageId", "pageSize");
            long conversationId = positiveId(payload.get("conversationId"), "conversationId");
            long messageId = positiveId(payload.get("messageId"), "messageId");
            Integer pageSize = optionalPageSize(payload);
            var around = call(() -> history.around(proof.userId(), proof.authVersion(), conversationId, messageId, pageSize));
            JsonArray items = new JsonArray();
            around.items().forEach(m -> items.add(toJson(m)));
            JsonObject result = new JsonObject();
            result.add("items", items);
            result.addProperty("olderCursor", idString(around.olderCursor()));
            result.addProperty("newerCursor", idString(around.newerCursor()));
            return result;
        });
        dispatcher.on("MESSAGES.HIDE", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, "conversationId", "messageIds");
            long conversationId = positiveId(payload.get("conversationId"), "conversationId");
            JsonElement raw = payload.get("messageIds");
            if (raw == null || !raw.isJsonArray()) {
                throw new ProtocolException("VALIDATION_ERROR", "messageIds phải là mảng.");
            }
            List<Long> ids = new java.util.ArrayList<>();
            for (JsonElement e : raw.getAsJsonArray()) ids.add(positiveId(e, "messageIds"));
            List<Long> hidden = call(() -> history.hide(proof.userId(), proof.authVersion(), conversationId, ids));
            JsonArray out = new JsonArray();
            hidden.forEach(id -> out.add(id.toString()));
            JsonObject result = new JsonObject();
            result.add("hiddenMessageIds", out);
            return result;
        });
        dispatcher.on("MESSAGES.CLEAR", (connection, payload) -> {
            var proof=connection.requireSession();
            only(payload, "conversationId", "throughMessageId");
            long conversationId = positiveId(payload.get("conversationId"), "conversationId");
            Long through = optionalId(payload, "throughMessageId");
            long cleared = call(() -> history.clear(proof.userId(), proof.authVersion(), conversationId, through));
            JsonObject result = new JsonObject();
            result.addProperty("clearedBeforeMessageId", Long.toString(cleared));
            return result;
        });
        dispatcher.on("MESSAGES.ACK_DELIVERED", (connection, payload) -> ack(dispatcher, history, connection, payload, false));
        dispatcher.on("MESSAGES.ACK_READ", (connection, payload) -> ack(dispatcher, history, connection, payload, true));
        return dispatcher;
    }

    private static EncryptedContent encryptedContent(JsonElement input) throws ProtocolException {
        if (!input.isJsonObject()) {
            throw invalidEncrypted("encryptedContent", "Cần một đối tượng.");
        }
        var fields = input.getAsJsonObject();
        only(fields, "ciphertext", "keyVersion", "senderDeviceId");
        var raw = fields.get("ciphertext");
        if (raw == null || !raw.isJsonPrimitive() || !raw.getAsJsonPrimitive().isString()) {
            throw invalidEncrypted("ciphertext", "Cần chuỗi Base64.");
        }
        String encoded = raw.getAsString();
        if (encoded.length() > 4 * ((MAX_CIPHERTEXT_BYTES + 2) / 3)) {
            throw invalidEncrypted("ciphertext", "Bản mã quá dài.");
        }
        byte[] frame;
        try {
            frame = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException invalid) {
            throw invalidEncrypted("ciphertext", "Cần chuỗi Base64 chuẩn.");
        }
        if (frame.length < 29 || frame.length > MAX_CIPHERTEXT_BYTES || frame[0] != 1
                || !Base64.getEncoder().encodeToString(frame).equals(encoded)) {
            throw invalidEncrypted("ciphertext", "Cần Base64 chuẩn của bản mã phiên bản 1, dài 29 đến 16029 byte.");
        }
        var rawVersion = fields.get("keyVersion");
        if (rawVersion == null || !rawVersion.isJsonPrimitive() || !rawVersion.getAsJsonPrimitive().isNumber()) {
            throw invalidEncrypted("keyVersion", "Cần số nguyên dương.");
        }
        int keyVersion;
        try {
            keyVersion = rawVersion.getAsBigDecimal().intValueExact();
        } catch (ArithmeticException | NumberFormatException invalid) {
            throw invalidEncrypted("keyVersion", "Cần số nguyên dương.");
        }
        if (keyVersion <= 0) throw invalidEncrypted("keyVersion", "Cần số nguyên dương.");
        return new EncryptedContent(frame, keyVersion, KeyFields.uuid(fields, "senderDeviceId"));
    }

    private static ProtocolException invalidEncrypted(String field, String message) {
        return new ProtocolException("VALIDATION_ERROR", "Dữ liệu tin mã hóa không hợp lệ.", Map.of(field, message));
    }

    /** Client chi ACK tin da nhan/hien thi. Doi con tro thi bao cho participant (ke ca socket khac cua actor). */
    private static JsonObject ack(Dispatcher dispatcher, MessageHistoryService history, ClientConnection connection,
            JsonObject payload, boolean read) throws ProtocolException {
        only(payload, "conversationId", "messageId");
        long conversationId = positiveId(payload.get("conversationId"), "conversationId");
        long messageId = positiveId(payload.get("messageId"), "messageId");
        var proof=connection.requireSession();
        int actor = proof.userId();
        Cursors cursors = call(() -> history.ack(actor, proof.authVersion(), conversationId, messageId, read));
        JsonObject result = new JsonObject();
        if (read) result.addProperty("lastReadMessageId", idString(cursors.lastRead()));
        result.addProperty("lastDeliveredMessageId", idString(cursors.lastDelivered()));
        if (cursors.changed()) {
            JsonObject event = new JsonObject();
            event.addProperty("conversationId", Long.toString(conversationId));
            event.addProperty("userId", actor);
            event.addProperty("lastReadMessageId", idString(cursors.lastRead()));
            event.addProperty("lastDeliveredMessageId", idString(cursors.lastDelivered()));
            try {
                broadcast(dispatcher, history.currentParticipants(conversationId), Protocol.event("MESSAGE.DELIVERY_CHANGED", event));
            } catch (SQLException e) {
                System.err.println("[WARN] MESSAGE.DELIVERY_CHANGED not published, SQLState=" + e.getSQLState());
            }
        }
        return result;
    }

    private static void broadcast(Dispatcher dispatcher, List<Integer> users, JsonObject event) {
        for (int userId : users) {
            for (ClientConnection c : dispatcher.registry().connectionsOf(userId)) {
                try{if(dispatcher.validSession(c))c.send(event);}catch(Exception failure){System.err.println("[WARN] Message event session check failed; event skipped.");}
            }
        }
    }

    private static String idString(Long id) {
        return id == null ? null : id.toString();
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
            System.err.println("[ERROR] message DB access failed, SQLState=" + e.getSQLState());
            throw new ProtocolException("DEPENDENCY_UNAVAILABLE", "Không thể tải tin nhắn. Vui lòng thử lại.");
        }
    }

    private static void only(JsonObject payload, String... allowed) throws ProtocolException {
        if (!Set.of(allowed).containsAll(payload.keySet())) {
            throw new ProtocolException("VALIDATION_ERROR", "Yêu cầu chứa trường không được phép.");
        }
    }

    private static Long optionalId(JsonObject payload, String field) throws ProtocolException {
        JsonElement v = payload.get(field);
        return v == null || v.isJsonNull() ? null : positiveId(v, field);
    }

    private static Integer optionalPageSize(JsonObject payload) throws ProtocolException {
        JsonElement v = payload.get("pageSize");
        if (v == null || v.isJsonNull()) return null;
        if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
            double d = v.getAsDouble();
            if (d == Math.rint(d) && d >= 1 && d <= Integer.MAX_VALUE) return (int) d;
        }
        throw new ProtocolException("VALIDATION_ERROR", "pageSize phải là số nguyên dương.");
    }

    /**
     * Sau commit. Loi doc nguoi nhan khong lam hong ket qua gui: tin da luu, client tai lai se thay.
     * ponytail: phat tu luong handler, hai tin gui song song co the toi client khac thu tu; client sap theo messageId.
     */
    private static void publish(Dispatcher dispatcher, SendMessageService service, Message message) {
        JsonObject payload = new JsonObject();
        payload.addProperty("conversationId", Long.toString(message.conversationId()));
        payload.add("message", toJson(message));
        JsonObject event = Protocol.event("MESSAGE.CREATED", payload);
        try {
            broadcast(dispatcher, service.recipients(message), event);
        } catch (SQLException e) {
            System.err.println("[WARN] MESSAGE.CREATED not published, SQLState=" + e.getSQLState());
        }
    }

    static JsonObject toJson(Message m) {
        JsonObject o = new JsonObject();
        o.addProperty("messageId", Long.toString(m.messageId()));
        o.addProperty("conversationId", Long.toString(m.conversationId()));
        o.addProperty("senderUserId", m.senderUserId());
        o.addProperty("clientMessageId", m.clientMessageId() == null ? null : m.clientMessageId().toString());
        o.addProperty("encrypted", m.encrypted());
        o.addProperty("content", m.content());
        if (m.encryptedContent() != null) {
            EncryptedContent frame = m.encryptedContent();
            var data = new JsonObject();
            data.addProperty("ciphertext", Base64.getEncoder().encodeToString(frame.ciphertext()));
            data.addProperty("keyVersion", frame.keyVersion());
            data.addProperty("senderDeviceId", frame.senderDeviceId() == null ? null : frame.senderDeviceId().toString());
            o.add("encryptedContent", data);
        }
        o.addProperty("createdAt", m.createdAt().toInstant().toString());
        return o;
    }

    private static long positiveId(JsonElement v, String field) throws ProtocolException {
        if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
            String s = v.getAsString();
            if (s.matches("[1-9][0-9]{0,18}")) {
                try {
                    return Long.parseLong(s);
                } catch (NumberFormatException ignored) {
                    // vuot long: roi xuong loi chung
                }
            }
        }
        throw new ProtocolException("VALIDATION_ERROR", field + " phải là chuỗi số nguyên dương.");
    }

    private static UUID uuid(JsonElement v) throws ProtocolException {
        if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
            String s = v.getAsString();
            try {
                UUID id = UUID.fromString(s);
                // fromString nhan ca dang rut gon "1-1-1-1-1": chi nhan dang chuan 36 ky tu.
                if (id.toString().equalsIgnoreCase(s)) return id;
            } catch (IllegalArgumentException ignored) {
                // roi xuong loi chung
            }
        }
        throw new ProtocolException("VALIDATION_ERROR", "clientMessageId phải là UUID.");
    }

    private static String string(JsonElement v, String field) throws ProtocolException {
        if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
            return v.getAsString();
        }
        throw new ProtocolException("VALIDATION_ERROR", field + " phải là chuỗi.");
    }
}
