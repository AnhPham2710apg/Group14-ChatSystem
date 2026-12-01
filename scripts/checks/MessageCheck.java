import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.ConversationHandlers;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.MessageHandlers;
import com.group14.server.network.ProtocolException;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.SendMessageService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;

/**
 * C02 (#112): MESSAGES.SEND va MESSAGE.CREATED tren PostgreSQL 16 that, nap 01 + 02 + migration 002.
 * Can JDBC_CHECK_URL/USER/PASSWORD (scripts/verify-jdbc.ps1 -Check Message dat san).
 * Seed: 2 anh, 3 minh, 4 khoa, 5 dung, 6 locked, 7 deleted, 8 other; anh chan khoa; DIRECT 1 = anh-minh; nhom 2.
 */
public final class MessageCheck {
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
            deliveryChecks();
            retryChecks();
            permissionChecks();
            validationChecks();
            commitFailureChecks();
            blockRaceCheck();
            firstMessageVisibilityChecks();
        } finally {
            server.close();
        }
        System.out.println("PASS " + checks + " MessageCheck");
    }

    /** Hai client nhan tin that: nguoi nhan (moi socket) va cac socket khac cua nguoi gui; nguoi ngoai khong. */
    private static void deliveryChecks() throws Exception {
        try (var anon = connect(); var minh = login(3); var anh1 = login(2); var anh2 = login(2); var khoa = login(4)) {
            check("UNAUTHENTICATED".equals(error(anon, "MESSAGES.SEND", body("1", UUID.randomUUID(), "x"))), "SEND can dang nhap");
            var inbox1 = events(anh1);
            var inbox2 = events(anh2);
            var own = events(minh);
            var outsider = events(khoa);
            UUID id = UUID.randomUUID();
            JsonObject r = send(minh, "1", id, "Chao Anh, tin that");
            JsonObject m = r.getAsJsonObject("message");
            check(!r.get("duplicate").getAsBoolean() && "1".equals(m.get("conversationId").getAsString())
                    && m.get("senderUserId").getAsInt() == 3 && id.toString().equals(m.get("clientMessageId").getAsString())
                    && "Chao Anh, tin that".equals(m.get("content").getAsString()) && !m.get("encrypted").getAsBoolean(),
                    "phan hoi SEND sai: " + r);
            String messageId = m.get("messageId").getAsString();
            for (var inbox : List.of(inbox1, inbox2, own)) {
                JsonObject e = await(inbox, messageId);
                check("1".equals(e.get("conversationId").getAsString())
                        && "Chao Anh, tin that".equals(e.getAsJsonObject("message").get("content").getAsString()),
                        "event MESSAGE.CREATED sai: " + e);
            }
            check(rows(id) == 1, "DB phai co dung 1 dong");
            // Moc: khoa tu gui mot tin. Neu khoa nhan nham tin anh-minh thi event do dung truoc moc tren socket cua khoa.
            String marker = send(khoa, open(khoa, 5), UUID.randomUUID(), "moc").getAsJsonObject("message").get("messageId").getAsString();
            await(outsider, marker);
            check(outsider.isEmpty(), "nguoi ngoai hoi thoai nhan event: " + outsider);
        }
    }

    /** Gui lai cung clientMessageId: cung tin, khong dong thu hai, khong event thu hai. */
    private static void retryChecks() throws Exception {
        try (var minh = login(3); var anh = login(2)) {
            var inbox = events(anh);
            UUID id = UUID.randomUUID();
            String first = send(minh, "1", id, "Gui mot lan").getAsJsonObject("message").get("messageId").getAsString();
            await(inbox, first);
            JsonObject again = send(minh, "1", id, "Gui mot lan");
            check(again.get("duplicate").getAsBoolean() && first.equals(again.getAsJsonObject("message").get("messageId").getAsString()),
                    "gui lai phai tra tin cu: " + again);
            check(rows(id) == 1, "gui lai tao dong thu hai");
            // Moc: tin moi; neu lan gui lai co phat event thi no dung truoc moc trong hang doi.
            String marker = send(minh, "1", UUID.randomUUID(), "moc").getAsJsonObject("message").get("messageId").getAsString();
            await(inbox, marker);
            check(inbox.isEmpty(), "gui lai phat them event: " + inbox);
            check("CONFLICT".equals(error(minh, "MESSAGES.SEND", body(open(minh, 8), id, "Gui mot lan"))),
                    "cung clientMessageId sang hoi thoai khac phai CONFLICT");

            // 16 luong gui lai cung luc cung clientMessageId: mot dong, mot lan created.
            var service = new SendMessageService(database);
            var pool = Executors.newFixedThreadPool(16);
            try {
                UUID same = UUID.randomUUID();
                CountDownLatch go = new CountDownLatch(1);
                List<Future<SendMessageService.Sent>> results = new ArrayList<>();
                for (int i = 0; i < 16; i++) {
                    results.add(pool.submit(() -> {
                        go.await();
                        return service.send(3, 1, same, "song song");
                    }));
                }
                go.countDown();
                Set<Long> ids = new HashSet<>();
                int created = 0;
                for (var f : results) {
                    var sent = f.get(20, TimeUnit.SECONDS);
                    ids.add(sent.message().messageId());
                    if (sent.created()) created++;
                }
                check(ids.size() == 1 && created == 1 && rows(same) == 1, "gui lai song song nhan ban: " + ids + " created=" + created);
            } finally {
                pool.shutdownNow();
            }
        }
    }

    private static void permissionChecks() throws Exception {
        try (var minh = login(3); var khoa = login(4); var anh = login(2); var dung = login(5)) {
            check("NOT_FOUND".equals(error(khoa, "MESSAGES.SEND", body("1", UUID.randomUUID(), "chen ngang"))),
                    "khong phai participant: NOT_FOUND");
            check("NOT_FOUND".equals(error(minh, "MESSAGES.SEND", body("999999", UUID.randomUUID(), "x"))),
                    "hoi thoai khong ton tai: NOT_FOUND");
            check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", body("2", UUID.randomUUID(), "nhom"))),
                    "tin nhom chua ho tro o C02");
            // DIRECT tao tu truoc khi chan/khoa (OPEN_DIRECT da chan nen chen thang DB).
            long anhKhoa = directRow(2, 4);
            UUID blocked = UUID.randomUUID();
            check("FORBIDDEN".equals(error(anh, "MESSAGES.SEND", body(Long.toString(anhKhoa), blocked, "x"))), "nguoi chan gui: FORBIDDEN");
            check("FORBIDDEN".equals(error(khoa, "MESSAGES.SEND", body(Long.toString(anhKhoa), UUID.randomUUID(), "x"))),
                    "bi chan gui: FORBIDDEN");
            long dungLocked = directRow(5, 6);
            long dungDeleted = directRow(5, 7);
            check("FORBIDDEN".equals(error(dung, "MESSAGES.SEND", body(Long.toString(dungLocked), UUID.randomUUID(), "x"))),
                    "nguoi nhan bi khoa: FORBIDDEN");
            check("FORBIDDEN".equals(error(dung, "MESSAGES.SEND", body(Long.toString(dungDeleted), UUID.randomUUID(), "x"))),
                    "nguoi nhan da xoa: FORBIDDEN");
            check(count("SELECT count(*) FROM messages WHERE conversation_id IN (" + anhKhoa + "," + dungLocked + "," + dungDeleted + ")") == 0,
                    "bi tu choi van ghi tin");
        }
    }

    private static void validationChecks() throws Exception {
        try (var minh = login(3)) {
            String[] blanks = {"", "   ", "a\0b"};
            for (String s : blanks) {
                check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", body("1", UUID.randomUUID(), s))),
                        "noi dung rong/NUL phai bi tu choi: " + s.length());
            }
            check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", body("1", UUID.randomUUID(), "a".repeat(4001)))),
                    "noi dung 4001 ky tu phai bi tu choi");
            check(!"VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", body("1", UUID.randomUUID(), "😀".repeat(4000)))),
                    "4000 emoji (8000 char UTF-16) van hop le");
            JsonObject p = body("1", UUID.randomUUID(), "x");
            p.addProperty("actorId", 2);
            check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", p)), "khong nhan actorId");
            p = body("1", UUID.randomUUID(), "x");
            p.addProperty("encryptedContent", "AAAA");
            check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", p)), "DIRECT khong nhan tin ma hoa");
            p = body("1", UUID.randomUUID(), "x");
            p.addProperty("conversationId", 1);
            check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", p)), "conversationId phai la chuoi");
            for (String bad : new String[] {"abc", "1-1-1-1-1", ""}) {
                p = body("1", UUID.randomUUID(), "x");
                p.addProperty("clientMessageId", bad);
                check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", p)), "clientMessageId sai: " + bad);
            }
            p = body("1", UUID.randomUUID(), "x");
            p.remove("content");
            check("VALIDATION_ERROR".equals(error(minh, "MESSAGES.SEND", p)), "thieu content");
        }
    }

    /** Loi o buoc commit: khong bao thanh cong, khong co dong, khong co event; gui lai cung ID thi thanh cong. */
    private static void commitFailureChecks() throws Exception {
        exec("CREATE FUNCTION c02_fail() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN "
                + "IF NEW.content='FAIL_AT_COMMIT' THEN RAISE EXCEPTION 'test commit failure'; END IF; RETURN NULL; END $$");
        exec("CREATE CONSTRAINT TRIGGER c02_fail AFTER INSERT ON messages DEFERRABLE INITIALLY DEFERRED "
                + "FOR EACH ROW EXECUTE FUNCTION c02_fail()");
        try (var minh = login(3); var anh = login(2)) {
            var inbox = events(anh);
            UUID id = UUID.randomUUID();
            check("DEPENDENCY_UNAVAILABLE".equals(error(minh, "MESSAGES.SEND", body("1", id, "FAIL_AT_COMMIT"))),
                    "commit loi phai tra DEPENDENCY_UNAVAILABLE");
            check(rows(id) == 0, "commit loi van con dong");
            JsonObject ok = send(minh, "1", id, "Gui lai sau loi");
            check(!ok.get("duplicate").getAsBoolean() && rows(id) == 1, "gui lai sau commit loi phai tao tin: " + ok);
            await(inbox, ok.getAsJsonObject("message").get("messageId").getAsString());
            check(inbox.isEmpty(), "commit loi van phat event: " + inbox);
        } finally {
            exec("DROP TRIGGER c02_fail ON messages");
            exec("DROP FUNCTION c02_fail()");
        }
    }

    /** block_user (FOR UPDATE) chua commit: SEND phai cho, roi thay block va tu choi. */
    private static void blockRaceCheck() throws Exception {
        try (var dung = login(5)) {
            String conv = open(dung, 8);
            UUID id = UUID.randomUUID();
            UUID before = UUID.randomUUID();
            String sent = send(dung, conv, before, "gui truoc block").getAsJsonObject("message").get("messageId").getAsString();
            try (var c = database.openConnection()) {
                c.setAutoCommit(false);
                try (var s = c.prepareStatement("SELECT block_user(8, 5)")) {
                    s.execute();
                }
                CompletableFuture<String> pending = CompletableFuture.supplyAsync(() -> {
                    try {
                        return error(dung, "MESSAGES.SEND", body(conv, id, "chen truoc block"));
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                Thread.sleep(500);
                check(!pending.isDone(), "SEND khong cho block_user dang giu khoa");
                c.commit();
                check("FORBIDDEN".equals(pending.get(10, TimeUnit.SECONDS)), "SEND sau block phai FORBIDDEN");
            }
            check(rows(id) == 0, "tin lot qua block");
            // Mat phan hoi tin gui truoc block roi gui lai: tin da luu, tra lai chu khong FORBIDDEN.
            JsonObject again = send(dung, conv, before, "gui truoc block");
            check(again.get("duplicate").getAsBoolean() && sent.equals(again.getAsJsonObject("message").get("messageId").getAsString()),
                    "gui lai tin da luu sau khi bi chan phai tra tin cu: " + again);
        }
    }

    // ---- helper ----

    /** Review #149 diem 2: B chua thay DIRECT do A mo; tin dau luu xong thi B thay va nhan event. */
    private static void firstMessageVisibilityChecks() throws Exception {
        int a = newUser();
        int b = newUser();
        try (var ta = login(a); var tb = login(b)) {
            var inbox = events(tb);
            String id = open(ta, b);
            check(!conversationIds(tb).contains(id), "B thay DIRECT trong do A mo");
            check("NOT_FOUND".equals(error(tb, "MESSAGES.SEND", body(id, UUID.randomUUID(), "x"))),
                    "B gui vao hoi thoai chua thay");
            String first = send(ta, id, UUID.randomUUID(), "Tin dau").getAsJsonObject("message").get("messageId").getAsString();
            await(inbox, first);
            check(conversationIds(tb).contains(id), "tin dau luu xong ma B van chua thay hoi thoai");
            check(!send(tb, id, UUID.randomUUID(), "Tra loi").get("duplicate").getAsBoolean(), "B tra loi duoc sau tin dau");
        }
        // Tin dau bi tu choi (B chan A): rollback, B van chua la participant.
        int c = newUser();
        int d = newUser();
        try (var tc = login(c); var td = login(d)) {
            String id = open(tc, d);
            exec("INSERT INTO user_blocks(blocker_id,blocked_id) VALUES (" + d + "," + c + ")");
            check("FORBIDDEN".equals(error(tc, "MESSAGES.SEND", body(id, UUID.randomUUID(), "x"))), "gui khi bi chan");
            check(!conversationIds(td).contains(id), "tin bi tu choi van lam B thay hoi thoai");
        }
    }

    private static Set<String> conversationIds(ClientTransport t) throws Exception {
        JsonObject p = new JsonObject();
        p.addProperty("pageSize", 100);
        Set<String> ids = new HashSet<>();
        t.request("CONVERSATIONS.LIST", p).get(10, TimeUnit.SECONDS).getAsJsonArray("items")
                .forEach(e -> ids.add(e.getAsJsonObject().get("conversationId").getAsString()));
        return ids;
    }

    private static int newUser() throws SQLException {
        return (int) count("INSERT INTO users(username,password_hash,full_name,email) SELECT 'c02.'||t,'x','C02','c02.'||t||'@example.test' "
                + "FROM (SELECT md5(random()::text) t) r RETURNING user_id");
    }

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
        t.subscribe("MESSAGE.CREATED", q::add);
        return q;
    }

    /** Lay event dau hang doi, phai dung messageId (event den theo thu tu ghi tren moi socket). */
    private static JsonObject await(Queue<JsonObject> q, String messageId) throws InterruptedException {
        for (int i = 0; i < 100 && q.isEmpty(); i++) Thread.sleep(50);
        JsonObject e = q.poll();
        check(e != null && messageId.equals(e.getAsJsonObject("message").get("messageId").getAsString()),
                "cho event " + messageId + " nhung nhan " + e);
        return e;
    }

    private static JsonObject body(String conversationId, UUID clientMessageId, String content) {
        JsonObject p = new JsonObject();
        p.addProperty("conversationId", conversationId);
        p.addProperty("clientMessageId", clientMessageId.toString());
        p.addProperty("content", content);
        return p;
    }

    private static JsonObject send(ClientTransport t, String conversationId, UUID id, String content) throws Exception {
        return t.request("MESSAGES.SEND", body(conversationId, id, content)).get(10, TimeUnit.SECONDS);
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

    private static long rows(UUID clientMessageId) throws SQLException {
        return count("SELECT count(*) FROM messages WHERE client_message_id='" + clientMessageId + "'");
    }

    private static long count(String sql) throws SQLException {
        try (var c = database.openConnection(); var s = c.createStatement(); var r = s.executeQuery(sql)) {
            r.next();
            return r.getLong(1);
        }
    }

    private static void exec(String sql) throws SQLException {
        try (var c = database.openConnection(); var s = c.createStatement()) {
            s.execute(sql);
        }
    }

    /** Tao DIRECT + 2 participant thang trong DB (bo qua kiem block/trang thai cua OPEN_DIRECT). */
    private static long directRow(int a, int b) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "WITH conv AS (INSERT INTO conversations(type,user_low_id,user_high_id) VALUES ('DIRECT',?,?) RETURNING conversation_id), "
                        + "p AS (INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) "
                        + "SELECT conversation_id, u, 1 FROM conv, unnest(ARRAY[?,?]) u) SELECT conversation_id FROM conv")) {
            s.setInt(1, Math.min(a, b));
            s.setInt(2, Math.max(a, b));
            s.setInt(3, a);
            s.setInt(4, b);
            try (var r = s.executeQuery()) {
                r.next();
                return r.getLong(1);
            }
        }
    }
}
