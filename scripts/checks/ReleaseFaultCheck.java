import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.group14.common.protocol.KeyProtocol.PublishEnvelope;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.user.crypto.DeviceKeys;
import com.group14.user.crypto.GroupKeyEnvelope;
import com.group14.user.crypto.GroupMessageCipher;
import com.group14.user.services.AccountClient;
import com.group14.user.services.ChatClient;
import com.group14.user.services.GroupClient;
import com.group14.user.services.KeyClient;
import com.group14.user.services.ProfileClient;
import com.group14.user.transport.ClientTransport;
import com.google.crypto.tink.util.Bytes;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToLongFunction;
import javax.crypto.SecretKey;

/** Derived from Minh's RetryOfflineCheck (#221): coordinator keeps SQL barriers; children load their own RC role JAR. */
public final class ReleaseFaultCheck {
    private static final String SEND = "MESSAGES.SEND";
    private static final List<String> OFFLINE_TEXT = List.of("offline one", "offline two", "offline three");

    public static void main(String[]args)throws Exception{new ReleaseFaultCheck().exercise();}
    private static JdbcDatabase database(){
        var p=new java.util.Properties();try(var in=java.nio.file.Files.newInputStream(Path.of(System.getProperty("rc.server.dir"),"config.properties"))){p.load(in);}catch(IOException e){throw new java.io.UncheckedIOException(e);}
        return new JdbcDatabase(p.getProperty("db.url"),p.getProperty("db.user"),p.getProperty("db.password"));
    }
    private void exercise() throws Exception {
        var upstream = new AtomicInteger();
        try (var server = Child.start("server"); var relay = new TlsFaultRelay(upstream::get);
             var originalA = Child.start("user", "retry.offline.a"); var originalB = Child.start("user", "retry.offline.b")) {
            upstream.set(server.receive().getAsJsonObject().get("port").getAsInt());
            int aId = login(originalA, relay.port(), true);
            int bId = login(originalB, upstream.get(), true);
            long direct = originalA.call("direct", Map.of("peer", bId)).getAsLong();
            var first = draft(direct, "DIRECT response lost");
            long firstId = retryLost(relay, originalA, aId, first, originalB);
            System.out.printf("PASS 1 DIRECT: same message=%d, rows=1, B MESSAGE.CREATED=1%n", firstId);

            var interrupted = draft(direct, "sender JVM killed");
            try (var blocker = lockUser(aId)) {
                originalA.send("send", interrupted);
                DatabaseBarriers.waiters(blocker, 1);
                System.out.printf("T12 sender in flight: pid=%d clientMessageId=%s%n", originalA.process.pid(), nonce(interrupted));
                originalA.kill();
                blocker.commit();
            }
            try (var a = Child.start("user", "retry.offline.a")) {
                login(a, upstream.get(), false);
                long secondId = send(a, interrupted).id();
                check(rows(aId, interrupted) == 1, "Killed sender retry must store exactly one row");
                expectCreated(originalB, direct, secondId);
                noCreated(originalB, direct);
                System.out.printf("PASS 2 sender JVM: restarted pid=%d, message=%d, rows=1%n", a.process.pid(), secondId);

                var expected = new ArrayList<>(List.of(firstId, secondId));
                var offline = new ArrayList<Long>();
                ack(originalB, direct, secondId, true);
                var baseline = delivery(a, direct);
                check(baseline != null && baseline.read() == secondId, "Baseline read cursor must include the two earlier messages");
                originalB.close();
                for (String content : OFFLINE_TEXT) offline.add(send(a, draft(direct, content)).id());
                expected.addAll(offline);

                try (var b = Child.start("user", "retry.offline.b")) {
                    login(b, upstream.get(), false);
                    verifyOffline(a, b, bId, direct, secondId, offline);
                    restart(server, relay, upstream, a, aId, b, direct, expected, first, firstId);
                }
            }
        }
        System.out.println("PASS ReleaseFaultCheck: 6 scenarios (role-specific RC JARs, separate Server/User JVMs, TLS + PostgreSQL 16; server assembler fixture, no live services)");
    }

    private void verifyOffline(Child a, Child b, int bId, long direct, long previousRead, List<Long> offline) throws Exception {
        int unread = unread(b, direct);
        var backlog = history(b, direct).stream().filter(message -> message.id() > previousRead).toList();
        check(unread == 3 && ids(backlog).equals(offline)
                && backlog.stream().map(ChatClient.Message::content).toList().equals(OFFLINE_TEXT),
                "Expected three unread offline sends in order, got unread=" + unread + ", ids=" + ids(backlog));
        long latest = offline.getLast();
        ack(b, direct, latest, false);
        var delivered = delivery(a, direct);
        check(delivered.equals(new ChatClient.Delivery(direct, bId, latest, previousRead)) && unread(b, direct) == 3,
                "Delivered cursor must advance without changing read cursor: " + delivered);
        ack(b, direct, latest, true);
        var read = delivery(a, direct);
        check(read.equals(new ChatClient.Delivery(direct, bId, latest, latest)) && unread(b, direct) == 0,
                "Read cursor must advance and clear unread count: " + read);
        System.out.printf("PASS 3 offline B: unread=3 then 0, history=%s, delivered=%d, read=%d%n", offline, delivered.delivered(), read.read());
    }

    private void restart(Child server, TlsFaultRelay relay, AtomicInteger upstream, Child a, int aId, Child b,
                         long direct, List<Long> history, Map<String, ?> first, long firstId) throws Exception {
        long start = System.nanoTime();
        server.kill();
        a.send("disconnected", Map.of());
        b.send("disconnected", Map.of());
        check(a.receive().getAsBoolean() && b.receive().getAsBoolean(), "Both clients must detect server disconnect");
        long disconnectedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        check(disconnectedMs < 10_000, "Server EOF must reach both clients within 10s: " + disconnectedMs);

        try (var restarted = Child.start("server"); var c = Child.start("user", "retry.offline.c")) {
            upstream.set(restarted.receive().getAsJsonObject().get("port").getAsInt());
            login(a, relay.port(), false);
            int bId = login(b, upstream.get(), false);
            int cId = login(c, upstream.get(), true);
            check(ids(history(a, direct)).equals(history) && ids(history(b, direct)).equals(history),
                    "Both relogged clients must see pre-restart history in order: " + history);
            check(send(a, first).id() == firstId && rows(aId, first) == 1, "Pre-restart retry must keep one row and the same id");
            var fresh = send(a, draft(direct, "after server restart"));
            expectCreated(b, direct, fresh.id());
            System.out.printf("PASS 4 server restart: pids=%d->%d, EOF=%dms, history=%s, retry=%d, fresh=%d%n",
                    server.process.pid(), restarted.process.pid(), disconnectedMs, history, firstId, fresh.id());

            verifyGroups(relay, upstream.get(), a, aId, b, bId, c, cId);
            try (var clearPeer = Child.start("user", "retry.offline.b")) {
                login(clearPeer, upstream.get(), false);
                verifyClear(a, aId, clearPeer, bId, direct, first, firstId, fresh.id());
            }
        }
    }

    private void verifyGroups(TlsFaultRelay relay, int serverPort, Child a, int aId, Child b, int bId, Child c, int cId) throws Exception {
        var group = group(a, "Retry regular", bId, cId);
        var plain = draft(Long.parseLong(group.conversationId()), "regular group retry");
        long plainId = retryLost(relay, a, aId, plain, b, c);
        System.out.printf("PASS 5a regular group: message=%d, rows=1, B and C MESSAGE.CREATED=1 each%n", plainId);

        var encrypted = group(a, "Retry encrypted", bId, cId);
        int groupId = encrypted.groupId();
        long conversation = Long.parseLong(encrypted.conversationId());
        var owner = a.call("device", Map.of()).getAsJsonObject();
        var member = b.call("device", Map.of()).getAsJsonObject();
        var third = c.call("device", Map.of()).getAsJsonObject();
        var fingerprints = new JsonObject();
        for (var device : List.of(owner, member, third)) {
            fingerprints.add(device.get("deviceId").getAsString(), device.get("fingerprint"));
        }
        int epoch = a.call("publish", Map.of("group", groupId, "fingerprints", fingerprints)).getAsInt();
        long before = counter(groupId, epoch);
        var cipher = a.call("seal", Map.of("group", groupId, "conversation", conversation, "content", "encrypted group retry",
                "ownerFingerprint", owner.get("fingerprint"))).getAsJsonObject();
        long cipherId = retryLost(relay, a, aId, Map.of("cipher", cipher), b, c);
        byte[] frame = Base64.getDecoder().decode(cipher.get("ciphertext").getAsString());
        check(counter(groupId, epoch) == before + 1 && scalar("""
                SELECT count(*) FROM messages WHERE message_id=? AND is_encrypted AND content IS NULL AND ciphertext=?
                """, cipherId, frame) == 1, "Encrypted retry must persist only the same ciphertext and add one to messages_sent");
        System.out.printf("PASS 5b encrypted group: message=%d, rows=1, content=NULL, messages_sent=%d->%d%n", cipherId, before, before + 1);

        login(b, relay.port(), false);
        var sealed = b.call("seal", Map.of("group", groupId, "conversation", conversation, "content", "old pending ciphertext",
                "ownerFingerprint", owner.get("fingerprint"))).getAsJsonObject();
        var pending = Map.of("cipher", sealed);
        var fault = relay.arm(TlsFaultRelay.Mode.CLOSE_BEFORE_REQUEST, SEND);
        b.send("send", pending);
        fault.await();
        check(fault.frame.getAsJsonObject("payload").get("clientMessageId").getAsString().equals(nonce(pending).toString()),
                "Relay must drop the old pending request before forwarding it");
        b.error("IO");
        check(rows(bId, pending) == 0, "Old pending send must be uncommitted before removal");
        b.close();
        a.call("remove", Map.of("group", groupId, "member", bId));
        try (var removed = Child.start("user", "retry.offline.b")) {
            login(removed, serverPort, false);
            removed.send("send", pending);
            removed.error("NOT_FOUND");
            check(rows(bId, pending) == 0 && counter(groupId, epoch) == before + 1,
                    "Removed offline member must not store old pending ciphertext or consume quota");
        }
        noCreated(c, conversation);
        System.out.println("PASS 5c offline removal: old ciphertext retry NOT_FOUND, rows=0, messages_sent unchanged");
    }

    private void verifyClear(Child a, int aId, Child b, int bId, long direct, Map<String, ?> old, long oldId, long watermark) throws Exception {
        try (var blocker = lockUser(bId)) {
            b.send("clear", Map.of("conversation", direct));
            DatabaseBarriers.waiters(blocker, 1);
            a.send("send", old);
            DatabaseBarriers.waiters(blocker, 2);
            blocker.commit();
        }
        check(b.receive().getAsLong() == watermark, "CLEAR must use the last visible pre-CLEAR message as its watermark");
        check(message(a.receive()).id() == oldId && rows(aId, old) == 1, "Concurrent retry must return only its old row");
        check(history(b, direct).isEmpty() && unread(b, direct) == 0, "Cleared history must not resurrect the retried message");
        noCreated(b, direct);
        check(ids(history(a, direct)).contains(oldId), "CLEAR must leave existing history visible to A");
        var fresh = send(a, draft(direct, "after CLEAR"));
        expectCreated(b, direct, fresh.id());
        check(fresh.id() > watermark && ids(history(b, direct)).equals(List.of(fresh.id())), "Only post-CLEAR send must be visible to B");
        System.out.printf("PASS 6 CLEAR with SEND queued: retry=%d, prior latest=%d, B sees only fresh=%d%n", oldId, watermark, fresh.id());
    }

    private long retryLost(TlsFaultRelay relay, Child sender, int userId, Map<String, ?> draft, Child... peers) throws Exception {
        var fault = relay.arm(TlsFaultRelay.Mode.CLOSE_AFTER_RESPONSE, SEND);
        sender.send("send", draft);
        fault.await();
        check(fault.frame.get("success").getAsBoolean(), "Server must complete the first SEND before its response is dropped");
        var first = fault.frame.getAsJsonObject("payload").getAsJsonObject("message");
        long id = first.get("messageId").getAsLong();
        sender.error("IO");
        login(sender, relay.port(), false);
        var retry = send(sender, draft);
        check(retry.id() == id && retry.clientId().equals(nonce(draft).toString()) && rows(userId, draft) == 1,
                "Retry must return the dropped response's stored id and leave exactly one row");
        for (var peer : peers) {
            var event = expectCreated(peer, retry.conversation(), id);
            check(Protocol.GSON.toJsonTree(event).equals(Protocol.GSON.toJsonTree(retry)),
                    "MESSAGE.CREATED must match the stored DTO, including payload");
            noCreated(peer, retry.conversation());
        }
        if (draft.get("cipher") instanceof JsonObject cipher) {
            String encoded = cipher.get("ciphertext").getAsString();
            check(first.get("content").isJsonNull() && retry.content() == null && retry.encrypted()
                    && encoded.equals(first.getAsJsonObject("encryptedContent").get("ciphertext").getAsString())
                    && Arrays.equals(Base64.getDecoder().decode(encoded), retry.encryptedContent().ciphertext()),
                    "Encrypted response and retry must retain the exact frame with no plaintext");
        } else {
            check(draft.get("content").equals(retry.content()), "Retry must retain the original plaintext of a regular send");
        }
        return id;
    }

    private static int login(Child child, int port, boolean register) throws Exception {
        return child.call("login", Map.of("port", port, "register", register)).getAsInt();
    }

    private static GroupClient.Group group(Child a, String name, int... members) throws Exception {
        return Protocol.GSON.fromJson(a.call("group", Map.of("name", name, "members", members)), GroupClient.Group.class);
    }

    private static ChatClient.Message message(JsonElement value) { return Protocol.GSON.fromJson(value, ChatClient.Message.class); }
    private static ChatClient.Message send(Child child, Map<String, ?> draft) throws Exception { return message(child.call("send", draft)); }
    private static Map<String, ?> draft(long conversation, String content) {
        return Map.of("conversation", conversation, "nonce", UUID.randomUUID(), "content", content);
    }
    private static UUID nonce(Map<String, ?> draft) {
        return draft.get("cipher") instanceof JsonObject cipher ? UUID.fromString(cipher.get("nonce").getAsString()) : (UUID) draft.get("nonce");
    }
    private static ChatClient.Message created(Child child, long conversation, int waitMs) throws Exception {
        return message(child.call("created", Map.of("conversation", conversation, "waitMs", waitMs)));
    }
    private static ChatClient.Message expectCreated(Child child, long conversation, long id) throws Exception {
        var event = created(child, conversation, 10_000);
        check(event != null && event.id() == id, "Expected MESSAGE.CREATED for message " + id + ", got " + event);
        return event;
    }
    private static void noCreated(Child peer, long conversation) throws Exception {
        check(created(peer, conversation, 350) == null, "Unexpected MESSAGE.CREATED for conversation " + conversation);
    }
    private static ChatClient.Delivery delivery(Child child, long conversation) throws Exception {
        return Protocol.GSON.fromJson(child.call("delivery", Map.of("conversation", conversation)), ChatClient.Delivery.class);
    }
    private static void ack(Child child, long conversation, long message, boolean read) throws Exception {
        child.call("ack", Map.of("conversation", conversation, "message", message, "read", read));
    }
    private static int unread(Child child, long conversation) throws Exception {
        return child.call("unread", Map.of("conversation", conversation)).getAsInt();
    }
    private static List<ChatClient.Message> history(Child child, long conversation) throws Exception {
        return Protocol.GSON.fromJson(child.call("history", Map.of("conversation", conversation)), new TypeToken<List<ChatClient.Message>>() {});
    }
    private static List<Long> ids(List<ChatClient.Message> history) { return history.stream().map(ChatClient.Message::id).toList(); }

    private static Connection lockUser(int actor) throws Exception {
        var connection = database().openConnection();
        try {
            connection.setAutoCommit(false);
            try (var statement = connection.prepareStatement("SELECT user_id FROM users WHERE user_id=? FOR UPDATE")) {
                statement.setInt(1, actor);
                try (var result = statement.executeQuery()) { check(result.next(), "Lock fixture user " + actor); }
            }
            return connection;
        } catch (Exception | AssertionError e) {
            connection.close();
            throw e;
        }
    }

    private static long rows(int userId, Map<String, ?> draft) throws Exception {
        return scalar("SELECT count(*) FROM messages WHERE sender_id=? AND client_message_id=?", userId, nonce(draft));
    }
    private static long counter(int group, int epoch) throws Exception {
        return scalar("SELECT messages_sent FROM group_key_epochs WHERE group_id=? AND key_version=?", group, epoch);
    }
    private static long scalar(String sql, Object... params) throws Exception {
        try (var connection = database().openConnection(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) statement.setObject(i + 1, params[i]);
            try (var result = statement.executeQuery()) {
                check(result.next(), "Expected one PostgreSQL row from " + sql);
                return result.getLong(1);
            }
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
    private static JsonObject json(Map<String, ?> value) { return Protocol.GSON.toJsonTree(value).getAsJsonObject(); }
    private static void reply(JsonObject value) { System.out.println(Protocol.GSON.toJson(value)); }

    private static final class Child implements AutoCloseable {
        private final Process process;
        private final BufferedWriter input;
        private final BlockingQueue<String> output = new LinkedBlockingQueue<>();

        private Child(Process process) {
            this.process = process;
            input = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
            Thread.ofVirtual().start(() -> {
                try (var stdout = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = stdout.readLine()) != null) output.add(line);
                } catch (IOException failed) {
                    if (process.isAlive()) System.err.println("Failed reading child stdout: " + failed);
                } finally {
                    output.add("");
                }
            });
        }

        static Child start(String... args) throws IOException {
            boolean server=args[0].equals("server");Path directory=Path.of(System.getProperty(server?"rc.server.dir":"rc.user.dir"));
            String role=server?"Server":"User";
            String cp=directory.resolve("Chat"+role+".jar")+java.io.File.pathSeparator+(directory.resolve("lib").toString()+java.io.File.separator+"*")+java.io.File.pathSeparator+System.getProperty("rc.checks.dir");
            var command=new ArrayList<>(List.of(Path.of(System.getProperty("java.home"),"bin","java").toString(),"-Dfile.encoding=UTF-8","-cp",cp,server?"ReleaseFaultServer":"ReleaseFaultUser"));
            if(!server)command.add(args[1]);
            var builder=new ProcessBuilder(command).directory(directory.toFile()).redirectError(ProcessBuilder.Redirect.INHERIT);
            builder.environment().keySet().removeIf(n->n.startsWith("PG")||n.startsWith("JDBC_")||n.startsWith("CHAT_")||java.util.Set.of("JAVA_TOOL_OPTIONS","JDK_JAVA_OPTIONS","_JAVA_OPTIONS").contains(n));
            return new Child(builder.start());
        }

        void send(String action, Map<String, ?> payload) throws IOException {
            input.write(Protocol.GSON.toJson(json(Map.of("action", action, "payload", payload))));
            input.newLine();
            input.flush();
        }

        JsonElement call(String action, Map<String, ?> payload) throws Exception {
            send(action, payload);
            return receive();
        }

        private JsonObject next() throws Exception {
            String line = output.poll(20, TimeUnit.SECONDS);
            if (line != null && line.isEmpty()) throw new EOFException("Child stdout closed: pid=" + process.pid());
            check(line != null, "Timed out waiting for child pid=" + process.pid());
            return JsonParser.parseString(line).getAsJsonObject();
        }

        JsonElement receive() throws Exception {
            var result = next();
            check(!result.has("error"), "Child command failed: " + result);
            return result.has("value") ? result.get("value") : result;
        }

        void error(String expected) throws Exception {
            var result = next();
            check(result.has("error") && expected.equals(result.get("error").getAsString()),
                    "Expected child error " + expected + ", got " + result);
        }

        void kill() throws InterruptedException {
            process.destroyForcibly();
            check(process.waitFor(5, TimeUnit.SECONDS), "JVM did not exit after kill: pid=" + process.pid());
        }

        @Override public void close() throws Exception {
            try {
                input.close();
                if (!process.waitFor(5, TimeUnit.SECONDS)) kill();
            } finally {
                if (process.isAlive()) kill();
            }
        }
    }


}
