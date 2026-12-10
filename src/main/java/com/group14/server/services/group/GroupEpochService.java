package com.group14.server.services.group;

import com.group14.common.protocol.KeyProtocol.MineEnvelope;
import com.group14.common.protocol.KeyProtocol.Prepared;
import com.group14.server.dao.GroupDao;
import com.group14.server.dao.GroupEpochDao;
import com.group14.server.dao.GroupEpochDao.Recipient;
import com.group14.server.dao.GroupMembershipDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupMembershipService.Actor;
import com.group14.server.services.group.GroupService.Failure;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owns epoch preparation and publication. Clients do the key wrapping outside the transaction. */
public final class GroupEpochService {
    private final JdbcDatabase database;
    private final GroupDao groups = new GroupDao();
    private final GroupMembershipDao membership = new GroupMembershipDao();
    private final GroupEpochDao epochs = new GroupEpochDao();

    public record EncryptionChange(GroupDao.Group group, boolean changed) {}

    public record Pending(int version, List<Recipient> recipients) {}

    public record Envelope(byte[] encapsulatedKey, byte[] wrappedKey, byte[] signature) {
        public Envelope {
            if (encapsulatedKey.length != 32 || wrappedKey.length != 48 || signature.length != 64) {
                throw new IllegalArgumentException("Gói khóa nhóm không hợp lệ.");
            }
            encapsulatedKey = encapsulatedKey.clone();
            wrappedKey = wrappedKey.clone();
            signature = signature.clone();
        }

        @Override public byte[] encapsulatedKey() { return encapsulatedKey.clone(); }
        @Override public byte[] wrappedKey() { return wrappedKey.clone(); }
        @Override public byte[] signature() { return signature.clone(); }
    }

    public GroupEpochService(JdbcDatabase database) {
        this.database = database;
    }

    public boolean setEncryption(Actor actor, int groupId, boolean enabled) throws SQLException {
        return database.inTransaction(connection -> setEncryption(connection, actor, groupId, enabled));
    }

    public EncryptionChange setEncryptionGroup(Actor actor, int groupId, boolean enabled) throws SQLException {
        return database.inTransaction(connection -> {
            boolean changed = setEncryption(connection, actor, groupId, enabled);
            return new EncryptionChange(groups.get(connection, groupId), changed);
        });
    }

    private boolean setEncryption(Connection connection, Actor actor, int groupId, boolean enabled)
            throws SQLException {
        var group = lockOwner(connection, actor, groupId);
        if (group.encrypted() == enabled) {
            return false;
        }
        groups.setEncryption(connection, groupId, enabled);
        return true;
    }

    public Pending prepare(Actor actor, int groupId, UUID creatorDeviceId) throws SQLException {
        return prepareTransaction(connection -> prepare(connection, actor, groupId, creatorDeviceId));
    }

    public Prepared prepareDevices(Actor actor, int groupId, UUID creatorDeviceId) throws SQLException {
        return prepareTransaction(connection -> {
            var pending = prepare(connection, actor, groupId, creatorDeviceId);
            return new Prepared(pending.version(), epochs.snapshotDevices(connection, groupId, pending.version()));
        });
    }

    private <T> T prepareTransaction(JdbcDatabase.SqlWork<T> work) throws SQLException {
        for (int attempt = 1; ; attempt++) {
            try {
                return database.inTransaction(work);
            } catch (SQLException failure) {
                if (attempt == 3 || !"40001".equals(failure.getSQLState())) {
                    throw failure;
                }
            }
        }
    }

    private Pending prepare(Connection connection, Actor actor, int groupId, UUID creatorDeviceId)
            throws SQLException {
        // Snapshot foreign keys need user/device rows. Serialize device and
        // account changes before taking the group lock, in the usual user order.
        var ids = new HashSet<>(membership.roles(connection, groupId).keySet());
        ids.add(actor.userId());
        requireActor(membership.lockUsers(connection, ids, true).get(actor.userId()), actor);
        var group = lockOpenGroup(connection, actor, groupId, false);
        var roles = membership.roles(connection, groupId);
        if (!ids.containsAll(roles.keySet())) {
            throw new SQLException("Epoch recipient lock set changed", "40001");
        }
        requireOwner(roles.get(actor.userId()));
        requireEncrypted(group);
        var roster = epochs.eligibleRecipients(connection, groupId);
        if (creatorDeviceId == null || !roster.contains(new Recipient(actor.userId(), creatorDeviceId))) {
            throw new Failure("FORBIDDEN", "Thiết bị tạo khóa không còn hợp lệ.");
        }
        if (roster.stream().anyMatch(recipient -> recipient.deviceId() == null)) {
            throw new Failure("CONFLICT", "Thành viên chưa đăng ký đủ thiết bị nhận khóa.");
        }
        if (roster.size() > 100) {
            throw new Failure("CONFLICT", "Nhóm vượt quá 100 thiết bị nhận khóa.");
        }

        var previous = epochs.latest(connection, groupId);
        if (previous != null && "ACTIVE".equals(previous.state())) {
            throw new Failure("CONFLICT", "Nhóm đã có phiên bản khóa hiện tại.");
        }
        if (previous != null && "PENDING".equals(previous.state())
                && creatorDeviceId.equals(previous.creatorDeviceId())) {
            var snapshot = epochs.snapshot(connection, groupId, previous.version());
            if (roster.equals(snapshot)) {
                return new Pending(previous.version(), snapshot);
            }
        }
        if (previous != null && previous.version() == Integer.MAX_VALUE) {
            throw new Failure("CONFLICT", "Nhóm đã hết phiên bản khóa khả dụng.");
        }
        int version = previous == null ? 1 : previous.version() + 1;
        epochs.start(connection, groupId, version, creatorDeviceId, roster);
        return new Pending(version, roster);
    }

    /** Returns whether this transaction activated the epoch. */
    public boolean publish(Actor actor, int groupId, int version, UUID creatorDeviceId,
                           Map<UUID, Envelope> envelopes) throws SQLException {
        var submitted = Map.copyOf(envelopes);
        return database.inTransaction(connection -> {
            requireEncryptedOwner(connection, actor, groupId);
            var current = epochs.latest(connection, groupId);
            if (current == null || version != current.version() || "RETIRED".equals(current.state())) {
                throw new Failure("CONFLICT", "Phiên bản khóa đã thay đổi.");
            }
            var snapshot = epochs.snapshot(connection, groupId, version);
            if (!current.creatorDeviceId().equals(creatorDeviceId)
                    || !snapshot.contains(new Recipient(actor.userId(), creatorDeviceId))) {
                throw new Failure("FORBIDDEN", "Thiết bị tạo khóa không còn hợp lệ.");
            }
            if (!snapshot.equals(epochs.eligibleRecipients(connection, groupId))) {
                throw new Failure("CONFLICT", "Danh sách thiết bị nhận khóa đã thay đổi.");
            }
            var expected = new HashSet<UUID>();
            snapshot.forEach(recipient -> expected.add(recipient.deviceId()));
            if (!expected.equals(submitted.keySet())) {
                throw new Failure("CONFLICT", "Gói khóa phải khớp danh sách thiết bị của phiên bản hiện tại.");
            }
            boolean alreadyActive = "ACTIVE".equals(current.state());
            for (var recipient : snapshot) {
                var envelope = submitted.get(recipient.deviceId());
                if (alreadyActive) {
                    if (!epochs.matchesEnvelope(connection, groupId, version, recipient,
                            envelope.encapsulatedKey(), envelope.wrappedKey(), envelope.signature())) {
                        throw new Failure("CONFLICT", "Không thể thay gói khóa đã kích hoạt.");
                    }
                } else {
                    epochs.storeEnvelope(connection, groupId, version, recipient,
                            envelope.encapsulatedKey(), envelope.wrappedKey(), envelope.signature());
                }
            }
            if (!alreadyActive) {
                epochs.activate(connection, groupId, version);
            }
            return !alreadyActive;
        });
    }

    public List<MineEnvelope> mine(Actor actor, int groupId) throws SQLException {
        return database.inTransaction(connection -> {
            // PREPARE's recipient FK takes FOR KEY SHARE while holding the group lock.
            lockOpenMember(connection, actor, groupId, true);
            return epochs.mine(connection, groupId, actor.userId());
        });
    }

    /** Call in the G05 transaction before storing a new message, after checking an idempotent retry. */
    public void requireSendEpoch(Connection connection, Actor actor, int groupId, Integer version, UUID deviceId)
            throws SQLException {
        if (connection.getAutoCommit()) {
            throw new IllegalArgumentException("Group send requires a transaction.");
        }
        var group = lockOpenMember(connection, actor, groupId, false);
        if (!group.encrypted()) {
            if (version != null || deviceId != null) {
                throw new Failure("CONFLICT", "Nhóm đang dùng chế độ gửi tin thường.");
            }
            return;
        }
        if (version == null || version <= 0 || deviceId == null
                || !epochs.canSend(connection, groupId, version, new Recipient(actor.userId(), deviceId))) {
            throw new Failure("CONFLICT", "Cần khóa nhóm hiện tại trước khi gửi tin.");
        }
    }

    private void requireEncryptedOwner(Connection connection, Actor actor, int groupId) throws SQLException {
        requireEncrypted(lockOwner(connection, actor, groupId));
    }

    private static void requireEncrypted(GroupDao.Group group) {
        if (!group.encrypted()) {
            throw new Failure("CONFLICT", "Nhóm chưa bật mã hóa.");
        }
    }

    private GroupDao.Group lockOwner(Connection connection, Actor actor, int groupId) throws SQLException {
        var group = lockOpenMember(connection, actor, groupId, false);
        requireOwner(membership.roles(connection, groupId).get(actor.userId()));
        return group;
    }

    private static void requireOwner(String role) {
        if (!"OWNER".equals(role)) {
            throw new Failure("FORBIDDEN", "Chỉ chủ nhóm được thay đổi mã hóa nhóm.");
        }
    }

    private GroupDao.Group lockOpenMember(Connection connection, Actor actor, int groupId, boolean readOnly)
            throws SQLException {
        requireActor(membership.lockUsers(connection, List.of(actor.userId()), readOnly).get(actor.userId()),
                actor);
        return lockOpenGroup(connection, actor, groupId, readOnly);
    }

    private static void requireActor(GroupMembershipDao.Account account, Actor actor) {
        if (account == null || !account.active() || account.version() != actor.version()) {
            throw new Failure("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
        }
    }

    private GroupDao.Group lockOpenGroup(Connection connection, Actor actor, int groupId, boolean readOnly)
            throws SQLException {
        boolean locked = readOnly ? groups.lockGroupForRead(connection, groupId)
                : membership.lockGroup(connection, groupId);
        if (!locked || !groups.member(connection, groupId, actor.userId())) {
            throw new Failure("NOT_FOUND", "Không tìm thấy nhóm.");
        }
        var group = groups.get(connection, groupId);
        if (group == null || group.closedAt() != null) {
            throw new Failure("CONFLICT", "Nhóm đã đóng hoặc chưa có hội thoại.");
        }
        return group;
    }
}
