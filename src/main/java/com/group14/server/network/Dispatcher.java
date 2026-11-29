package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.session.SessionRegistry;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Dinh tuyen action toi handler, kiem phien/trang thai tai khoan truoc moi lenh can xac thuc. */
public final class Dispatcher {
    /** Action duoc goi truoc khi dang nhap (contract muc 4). */
    public static final Set<String> PUBLIC_ACTIONS =
            Set.of("AUTH.REGISTER", "AUTH.LOGIN", "AUTH.RESET_PASSWORD", "SYSTEM.PING");

    @FunctionalInterface
    public interface Handler {
        /** Tra payload thanh cong; nem ProtocolException cho loi nghiep vu co ma. */
        JsonObject handle(ClientConnection connection, JsonObject payload) throws Exception;
    }

    @FunctionalInterface
    public interface AccountCheck {
        /** true neu tai khoan con ACTIVE, chua xoa. Doc tu DB moi request. */
        boolean isActive(int userId) throws Exception;
    }

    private final Map<String, Handler> handlers = new ConcurrentHashMap<>();
    private final SessionRegistry registry;
    private final AccountCheck accountCheck;

    public Dispatcher(SessionRegistry registry, AccountCheck accountCheck) {
        this.registry = registry;
        this.accountCheck = accountCheck;
    }

    public Dispatcher on(String action, Handler handler) {
        if (handlers.putIfAbsent(action, handler) != null) {
            throw new IllegalStateException("Action da dang ky: " + action);
        }
        return this;
    }

    public SessionRegistry registry() {
        return registry;
    }

    JsonObject dispatch(ClientConnection connection, String requestId, String action, JsonObject payload) {
        Handler handler = handlers.get(action);
        if (handler == null) {
            return Protocol.error(requestId, action, "UNKNOWN_ACTION", "Thao tác không được hỗ trợ.");
        }
        try {
            if (!PUBLIC_ACTIONS.contains(action)) {
                Integer userId = connection.userId();
                if (userId == null) {
                    return Protocol.error(requestId, action, "UNAUTHENTICATED", "Vui lòng đăng nhập.");
                }
                if (!accountCheck.isActive(userId)) {
                    registry.revoke(connection, "ACCOUNT_UNAVAILABLE");
                    return Protocol.error(requestId, action, "SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
                }
            }
            JsonObject result;
            if (action.startsWith("AUTH.")) {
                // AUTH va thay doi phien duoc tuan tu hoa theo ket noi (contract muc 2).
                synchronized (connection.authLock()) {
                    result = handler.handle(connection, payload);
                }
            } else {
                result = handler.handle(connection, payload);
            }
            return Protocol.ok(requestId, action, result);
        } catch (ProtocolException e) {
            return Protocol.error(requestId, action, e.code(), e.getMessage());
        } catch (Exception e) {
            System.err.println("[ERROR] requestId=" + requestId + " action=" + action + ": " + e);
            e.printStackTrace();
            return Protocol.error(requestId, action, "INTERNAL_ERROR", "Máy chủ gặp lỗi. Mã yêu cầu: " + requestId);
        }
    }
}
