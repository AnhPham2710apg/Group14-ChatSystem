import com.google.crypto.tink.util.Bytes;
import com.google.gson.JsonObject;
import com.group14.common.protocol.KeyProtocol.Changed;
import com.group14.common.protocol.KeyProtocol.Device;
import com.group14.common.protocol.KeyProtocol.Prepared;
import com.group14.common.protocol.KeyProtocol.PublishEnvelope;
import com.group14.common.protocol.KeyProtocol.Published;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupEpochService;
import com.group14.server.services.group.GroupMembershipService.Actor;
import com.group14.server.session.SessionRegistry;
import com.group14.user.crypto.DeviceKeys;
import com.group14.user.crypto.GroupKeyEnvelope;
import com.group14.user.services.AccountClient;
import com.group14.user.services.GroupClient;
import com.group14.user.services.KeyClient;
import com.group14.user.transport.ClientTransport;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.net.ssl.SSLContext;

/** Runs the production key dispatcher over TLS, with real client crypto and PostgreSQL. */
public final class E2eeDeviceCheck {
    private static int checks;
    private static final String PASSWORD = "E2eeCheck!2026";

    public static void main(String[] args) throws Exception {
        var database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        var dispatcher = ServerMain.createDispatcher(database, new SessionRegistry(),
                (email, password) -> { throw new AssertionError("Unexpected SMTP call"); },
                request -> { throw new AssertionError("Unexpected LLM call"); });
        var serverContext = TLSUtil.serverContext("certs/server-keystore.p12", "group14secret");
        var trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        try (var server = new ChatServer(TLSUtil.createSSLServerSocket(serverContext, 0), dispatcher,
                new ChatServer.Settings(8, 32, 16, 100, 45000, 8000))) {
            server.start();
            try (var accountA = account(trust, server.port());
                 var accountB = account(trust, server.port());
                 var accountC = account(trust, server.port())) {
                exercise(database, accountA, accountB, accountC);
            }
        }
        System.out.println("PASS E2eeDevice (" + checks + " checks, TLS + PostgreSQL 16)");
    }

    private static void exercise(JdbcDatabase db, AccountClient accountA, AccountClient accountB,
                                 AccountClient accountC) throws Exception {
        var a = new KeyClient(accountA);
        var b = new KeyClient(accountB);
        var c = new KeyClient(accountC);
        int aId = registerAccount(accountA, "e2ee.check.a");
        int bId = registerAccount(accountB, "e2ee.check.b");
        int cId = registerAccount(accountC, "e2ee.check.c");
        var originalKeys = DeviceKeys.generate(aId);
        var firstDevice = register(a, originalKeys);
        check(firstDevice.equals(register(a, originalKeys)), "REGISTER retry returns original device");
        var keysA = DeviceKeys.generate(aId);
        var keysB = DeviceKeys.generate(bId);
        var keysC = DeviceKeys.generate(cId);
        var identityA = keysA.identity();
        expect("CONFLICT", null, a.register(identityA.deviceId(), identityA.identityPublicKey().toByteArray(),
                identityA.signingPublicKey().toByteArray()));
        expect("NOT_FOUND", null, b.revoke(firstDevice.deviceId()));
        var revoked = await(a.revoke(firstDevice.deviceId()));
        check(revoked.revokedAt() != null && revoked.equals(await(a.revoke(firstDevice.deviceId()))),
                "REVOKE is idempotent");
        var originalIdentity = originalKeys.identity();
        expect("CONFLICT", null, a.register(originalIdentity.deviceId(),
                originalIdentity.identityPublicKey().toByteArray(), originalIdentity.signingPublicKey().toByteArray()));
        check(await(a.list(List.of(aId))).isEmpty(), "LIST excludes the revoked device after a rejected register retry");
        var deviceA = register(a, keysA);
        var deviceC = register(c, keysC);
        expect("CONFLICT", null, b.register(UUID.randomUUID(), identityA.identityPublicKey().toByteArray(),
                identityA.signingPublicKey().toByteArray()));
        var forged = json(Map.of("deviceId", keysB.identity().deviceId(),
                "identityPublicKey", encode(keysB.identity().identityPublicKey().toByteArray()),
                "signingPublicKey", encode(keysB.identity().signingPublicKey().toByteArray()),
                "fingerprint", encode(new byte[32])));
        expect("VALIDATION_ERROR", null, accountB.request("DEVICES.REGISTER", forged));
        forged.remove("fingerprint");
        forged.addProperty("identityPublicKey", "!".repeat(44));
        expect("VALIDATION_ERROR", "identityPublicKey", accountB.request("DEVICES.REGISTER", forged));
        forged.addProperty("identityPublicKey", encode(new byte[31]));
        expect("VALIDATION_ERROR", "identityPublicKey", accountB.request("DEVICES.REGISTER", forged));
        expect("VALIDATION_ERROR", "userIds", c.list(List.of()));

        var groups = new GroupClient(accountA);
        var group = await(groups.createGroup("E2EE integration", List.of(bId)));
        int groupId = group.groupId();
        var aDevice = deviceA.deviceId();
        expect("FORBIDDEN", null, b.setEncryption(groupId, true));
        var updated = await(a.setEncryption(groupId, true));
        check(updated.encrypted() && updated.equals(await(a.setEncryption(groupId, true))),
                "SET_ENCRYPTION is idempotent");
        expect("CONFLICT", null, a.prepare(groupId, aDevice));
        var deviceB = register(b, keysB);
        expect("FORBIDDEN", null, b.prepare(groupId, deviceB.deviceId()));
        expect("NOT_FOUND", null, c.mine(groupId));
        check(await(c.list(List.of(aId, bId, cId))).equals(List.of(deviceC)), "outsider sees only own device");
        check(await(b.list(List.of(aId, bId, cId))).equals(List.of(deviceA, deviceB)), "LIST returns group peers");

        var first = await(a.prepare(groupId, aDevice));
        check(first.recipients().equals(List.of(deviceA, deviceB)), "PREPARE returns device DTOs");
        check(first.equals(await(a.prepare(groupId, aDevice))), "PREPARE retry returns pending snapshot");
        check(await(b.mine(groupId)).isEmpty(), "PENDING has no readable envelopes");
        var generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        var groupKey = generator.generateKey();
        var envelopes = wrap(groupId, keysA, first, groupKey, keysA, keysB);
        expect("FORBIDDEN", null, b.publish(groupId, first.keyVersion(), deviceB.deviceId(), envelopes));
        expect("CONFLICT", null, a.publish(groupId, first.keyVersion(), aDevice, envelopes.subList(0, 1)));
        var item = envelopes.getFirst();
        var malformed = new PublishEnvelope(item.deviceId(), item.encapsulatedKey(), item.wrappedKey(), "invalid");
        expect("VALIDATION_ERROR", "signature", a.publish(groupId, first.keyVersion(), aDevice, List.of(malformed)));

        var bEvents = new LinkedBlockingQueue<Changed>();
        var cEvents = new LinkedBlockingQueue<Changed>();
        try (var receiveB = b.onChanged(bEvents::add); var receiveC = c.onChanged(cEvents::add)) {
            var published = new Published(first.keyVersion(), "ACTIVE");
            check(published.equals(await(a.publish(groupId, first.keyVersion(), aDevice, envelopes))),
                    "PUBLISH activates the epoch");
            check(new Changed(groupId, first.keyVersion(), "ACTIVE").equals(bEvents.poll(10, TimeUnit.SECONDS)),
                    "member receives activation event");
            var mine = await(b.mine(groupId));
            check(mine.size() == 1 && mine.getFirst().sender().equals(deviceA), "MINE returns correct sender");
            var delivered = mine.getFirst();
            var envelope = new GroupKeyEnvelope(delivered.suiteVersion(), decode(delivered.encapsulatedKey()),
                    decode(delivered.wrappedKey()), decode(delivered.signature()));
            var verified = identity(delivered.sender()).verifyFingerprint(keysA.identity().fingerprint());
            check(Arrays.equals(groupKey.getEncoded(),
                    envelope.unwrap(groupId, delivered.keyVersion(), verified, keysB).getEncoded()),
                    "recipient unwraps the original group key");
            check(published.equals(await(a.publish(groupId, first.keyVersion(), aDevice, envelopes))),
                    "PUBLISH retry returns ACTIVE");
            check(await(b.mine(groupId)).equals(mine) && bEvents.isEmpty(), "retry does not duplicate data or event");
            expect("NOT_FOUND", null, c.mine(groupId));
            check(cEvents.isEmpty(), "outsider receives no key event");
            expect("CONFLICT", null, a.prepare(groupId, aDevice));

            await(groups.addMembers(groupId, List.of(cId)));
            check("RETIRED".equals(await(b.mine(groupId)).getFirst().state()), "new member retires prior epoch");
            check(await(c.mine(groupId)).isEmpty(), "new member cannot read prior epoch");
            var stale = await(a.prepare(groupId, aDevice));
            var staleEnvelopes = wrap(groupId, keysA, stale, generator.generateKey(), keysA, keysB, keysC);
            await(groups.removeMember(groupId, cId));
            expect("CONFLICT", null, a.publish(groupId, stale.keyVersion(), aDevice, staleEnvelopes));
            await(groups.addMembers(groupId, List.of(cId)));
            var next = await(a.prepare(groupId, aDevice));
            await(a.publish(groupId, next.keyVersion(), aDevice,
                    wrap(groupId, keysA, next, generator.generateKey(), keysA, keysB, keysC)));
            check(await(c.mine(groupId)).stream().map(e -> e.keyVersion()).toList().equals(List.of(next.keyVersion())),
                    "new member only sees new epoch");

            await(groups.removeMember(groupId, cId));
            expect("NOT_FOUND", null, c.mine(groupId));
            var absent = await(a.prepare(groupId, aDevice));
            check(absent.recipients().stream().noneMatch(d -> d.userId() == cId), "epoch during absence excludes removed member");
            await(a.publish(groupId, absent.keyVersion(), aDevice,
                    wrap(groupId, keysA, absent, generator.generateKey(), keysA, keysB)));
            await(groups.addMembers(groupId, List.of(cId)));
            mineWhilePreparing(db, groupId, deviceA, deviceC, next.keyVersion(), absent.keyVersion() + 1);
            check(await(c.mine(groupId)).stream().map(e -> e.keyVersion()).toList().equals(List.of(next.keyVersion())),
                    "rejoin restores previously granted epoch, not the epoch during absence");
            prepareWhileRevoking(db, groupId, a, aDevice, b, deviceB);
            check(await(b.mine(groupId)).isEmpty(), "revoked recipient cannot fetch old envelopes");
            verifyMigration(db, groupId, Long.parseLong(group.conversationId()), aId, aDevice);
        }
    }

    private static void prepareWhileRevoking(JdbcDatabase db, int group, KeyClient owner, UUID ownerDevice,
                                             KeyClient member, Device device) throws Exception {
        CompletableFuture<Prepared> prepare;
        CompletableFuture<Device> revoke;
        try (var barrier = db.openConnection()) {
            DatabaseBarriers.lockUsers(barrier, device.userId(), device.userId());
            prepare = owner.prepare(group, ownerDevice);
            revoke = member.revoke(device.deviceId());
            DatabaseBarriers.waiters(barrier, 2);
            barrier.commit();
        }
        check(await(revoke).revokedAt() != null, "Concurrent revocation commits");
        try {
            var pending = await(prepare);
            check(pending.recipients().contains(device), "Snapshot taken before revocation includes the device");
        } catch (ExecutionException failure) {
            if (!(failure.getCause() instanceof ClientTransport.RemoteError remote)
                    || !"CONFLICT".equals(remote.code())) {
                throw failure;
            }
            check(true, "PREPARE after revocation reports an incomplete roster");
        }
        expect("CONFLICT", null, owner.prepare(group, ownerDevice));
        try (var connection = db.openConnection();
             var query = connection.prepareStatement("""
                     SELECT count(*) FROM group_key_epochs
                     WHERE group_id=? AND state IN ('PENDING', 'ACTIVE')
                     """)) {
            query.setInt(1, group);
            try (var rows = query.executeQuery()) {
                check(rows.next() && rows.getInt(1) == 0, "Revocation leaves no usable epoch with stale recipients");
            }
        }
    }

    private static void mineWhilePreparing(JdbcDatabase db, int group, Device owner, Device rejoined,
                                           int visibleVersion, int pendingVersion) throws Exception {
        var epochs = new GroupEpochService(db);
        try (var cleanup = db.openConnection(); var ddl = cleanup.createStatement()) {
            ddl.execute("""
                    CREATE FUNCTION e2ee_prepare_barrier() RETURNS trigger LANGUAGE plpgsql AS $$
                    BEGIN PERFORM pg_advisory_xact_lock(217); RETURN NULL; END;
                    $$
                    """);
            try {
                ddl.execute("""
                        CREATE TRIGGER e2ee_prepare_barrier BEFORE INSERT ON group_epoch_members
                        FOR EACH STATEMENT EXECUTE FUNCTION e2ee_prepare_barrier()
                        """);
                try (var executor = Executors.newVirtualThreadPerTaskExecutor();
                     var barrier = db.openConnection(); var sql = barrier.createStatement()) {
                    sql.execute("SELECT pg_advisory_lock(217)");
                    var prepare = executor.submit(() ->
                            epochs.prepareDevices(new Actor(owner.userId(), 1), group, owner.deviceId()));
                    DatabaseBarriers.waiters(barrier, 1);
                    var mine = executor.submit(() -> epochs.mine(new Actor(rejoined.userId(), 1), group));
                    // MINE holds its user lock and waits on PREPARE's group lock before the FK checks.
                    DatabaseBarriers.waiters(barrier, 2);
                    sql.execute("SELECT pg_advisory_unlock(217)");
                    var prepared = prepare.get(12, TimeUnit.SECONDS);
                    check(prepared.keyVersion() == pendingVersion && prepared.recipients().contains(rejoined),
                            "PREPARE commits a new snapshot including the rejoined member during MINE");
                    check(mine.get(12, TimeUnit.SECONDS).stream().map(e -> e.keyVersion()).toList()
                                    .equals(List.of(visibleVersion)),
                            "concurrent MINE returns only the previously granted epoch");
                } catch (ExecutionException failure) {
                    if (failure.getCause() instanceof SQLException sqlFailure) {
                        throw new AssertionError("Concurrent MINE/PREPARE failed with SQLSTATE "
                                + sqlFailure.getSQLState(), sqlFailure);
                    }
                    throw failure;
                }
            } finally {
                ddl.execute("DROP TRIGGER IF EXISTS e2ee_prepare_barrier ON group_epoch_members");
                ddl.execute("DROP FUNCTION e2ee_prepare_barrier()");
            }
        }
    }

    static Device register(KeyClient client, DeviceKeys keys) throws Exception {
        var identity = keys.identity();
        var device = await(client.register(identity.deviceId(), identity.identityPublicKey().toByteArray(),
                identity.signingPublicKey().toByteArray()));
        check(identity(device).equals(identity) && device.fingerprint().equals(encode(identity.fingerprint())),
                "server derives fingerprint from the authentic public identity");
        return device;
    }

    static List<PublishEnvelope> wrap(int group, DeviceKeys sender, Prepared prepared, SecretKey key,
                                              DeviceKeys... trusted) throws Exception {
        var envelopes = new java.util.ArrayList<PublishEnvelope>();
        for (var recipient : prepared.recipients()) {
            var known = Arrays.stream(trusted).map(DeviceKeys::identity)
                    .filter(device -> device.deviceId().equals(recipient.deviceId())).findFirst().orElseThrow();
            var verified = identity(recipient).verifyFingerprint(known.fingerprint());
            var enveloped = GroupKeyEnvelope.wrap(group, prepared.keyVersion(), sender, verified, key);
            envelopes.add(new PublishEnvelope(recipient.deviceId(), encode(enveloped.encapsulatedKey().toByteArray()),
                    encode(enveloped.wrappedKey().toByteArray()), encode(enveloped.signature().toByteArray())));
        }
        return envelopes;
    }

    static DeviceKeys.Identity identity(Device device) {
        return new DeviceKeys.Identity(device.userId(), device.deviceId(),
                decode(device.identityPublicKey()), decode(device.signingPublicKey()));
    }

    private static void verifyMigration(JdbcDatabase db, int group, long conversationId, int actor, UUID device)
            throws Exception {
        try (var connection = db.openConnection();
             var statement = connection.prepareStatement("""
                     SELECT EXISTS(SELECT 1 FROM public.messages WHERE is_encrypted AND sender_device_id IS NULL)
                       AND EXISTS(SELECT 1 FROM public.group_key_epochs WHERE group_id=? AND messages_sent=0)
                     """)) {
            statement.setInt(1, group);
            try (var result = statement.executeQuery()) {
                check(result.next() && result.getBoolean(1), "007 preserves legacy ciphertext and defaults counter to 0");
            }
        }
        db.inTransaction(connection -> {
            String insert = """
                    INSERT INTO public.messages(conversation_id,sender_id,is_encrypted,ciphertext,key_version,sender_device_id)
                    VALUES (?,?,true,decode('01','hex'),1,?)
                    """;
            try (var statement = connection.prepareStatement(insert)) {
                statement.setLong(1, conversationId);
                statement.setInt(2, actor);
                statement.setObject(3, null);
                var before = connection.setSavepoint();
                expectSql("23514", statement::executeUpdate);
                connection.rollback(before);
                statement.setObject(3, UUID.randomUUID());
                expectSql("23503", statement::executeUpdate);
                connection.rollback(before);
                statement.setObject(3, device);
                check(statement.executeUpdate() == 1, "007 accepts a valid sender device reference");
                connection.rollback(before);
            }
            try (var counter = connection.prepareStatement(
                    "UPDATE public.group_key_epochs SET messages_sent=? WHERE group_id=?")) {
                counter.setInt(2, group);
                var before = connection.setSavepoint();
                counter.setLong(1, -1);
                expectSql("23514", counter::executeUpdate);
                connection.rollback(before);
                counter.setLong(1, 4294967297L);
                expectSql("23514", counter::executeUpdate);
                connection.rollback(before);
                counter.setLong(1, 4294967296L);
                check(counter.executeUpdate() > 0, "007 accepts exactly 2^32 messages per epoch");
                connection.rollback(before);
            }
            return null;
        });
    }

    @FunctionalInterface
    private interface SqlUpdate { int run() throws SQLException; }

    private static void expectSql(String state, SqlUpdate update) throws SQLException {
        try {
            update.run();
            throw new AssertionError("Expected SQLState " + state);
        } catch (SQLException e) {
            check(state.equals(e.getSQLState()), "Expected SQLState " + state + ", received " + e.getSQLState());
        }
    }

    static AccountClient account(SSLContext trust, int port) {
        return new AccountClient(Runnable::run, reason -> {}, callbacks ->
                new ClientTransport(TLSUtil.connect(trust, "localhost", port, 8000), callbacks,
                        10000, 30000, 32, 64));
    }

    static int registerAccount(AccountClient client, String username) throws Exception {
        var result = await(client.request("AUTH.REGISTER", json(Map.of("username", username, "password", PASSWORD,
                "fullName", "E2EE Device Check", "email", username + "@example.test", "gender", "OTHER"))));
        login(client, username);
        return result.get("userId").getAsInt();
    }

    static void login(AccountClient client, String username) throws Exception {
        await(client.request("AUTH.LOGIN", json(Map.of("username", username, "password", PASSWORD))));
    }

    static JsonObject json(Map<String, ?> fields) {
        return Protocol.GSON.toJsonTree(fields).getAsJsonObject();
    }

    private static String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static Bytes decode(String base64) {
        return Bytes.copyFrom(Base64.getDecoder().decode(base64));
    }

    static <T> T await(CompletableFuture<T> result) throws Exception {
        return result.get(12, TimeUnit.SECONDS);
    }

    private static void expect(String code, String field, CompletableFuture<?> result) throws Exception {
        try {
            await(result);
            throw new AssertionError("Expected " + code);
        } catch (ExecutionException e) {
            if (!(e.getCause() instanceof ClientTransport.RemoteError remote)) {
                throw e;
            }
            check(remote.code().equals(code), "Expected " + code + ", received " + remote.code());
            if (field != null) {
                check(remote.fieldErrors().containsKey(field), "missing fieldErrors for " + field);
            }
        }
    }

    private static void check(boolean pass, String message) {
        if (!pass) {
            throw new AssertionError(message);
        }
        checks++;
    }
}
