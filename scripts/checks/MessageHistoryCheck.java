import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.ConversationHandlers;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.MessageHandlers;
import com.group14.server.network.ProtocolException;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.MessageHistoryService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;

/**
 * C04 (#114): MESSAGES.LIST va ACK giao/doc tren PostgreSQL 16 that, nap 01 + 02 + migration 002.
 * Can JDBC_CHECK_URL/USER/PASSWORD (scripts/verify-jdbc.ps1 -Check MessageHistory dat san).
 * Seed: 2 anh, 3 minh, 4 khoa, 5 dung, 8 other; nhom 2 (Java demo) co anh, minh, khoa.
 */
public final class MessageHistoryCheck {
    private static int checks;
    private static JdbcDatabase database;
    private static SSLContext clientTls;
    private static int port;

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        try {
            run();
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run() throws Exception {
        database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        SSLContext serverTls = TLSUtil.serverContext("certs/server-keystore.p12", "group14secret");
        clientTls = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        SessionRegistry registry = new SessionRegistry();
        Dispatcher dispatcher = new Dispatcher(registry, userId -> true);
        // Dang nhap gia chi cho check: actor lay tu payload. Server that dung AUTH.LOGIN cua #94.
        dispatcher.on("AUTH.LOGIN", (c, p) -> {
            if (!registry.bind(p.get("userId").getAsInt(), "USER", c)) throw new ProtocolException("CONFLICT", "x");
            return new JsonObject();
        });
        ConversationHandlers.install(dispatcher, database);
        MessageHandlers.install(dispatcher, database);
        ChatServer server = new ChatServer(TLSUtil.createSSLServerSocket(serverTls, 0), dispatcher,
                new ChatServer.Settings(16, 64, 16, 64, 10_000, 3000));
        server.start();
        port = server.port();
        try {
            listChecks();
            visibilityChecks();
            offlineAndAckChecks();
            concurrentAckCheck();
        } finally {
            server.close();
        }
        System.out.println("PASS " + checks + " MessageHistoryCheck");
    }

    /** Keyset hai chieu: lui het bang before, tien bang after; khop danh sach day du. */
    private static void listChecks() throws Exception {
        try (var dung = login(5); var khoa = login(4)) {
            String conv = open(dung, 8);
            List<String> sent = new ArrayList<>();
            for (int i = 0; i < 7; i++) sent.add(send(dung, conv, "tin " + i));
            JsonObject newest = list(dung, conv, null, null, 3);
            check(ids(newest).equals(sent.subList(4, 7)) && newest.get("hasMore").getAsBoolean()
                    && sent.get(4).equals(newest.get("nextCursor").getAsString()), "trang moi nhat sai: " + newest);
            List<String> walked = new ArrayList<>();
            String cursor = null;
            for (int guard = 0; guard < 10; guard++) {
                JsonObject page = list(dung, conv, cursor, null, 3);
                walked.addAll(0, ids(page));
                if (!page.get("hasMore").getAsBoolean()) {
                    check(page.get("nextCursor").isJsonNull(), "het trang nhung con cursor");
                    break;
                }
                cursor = page.get("nextCursor").getAsString();
            }
            check(walked.equals(sent), "lui trang lech: " + walked + " vs " + sent);
            JsonObject forward = list(dung, conv, null, sent.get(2), 3);
            check(ids(forward).equals(sent.subList(3, 6)) && forward.get("hasMore").getAsBoolean()
                    && sent.get(5).equals(forward.get("nextCursor").getAsString()), "tien trang sai: " + forward);
            JsonObject last = list(dung, conv, null, forward.get("nextCursor").getAsString(), 3);
            check(ids(last).equals(sent.subList(6, 7)) && !last.get("hasMore").getAsBoolean(), "trang cuoi khi tien sai: " + last);
            check(ids(list(dung, conv, null, null, null)).equals(sent), "pageSize mac dinh lay du 7 tin");

            JsonObject both = body(conv);
            both.addProperty("beforeMessageId", sent.get(5));
            both.addProperty("afterMessageId", sent.get(1));
            check("VALIDATION_ERROR".equals(error(dung, "MESSAGES.LIST", both)), "before + after cung luc bi tu choi");
            for (int bad : new int[] {0, 101}) {
                JsonObject p = body(conv);
                p.addProperty("pageSize", bad);
                check("VALIDATION_ERROR".equals(error(dung, "MESSAGES.LIST", p)), "pageSize " + bad + " bi tu choi");
            }
            JsonObject numeric = body(conv);
            numeric.addProperty("beforeMessageId", 5);
            check("VALIDATION_ERROR".equals(error(dung, "MESSAGES.LIST", numeric)), "beforeMessageId phai la chuoi");
            check("NOT_FOUND".equals(error(khoa, "MESSAGES.LIST", body(conv))), "nguoi ngoai doc lich su: NOT_FOUND");
            check("NOT_FOUND".equals(error(dung, "MESSAGES.LIST", body("999999"))), "hoi thoai khong ton tai: NOT_FOUND");
        }
    }

    /** LIST dung visible_messages: tin an, da xoa lich su, ngoai ranh gioi roi nhom khong hien. */
    private static void visibilityChecks() throws Exception {
        try (var minh = login(3); var anh = login(2)) {
            String conv = open(minh, 5);
            String a = send(minh, conv, "se an");
            String b = send(minh, conv, "con thay");
            exec("INSERT INTO message_hidden(user_id,message_id) VALUES (3," + a + ")");
            check(ids(list(minh, conv, null, null, null)).equals(List.of(b)), "tin da an van hien");
            try (var dung = login(5)) {
                check(ids(list(dung, conv, null, null, null)).equals(List.of(a, b)), "an cua minh anh huong dung");
            }
            exec("UPDATE conversation_participants SET cleared_before_message_id=" + b + " WHERE conversation_id=" + conv + " AND user_id=3");
            check(ids(list(minh, conv, null, null, null)).isEmpty(), "tin truoc moc xoa lich su van hien");

            // Nhom 2: minh roi nhom (chot ranh gioi), tin sau do minh khong thay; anh van thay.
            long before = insertMessage(2, 2, "truoc khi roi");
            exec("UPDATE conversation_participants SET history_visible_through_message_id=" + before
                    + " WHERE conversation_id=2 AND user_id=3");
            long after = insertMessage(2, 2, "sau khi roi");
            List<String> minhView = ids(list(minh, "2", null, null, null));
            check(minhView.contains(Long.toString(before)) && !minhView.contains(Long.toString(after)),
                    "minh da roi nhom van thay tin moi: " + minhView);
            check(ids(list(anh, "2", null, null, null)).contains(Long.toString(after)), "anh phai thay tin moi cua nhom");
            check("NOT_FOUND".equals(ackError(minh, "MESSAGES.ACK_READ", "2", Long.toString(after))),
                    "ACK tin ngoai ranh gioi: NOT_FOUND");
            exec("UPDATE conversation_participants SET history_visible_through_message_id=NULL WHERE conversation_id=2 AND user_id=3");
        }
    }

    /** B offline nhan tin sau login; LIST khong tu ghi delivered; ACK chi tang va bao cho A. */
    private static void offlineAndAckChecks() throws Exception {
        String conv;
        List<String> sent = new ArrayList<>();
        try (var anh = login(2)) {
            conv = open(anh, 8);
            for (int i = 0; i < 3; i++) sent.add(send(anh, conv, "khi other offline " + i));
        }
        try (var anh = login(2); var other = login(8); var outsider = login(4)) {
            Queue<JsonObject> anhEvents = events(anh);
            Queue<JsonObject> outsiderEvents = events(outsider);
            check(ids(list(other, conv, null, null, null)).equals(sent), "other offline khong nhan du tin sau login");
            check(cursor(conv, 8, "last_delivered_message_id") == null, "LIST tu ghi delivered khi client chua ACK");

            JsonObject delivered = ack(other, "MESSAGES.ACK_DELIVERED", conv, sent.get(2));
            check(sent.get(2).equals(delivered.get("lastDeliveredMessageId").getAsString()) && !delivered.has("lastReadMessageId"),
                    "ACK_DELIVERED tra sai: " + delivered);
            JsonObject e = await(anhEvents);
            check(e.get("userId").getAsInt() == 8 && sent.get(2).equals(e.get("lastDeliveredMessageId").getAsString())
                    && e.get("lastReadMessageId").isJsonNull(), "event delivered sai: " + e);

            JsonObject read = ack(other, "MESSAGES.ACK_READ", conv, sent.get(0));
            check(sent.get(0).equals(read.get("lastReadMessageId").getAsString())
                    && sent.get(2).equals(read.get("lastDeliveredMessageId").getAsString()), "ACK_READ tin cu giu delivered: " + read);
            e = await(anhEvents);
            check(sent.get(0).equals(e.get("lastReadMessageId").getAsString()), "event read sai: " + e);

            // ACK lui va ACK lap khong doi gi, khong phat event.
            JsonObject back = ack(other, "MESSAGES.ACK_DELIVERED", conv, sent.get(1));
            check(sent.get(2).equals(back.get("lastDeliveredMessageId").getAsString()), "ACK delivered lui lam giam con tro");
            JsonObject same = ack(other, "MESSAGES.ACK_READ", conv, sent.get(0));
            check(sent.get(0).equals(same.get("lastReadMessageId").getAsString()), "ACK read lap doi con tro");
            // Tin moi hon delivered: ACK_READ day ca delivered (CHECK read <= delivered).
            String newer = send(anh, conv, "tin moi");
            JsonObject both = ack(other, "MESSAGES.ACK_READ", conv, newer);
            check(newer.equals(both.get("lastReadMessageId").getAsString()) && newer.equals(both.get("lastDeliveredMessageId").getAsString()),
                    "ACK_READ phai day delivered: " + both);
            e = await(anhEvents);
            check(newer.equals(e.get("lastReadMessageId").getAsString()), "ACK lui/lap da phat event thua truoc event nay: " + e);
            check(anhEvents.isEmpty(), "event thua: " + anhEvents);
            check(outsiderEvents.isEmpty(), "nguoi ngoai nhan DELIVERY_CHANGED");

            String otherConv = open(other, 5);
            String foreign = send(other, otherConv, "hoi thoai khac");
            check("NOT_FOUND".equals(ackError(other, "MESSAGES.ACK_READ", conv, foreign)), "ACK tin cua hoi thoai khac: NOT_FOUND");
            check("NOT_FOUND".equals(ackError(outsider, "MESSAGES.ACK_READ", conv, newer)), "nguoi ngoai ACK: NOT_FOUND");
            exec("INSERT INTO message_hidden(user_id,message_id) VALUES (8," + newer + ")");
            check("NOT_FOUND".equals(ackError(other, "MESSAGES.ACK_DELIVERED", conv, newer)), "ACK tin da an: NOT_FOUND");
            JsonObject numeric = body(conv);
            numeric.addProperty("messageId", 1);
            check("VALIDATION_ERROR".equals(error(other, "MESSAGES.ACK_READ", numeric)), "messageId phai la chuoi");
        }
    }

    /** 16 luong ACK_READ ngau nhien cung luc: con tro cuoi bang ID lon nhat, khong bao gio giam. */
    private static void concurrentAckCheck() throws Exception {
        List<Long> ids = new ArrayList<>();
        String conv;
        try (var dung = login(5)) {
            conv = open(dung, 2);
            for (int i = 0; i < 20; i++) ids.add(Long.parseLong(send(dung, conv, "dong thoi " + i)));
        }
        var service = new MessageHistoryService(database);
        var pool = Executors.newFixedThreadPool(16);
        try {
            CountDownLatch go = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                long id = ids.get(ThreadLocalRandom.current().nextInt(ids.size()));
                futures.add(pool.submit(() -> {
                    go.await();
                    return service.ack(2, Long.parseLong(conv), id, true);
                }));
            }
            futures.add(pool.submit(() -> {
                go.await();
                return service.ack(2, Long.parseLong(conv), ids.get(ids.size() - 1), true);
            }));
            go.countDown();
            for (var f : futures) f.get(20, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        long max = ids.get(ids.size() - 1);
        check(cursor(conv, 2, "last_read_message_id") == max && cursor(conv, 2, "last_delivered_message_id") == max,
                "ACK dong thoi lam giam con tro");
    }

    // ---- helper ----

    private static ClientTransport connect() throws Exception {
        return new ClientTransport(TLSUtil.connect(clientTls, "localhost", port, 3000), Runnable::run, 10_000, 60_000, 64, 64);
    }

    private static ClientTransport login(int userId) throws Exception {
        ClientTransport t = connect();
        JsonObject p = new JsonObject();
        p.addProperty("userId", userId);
        t.request("AUTH.LOGIN", p).get(5, TimeUnit.SECONDS);
        return t;
    }

    private static Queue<JsonObject> events(ClientTransport t) {
        Queue<JsonObject> q = new ConcurrentLinkedQueue<>();
        t.subscribe("MESSAGE.DELIVERY_CHANGED", q::add);
        return q;
    }

    private static JsonObject await(Queue<JsonObject> q) throws InterruptedException {
        for (int i = 0; i < 100 && q.isEmpty(); i++) Thread.sleep(50);
        JsonObject e = q.poll();
        check(e != null, "khong nhan event DELIVERY_CHANGED");
        return e;
    }

    private static JsonObject body(String conversationId) {
        JsonObject p = new JsonObject();
        p.addProperty("conversationId", conversationId);
        return p;
    }

    private static String send(ClientTransport t, String conversationId, String content) throws Exception {
        JsonObject p = body(conversationId);
        p.addProperty("clientMessageId", UUID.randomUUID().toString());
        p.addProperty("content", content);
        return t.request("MESSAGES.SEND", p).get(10, TimeUnit.SECONDS).getAsJsonObject("message").get("messageId").getAsString();
    }

    private static JsonObject list(ClientTransport t, String conversationId, String before, String after, Integer pageSize)
            throws Exception {
        JsonObject p = body(conversationId);
        if (before != null) p.addProperty("beforeMessageId", before);
        if (after != null) p.addProperty("afterMessageId", after);
        if (pageSize != null) p.addProperty("pageSize", pageSize);
        return t.request("MESSAGES.LIST", p).get(10, TimeUnit.SECONDS);
    }

    private static JsonObject ack(ClientTransport t, String action, String conversationId, String messageId) throws Exception {
        JsonObject p = body(conversationId);
        p.addProperty("messageId", messageId);
        return t.request(action, p).get(10, TimeUnit.SECONDS);
    }

    private static String ackError(ClientTransport t, String action, String conversationId, String messageId) throws Exception {
        JsonObject p = body(conversationId);
        p.addProperty("messageId", messageId);
        return error(t, action, p);
    }

    private static String open(ClientTransport t, int target) throws Exception {
        JsonObject p = new JsonObject();
        p.addProperty("targetUserId", target);
        return t.request("CONVERSATIONS.OPEN_DIRECT", p).get(10, TimeUnit.SECONDS).get("conversationId").getAsString();
    }

    private static String error(ClientTransport t, String action, JsonObject payload) throws Exception {
        try {
            t.request(action, payload).get(10, TimeUnit.SECONDS);
            return "OK";
        } catch (ExecutionException e) {
            if (e.getCause() instanceof ClientTransport.RemoteError r) return r.code();
            throw e;
        }
    }

    private static List<String> ids(JsonObject page) {
        List<String> result = new ArrayList<>();
        JsonArray items = page.getAsJsonArray("items");
        items.forEach(e -> result.add(e.getAsJsonObject().get("messageId").getAsString()));
        return result;
    }

    private static Long cursor(String conversationId, int userId, String column) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "SELECT " + column + " FROM conversation_participants WHERE conversation_id=? AND user_id=?")) {
            s.setLong(1, Long.parseLong(conversationId));
            s.setInt(2, userId);
            try (var r = s.executeQuery()) {
                r.next();
                return r.getObject(1, Long.class);
            }
        }
    }

    private static void exec(String sql) throws SQLException {
        try (var c = database.openConnection(); var s = c.createStatement()) {
            s.execute(sql);
        }
    }

    private static long insertMessage(long conversation, int sender, String text) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "INSERT INTO messages(conversation_id,sender_id,content) VALUES (?,?,?) RETURNING message_id")) {
            s.setLong(1, conversation);
            s.setInt(2, sender);
            s.setString(3, text);
            try (var r = s.executeQuery()) {
                r.next();
                return r.getLong(1);
            }
        }
    }
}
