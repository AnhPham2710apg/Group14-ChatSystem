import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.AccountHandlers;
import com.group14.server.network.ChatServer;
import com.group14.server.network.Dispatcher;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.RegistrationRequest;
import com.group14.server.services.account.RegistrationService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;

/** M2 regression on disposable PostgreSQL 16 and the same TLS dispatcher wiring as ServerMain. */
public final class M2NetworkCheck {
    private static final String PASSWORD = "M2 check password";
    private static int checks;

    private record User(int id, String username) {}

    public static void main(String[] args) throws Exception {
        var database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        var registration = new RegistrationService(database);
        var owner = user(registration, "m2.owner");
        var moderator = user(registration, "m2.moderator");
        var member = user(registration, "m2.member");
        var outsider = user(registration, "m2.outsider");
        var reporterTarget = user(registration, "m2.report.target");
        var admin = user(registration, "m2.admin");
        try (var connection = database.openConnection();
             var statement = connection.prepareStatement("UPDATE public.users SET role='ADMIN' WHERE user_id=?")) {
            statement.setInt(1, admin.id());
            statement.executeUpdate();
        }
        var dispatcher=ServerMain.createDispatcher(database,new SessionRegistry(),(email,password)->{throw new AssertionError("No live SMTP in M2 check");},prompt->{throw new AssertionError("No provider in M2 check");});
        var listener = TLSUtil.createSSLServerSocket(
                TLSUtil.serverContext("certs/server-keystore.p12", "group14secret"), 0);
        SSLContext trust = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        try (var server = new ChatServer(listener, dispatcher, new ChatServer.Settings(8, 32, 16, 100, 45000, 8000))) {
            server.start();
            try (var ownerClient = login(trust, server.port(), owner);
                 var moderatorClient = login(trust, server.port(), moderator);
                 var memberClient = login(trust, server.port(), member);
                 var outsiderClient = login(trust, server.port(), outsider);
                 var targetClient = login(trust, server.port(), reporterTarget);
                 var adminClient = login(trust, server.port(), admin)) {
                exerciseGroups(database, ownerClient, moderatorClient, memberClient, outsiderClient, adminClient,
                        owner, moderator, member, outsider);
                exerciseActivityAndSpam(ownerClient, targetClient, adminClient, owner, reporterTarget,
                        trust, server.port());
            }
        }
        System.out.println("PASS M2NetworkCheck: " + checks + " checks");
    }

    private static User user(RegistrationService registration, String username) throws Exception {
        int id = registration.register(new RegistrationRequest(username, PASSWORD, username,
                username + "@example.test", null, null, "OTHER"));
        return new User(id, username);
    }

    private static ClientTransport login(SSLContext trust, int port, User user) throws Exception {
        var client = new ClientTransport(TLSUtil.connect(trust, "localhost", port, 8000),
                Runnable::run, 10000, 30000, 32, 64);
        try {
            call(client, "AUTH.LOGIN", "username", user.username(), "password", PASSWORD);
            return client;
        } catch (Exception failure) {
            client.close();
            throw failure;
        }
    }

    private static void exerciseGroups(JdbcDatabase db, ClientTransport ownerClient, ClientTransport moderatorClient,
            ClientTransport memberClient, ClientTransport outsiderClient, ClientTransport adminClient,
            User owner, User moderator, User member, User outsider) throws Exception {
        var ownerEvents = new LinkedBlockingQueue<JsonObject>();
        var moderatorEvents = new LinkedBlockingQueue<JsonObject>();
        var memberEvents = new LinkedBlockingQueue<JsonObject>();
        var outsiderEvents = new LinkedBlockingQueue<JsonObject>();
        var adminEvents = new LinkedBlockingQueue<JsonObject>();
        try (var a = ownerClient.subscribe("GROUP.CHANGED", ownerEvents::add);
             var b = moderatorClient.subscribe("GROUP.CHANGED", moderatorEvents::add);
             var c = memberClient.subscribe("GROUP.CHANGED", memberEvents::add);
             var d = outsiderClient.subscribe("GROUP.CHANGED", outsiderEvents::add);
             var e = adminClient.subscribe("GROUP.CHANGED", adminEvents::add)) {
            var created = call(ownerClient, "GROUPS.CREATE", "name", "M2 Group",
                    "memberUserIds", List.of(moderator.id(), member.id()));
            int groupId = created.getAsJsonObject("group").get("groupId").getAsInt();
            String conversation = created.get("conversationId").getAsString();
            event(ownerEvents, groupId, "CREATED");
            event(moderatorEvents, groupId, "CREATED");
            event(memberEvents, groupId, "CREATED");
            event(adminEvents, groupId, "CREATED");
            check(outsiderEvents.poll(200, TimeUnit.MILLISECONDS) == null, "outsider receives no group metadata");
            reject(outsiderClient, "FORBIDDEN", "GROUPS.GET", "groupId", groupId);
            reject(memberClient, "FORBIDDEN", "ADMIN.GROUPS.LIST");
            reject(memberClient, "VALIDATION_ERROR", "GROUPS.REMOVE_MEMBER",
                    "groupId", groupId, "targetUserId", owner.id(), "role", "OWNER");
            reject(memberClient, "FORBIDDEN", "GROUPS.REMOVE_MEMBER",
                    "groupId", groupId, "targetUserId", moderator.id());
            reject(memberClient, "FORBIDDEN", "GROUPS.SET_ROLE",
                    "groupId", groupId, "targetUserId", moderator.id(), "role", "ADMIN");

            call(memberClient, "GROUPS.RENAME", "groupId", groupId, "name", "M2 Renamed");
            event(moderatorEvents, groupId, "RENAMED");
            event(memberEvents, groupId, "RENAMED");
            event(adminEvents, groupId, "RENAMED");
            check("M2 Renamed".equals(call(adminClient, "ADMIN.GROUPS.GET", "groupId", groupId)
                    .getAsJsonObject("group").get("name").getAsString()), "administrator reads committed group name");

            call(ownerClient, "GROUPS.SET_ROLE", "groupId", groupId, "targetUserId", moderator.id(), "role", "ADMIN");
            event(memberEvents, groupId, "ROLE_CHANGED");
            event(moderatorEvents, groupId, "ROLE_CHANGED");
            check(hasRole(call(adminClient, "ADMIN.GROUPS.GET", "groupId", groupId), moderator.id(), "ADMIN"),
                    "group role committed");
            reject(moderatorClient, "FORBIDDEN", "GROUPS.REMOVE_MEMBER",
                    "groupId", groupId, "targetUserId", owner.id());

            String prior = fixtureGroupMessage(db, conversation, owner.id(), "Before removal");
            call(moderatorClient, "GROUPS.REMOVE_MEMBER", "groupId", groupId, "targetUserId", member.id());
            event(memberEvents, groupId, "ACCESS_LOST");
            String absent = fixtureGroupMessage(db, conversation, owner.id(), "During absence");
            reject(memberClient, "FORBIDDEN", "GROUPS.GET", "groupId", groupId);
            var departedHistory = call(memberClient, "MESSAGES.LIST", "conversationId", conversation);
            check(hasMessage(departedHistory, prior) && !hasMessage(departedHistory, absent),
                    "departed participant can see only previously available history");
            try (var connection = db.openConnection();
                 var statement = connection.prepareStatement(
                         "SELECT 1 FROM public.eligible_senders WHERE conversation_id=? AND user_id=?")) {
                statement.setLong(1, Long.parseLong(conversation));
                statement.setInt(2, member.id());
                try (var rows = statement.executeQuery()) {
                    check(!rows.next(), "departed participant is not a permitted sender");
                }
            }
            var memberAcks = new LinkedBlockingQueue<JsonObject>();
            try (var ack = memberClient.subscribe("MESSAGE.DELIVERY_CHANGED", memberAcks::add)) {
                call(ownerClient, "MESSAGES.ACK_READ", "conversationId", conversation, "messageId", absent);
                check(memberAcks.poll(250, TimeUnit.MILLISECONDS) == null, "removed user misses subsequent receipt events");
            }

            call(moderatorClient, "GROUPS.ADD_MEMBERS", "groupId", groupId, "memberUserIds", List.of(member.id()));
            event(memberEvents, groupId, "MEMBERS_CHANGED");
            String resumed = fixtureGroupMessage(db, conversation, owner.id(), "After rejoin");
            call(moderatorClient, "GROUPS.ADD_MEMBERS", "groupId", groupId, "memberUserIds", List.of(member.id()));
            var newHistory = call(memberClient, "MESSAGES.LIST", "conversationId", conversation);
            check(hasMessage(newHistory, prior) && !hasMessage(newHistory, absent) && hasMessage(newHistory, resumed),
                    "rejoin preserves authorized intervals, excludes absence, retry leaves them unchanged");
            reject(ownerClient, "VALIDATION_ERROR", "GROUPS.LEAVE", "groupId", groupId, "successorUserId", owner.id());
            var left = call(ownerClient, "GROUPS.LEAVE", "groupId", groupId);
            check(left.get("ownerId").getAsInt() == moderator.id(), "active admin is the default successor");
            event(ownerEvents, groupId, "ACCESS_LOST");
            check(hasRole(call(memberClient, "GROUPS.GET", "groupId", groupId), moderator.id(), "OWNER"),
                    "remaining members see committed successor");

            var explicit = call(moderatorClient, "GROUPS.CREATE", "name", "M2 Explicit successor",
                    "memberUserIds", List.of(owner.id(), member.id()));
            int explicitId = explicit.getAsJsonObject("group").get("groupId").getAsInt();
            call(moderatorClient, "GROUPS.SET_ROLE", "groupId", explicitId,
                    "targetUserId", owner.id(), "role", "ADMIN");
            var explicitDeparture = call(moderatorClient, "GROUPS.LEAVE", "groupId", explicitId,
                    "successorUserId", member.id());
            check(explicitDeparture.get("ownerId").getAsInt() == member.id()
                    && hasRole(call(adminClient, "ADMIN.GROUPS.GET", "groupId", explicitId), member.id(), "OWNER"),
                    "an eligible explicit successor takes priority over a group admin");

            var closing = call(moderatorClient, "GROUPS.CREATE", "name", "M2 Closing",
                    "memberUserIds", List.of(outsider.id()));
            int closingId = closing.getAsJsonObject("group").get("groupId").getAsInt();
            String closedConversation = closing.get("conversationId").getAsString();
            String preserved = fixtureGroupMessage(db, closedConversation, moderator.id(), "Preserved after closing");
            call(outsiderClient, "GROUPS.LEAVE", "groupId", closingId);
            var closed = call(moderatorClient, "GROUPS.LEAVE", "groupId", closingId);
            check(!closed.get("closedAt").isJsonNull(), "no eligible successor closes the group");
            check(hasMessage(call(moderatorClient, "MESSAGES.LIST", "conversationId", closedConversation), preserved),
                    "closing preserves authorized history");
        }
    }

    private static void exerciseActivityAndSpam(ClientTransport ownerClient, ClientTransport targetClient,
            ClientTransport adminClient, User owner, User target, SSLContext trust, int port) throws Exception {
        String launch = UUID.randomUUID().toString();
        check(call(ownerClient, "APP.OPEN", "launchId", launch).get("recorded").getAsBoolean(), "record launch");
        call(ownerClient, "APP.OPEN", "launchId", launch);
        try (var reconnected = login(trust, port, owner)) {
            check(call(reconnected, "APP.OPEN", "launchId", launch).get("recorded").getAsBoolean(),
                    "same launch can be retried on a different authenticated connection");
        }
        reject(ownerClient, "VALIDATION_ERROR", "APP.OPEN", "launchId", "bad-id");
        reject(ownerClient, "FORBIDDEN", "ADMIN.ACTIVITY.LIST",
                "from", OffsetDateTime.now().minusDays(1).toString(), "until", OffsetDateTime.now().plusDays(1).toString());

        reject(ownerClient, "VALIDATION_ERROR", "SPAM.SUBMIT", "targetUserId", owner.id(), "reasonCode", "SPAM");
        reject(ownerClient, "FORBIDDEN", "SPAM.SUBMIT", "targetUserId", target.id(), "reasonCode", "SPAM");
        var direct = call(targetClient, "CONVERSATIONS.OPEN_DIRECT", "targetUserId", owner.id());
        call(targetClient, "MESSAGES.SEND", "conversationId", direct.get("conversationId").getAsString(),
                "clientMessageId", UUID.randomUUID().toString(), "content", "Direct received from test account");
        String from = OffsetDateTime.now().minusHours(1).toString();
        String until = OffsetDateTime.now().plusHours(1).toString();
        var opened = call(adminClient, "ADMIN.ACTIVITY.LIST", "from", from, "until", until,
                "query", owner.username(), "comparator", "EQ", "threshold", 1);
        check(first(opened).get("openCount").getAsLong() == 1, "retries do not increase open count");
        check(first(opened).get("groupChatCount").getAsLong() == 1,
                "multiple sends count as one distinct group");
        var chatOnly = first(call(adminClient, "ADMIN.ACTIVITY.LIST", "from", from, "until", until,
                "query", target.username(), "comparator", "EQ", "threshold", 0));
        check(chatOnly.get("openCount").getAsLong() == 0 && chatOnly.get("directChatCount").getAsLong() == 1,
                "chat-only accounts appear with zero opens");
        var months = call(adminClient, "ADMIN.STATS.MONTHLY", "year", 1900, "type", "ACTIVITY").getAsJsonArray("items");
        check(months.size() == 12, "monthly chart contains all 12 months");
        for (int i = 0; i < months.size(); i++) {
            var month = months.get(i).getAsJsonObject();
            if (month.get("month").getAsInt() != i + 1 || month.get("count").getAsLong() != 0) {
                throw new AssertionError("Months with no data should be ordered and filled with zero");
            }
        }
        checks++;

        reject(ownerClient, "VALIDATION_ERROR", "SPAM.SUBMIT", "targetUserId", target.id(), "reasonCode", "OTHER");
        int report = call(ownerClient, "SPAM.SUBMIT", "targetUserId", target.id(), "reasonCode", "OTHER",
                "reasonDetail", "Test report").get("reportId").getAsInt();
        int repeated = call(ownerClient, "SPAM.SUBMIT", "targetUserId", target.id(), "reasonCode", "SPAM")
                .get("reportId").getAsInt();
        check(report == repeated, "one report for the same pair per cycle");
        reject(ownerClient, "FORBIDDEN", "ADMIN.SPAM.RESOLVE", "reportId", report, "resolution", "PROCESSED");
        check(first(call(adminClient, "ADMIN.SPAM.LIST", "status", "PENDING", "username", target.username(),
                "from", from, "until", until)).get("reportId").getAsInt() == report, "live list filters by username and date");
        var revoke = new LinkedBlockingQueue<JsonObject>();
        try (var subscription = targetClient.subscribe("SESSION.REVOKED", revoke::add)) {
            var processed = call(adminClient, "ADMIN.SPAM.RESOLVE", "reportId", report, "resolution", "PROCESSED")
                    .getAsJsonObject("report");
            check("PROCESSED".equals(processed.get("status").getAsString()) && !processed.get("processedAt").isJsonNull(),
                    "processing closes reports and stores timestamp");
            check("ACCOUNT_LOCKED".equals(revoke.poll(5, TimeUnit.SECONDS).get("reason").getAsString()),
                    "committed lock revokes existing session");
        }
        call(adminClient, "ADMIN.USERS.SET_STATE", "targetUserId", target.id(), "state", "ACTIVE");
        check(call(adminClient, "ADMIN.SPAM.LIST", "status", "PENDING", "username", target.username())
                .getAsJsonArray("items").isEmpty(), "old reports do not return after unlock");
        int next = call(ownerClient, "SPAM.SUBMIT", "targetUserId", target.id(), "reasonCode", "SPAM")
                .get("reportId").getAsInt();
        check(next != report, "new unlock cycle accepts a new report");
        var dismissed = call(adminClient, "ADMIN.SPAM.RESOLVE", "reportId", next, "resolution", "DISMISSED")
                .getAsJsonObject("report");
        check("DISMISSED".equals(dismissed.get("status").getAsString()) && !dismissed.get("processedAt").isJsonNull(),
                "dismiss stores timestamp without locking account");
    }

    private static String fixtureGroupMessage(JdbcDatabase db, String conversation, int sender, String text)
            throws Exception {
        try (var connection = db.openConnection();
             var statement = connection.prepareStatement("""
                     INSERT INTO public.messages(conversation_id,sender_id,content)
                     VALUES (?,?,?) RETURNING message_id
                     """)) {
            statement.setLong(1, Long.parseLong(conversation));
            statement.setInt(2, sender);
            statement.setString(3, text);
            try (var rows = statement.executeQuery()) {
                rows.next();
                return rows.getString("message_id");
            }
        }
    }

    private static boolean hasRole(JsonObject detail, int userId, String role) {
        for (var value : detail.getAsJsonArray("members")) {
            var member = value.getAsJsonObject();
            if (member.get("userId").getAsInt() == userId && role.equals(member.get("role").getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasMessage(JsonObject page, String messageId) {
        for (var value : page.getAsJsonArray("items")) {
            if (messageId.equals(value.getAsJsonObject().get("messageId").getAsString())) {
                return true;
            }
        }
        return false;
    }

    private static JsonObject first(JsonObject page) {
        return page.getAsJsonArray("items").get(0).getAsJsonObject();
    }

    private static void event(LinkedBlockingQueue<JsonObject> queue, int id, String type) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < end) {
            var event = queue.poll(100, TimeUnit.MILLISECONDS);
            if (event != null && event.get("groupId").getAsInt() == id && type.equals(event.get("changeType").getAsString())) {
                checks++;
                return;
            }
        }
        throw new AssertionError("Missing group event " + type + " for " + id);
    }

    private static JsonObject call(ClientTransport client, String action, Object... values) throws Exception {
        var payload = new JsonObject();
        for (int index = 0; index < values.length; index += 2) {
            payload.add((String) values[index], Protocol.GSON.toJsonTree(values[index + 1]));
        }
        return client.request(action, payload).get(12, TimeUnit.SECONDS);
    }

    private static void reject(ClientTransport client, String code, String action, Object... values) throws Exception {
        try {
            call(client, action, values);
            throw new AssertionError("Unexpected success for " + action);
        } catch (ExecutionException failure) {
            check(failure.getCause() instanceof ClientTransport.RemoteError remote && code.equals(remote.code()),
                    action + " expected " + code + ", got " + failure.getCause());
        }
    }

    private static void check(boolean valid, String label) {
        if (!valid) {
            throw new AssertionError(label);
        }
        checks++;
    }
}
