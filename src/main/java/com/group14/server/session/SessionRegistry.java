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
 * ben khoa/doi mat khau commit truoc roi moi goi revokeOlderThan voi version da commit.
 * Moi thay doi (bind/unbind/revoke) tuan tu hoa tren registry: tap ket noi cua mot user khong bi
 * go giua luc bind lay ra va them vao.
 * ponytail: mot khoa chung cho moi user; tach khoa theo userId neu dang nhap/dang xuat thanh nut that.
 */
public final class SessionRegistry {
    private final Map<Integer, Set<ClientConnection>> byUser = new ConcurrentHashMap<>();
    private java.util.function.IntConsumer membershipChanged = ignored -> {};

    /** Hook must only enqueue work: registry locks must never wait for SQL or network I/O. */
    public synchronized void onMembershipChange(java.util.function.IntConsumer listener) {
        membershipChanged = java.util.Objects.requireNonNull(listener);
    }

    /** Gan actor cho ket noi. false neu ket noi da co actor (handler LOGIN tra CONFLICT). */
    public synchronized boolean bind(int userId, String role, ClientConnection connection) {
        return bind(userId, role, 0, connection);
    }

    public synchronized boolean bind(int userId, String role, long authVersion, ClientConnection connection) {
        // close() sets closed before waiting for this registry lock to unbind.
        if (!connection.attach(userId, role, authVersion)) {
            return false;
        }
        boolean first = !byUser.containsKey(userId);
        byUser.computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet()).add(connection);
        if(first) membershipChanged.accept(userId);
        return true;
    }

    /** Go ket noi khoi registry (logout hoac dong socket). */
    public synchronized void unbind(ClientConnection connection) {
        Integer userId = connection.detach();
        if (userId != null) {
            boolean existed = byUser.containsKey(userId);
            remove(userId, connection);
            if(existed && !byUser.containsKey(userId)) membershipChanged.accept(userId);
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
        membershipChanged.accept(userId);
        return set.size();
    }

    /** Revoke proofs older than a committed DB version; preserve fresh logins racing notification. */
    public synchronized int revokeOlderThan(int userId, long committedVersion, String reason) {
        if (committedVersion < 1) throw new IllegalArgumentException("Committed auth version is required.");
        Set<ClientConnection> set = byUser.get(userId);
        if (set == null) return 0;
        int count = 0;
        for (ClientConnection connection : List.copyOf(set)) {
            if (connection.authVersion() < committedVersion) {
                revoke(connection, reason); count++;
            }
        }
        return count;
    }

    public synchronized void revoke(ClientConnection connection, String reason) {
        unbind(connection);
        JsonObject payload = new JsonObject();
        payload.addProperty("reason", reason);
        payload.addProperty("revokedAt", Instant.now().toString());
        connection.send(Protocol.event("SESSION.REVOKED", payload));
    }

    /** Retain sessions bound with the newly committed version, including concurrent reset logins. */
    public synchronized void revokeOlder(int userId,long version,String reason) {
        revokeOlderThan(userId,version,reason);
    }

    public boolean isOnline(int userId) {
        return byUser.containsKey(userId);
    }

    /** Immutable proof snapshot for a directory query; the DAO rechecks DB state/version. */
    public synchronized Map<Integer, Set<Long>> authenticatedVersions() {
        Map<Integer, Set<Long>> result = new java.util.HashMap<>();
        byUser.forEach((id, connections) -> {
            Set<Long> versions = new java.util.HashSet<>();
            for (var connection : connections) {
                if (!connection.isClosed() && connection.authVersion() > 0) versions.add(connection.authVersion());
            }
            if (!versions.isEmpty()) result.put(id, Set.copyOf(versions));
        });
        return Map.copyOf(result);
    }

    public List<ClientConnection> connectionsOf(int userId) {
        Set<ClientConnection> set = byUser.get(userId);
        return set == null ? List.of() : List.copyOf(set);
    }
}
