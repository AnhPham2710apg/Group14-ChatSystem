package com.group14.server.services.group;

import com.group14.server.dao.ConversationDao;
import com.group14.server.dao.GroupDao;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.TreeSet;

public final class GroupService {
    public static final class Failure extends RuntimeException {
        private final String code;

        public Failure(String code, String message) {
            super(message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }

    private final JdbcDatabase db;
    private final GroupDao groups = new GroupDao();
    private final ConversationDao conversations = new ConversationDao();

    public GroupService(JdbcDatabase db) {
        this.db = db;
    }

    public GroupDao.Group create(int actor, String name, List<Integer> members, boolean encrypted) throws SQLException {
        return create(actor, null, name, members, encrypted);
    }

    public GroupDao.Group create(int actor, Long authVersion, String name, List<Integer> members,
            boolean encrypted) throws SQLException {
        String label = name(name);
        if (members == null || members.isEmpty() || members.size() > 100
                || members.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Danh sách thành viên không hợp lệ.");
        }
        var ids = new TreeSet<>(members);
        ids.remove(actor);
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Cần ít nhất một thành viên khác.");
        }
        ids.add(actor);
        if (encrypted) {
            throw new Failure("CONFLICT", "Chế độ mã hóa cần contract E01 và cấp khóa trước khi mở nhóm mã hóa.");
        }
        return db.inTransaction(connection -> {
            var locked = groups.lockAccounts(connection, ids);
            if (authVersion != null) {
                requireActor(locked.get(actor), authVersion, false);
            }
            if (locked.size() != ids.size() || locked.values().stream().anyMatch(account -> !account.available())) {
                throw new Failure("VALIDATION_ERROR", "Có thành viên không khả dụng.");
            }
            int groupId = groups.createGroup(connection, label, false);
            for (int id : ids) {
                groups.addMember(connection, groupId, id, id == actor ? "OWNER" : "MEMBER");
            }
            long conversationId = groups.createConversation(connection, groupId);
            for (int id : ids) {
                conversations.insertParticipant(connection, conversationId, id);
            }
            return groups.get(connection, groupId);
        });
    }

    public GroupDao.Group rename(int actor, int groupId, String name) throws SQLException {
        return rename(actor, null, groupId, name);
    }

    public GroupDao.Group rename(int actor, Long authVersion, int groupId, String name) throws SQLException {
        String label = name(name);
        return db.inTransaction(connection -> {
            requireActor(connection, actor, authVersion, false);
            if (!groups.lockGroup(connection, groupId) || !groups.member(connection, groupId, actor)) {
                throw new Failure("FORBIDDEN", "Nhóm không khả dụng hoặc không có quyền.");
            }
            groups.rename(connection, groupId, label);
            return groups.get(connection, groupId);
        });
    }

    public GroupDao.Detail detail(int actor, int groupId, boolean admin) throws SQLException {
        return detail(actor, null, groupId, admin);
    }

    public GroupDao.Detail detail(int actor, Long authVersion, int groupId, boolean admin) throws SQLException {
        return db.inTransaction(connection -> {
            requireActor(connection, actor, authVersion, admin);
            if (!groups.lockGroupForRead(connection, groupId)) {
                throw new Failure("NOT_FOUND", "Không tìm thấy nhóm.");
            }
            if (!admin && !groups.member(connection, groupId, actor)) {
                throw new Failure("FORBIDDEN", "Không có quyền xem nhóm.");
            }
            var group = groups.get(connection, groupId);
            if (group == null) {
                throw new Failure("NOT_FOUND", "Không tìm thấy nhóm.");
            }
            return new GroupDao.Detail(group, groups.members(connection, groupId));
        });
    }

    public GroupDao.Page list(int actor, boolean admin, String query, String sort, String cursor, int size)
            throws SQLException {
        return list(actor, null, admin, query, sort, cursor, size);
    }

    public GroupDao.Page list(int actor, Long authVersion, boolean admin, String query, String sort, String cursor,
            int size) throws SQLException {
        return db.inTransaction(connection -> {
            requireActor(connection, actor, authVersion, admin);
            return groups.list(connection, admin ? null : actor, query, sort, cursor, size);
        });
    }

    private void requireActor(Connection connection, int id, Long version, boolean admin) throws SQLException {
        requireActor(groups.lockAccounts(connection, List.of(id)).get(id), version, admin);
    }

    private static void requireActor(GroupDao.Account account, Long version, boolean admin) {
        if (version != null && (account == null || !account.available() || account.authVersion() != version)) {
            throw new Failure("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
        }
        if (account == null || !account.available()) {
            throw new Failure("FORBIDDEN", "Tài khoản không khả dụng.");
        }
        if (admin && !"ADMIN".equals(account.role())) {
            throw new Failure("FORBIDDEN", "Cần quyền quản trị.");
        }
    }

    private static String name(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Tên nhóm không hợp lệ.");
        }
        String stripped = value.strip();
        if (stripped.isEmpty() || stripped.codePointCount(0, stripped.length()) > 100 || stripped.indexOf(0) >= 0) {
            throw new IllegalArgumentException("Tên nhóm không hợp lệ.");
        }
        return stripped;
    }
}
