import com.google.crypto.tink.util.Bytes;
import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.crypto.DeviceKeys;
import com.group14.user.crypto.GroupKeyEnvelope;
import com.group14.user.crypto.GroupMessageCipher;
import com.group14.user.services.AccountClient;
import com.group14.user.services.ChatClient;
import com.group14.user.services.ChatClient.Message;
import com.group14.user.services.GroupClient;
import com.group14.user.services.KeyClient;
import com.group14.user.services.LlmClient;
import com.group14.user.transport.ClientTransport;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.crypto.SecretKey;

/** Encrypted sends through the production dispatcher with TLS, PostgreSQL and client crypto. */
public final class E2eeSendCheck {
    private static final long LIMIT = 4294967296L;
    private static final String SENDER = "e2ee.send.a";
    private static int checks;

    public static void main(String[] args) throws Exception {
        var db = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        var dispatcher = ServerMain.createDispatcher(db, new SessionRegistry(),
                (email, password) -> { throw new AssertionError("Unexpected SMTP call"); },
                request -> { throw new AssertionError("Unexpected LLM call"); });
        var serverContext = TLSUtil.serverContext("certs/server-keystore.p12", "group14secret");
        var trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        try (var server = new ChatServer(TLSUtil.createSSLServerSocket(serverContext, 0), dispatcher,
                new ChatServer.Settings(8, 32, 16, 100, 45000, 8000))) {
            server.start();
            try (var a = E2eeDeviceCheck.account(trust, server.port());
                 var aAgain = E2eeDeviceCheck.account(trust, server.port());
                 var b = E2eeDeviceCheck.account(trust, server.port());
                 var c = E2eeDeviceCheck.account(trust, server.port())) {
                exercise(db, a, aAgain, b, c);
            }
        }
        System.out.println("PASS E2eeSend (" + checks + " checks, TLS + PostgreSQL 16)");
    }

    private static void exercise(JdbcDatabase db, AccountClient a, AccountClient aAgain,
                                 AccountClient b, AccountClient c) throws Exception {
        int aId = E2eeDeviceCheck.registerAccount(a, SENDER);
        int bId = E2eeDeviceCheck.registerAccount(b, "e2ee.send.b");
        int cId = E2eeDeviceCheck.registerAccount(c, "e2ee.send.c");
        E2eeDeviceCheck.login(aAgain, SENDER);
        var keysA = DeviceKeys.generate(aId);
        var keysB = DeviceKeys.generate(bId);
        var keysC = DeviceKeys.generate(cId);
        var aKeys = new KeyClient(a);
        var bKeys = new KeyClient(b);
        UUID aDevice = E2eeDeviceCheck.register(aKeys, keysA).deviceId();
        UUID bDevice = E2eeDeviceCheck.register(bKeys, keysB).deviceId();
        E2eeDeviceCheck.register(new KeyClient(c), keysC);
        var ca = new ChatClient(a);
        var cb = new ChatClient(b);
        var groups = new GroupClient(a);
        var group = await(groups.createGroup("Encrypted send check", List.of(bId)));
        int groupId = group.groupId();
        long conversation = Long.parseLong(group.conversationId());
        long direct = await(ca.openDirect(bId));
        String publicText = "searchable text before encryption";
        long plain = await(ca.send(conversation, UUID.randomUUID(), publicText)).id();
        var groupKey = GroupMessageCipher.generateGroupKey();
        UUID nonce = UUID.randomUUID();
        String secret = "private message tiếng Việt";
        byte[] plaintext = secret.getBytes(StandardCharsets.UTF_8);
        byte[] initialFrame = encrypt(groupKey, groupId, conversation, 1, aId, aDevice, nonce, plaintext);
        denied("CONFLICT", null, ca.sendEncrypted(conversation, nonce, initialFrame, 1, aDevice));
        denied("VALIDATION_ERROR", null, ca.sendEncrypted(direct, nonce, initialFrame, 1, aDevice));
        check(rows(db, direct) == 0 && rows(db, conversation) == 1, "Wrong conversation mode stores no message");

        await(aKeys.setEncryption(groupId, true));
        int version = publish(aKeys, groupId, keysA, groupKey, keysA, keysB);
        byte[] frame = encrypt(groupKey, groupId, conversation, version, aId, aDevice, nonce, plaintext);
        var mine = await(bKeys.mine(groupId)).getFirst();
        var verified = E2eeDeviceCheck.identity(mine.sender()).verifyFingerprint(keysA.identity().fingerprint());
        var envelope = new GroupKeyEnvelope(mine.suiteVersion(), decode(mine.encapsulatedKey()),
                decode(mine.wrappedKey()), decode(mine.signature()));
        var recipientKey = envelope.unwrap(groupId, version, verified, keysB);

        var events = new LinkedBlockingQueue<Message>();
        Message sent;
        try (var subscription = cb.subscribe(events::add, () -> {})) {
            sent = await(ca.sendEncrypted(conversation, nonce, frame, version, aDevice));
            Message delivered = events.poll(10, TimeUnit.SECONDS);
            sameFrame(sent, sent.id(), frame, version, aDevice);
            sameFrame(delivered, sent.id(), frame, version, aDevice);
            var aad = new GroupMessageCipher.Context(groupId, delivered.conversation(),
                    delivered.encryptedContent().keyVersion(), delivered.sender(),
                    delivered.encryptedContent().senderDeviceId(), UUID.fromString(delivered.clientId()));
            check(Arrays.equals(plaintext, GroupMessageCipher.decrypt(recipientKey, aad,
                    delivered.encryptedContent().ciphertext())), "Recipient decrypts event with all six AAD fields");
            sameFrame(await(cb.history(conversation, null)).items().getLast(), sent.id(), frame, version, aDevice);
            sameFrame(await(cb.around(conversation, sent.id())).getLast(), sent.id(), frame, version, aDevice);

            var duplicate = await(a.request("MESSAGES.SEND", request(conversation, nonce, encode(frame), version, aDevice)));
            JsonObject wire = duplicate.getAsJsonObject("message");
            check(duplicate.get("duplicate").getAsBoolean() && wire.get("content").isJsonNull()
                    && wire.get("messageId").getAsLong() == sent.id(), "Retry returns stored message and explicit JSON null");
            check(events.poll(250, TimeUnit.MILLISECONDS) == null && counter(db, groupId, version) == 1
                    && rows(db, conversation) == 2, "Retry emits no event, inserts no row and leaves the counter at one");
        }
        check(scalar(db, """
                SELECT count(*) FROM public.messages WHERE message_id=? AND is_encrypted AND content IS NULL
                AND ciphertext=? AND key_version=? AND sender_device_id=?
                """, sent.id(), frame, version, aDevice) == 1, "Database stores only frame and public metadata");
        check(await(cb.search(publicText, conversation, null)).items().getFirst().message() == plain,
                "Search still returns plaintext history");
        check(await(cb.search(secret, null, null)).items().isEmpty()
                && await(cb.search(encode(frame), conversation, null)).items().isEmpty(),
                "Search returns neither encrypted body nor ciphertext");
        denied("FORBIDDEN", null, new LlmClient(b).context(conversation));

        UUID rejected = UUID.randomUUID();
        denied("CONFLICT", null, ca.send(conversation, rejected, "rejected plaintext"));
        denied("CONFLICT", null, ca.sendEncrypted(conversation, rejected, frame, version + 1, aDevice));
        denied("CONFLICT", null, ca.sendEncrypted(conversation, rejected, frame, version, bDevice));
        var wrongVersion = frame.clone();
        wrongVersion[0] = 2;
        for (String bad : List.of("%invalid", "AQ".repeat(10), encode(wrongVersion), encode(new byte[28]),
                encode(new byte[16030]), encode(frame).replace("=", "") + "!")) {
            denied("VALIDATION_ERROR", "ciphertext",
                    a.request("MESSAGES.SEND", request(conversation, rejected, bad, version, aDevice)));
        }
        byte[] minimum = encrypt(groupKey, groupId, conversation, version, aId, aDevice, rejected, new byte[0]);
        denied("VALIDATION_ERROR", "ciphertext", a.request("MESSAGES.SEND",
                request(conversation, rejected, encode(minimum).replace("=", ""), version, aDevice)));
        denied("VALIDATION_ERROR", "keyVersion", a.request("MESSAGES.SEND",
                request(conversation, rejected, encode(frame), 1.5, aDevice)));
        var both = request(conversation, rejected, encode(frame), version, aDevice);
        both.addProperty("content", "rejected plaintext");
        denied("VALIDATION_ERROR", null, a.request("MESSAGES.SEND", both));
        both.remove("content");
        both.remove("encryptedContent");
        denied("VALIDATION_ERROR", null, a.request("MESSAGES.SEND", both));
        check(rows(db, conversation) == 2 && counter(db, groupId, version) == 1,
                "Invalid sends store neither plaintext nor ciphertext and consume no quota");

        var ids = new HashSet<Long>();
        for (int i = 0; i < 20; i++) {
            UUID nextA = UUID.randomUUID();
            UUID nextB = UUID.randomUUID();
            byte[] body = i == 0 ? "😀".repeat(4000).getBytes(StandardCharsets.UTF_8) : plaintext;
            var first = ca.sendEncrypted(conversation, nextA,
                    encrypt(groupKey, groupId, conversation, version, aId, aDevice, nextA, body), version, aDevice);
            var second = cb.sendEncrypted(conversation, nextB,
                    encrypt(recipientKey, groupId, conversation, version, bId, bDevice, nextB, plaintext), version, bDevice);
            ids.add(await(first).id());
            ids.add(await(second).id());
        }
        check(ids.size() == 40 && rows(db, conversation) == 42 && counter(db, groupId, version) == 41,
                "Two TLS senders commit all 40 distinct messages with the exact quota count");

        concurrentRetry(db, ca, new ChatClient(aAgain), groupKey, groupId, conversation, version, aId, aDevice, 41);
        check(counter(db, groupId, version) == 42 && rows(db, conversation) == 43,
                "Concurrent retry rolls back the second increment after a unique insert collision");
        concurrentRetry(db, ca, new ChatClient(aAgain), groupKey, groupId, conversation, version, aId, aDevice, LIMIT - 1);
        denied("CONFLICT", null, ca.sendEncrypted(conversation, rejected, frame, version, aDevice));
        check(counter(db, groupId, version) == LIMIT && rows(db, conversation) == 44,
                "Concurrent retry in the last slot succeeds once and later sends cannot exceed the cap");

        await(groups.addMembers(groupId, List.of(cId)));
        denied("CONFLICT", null, ca.sendEncrypted(conversation, rejected, frame, version, aDevice));
        check(rows(db, conversation) == 44, "Adding a member retires the epoch without storing a rejected send");
        var nextKey = GroupMessageCipher.generateGroupKey();
        int nextVersion = publish(aKeys, groupId, keysA, nextKey, keysA, keysB, keysC);
        byte[] retiredDeviceFrame = encrypt(nextKey, groupId, conversation, nextVersion, bId, bDevice, rejected, plaintext);
        await(bKeys.revoke(bDevice));
        denied("CONFLICT", null, cb.sendEncrypted(conversation, rejected, retiredDeviceFrame, nextVersion, bDevice));
        check(rows(db, conversation) == 44 && counter(db, groupId, nextVersion) == 0,
                "REVOKE rejects the sender without storing a message or consuming quota");

        await(aKeys.setEncryption(groupId, false));
        check(await(ca.sendEncrypted(conversation, nonce, frame, version, aDevice)).id() == sent.id()
                && rows(db, conversation) == 44 && counter(db, groupId, version) == LIMIT,
                "Encrypted retry after encryption is disabled returns the stored message without a row or quota");
        denied("CONFLICT", null, ca.sendEncrypted(conversation, UUID.randomUUID(), frame, version, aDevice));
        UUID plainRetry = UUID.randomUUID();
        long plainId = await(ca.send(conversation, plainRetry, "plain before re-enabling")).id();
        await(aKeys.setEncryption(groupId, true));
        check(await(ca.send(conversation, plainRetry, "plain before re-enabling")).id() == plainId
                && rows(db, conversation) == 45, "Plain retry after encryption is enabled returns the stored message");
        denied("CONFLICT", null, ca.send(conversation, UUID.randomUUID(), "new plain while encrypted"));
        check(rows(db, conversation) == 45, "New sends in the wrong mode store nothing");
        await(aKeys.setEncryption(groupId, false));
        check(await(new LlmClient(b).context(conversation)).stream().map(LlmClient.Context::messageId).toList()
                .equals(List.of(plain, plainId)), "LLM context still filters historical ciphertext after encryption is disabled");
    }

    private static void concurrentRetry(JdbcDatabase db, ChatClient a, ChatClient aAgain, SecretKey key,
                                        int group, long conversation, int version, int sender, UUID device,
                                        long startingCount) throws Exception {
        UUID nonce = UUID.randomUUID();
        byte[] frame = encrypt(key, group, conversation, version, sender, device, nonce, new byte[0]);
        try (var lock = db.openConnection();
             var statement = lock.prepareStatement("""
                     UPDATE public.group_key_epochs SET messages_sent=?
                     WHERE group_id=? AND key_version=?
                     """)) {
            lock.setAutoCommit(false);
            statement.setLong(1, startingCount);
            statement.setInt(2, group);
            statement.setInt(3, version);
            check(statement.executeUpdate() == 1, "Lock the active epoch and set its counter");
            var first = a.sendEncrypted(conversation, nonce, frame, version, device);
            var second = aAgain.sendEncrypted(conversation, nonce, frame, version, device);
            DatabaseBarriers.waiters(lock, 2);
            lock.commit();
            check(await(first).id() == await(second).id(), "Concurrent retries both return the stored message");
        }
    }

    private static int publish(KeyClient owner, int group, DeviceKeys creator, SecretKey key, DeviceKeys... recipients)
            throws Exception {
        UUID device = creator.identity().deviceId();
        var prepared = await(owner.prepare(group, device));
        var envelopes = E2eeDeviceCheck.wrap(group, creator, prepared, key, recipients);
        return await(owner.publish(group, prepared.keyVersion(), device, envelopes)).keyVersion();
    }

    private static byte[] encrypt(SecretKey key, int group, long conversation, int version, int sender,
                                  UUID device, UUID nonce, byte[] plaintext) throws Exception {
        return GroupMessageCipher.encrypt(key,
                new GroupMessageCipher.Context(group, conversation, version, sender, device, nonce), plaintext);
    }

    private static void sameFrame(Message actual, long id, byte[] frame, int version, UUID device) {
        check(actual != null && actual.id() == id && actual.encrypted() && actual.content() == null
                && actual.encryptedContent() != null && actual.encryptedContent().keyVersion() == version
                && device.equals(actual.encryptedContent().senderDeviceId())
                && Arrays.equals(frame, actual.encryptedContent().ciphertext()), "Message DTO contains the same frame");
    }

    private static JsonObject request(long conversation, UUID nonce, String frame, Number version, UUID device) {
        return E2eeDeviceCheck.json(Map.of("conversationId", Long.toString(conversation), "clientMessageId", nonce,
                "encryptedContent", Map.of("ciphertext", frame, "keyVersion", version, "senderDeviceId", device)));
    }

    private static long rows(JdbcDatabase db, long conversation) throws Exception {
        return scalar(db, "SELECT count(*) FROM public.messages WHERE conversation_id=?", conversation);
    }

    private static long counter(JdbcDatabase db, int group, int version) throws Exception {
        return scalar(db, "SELECT messages_sent FROM public.group_key_epochs WHERE group_id=? AND key_version=?",
                group, version);
    }

    private static long scalar(JdbcDatabase db, String sql, Object... params) throws Exception {
        try (var connection = db.openConnection(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) statement.setObject(i + 1, params[i]);
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new AssertionError("Expected row from " + sql);
                return result.getLong(1);
            }
        }
    }

    private static String encode(byte[] frame) { return Base64.getEncoder().encodeToString(frame); }
    private static Bytes decode(String encoded) { return Bytes.copyFrom(Base64.getDecoder().decode(encoded)); }
    private static <T> T await(CompletableFuture<T> result) throws Exception { return E2eeDeviceCheck.await(result); }

    private static void denied(String code, String field, CompletableFuture<?> result) throws Exception {
        try {
            await(result);
            throw new AssertionError("Expected " + code);
        } catch (ExecutionException failure) {
            if (!(failure.getCause() instanceof ClientTransport.RemoteError remote)) throw failure;
            check(code.equals(remote.code()) && (field == null || remote.fieldErrors().containsKey(field)),
                    "Expected " + code + " (" + field + "), got " + remote.code() + " " + remote.fieldErrors());
        }
    }

    private static void check(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
        checks++;
    }
}
