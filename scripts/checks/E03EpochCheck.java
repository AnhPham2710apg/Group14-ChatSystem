import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupEpochService;
import com.group14.server.services.group.GroupEpochService.Envelope;
import com.group14.server.services.group.GroupMembershipService;
import com.group14.server.services.group.GroupMembershipService.Actor;
import com.group14.server.services.group.GroupService;
import com.group14.server.services.group.GroupService.Failure;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** PostgreSQL test for the G03/E03 transaction boundary. G05 does not run in this fixture. */
public final class E03EpochCheck {
    private static int checks;

    public static void main(String[] args) throws Exception {
        var db = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        var groups = new GroupService(db);
        var membership = new GroupMembershipService(db);
        var epochs = new GroupEpochService(db);
        var owner = actor(db, "anh.demo");
        var member = actor(db, "minh.demo");
        var newcomer = actor(db, "khoa.demo");
        int group = groups.create(owner.userId(), owner.version(), "Epoch check", List.of(member.userId()), false).groupId();
        checkSend(db, epochs, owner, group, null, null);
        expect("FORBIDDEN", () -> epochs.setEncryption(member, group, true));
        check(epochs.setEncryption(owner, group, true), "owner enables encryption");
        check(!epochs.setEncryption(owner, group, true), "retrying the same encryption state is a no-op");
        expect("CONFLICT", () -> checkSend(db, epochs, owner, group, null, null));

        UUID ownerDevice = register(db, owner.userId(), 1);
        expect("CONFLICT", () -> epochs.prepare(owner, group, ownerDevice));
        UUID memberDevice = register(db, member.userId(), 2);
        UUID newcomerDevice = register(db, newcomer.userId(), 3);
        expect("FORBIDDEN", () -> epochs.prepare(member, group, memberDevice));
        var first = epochs.prepare(owner, group, ownerDevice);
        check(first.version() == 1 && first.recipients().size() == 2, "pending snapshots current members");
        check(first.equals(epochs.prepare(owner, group, ownerDevice)), "repeated preparation preserves pending epoch");
        expect("CONFLICT", () -> checkSend(db, epochs, owner, group, first.version(), ownerDevice));
        expect("CONFLICT", () -> epochs.publish(owner, group, first.version(), ownerDevice, Map.of(ownerDevice, envelope(1))));
        check(state(db, group, first.version()).equals("PENDING"), "partial publication leaves epoch pending");
        var firstEnvelopes = Map.of(ownerDevice, envelope(1), memberDevice, envelope(2));
        epochs.publish(owner, group, first.version(), ownerDevice, firstEnvelopes);
        epochs.publish(owner, group, first.version(), ownerDevice, firstEnvelopes);
        check(state(db, group, first.version()).equals("ACTIVE"), "full publication activates and can be retried");
        expect("CONFLICT", () -> epochs.prepare(owner, group, ownerDevice));
        expect("CONFLICT", () -> epochs.publish(owner, group, first.version(), ownerDevice,
                Map.of(ownerDevice, envelope(4), memberDevice, envelope(2))));
        checkSend(db, epochs, member, group, first.version(), memberDevice);
        expect("CONFLICT", () -> checkSend(db, epochs, member, group, first.version(), ownerDevice));
        expect("NOT_FOUND", () -> checkSend(db, epochs, newcomer, group, first.version(), newcomerDevice));

        // A send guard takes the same row lock that G03 uses before a membership write.
        db.inTransaction(connection -> {
            epochs.requireSendEpoch(connection, member, group, first.version(), memberDevice);
            try (var other = db.openConnection(); var statement = other.prepareStatement(
                    "SELECT group_id FROM public.chat_groups WHERE group_id=? FOR UPDATE SKIP LOCKED")) {
                statement.setInt(1, group);
                try (var rows = statement.executeQuery()) {
                    check(!rows.next(), "the send transaction still holds the group lock");
                }
            }
            return null;
        });
        membership.remove(owner, group, member.userId());
        check(state(db, group, first.version()).equals("RETIRED"), "kick retires current epoch in the membership transaction");
        expect("CONFLICT", () -> checkSend(db, epochs, owner, group, first.version(), ownerDevice));
        membership.add(owner, group, List.of(newcomer.userId()));
        var next = epochs.prepare(owner, group, ownerDevice);
        check(next.version() == 2 && next.recipients().stream().noneMatch(r -> r.userId() == member.userId()),
                "new snapshot excludes departed member");
        check(envelopeCount(db, group, first.version(), newcomer.userId()) == 0,
                "new member has no stored envelope from before joining");
        epochs.publish(owner, group, next.version(), ownerDevice, Map.of(ownerDevice, envelope(5), newcomerDevice, envelope(6)));
        checkSend(db, epochs, newcomer, group, next.version(), newcomerDevice);
        expect("NOT_FOUND", () -> checkSend(db, epochs, member, group, next.version(), memberDevice));

        try {
            db.inTransaction(connection -> {
                try (var statement = connection.prepareStatement("DELETE FROM public.group_members WHERE group_id=? AND user_id=?")) {
                    statement.setInt(1, group);
                    statement.setInt(2, newcomer.userId());
                    statement.executeUpdate();
                }
                throw new SQLException("Force rollback after membership change", "P0001");
            });
            throw new AssertionError("rollback fixture returned success");
        } catch (SQLException rollback) {
            check("P0001".equals(rollback.getSQLState()) && state(db, group, next.version()).equals("ACTIVE"),
                    "rollback preserves membership and epoch together");
        }
        checkSend(db, epochs, newcomer, group, next.version(), newcomerDevice);
        update(db, "SELECT public.change_account_state(?,'LOCKED',false)", newcomer.userId());
        check(state(db, group, next.version()).equals("RETIRED"), "account lock retires current epoch without a membership delete");
        var afterLock = epochs.prepare(owner, group, ownerDevice);
        check(afterLock.recipients().size() == 1, "locked member is excluded from next snapshot");
        epochs.publish(owner, group, afterLock.version(), ownerDevice, Map.of(ownerDevice, envelope(7)));
        update(db, "UPDATE public.key_devices SET revoked_at=clock_timestamp() WHERE device_id=?", ownerDevice);
        check(state(db, group, afterLock.version()).equals("RETIRED"), "device revocation retires current epoch");
        expect("CONFLICT", () -> checkSend(db, epochs, owner, group, afterLock.version(), ownerDevice));
        UUID newOwnerDevice = register(db, owner.userId(), 4);
        var pending = epochs.prepare(owner, group, newOwnerDevice);
        update(db, "SELECT public.change_account_state(?,'ACTIVE',false)", newcomer.userId());
        check(state(db, group, pending.version()).equals("RETIRED"), "membership eligibility change also retires pending epoch");
        expect("CONFLICT", () -> epochs.publish(owner, group, pending.version(), newOwnerDevice,
                Map.of(newOwnerDevice, envelope(8))));
        var beforeDisable = epochs.prepare(owner, group, newOwnerDevice);
        epochs.publish(owner, group, beforeDisable.version(), newOwnerDevice,
                Map.of(newOwnerDevice, envelope(9), newcomerDevice, envelope(10)));
        check(epochs.setEncryption(owner, group, false), "owner disables encryption for future messages");
        check(state(db, group, beforeDisable.version()).equals("RETIRED"), "disabling encryption retires the previous epoch");
        check(envelopeCount(db, group, beforeDisable.version(), newcomer.userId()) == 1,
                "disabling encryption preserves historical envelopes");
        checkSend(db, epochs, owner, group, null, null);
        expect("CONFLICT", () -> checkSend(db, epochs, owner, group, beforeDisable.version(), newOwnerDevice));
        System.out.println("PASS E03 group epoch lifecycle: " + checks + " checks");
    }

    private static void checkSend(JdbcDatabase db, GroupEpochService epochs, Actor actor, int group, Integer version,
                                  UUID device) throws SQLException {
        db.inTransaction(connection -> { epochs.requireSendEpoch(connection, actor, group, version, device); return null; });
    }

    private static Actor actor(JdbcDatabase db, String name) throws SQLException {
        try (var connection = db.openConnection(); var statement = connection.prepareStatement(
                "SELECT user_id,auth_version FROM public.users WHERE username=?")) {
            statement.setString(1, name);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) throw new AssertionError("Missing demo account " + name);
                return new Actor(rows.getInt(1), rows.getLong(2));
            }
        }
    }

    private static UUID register(JdbcDatabase db, int userId, int marker) throws SQLException {
        UUID device = UUID.randomUUID();
        byte[] publicFixture = new byte[32];
        publicFixture[0] = (byte) marker;
        update(db, """
                INSERT INTO public.key_devices(device_id,user_id,identity_public_key,signing_public_key,fingerprint)
                VALUES (?,?,?,?,?)
                """, device, userId, publicFixture, publicFixture, publicFixture);
        return device;
    }

    private static Envelope envelope(int marker) {
        byte[] wrapped = new byte[48];
        wrapped[0] = (byte) marker;
        return new Envelope(new byte[32], wrapped, new byte[64]);
    }

    private static String state(JdbcDatabase db, int group, int version) throws SQLException {
        try (var connection = db.openConnection(); var statement = connection.prepareStatement(
                "SELECT state FROM public.group_key_epochs WHERE group_id=? AND key_version=?")) {
            statement.setInt(1, group);
            statement.setInt(2, version);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) throw new AssertionError("Missing epoch");
                return rows.getString(1);
            }
        }
    }

    private static int envelopeCount(JdbcDatabase db, int group, int version, int user) throws SQLException {
        try (var connection = db.openConnection(); var statement = connection.prepareStatement(
                "SELECT count(*) FROM public.group_key_envelopes WHERE group_id=? AND key_version=? AND user_id=?")) {
            statement.setInt(1, group);
            statement.setInt(2, version);
            statement.setInt(3, user);
            try (var rows = statement.executeQuery()) { rows.next(); return rows.getInt(1); }
        }
    }

    private static void update(JdbcDatabase db, String sql, Object... parameters) throws SQLException {
        try (Connection connection = db.openConnection(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
            statement.execute();
        }
    }

    private static void expect(String code, Operation operation) throws SQLException {
        try { operation.run(); }
        catch (Failure failure) { check(code.equals(failure.code()), "expected " + code + ", got " + failure.code()); return; }
        throw new AssertionError("Expected " + code);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    @FunctionalInterface private interface Operation { void run() throws SQLException; }
}
