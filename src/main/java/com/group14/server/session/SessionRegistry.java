package com.group14.server.session;

import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.network.ClientConnection;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Anh xa userId toi cac ket noi da xac thuc (contract muc 4: mot tai khoan nhieu socket).
 * Thu tu ghep voi xac thuc/khoa tai khoan: bind sau commit roi kiem lai trang thai;
 * ben khoa/doi mat khau commit truoc roi moi goi revokeAll.
 */
public final class SessionRegistry {
    private final Map<Integer, Set<ClientConnection>> byUser = new ConcurrentHashMap<>();

    /** Gan actor cho ket noi. false neu ket noi da co actor (handler LOGIN tra CONFLICT). */
    public synchronized boolean bind(int userId, String role, ClientConnection connection) {
        return bind(userId, role, 0, connection);
    }

    public synchronized boolean bind(int userId, String role, long authVersion, ClientConnection connection) {
        if (!connection.attach(userId, role, authVersion)) {
            return false;
        }
        byUser.computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet()).add(connection);
        if (connection.isClosed()) {
            // Socket dong xen giua attach va add: duong dong da unbind truoc khi co trong set.
            connection.detach();
            remove(userId, connection);
        }
        return !connection.isClosed();
    }

    /** Go ket noi khoi registry (logout hoac dong socket). */
    public synchronized void unbind(ClientConnection connection) {
        Integer userId = connection.detach();
        if (userId != null) {
            remove(userId, connection);
        }
    }

    private void remove(int userId, ClientConnection connection) {
        byUser.computeIfPresent(userId, (id, set) -> {
            set.remove(connection);
            return set.isEmpty() ? null : set;
        });
    }

    /** Thu hoi moi phien cua user, gui SESSION.REVOKED. Goi sau khi thay doi tai khoan da commit. */
    public synchronized int revokeAll(int userId, String reason) {
        Set<ClientConnection> set = byUser.remove(userId);
        if (set == null) {
            return 0;
        }
        for (ClientConnection connection : set) {
            revoke(connection, reason);
        }
        return set.size();
    }

    public synchronized void revoke(ClientConnection connection, String reason) {
        unbind(connection);
        JsonObject payload = new JsonObject();
        payload.addProperty("reason", reason);
        payload.addProperty("revokedAt", Instant.now().toString());
        connection.send(Protocol.event("SESSION.REVOKED", payload));
    }

    public boolean isOnline(int userId) {
        return byUser.containsKey(userId);
    }

    public List<ClientConnection> connectionsOf(int userId) {
        Set<ClientConnection> set = byUser.get(userId);
        return set == null ? List.of() : List.copyOf(set);
    }
}
