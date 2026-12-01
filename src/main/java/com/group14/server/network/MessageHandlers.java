package com.group14.server.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.dao.MessageDao.Message;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.ConversationService.ConversationException;
import com.group14.server.services.chat.SendMessageService;
import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;

/** Ranh gioi JSON cho MESSAGES.SEND (contract muc 6) va event MESSAGE.CREATED (muc 7). */
public final class MessageHandlers {
    private MessageHandlers() {}

    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new SendMessageService(database);
        dispatcher.on("MESSAGES.SEND", (connection, payload) -> {
            if (!Set.of("conversationId", "clientMessageId", "content", "encryptedContent").containsAll(payload.keySet())) {
                throw new ProtocolException("VALIDATION_ERROR", "Yêu cầu chứa trường không được phép.");
            }
            if (payload.has("encryptedContent")) {
                throw new ProtocolException("VALIDATION_ERROR", "Hội thoại này không hỗ trợ tin mã hóa.");
            }
            long conversationId = positiveId(payload.get("conversationId"));
            UUID clientMessageId = uuid(payload.get("clientMessageId"));
            String content = string(payload.get("content"));
            SendMessageService.Sent sent;
            try {
                sent = service.send(connection.userId(), conversationId, clientMessageId, content);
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
        return dispatcher;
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
            for (int userId : service.recipients(message)) {
                for (ClientConnection c : dispatcher.registry().connectionsOf(userId)) {
                    c.send(event);
                }
            }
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
        o.addProperty("createdAt", m.createdAt().toInstant().toString());
        return o;
    }

    private static long positiveId(JsonElement v) throws ProtocolException {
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
        throw new ProtocolException("VALIDATION_ERROR", "conversationId phải là chuỗi số nguyên dương.");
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

    private static String string(JsonElement v) throws ProtocolException {
        if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
            return v.getAsString();
        }
        throw new ProtocolException("VALIDATION_ERROR", "content phải là chuỗi.");
    }
}
