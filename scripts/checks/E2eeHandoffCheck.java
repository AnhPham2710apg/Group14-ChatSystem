import com.google.crypto.tink.util.Bytes;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
import com.group14.user.services.GroupClient;
import com.group14.user.transport.ClientTransport;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.crypto.SecretKey;

/** Client acceptance for the agreed E2EE wire contract, using a disposable local server in wire mode. */
public final class E2eeHandoffCheck {
    private static final String PASSWORD = "E2eeFixture!2026";
    private static int checks;

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--self-test".equals(args[0])) {
            selfTest();
            System.out.println("PASS E2eeHandoffCheck offline: " + checks + " checks; no live API exercised");
        } else if (args.length == 2 && "--wire".equals(args[0])) {
            wire(Integer.parseInt(args[1]));
            System.out.println("PASS E2eeHandoffCheck: " + checks + " checks via two distinct TLS sessions");
        } else if (args.length == 0 || args.length == 1 && "--fixture".equals(args[0])) {
            var db = new JdbcDatabase(requireEnvironment("JDBC_CHECK_URL"), requireEnvironment("JDBC_CHECK_USER"),
                    requireEnvironment("JDBC_CHECK_PASSWORD"));
            var dispatcher = ServerMain.createDispatcher(db, new SessionRegistry(),
                    (email, message) -> { throw new AssertionError("Unexpected email"); },
                    prompt -> { throw new AssertionError("Unexpected AI call"); });
            try (var server = new ChatServer(TLSUtil.createSSLServerSocket(0), dispatcher, ChatServer.Settings.fromConfig())) {
                server.start();
                wire(server.port());
            }
            System.out.println("PASS E2eeHandoffCheck: " + checks + " checks via TLS on disposable PostgreSQL");
        } else {
            throw new IllegalArgumentException("Use --self-test, --fixture or --wire <local-test-server-port>");
        }
    }

    private static String requireEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing test setting " + name);
        return value;
    }

    private static void selfTest() throws Exception {
        var owner = DeviceKeys.generate(1);
        var member = DeviceKeys.generate(2);
        SecretKey epochKey = GroupMessageCipher.generateGroupKey();
        var packed = envelopePayload(7, 1, owner, member.identity(), epochKey);
        var memberKey = readEnvelope(packed, 1).unwrap(7, 1, verified(owner.identity()), member);
        var packet = encryptedPayload(7, 19, 1, owner, UUID.randomUUID(), epochKey, "Tin nhắn mẫu 🔑");
        check(openMessage(7, messageFixture(packet, owner.identity().userId()), memberKey).equals("Tin nhắn mẫu 🔑"),
                "Serialized envelope and message retain context and Unicode");
        var frame = packet.getAsJsonObject("encryptedContent").get("ciphertext").getAsString();
        check(Base64.getEncoder().encodeToString(Base64.getDecoder().decode(frame)).equals(frame), "Canonical Base64");
        check(!packet.has("content"), "Encrypted request carries no plaintext field");
    }

    private static void wire(int port) throws Exception {
        try (var a = connect(port); var b = connect(port)) {
            var owner = register(a, "owner");
            var member = register(b, "member");
            var groups = new GroupClient(a);
            var group = await(groups.createGroup("E2EE test " + suffix(), List.of(member.identity().userId())));
            int groupId = group.groupId();
            long conversation = Long.parseLong(group.conversationId());
            call(a, "GROUPS.SET_ENCRYPTION", payload("groupId", groupId, "encrypted", true));

            var notices = new LinkedBlockingQueue<JsonObject>();
            var messages = new LinkedBlockingQueue<JsonObject>();
            try (var keysSub = b.subscribe("GROUP_KEYS.CHANGED", notices::add);
                 var msgSub = b.subscribe("MESSAGE.CREATED", messages::add)) {
                SecretKey beforeKey = GroupMessageCipher.generateGroupKey();
                int before = rotate(a, groupId, owner, beforeKey, owner.identity(), member.identity());
                var changed = notices.poll(10, TimeUnit.SECONDS);
                check(changed != null && changed.get("groupId").getAsInt() == groupId
                        && changed.get("keyVersion").getAsInt() == before, "Recipient learns published epoch");
                var receivedKey = loadMemberKey(b, groupId, before, owner.identity(), member);
                var sentRequest = encryptedPayload(groupId, conversation, before, owner, UUID.randomUUID(), beforeKey,
                        "Tin trước khi rời 🔑");
                var beforeId = sendAndVerify(a, groupId, sentRequest, receivedKey, "Tin trước khi rời 🔑");
                check(sendAndVerify(a, groupId, sentRequest, receivedKey, "Tin trước khi rời 🔑").equals(beforeId),
                        "Retry reuses the same persisted message");
                var event = messages.poll(10, TimeUnit.SECONDS);
                check(event != null, "Recipient receives the message event");
                var delivered = event.getAsJsonObject("message");
                check(beforeId.equals(delivered.get("messageId").getAsString())
                        && openMessage(groupId, delivered, receivedKey).equals("Tin trước khi rời 🔑"),
                        "Recipient decrypts the matching event with its own envelope");

                await(groups.removeMember(groupId, member.identity().userId()));
                expectError(b, "GROUP_KEYS.MINE", payload("groupId", groupId), "NOT_FOUND");
                expectError(a, "MESSAGES.SEND", encryptedPayload(groupId, conversation, before, owner,
                        UUID.randomUUID(), beforeKey, "Khóa cũ"), "CONFLICT");
                SecretKey absentKey = GroupMessageCipher.generateGroupKey();
                int absent = rotate(a, groupId, owner, absentKey, owner.identity());
                String absentId = sendAndVerify(a, groupId, encryptedPayload(groupId, conversation, absent, owner,
                        UUID.randomUUID(), absentKey, "Tin lúc vắng mặt"), absentKey, "Tin lúc vắng mặt");

                await(groups.addMembers(groupId, List.of(member.identity().userId())));
                SecretKey afterKey = GroupMessageCipher.generateGroupKey();
                int after = rotate(a, groupId, owner, afterKey, owner.identity(), member.identity());
                var newReceivedKey = loadMemberKey(b, groupId, after, owner.identity(), member);
                String afterId = sendAndVerify(a, groupId, encryptedPayload(groupId, conversation, after, owner,
                        UUID.randomUUID(), afterKey, "Tin sau khi vào lại"), newReceivedKey, "Tin sau khi vào lại");
                var items = call(b, "MESSAGES.LIST", payload("conversationId", Long.toString(conversation),
                        "pageSize", 25)).getAsJsonArray("items");
                check(openMessage(groupId, findMessage(items, beforeId), receivedKey).equals("Tin trước khi rời 🔑"),
                        "Previously authorized history works when the recipient has retained its old key");
                check(findMessage(items, absentId) == null, "History excludes the absence interval");
                check(openMessage(groupId, findMessage(items, afterId), newReceivedKey).equals("Tin sau khi vào lại"),
                        "Member decrypts new history after rejoin");
                var around = call(b, "MESSAGES.AROUND", payload("conversationId", Long.toString(conversation),
                        "messageId", afterId, "pageSize", 25)).getAsJsonArray("items");
                check(findMessage(around, absentId) == null
                        && openMessage(groupId, findMessage(around, afterId), newReceivedKey).equals("Tin sau khi vào lại"),
                        "AROUND uses the same ciphertext format and authorized intervals as LIST");
            }
        }
    }

    private static AccountClient connect(int port) {
        return new AccountClient(Runnable::run, ignored -> {}, callbacks -> new ClientTransport(
                TLSUtil.createSSLSocket("localhost", port), callbacks, 15000, 60000, 64, 64));
    }

    private static DeviceKeys register(AccountClient account, String role) throws Exception {
        String username = "e2ee." + role + "." + suffix();
        call(account, "AUTH.REGISTER", payload("username", username, "password", PASSWORD,
                "fullName", "E2EE fixture " + role, "email", username + "@example.test", "address", "", "gender", "OTHER"));
        int userId = call(account, "AUTH.LOGIN", payload("username", username, "password", PASSWORD))
                .getAsJsonObject("user").get("userId").getAsInt();
        var device = DeviceKeys.generate(userId);
        var id = device.identity();
        var reply = call(account, "DEVICES.REGISTER", payload("deviceId", id.deviceId().toString(),
                "identityPublicKey", b64(id.identityPublicKey().toByteArray()), "signingPublicKey",
                b64(id.signingPublicKey().toByteArray()))).getAsJsonObject("device");
        check(reply.get("userId").getAsInt() == userId && reply.get("fingerprint").getAsString().equals(b64(id.fingerprint())),
                "Registered identity belongs to the session and matches the locally computed fingerprint");
        return device;
    }

    private static int rotate(AccountClient account, int groupId, DeviceKeys owner, SecretKey key,
                              DeviceKeys.Identity... recipients) throws Exception {
        String creator = owner.identity().deviceId().toString();
        var prepared = call(account, "GROUP_KEYS.PREPARE", payload("groupId", groupId, "creatorDeviceId", creator));
        int version = prepared.get("keyVersion").getAsInt();
        var expected = prepared.getAsJsonArray("recipients");
        check(expected.size() == recipients.length, "Epoch snapshot contains the expected active devices");
        var envelopes = new JsonArray();
        for (var recipient : recipients) {
            String fingerprint = b64(recipient.fingerprint());
            check(expected.asList().stream().map(JsonElement::getAsJsonObject).anyMatch(d ->
                            d.get("deviceId").getAsString().equals(recipient.deviceId().toString())
                            && d.get("fingerprint").getAsString().equals(fingerprint)),
                    "Recipient matches the independently known fixture identity");
            envelopes.add(envelopePayload(groupId, version, owner, recipient, key));
        }
        var request = payload("groupId", groupId, "keyVersion", version, "creatorDeviceId", creator);
        request.add("envelopes", envelopes);
        check("ACTIVE".equals(call(account, "GROUP_KEYS.PUBLISH", request).get("state").getAsString()), "Epoch published");
        check("ACTIVE".equals(call(account, "GROUP_KEYS.PUBLISH", request).get("state").getAsString()),
                "Publishing the original envelope again returns the active epoch");
        return version;
    }

    private static SecretKey loadMemberKey(AccountClient b, int groupId, int version, DeviceKeys.Identity owner,
                                           DeviceKeys member) throws Exception {
        var envelopes = call(b, "GROUP_KEYS.MINE", payload("groupId", groupId)).getAsJsonArray("envelopes");
        var row = envelopes.asList().stream().map(JsonElement::getAsJsonObject)
                .filter(value -> value.get("keyVersion").getAsInt() == version).findFirst().orElseThrow();
        var sender = row.getAsJsonObject("sender");
        check(sender.get("deviceId").getAsString().equals(owner.deviceId().toString())
                && sender.get("userId").getAsInt() == owner.userId()
                && sender.get("fingerprint").getAsString().equals(b64(owner.fingerprint())), "Envelope uses the trusted sender");
        return readEnvelope(row, row.get("suiteVersion").getAsInt()).unwrap(groupId, version, verified(owner), member);
    }

    private static JsonObject envelopePayload(int groupId, int version, DeviceKeys owner,
                                              DeviceKeys.Identity recipient, SecretKey key) throws Exception {
        var e = GroupKeyEnvelope.wrap(groupId, version, owner, verified(recipient), key);
        return payload("deviceId", recipient.deviceId().toString(), "encapsulatedKey",
                b64(e.encapsulatedKey().toByteArray()), "wrappedKey", b64(e.wrappedKey().toByteArray()),
                "signature", b64(e.signature().toByteArray()));
    }

    private static GroupKeyEnvelope readEnvelope(JsonObject e, int suite) {
        return new GroupKeyEnvelope(suite, bytes(e, "encapsulatedKey"), bytes(e, "wrappedKey"), bytes(e, "signature"));
    }

    private static DeviceKeys.VerifiedIdentity verified(DeviceKeys.Identity identity) throws Exception {
        return identity.verifyFingerprint(identity.fingerprint()); // Trusted, locally generated fixture keys only.
    }

    private static JsonObject encryptedPayload(int groupId, long conversation, int version, DeviceKeys sender,
                                               UUID requestId, SecretKey key, String text) throws Exception {
        var device = sender.identity();
        var context = new GroupMessageCipher.Context(groupId, conversation, version, device.userId(), device.deviceId(), requestId);
        var body = payload("conversationId", Long.toString(conversation), "clientMessageId", requestId.toString());
        body.add("encryptedContent", payload("ciphertext", b64(GroupMessageCipher.encrypt(key, context,
                text.getBytes(StandardCharsets.UTF_8))), "keyVersion", version, "senderDeviceId", device.deviceId().toString()));
        return body;
    }

    private static String sendAndVerify(AccountClient account, int groupId, JsonObject body, SecretKey key, String expected)
            throws Exception {
        var row = call(account, "MESSAGES.SEND", body).getAsJsonObject("message");
        check(openMessage(groupId, row, key).equals(expected), "SEND returns a decryptable encrypted message");
        return row.get("messageId").getAsString();
    }

    private static String openMessage(int groupId, JsonObject row, SecretKey key) throws Exception {
        check(row != null && row.get("encrypted").getAsBoolean() && row.has("content") && row.get("content").isJsonNull(),
                "Encrypted response contains an explicit null content field");
        var body = row.getAsJsonObject("encryptedContent");
        var context = new GroupMessageCipher.Context(groupId, row.get("conversationId").getAsLong(),
                body.get("keyVersion").getAsInt(), row.get("senderUserId").getAsInt(),
                UUID.fromString(body.get("senderDeviceId").getAsString()), UUID.fromString(row.get("clientMessageId").getAsString()));
        return new String(GroupMessageCipher.decrypt(key, context, bytes(body, "ciphertext").toByteArray()), StandardCharsets.UTF_8);
    }

    private static JsonObject messageFixture(JsonObject packet, int sender) {
        var row = packet.deepCopy();
        row.addProperty("senderUserId", sender);
        row.addProperty("encrypted", true);
        row.add("content", com.google.gson.JsonNull.INSTANCE);
        return row;
    }

    private static JsonObject findMessage(JsonArray items, String id) {
        return items.asList().stream().map(JsonElement::getAsJsonObject)
                .filter(row -> row.get("messageId").getAsString().equals(id)).findFirst().orElse(null);
    }

    private static String suffix() { return UUID.randomUUID().toString().substring(0, 8); }
    private static String b64(byte[] bytes) { return Base64.getEncoder().encodeToString(bytes); }
    private static Bytes bytes(JsonObject o, String key) {
        return Bytes.copyFrom(Base64.getDecoder().decode(o.get(key).getAsString()));
    }

    private static JsonObject payload(Object... fields) {
        var result = new JsonObject();
        for (int i = 0; i < fields.length; i += 2) {
            String name = (String) fields[i];
            Object value = fields[i + 1];
            switch (value) {
                case Number n -> result.addProperty(name, n);
                case Boolean b -> result.addProperty(name, b);
                case String s -> result.addProperty(name, s);
                default -> throw new IllegalArgumentException("Unsupported fixture field: " + name);
            }
        }
        return result;
    }

    private static <T> T await(CompletableFuture<T> result) throws Exception { return result.get(20, TimeUnit.SECONDS); }
    private static JsonObject call(AccountClient client, String action, JsonObject data) throws Exception {
        return await(client.request(action, data));
    }

    private static void expectError(AccountClient client, String action, JsonObject data, String code) throws Exception {
        try {
            call(client, action, data);
        } catch (ExecutionException failure) {
            check(failure.getCause() instanceof ClientTransport.RemoteError error && error.code().equals(code),
                    "Expected " + code + " for " + action);
            return;
        }
        throw new AssertionError("Unexpected success for " + action);
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        checks++;
    }
}
