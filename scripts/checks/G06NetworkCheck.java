import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;

/** G06 exercises independently authenticated clients and verifies the committed database state. */
public final class G06NetworkCheck {
    private record Group(int id, String conversation) {}
    private record Outcome(JsonObject result, String error, String message) {}
    private record Race(Outcome first, Outcome second) {}
    private static int checks;

    public static void main(String[] args) throws Exception {
        var database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        int moderator = userId(database, "minh.demo");
        int member = userId(database, "khoa.demo");
        int owner = userId(database, "anh.demo");
        int other = userId(database, "other.demo");
        var dispatcher = ServerMain.createDispatcher(database, new SessionRegistry(),
                (email, password) -> { throw new AssertionError("Unexpected SMTP use in G06"); },
                request -> { throw new AssertionError("Unexpected provider use in G06"); });
        var listener = TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12", "group14secret"), 0);
        var trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        try (var server = new ChatServer(listener, dispatcher, new ChatServer.Settings(8,32,16,100,45000,8000))) {
            server.start();
            try (var primary = login(trust, server.port(), "anh.demo");
                 var participant = login(trust, server.port(), "khoa.demo");
                 var observer = login(trust, server.port(), "minh.demo");
                 var admin = login(trust, server.port(), "admin")) {
                check("VALIDATION_ERROR".equals(request(primary, "GROUPS.CREATE", "name", "G06 Invalid",
                        "memberUserIds", List.of(member, Integer.MAX_VALUE)).error()), "invalid creation refused");
                check(count(database, "SELECT count(*) FROM public.chat_groups WHERE group_name='G06 Invalid'") == 0,
                        "invalid creation leaves no group");
                Group group = create(primary, "G06 Membership", moderator, member);
                check("VALIDATION_ERROR".equals(request(primary, "GROUPS.ADD_MEMBERS", "groupId", group.id(),
                        "memberUserIds", List.of(other, Integer.MAX_VALUE)).error()), "invalid batch refused");
                check(count(database, "SELECT count(*) FROM public.group_members WHERE group_id=? AND user_id=?",
                        group.id(), other) == 0, "invalid batch does not add the otherwise valid user");

                exerciseSend(database, primary, participant, observer, moderator, member);
                String fixture = fixtureMessage(database, group.conversation(), owner);
                var removed = race(
                        () -> request(primary, "GROUPS.REMOVE_MEMBER", "groupId", group.id(), "targetUserId", member),
                        () -> request(participant, "GROUPS.LEAVE", "groupId", group.id()));
                check(removed.first().error() == null && removed.second().error() == null,
                        "kick and leave both reach the same final membership");
                check(count(database, "SELECT count(*) FROM public.group_members WHERE group_id=? AND user_id=?",
                        group.id(), member) == 0, "member is removed once");
                check(count(database, "SELECT count(*) FROM public.eligible_senders WHERE conversation_id=? AND user_id=?",
                        Long.parseLong(group.conversation()), member) == 0, "removed user cannot send");
                check(visible(database, group, member, fixture), "previously visible history is retained");

                Group succession = create(primary, "G06 Owner", moderator, member);
                requireSuccess(request(primary, "GROUPS.SET_ROLE", "groupId", succession.id(),
                        "targetUserId", moderator, "role", "ADMIN"));
                var departure = race(
                        () -> request(primary, "GROUPS.LEAVE", "groupId", succession.id()),
                        () -> request(admin, "ADMIN.USERS.SET_STATE", "targetUserId", owner, "state", "LOCKED"));
                check(departure.first().error() == null
                        || Set.of("SESSION_REVOKED", "UNAUTHENTICATED").contains(departure.first().error()),
                        "owner leave may finish before the lock, or observe the revoked session");
                requireSuccess(departure.second());
                check(count(database, "SELECT count(*) FROM public.group_members WHERE group_id=? AND user_id=? AND role='OWNER'",
                        succession.id(), moderator) == 1, "lock and leave elect the same eligible group admin");
                check(count(database, """
                        SELECT count(*) FROM public.chat_groups g WHERE g.closed_at IS NULL AND
                          (SELECT count(*) FROM public.group_members gm JOIN public.users u USING(user_id)
                           WHERE gm.group_id=g.group_id AND gm.role='OWNER' AND u.status='ACTIVE'
                             AND u.deleted_at IS NULL) <> 1
                        """) == 0, "every open group has one eligible owner");
            }
        }
        System.out.println("PASS G06NetworkCheck: " + checks + " regular-group checks via TLS");
    }

    private static void exerciseSend(JdbcDatabase database, ClientTransport owner, ClientTransport participant,
            ClientTransport observer, int moderator, int member) throws Exception {
        Group group = create(owner, "G06 Send", member, moderator);
        String before = messageId(send(participant, group, "before kick"));
        String afterText = "after kick " + UUID.randomUUID();
        var events = new LinkedBlockingQueue<JsonObject>();
        var observerEvents = new LinkedBlockingQueue<JsonObject>();
        try (var subscription = participant.subscribe("MESSAGE.CREATED", events::add);
             var observerSubscription = observer.subscribe("MESSAGE.CREATED", observerEvents::add)) {
            var result = race(() -> send(participant, group, "racing kick"),
                    () -> request(owner, "GROUPS.REMOVE_MEMBER", "groupId", group.id(), "targetUserId", member));
            requireSuccess(result.second());
            if (result.first().error() == null) {
                check(visible(database, group, member, messageId(result.first())),
                        "a racing send may succeed only within the committed visibility boundary");
            } else {
                check(Set.of("FORBIDDEN","CONFLICT","NOT_FOUND").contains(result.first().error()),
                        "a send losing to kick is rejected for loss of membership");
            }
            check(visible(database, group, member, before), "sent history before kick remains visible");
            String after = messageId(send(owner, group, afterText));
            check(!visible(database, group, member, after), "message committed after kick is invisible");
            var denied = send(participant, group, "sent after kick");
            check(denied.error() != null && Set.of("FORBIDDEN","CONFLICT","NOT_FOUND").contains(denied.error()),
                    "departed member cannot submit a new group message");
            check(received(observerEvents, after, 5), "remaining member receives committed message event");
            check(!received(events, after, 1), "departed member receives no post-kick message event");
        }
    }

    private static boolean received(LinkedBlockingQueue<JsonObject> events, String id, int seconds)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (System.nanoTime() < deadline) {
            var event = events.poll(100, TimeUnit.MILLISECONDS);
            if (event != null && event.getAsJsonObject("message").get("messageId").getAsString().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static Race race(Callable<Outcome> first, Callable<Outcome> second) throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var left = executor.submit(() -> { ready.countDown(); start.await(); return first.call(); });
            var right = executor.submit(() -> { ready.countDown(); start.await(); return second.call(); });
            boolean bothReady = ready.await(5, TimeUnit.SECONDS);
            start.countDown();
            if (!bothReady) { throw new AssertionError("concurrent clients did not reach start barrier"); }
            return new Race(left.get(15, TimeUnit.SECONDS), right.get(15, TimeUnit.SECONDS));
        }
    }

    private static ClientTransport login(SSLContext trust, int port, String username) throws Exception {
        var client = new ClientTransport(TLSUtil.connect(trust, "localhost", port, 8000),
                Runnable::run, 10000, 30000, 32, 64);
        try {
            requireSuccess(request(client, "AUTH.LOGIN", "username", username, "password", "DemoV1!2026"));
            return client;
        } catch (Exception | AssertionError failure) {
            client.close();
            throw failure;
        }
    }

    private static Group create(ClientTransport client, String name, Integer... ids) throws Exception {
        var result = requireSuccess(request(client,"GROUPS.CREATE","name",name,"memberUserIds",List.of(ids)));
        return new Group(result.getAsJsonObject("group").get("groupId").getAsInt(),
                result.get("conversationId").getAsString());
    }

    private static Outcome send(ClientTransport client, Group group, String text) throws Exception {
        return request(client, "MESSAGES.SEND", "conversationId", group.conversation(),
                "clientMessageId", UUID.randomUUID().toString(), "content", text);
    }

    private static String messageId(Outcome sent) {
        return requireSuccess(sent).getAsJsonObject("message").get("messageId").getAsString();
    }

    private static Outcome request(ClientTransport client, String action, Object... pairs) throws Exception {
        var payload = new JsonObject();
        for (int i = 0; i < pairs.length; i += 2) {
            payload.add((String) pairs[i], Protocol.GSON.toJsonTree(pairs[i + 1]));
        }
        try {
            return new Outcome(client.request(action, payload).get(12, TimeUnit.SECONDS), null, null);
        } catch (ExecutionException failure) {
            if (failure.getCause() instanceof ClientTransport.RemoteError remote) {
                return new Outcome(null, remote.code(), remote.getMessage());
            }
            throw failure;
        }
    }

    private static JsonObject requireSuccess(Outcome response) {
        check(response.error() == null, "Unexpected failure: " + response.error() + " " + response.message());
        return response.result();
    }

    private static int userId(JdbcDatabase database, String username) throws SQLException {
        return count(database, "SELECT user_id FROM public.users WHERE username=?", username);
    }

    private static boolean visible(JdbcDatabase db, Group group, int user, String id) throws SQLException {
        return count(db, "SELECT count(*) FROM public.visible_messages(?,?) WHERE message_id=?",
                user, Long.parseLong(group.conversation()), Long.parseLong(id)) == 1;
    }

    private static String fixtureMessage(JdbcDatabase db, String conversation, int sender) throws SQLException {
        try (var connection = db.openConnection();
             var s = connection.prepareStatement("""
                 INSERT INTO public.messages(conversation_id,sender_id,content) VALUES (?,?,'G06 history')
                 RETURNING message_id
                 """)) {
            s.setLong(1, Long.parseLong(conversation));
            s.setInt(2, sender);
            try (var rows = s.executeQuery()) { rows.next(); return rows.getString(1); }
        }
    }

    private static int count(JdbcDatabase db, String sql, Object... values) throws SQLException {
        try (var connection = db.openConnection(); var s = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) { s.setObject(i + 1, values[i]); }
            try (var rows = s.executeQuery()) { rows.next(); return rows.getInt(1); }
        }
    }

    private static void check(boolean valid, String reason) {
        if (!valid) { throw new AssertionError(reason); }
        checks++;
    }
}
