package com.group14.server.services.group;

import com.group14.server.dao.GroupDao;
import com.group14.server.dao.GroupMembershipDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupService.Failure;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Keeps permissions and history boundaries in the same transaction as a membership change. */
public final class GroupMembershipService {
    public record Actor(int userId, long version) {}
    public record Change(String type, Integer departed, GroupDao.Detail detail) {}
    public record Departure(OffsetDateTime closedAt, Integer ownerId, boolean changed) {}

    private final JdbcDatabase database;
    private final GroupDao groups = new GroupDao();
    private final GroupMembershipDao membership = new GroupMembershipDao();

    public GroupMembershipService(JdbcDatabase database) {
        this.database = database;
    }

    public Change add(Actor actor, int groupId, List<Integer> users) throws SQLException {
        if (users.isEmpty() || users.size() > 100) {
            throw new IllegalArgumentException("Danh sách thành viên không hợp lệ.");
        }
        return mutate(actor, groupId, users, (connection, group, conversation, roles, accounts) -> {
            requireOpenMember(actor, group, roles);
            Set<Integer> additions = new TreeSet<>(users);
            additions.removeAll(roles.keySet());
            for (int user : additions) {
                requireAvailable(accounts, user, "Có thành viên không khả dụng.");
            }
            for (int user : additions) {
                membership.join(connection, groupId, conversation, user);
            }
            return changed(connection, groupId, additions.isEmpty() ? null : "MEMBERS_CHANGED", null);
        });
    }

    public Change remove(Actor actor, int groupId, int target) throws SQLException {
        if (target == actor.userId()) {
            throw new IllegalArgumentException("Dùng chức năng rời nhóm cho chính tài khoản của bạn.");
        }
        return mutate(actor, groupId, List.of(target), (connection, group, conversation, roles, accounts) -> {
            String actorRole = requireOpenMember(actor, group, roles);
            String targetRole = roles.get(target);
            if (!Set.of("OWNER", "ADMIN").contains(actorRole)
                    || "OWNER".equals(targetRole)
                    || ("ADMIN".equals(actorRole) && "ADMIN".equals(targetRole))) {
                throw new Failure("FORBIDDEN", "Không có quyền loại thành viên này.");
            }
            if (targetRole != null) {
                membership.depart(connection, groupId, conversation, target);
            }
            return changed(connection, groupId, targetRole == null ? null : "MEMBERS_CHANGED",
                    targetRole == null ? null : target);
        });
    }

    public Change setRole(Actor actor, int groupId, int target, String role) throws SQLException {
        if (target == actor.userId() || !("ADMIN".equals(role) || "MEMBER".equals(role))) {
            throw new IllegalArgumentException("Vai trò hoặc thành viên không hợp lệ.");
        }
        return mutate(actor, groupId, List.of(target), (connection, group, conversation, roles, accounts) -> {
            if (!"OWNER".equals(requireOpenMember(actor, group, roles))) {
                throw new Failure("FORBIDDEN", "Chỉ chủ nhóm được đổi quyền thành viên.");
            }
            String previous = roles.get(target);
            if (previous == null) {
                throw new Failure("NOT_FOUND", "Không tìm thấy thành viên trong nhóm.");
            }
            if (previous.equals(role)) {
                return changed(connection, groupId, null, null);
            }
            if ("ADMIN".equals(role)) {
                requireAvailable(accounts, target, "Tài khoản thành viên không khả dụng.");
            }
            membership.setRole(connection, groupId, target, role);
            return changed(connection, groupId, "ROLE_CHANGED", null);
        });
    }

    public Departure leave(Actor actor, int groupId, Integer successor) throws SQLException {
        if (successor != null && successor == actor.userId()) {
            throw new IllegalArgumentException("Vui lòng chọn một thành viên khác để kế nhiệm.");
        }
        return mutate(actor, groupId, successor == null ? List.of() : List.of(successor),
                (connection, group, conversation, roles, accounts) -> {
                    String actorRole = roles.get(actor.userId());
                    if (actorRole == null) {
                        if (!membership.isParticipant(connection, conversation, actor.userId())) {
                            throw new Failure("NOT_FOUND", "Không tìm thấy nhóm.");
                        }
                        return new Departure(null, null, false);
                    }
                    requireOpenMember(actor, group, roles);
                    if (successor != null && !"OWNER".equals(actorRole)) {
                        throw new Failure("FORBIDDEN", "Chỉ chủ nhóm được chỉ định người kế nhiệm.");
                    }
                    if ("OWNER".equals(actorRole)) {
                        if (successor != null) {
                            if (!roles.containsKey(successor)) {
                                throw new IllegalArgumentException("Người kế nhiệm phải là thành viên hiện tại.");
                            }
                            requireAvailable(accounts, successor, "Người kế nhiệm không khả dụng.");
                        }
                        membership.leaveAsOwner(connection, groupId, actor.userId(), successor);
                    } else {
                        membership.depart(connection, groupId, conversation, actor.userId());
                    }
                    return departure(connection, groupId, true);
                });
    }

    private Departure departure(Connection connection, int groupId, boolean changed) throws SQLException {
        Integer owner = membership.roles(connection, groupId).entrySet().stream()
                .filter(entry -> "OWNER".equals(entry.getValue()))
                .map(Map.Entry::getKey).findFirst().orElse(null);
        return new Departure(groups.get(connection, groupId).closedAt(), owner, changed);
    }

    private Change changed(Connection connection, int groupId, String type, Integer departed) throws SQLException {
        return new Change(type, departed, new GroupDao.Detail(
                groups.get(connection, groupId), groups.members(connection, groupId)));
    }

    private static String requireOpenMember(Actor actor, GroupDao.Group group, Map<Integer, String> roles) {
        String role = roles.get(actor.userId());
        if (role == null) {
            throw new Failure("FORBIDDEN", "Bạn không còn là thành viên của nhóm.");
        }
        if (group.closedAt() != null) {
            throw new Failure("CONFLICT", "Nhóm đã đóng.");
        }
        return role;
    }

    private static void requireAvailable(Map<Integer, GroupMembershipDao.Account> accounts, int user, String message) {
        var account = accounts.get(user);
        if (account == null || !account.active()) {
            throw new IllegalArgumentException(message);
        }
    }

    @FunctionalInterface
    private interface Work<T> {
        T apply(Connection connection, GroupDao.Group group, long conversation,
                Map<Integer, String> roles, Map<Integer, GroupMembershipDao.Account> accounts) throws SQLException;
    }

    private <T> T mutate(Actor actor, int groupId, Collection<Integer> extra, Work<T> work) throws SQLException {
        for (int attempt = 1; ; attempt++) {
            try {
                return database.inTransaction(connection -> {
                    var ids = new TreeSet<>(membership.roles(connection, groupId).keySet());
                    ids.add(actor.userId());
                    ids.addAll(extra);
                    var accounts = membership.lockUsers(connection, ids);
                    var account = accounts.get(actor.userId());
                    if (account == null || !account.active() || account.version() != actor.version()) {
                        throw new Failure("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
                    }
                    if (!membership.lockGroup(connection, groupId)) {
                        throw new Failure("NOT_FOUND", "Không tìm thấy nhóm.");
                    }
                    var roles = membership.roles(connection, groupId);
                    if (!ids.containsAll(roles.keySet())) {
                        throw new SQLException("Retry with the current membership lock set", "40001");
                    }
                    long conversation = membership.lockConversation(connection, groupId);
                    return work.apply(connection, groups.get(connection, groupId), conversation, roles, accounts);
                });
            } catch (SQLException failure) {
                if (attempt == 3 || !List.of("40001", "40P01").contains(
                        java.util.Objects.toString(failure.getSQLState(), ""))) {
                    throw failure;
                }
            }
        }
    }
}
