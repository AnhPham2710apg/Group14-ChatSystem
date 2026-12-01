package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.session.SessionRegistry;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;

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
    private SessionCheck sessionCheck;

    @FunctionalInterface
    public interface SessionCheck { boolean isValid(ClientConnection connection) throws Exception; }

    /** Install the DB/version guard when wiring a production dispatcher. */
    public Dispatcher withSessionCheck(SessionCheck check) {
        this.sessionCheck = java.util.Objects.requireNonNull(check);
        return this;
    }

    public boolean validSession(ClientConnection connection) throws Exception {
        return connection.userId() != null && (sessionCheck == null
                ? accountCheck.isActive(connection.userId()) : sessionCheck.isValid(connection));
    }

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
        // Kiem phien va handler cung mot vung khoa: AUTH.* (khoa ghi) khong doi actor giua chung;
        // request thuong (khoa doc) van chay dong thoi voi nhau.
        Lock lock = connection.dispatchLock(action.startsWith("AUTH."));
        lock.lock();
        try {
            if (!PUBLIC_ACTIONS.contains(action)) {
                Integer userId = connection.userId();
                if (userId == null) {
                    return Protocol.error(requestId, action, "UNAUTHENTICATED", "Vui lòng đăng nhập.");
                }
                if (!validSession(connection)) {
                    registry.revoke(connection, "ACCOUNT_UNAVAILABLE");
                    return Protocol.error(requestId, action, "SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
                }
            }
            return Protocol.ok(requestId, action, handler.handle(connection, payload));
        } catch (ProtocolException e) {
            JsonObject result = Protocol.error(requestId, action, e.code(), e.getMessage());
            if (!e.fieldErrors().isEmpty()) {
                result.getAsJsonObject("error").add("fieldErrors", Protocol.GSON.toJsonTree(e.fieldErrors()));
            }
            return result;
        } catch (java.sql.SQLException e) {
            System.err.println("[ERROR] requestId=" + requestId + " database access failed, SQLState=" + e.getSQLState());
            return Protocol.error(requestId, action, "DEPENDENCY_UNAVAILABLE", "Không thể kiểm tra tài khoản. Vui lòng thử lại.");
        } catch (Exception e) {
            System.err.println("[ERROR] requestId=" + requestId + " action=" + action + ": " + e);
            e.printStackTrace();
            return Protocol.error(requestId, action, "INTERNAL_ERROR", "Máy chủ gặp lỗi. Mã yêu cầu: " + requestId);
        } finally {
            lock.unlock();
        }
    }
}
