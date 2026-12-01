import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.ConversationHandlers;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.ProtocolException;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.chat.ConversationService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;

/**
 * C01 (#111): CONVERSATIONS.LIST / OPEN_DIRECT tren PostgreSQL 16 that, nap 01 + 02 seed.
 * Can JDBC_CHECK_URL/USER/PASSWORD (scripts/verify-jdbc.ps1 -Check Conversation dat san).
 * Seed: 2 anh, 3 minh, 4 khoa, 5 dung, 6 locked, 7 deleted, 8 other; anh chan khoa; DIRECT anh-minh.
 */
public final class ConversationCheck {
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
        ChatServer server = new ChatServer(TLSUtil.createSSLServerSocket(serverTls, 0), dispatcher,
                new ChatServer.Settings(8, 64, 8, 64, 10_000, 3000));
        server.start();
        port = server.port();
        try {
            seedChecks();
            openDirectChecks();
            concurrencyChecks();
            actorStateRaceChecks();
            directVisibilityChecks();
            visibilityAndPagingChecks();
        } finally {
            server.close();
        }
        System.out.println("PASS " + checks + " ConversationCheck");
    }

    private static void seedChecks() throws Exception {
        try (var anon = connect(); var minh = login(3)) {
            check("UNAUTHENTICATED".equals(error(anon, "CONVERSATIONS.LIST", new JsonObject())), "LIST can dang nhap");
            JsonObject page = minh.request("CONVERSATIONS.LIST", new JsonObject()).get(5, TimeUnit.SECONDS);
            Set<String> ids = ids(page.getAsJsonArray("items"));
            check(ids.equals(Set.of("1", "2", "3")), "minh chi thay DIRECT 1 va nhom 2,3: " + ids);
            JsonObject direct = find(page.getAsJsonArray("items"), "1");
            check("DIRECT".equals(direct.get("type").getAsString()) && "Anh demo".equals(direct.get("title").getAsString())
                    && direct.getAsJsonObject("peer").get("userId").getAsInt() == 2, "DIRECT hien ten phia kia: " + direct);
            JsonObject group = find(page.getAsJsonArray("items"), "2");
            check("Java demo".equals(group.get("title").getAsString()) && !group.has("peer"), "GROUP hien ten nhom: " + group);
            check(!page.get("hasMore").getAsBoolean() && page.get("nextCursor").isJsonNull(), "mot trang thi het");
            // Mo lai cap da co trong seed tra dung conversation cu, ca hai chieu.
            check("1".equals(open(minh, 2)), "minh mo anh phai ra conversation seed 1");
        }
    }

    private static void openDirectChecks() throws Exception {
        try (var dung = login(5); var other = login(8); var anh = login(2)) {
            String id = open(dung, 8);
            check(participants(Long.parseLong(id)).equals(List.of(5)), "DIRECT moi chi co nguoi mo la participant");
            check(id.equals(open(dung, 8)) && id.equals(open(other, 5)), "mo lai hoac mo tu phia kia phai ra cung ID");
            check(participants(Long.parseLong(id)).equals(List.of(5, 8)), "phia kia tu mo thi thanh participant");
            check(countDirect(5, 8) == 1, "chi mot conversation cho cap 5-8");
            check("FORBIDDEN".equals(openError(anh, 4)), "anh chan khoa: khong mo duoc");
            check("FORBIDDEN".equals(openError(login(4), 2)), "bi chan cung khong mo duoc phia kia");
            check("NOT_FOUND".equals(openError(dung, 6)), "tai khoan khoa: NOT_FOUND");
            check("NOT_FOUND".equals(openError(dung, 7)), "tai khoan da xoa: NOT_FOUND");
            check("NOT_FOUND".equals(openError(dung, 99999)), "user khong ton tai: NOT_FOUND");
            check("VALIDATION_ERROR".equals(openError(dung, 5)), "tu nhan cho minh: VALIDATION_ERROR");
            JsonObject text = new JsonObject();
            text.addProperty("targetUserId", "8");
            check("VALIDATION_ERROR".equals(error(dung, "CONVERSATIONS.OPEN_DIRECT", text)), "targetUserId chuoi bi tu choi");
            JsonObject extra = new JsonObject();
            extra.addProperty("targetUserId", 8);
            extra.addProperty("actorId", 3);
            check("VALIDATION_ERROR".equals(error(dung, "CONVERSATIONS.OPEN_DIRECT", extra)), "khong nhan actorId tu client");
            check(countDirect(2, 4) == 0 && countDirect(5, 6) == 0, "loi khong de lai conversation");
        }
    }

    /** Nhieu luong mo cung cap theo ca hai chieu cung luc: van mot conversation, hai participant. */
    private static void concurrencyChecks() throws Exception {
        int base = createUsers(12);
        var service = new ConversationService(database);
        var pool = Executors.newFixedThreadPool(16);
        try {
            for (int pair = 0; pair < 6; pair++) {
                int a = base + pair * 2;
                int b = a + 1;
                CountDownLatch go = new CountDownLatch(1);
                List<Future<Long>> results = new ArrayList<>();
                for (int i = 0; i < 16; i++) {
                    int actor = i % 2 == 0 ? a : b;
                    int target = actor == a ? b : a;
                    results.add(pool.submit(() -> {
                        go.await();
                        return service.openDirect(actor, target);
                    }));
                }
                go.countDown();
                Set<Long> ids = new HashSet<>();
                for (var f : results) ids.add(f.get(20, TimeUnit.SECONDS));
                check(ids.size() == 1, "cap " + a + "-" + b + " ra nhieu conversation: " + ids);
                check(countDirect(a, b) == 1, "cap " + a + "-" + b + " co nhieu dong DIRECT");
                check(participants(ids.iterator().next()).equals(List.of(a, b)), "participant sai cho cap " + a + "-" + b);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Actor qua guard khi con ACTIVE, roi bi khoa/xoa trong luc OPEN_DIRECT cho khoa hang users.
     * Phai bi tu choi va khong de lai conversation (review #149).
     */
    private static void actorStateRaceChecks() throws Exception {
        String[] changes = {"status='LOCKED'", "deleted_at=now()"};
        for (String change : changes) {
            int base = createUsers(2);
            int actor = base;
            int target = base + 1;
            try (var t = login(actor); var c = database.openConnection()) {
                c.setAutoCommit(false);
                try (var s = c.prepareStatement("SELECT 1 FROM users WHERE user_id=? FOR UPDATE")) {
                    s.setInt(1, actor);
                    s.execute();
                }
                CompletableFuture<String> pending = CompletableFuture.supplyAsync(() -> {
                    try {
                        return openError(t, target);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                Thread.sleep(500);
                check(!pending.isDone(), "OPEN_DIRECT khong cho khoa hang actor (" + change + ")");
                try (var s = c.prepareStatement("UPDATE users SET " + change + " WHERE user_id=?")) {
                    s.setInt(1, actor);
                    s.executeUpdate();
                }
                c.commit();
                check("SESSION_REVOKED".equals(pending.get(10, TimeUnit.SECONDS)), "actor bi " + change + " van mo duoc DIRECT");
            }
            check(countDirect(actor, target) == 0, "actor bi " + change + " de lai conversation");
        }
    }

    /**
     * Review #149 diem 2: A mo DIRECT chua co tin thi B chua thay; B tu mo thi thay.
     * Tin dau va an/xoa het tin kiem o MessageCheck/MessageHistoryCheck (can MESSAGES.SEND).
     */
    private static void directVisibilityChecks() throws Exception {
        int a = createUsers(2);
        int b = a + 1;
        try (var ta = login(a); var tb = login(b)) {
            String id = open(ta, b);
            check(ids(list(ta, null, null).getAsJsonArray("items")).contains(id), "A khong thay hoi thoai minh mo");
            check(!ids(list(tb, null, null).getAsJsonArray("items")).contains(id), "B thay DIRECT trong do A mo");
            check(id.equals(open(tb, a)), "B mo lai phai ra cung ID");
            JsonObject row = find(list(tb, null, null).getAsJsonArray("items"), id);
            check(row.get("lastMessage").isJsonNull(), "B tu mo: thay hoi thoai chua co tin: " + row);
        }
        // Da co DIRECT (chi A la participant) roi B chan A: B mo bi tu choi va van khong thay.
        int c = createUsers(2);
        int d = c + 1;
        try (var tc = login(c); var td = login(d)) {
            String id = open(tc, d);
            try (var conn = database.openConnection(); var s = conn.prepareStatement(
                    "INSERT INTO user_blocks(blocker_id,blocked_id) VALUES (?,?)")) {
                s.setInt(1, d);
                s.setInt(2, c);
                s.executeUpdate();
            }
            check("FORBIDDEN".equals(openError(td, c)), "co block van mo duoc DIRECT cu");
            check(participants(Long.parseLong(id)).equals(List.of(c)), "mo bi chan van them participant");
            check(!ids(list(td, null, null).getAsJsonArray("items")).contains(id), "B bi tu choi van thay hoi thoai");
        }
    }

    private static void visibilityAndPagingChecks() throws Exception {
        try (var dung = login(5); var other = login(8); var khoa = login(4)) {
            String dungOther = open(dung, 8);
            String dungMinh = open(dung, 3);
            check(!ids(list(khoa, null, null).getAsJsonArray("items")).contains(dungOther),
                    "tai khoan khac thay hoi thoai cua 5-8");
            long first = insertMessage(Long.parseLong(dungOther), 8, "Xin chao dung");
            JsonObject row = find(list(dung, null, null).getAsJsonArray("items"), dungOther);
            check(row.get("unreadCount").getAsInt() == 1, "dung co 1 tin chua doc: " + row);
            check("Xin chao dung".equals(row.getAsJsonObject("lastMessage").get("preview").getAsString())
                    && Long.toString(first).equals(row.getAsJsonObject("lastMessage").get("messageId").getAsString()),
                    "lastMessage la tin moi nhat: " + row);
            check(find(list(other, null, null).getAsJsonArray("items"), dungOther).get("unreadCount").getAsInt() == 0,
                    "tin cua chinh minh khong tinh chua doc");
            // Tin moi dua hoi thoai len dau danh sach.
            insertMessage(Long.parseLong(dungMinh), 3, "Tin moi hon");
            JsonArray items = list(dung, null, null).getAsJsonArray("items");
            check(dungMinh.equals(items.get(0).getAsJsonObject().get("conversationId").getAsString())
                    && dungOther.equals(items.get(1).getAsJsonObject().get("conversationId").getAsString()),
                    "sap xep theo tin moi nhat: " + items);
            // An tin thi danh sach dung khong con thay tin do (cung predicate visible_messages).
            hide(5, first);
            row = find(list(dung, null, null).getAsJsonArray("items"), dungOther);
            check(row.get("lastMessage").isJsonNull() && row.get("unreadCount").getAsInt() == 0,
                    "tin da an van hien trong danh sach: " + row);
            check(!find(list(other, null, null).getAsJsonArray("items"), dungOther).get("lastMessage").isJsonNull(),
                    "an cua dung khong anh huong other");

            // Phan trang pageSize=1 di het, khop danh sach mot lan.
            List<String> all = new ArrayList<>();
            list(dung, null, null).getAsJsonArray("items").forEach(e -> all.add(e.getAsJsonObject().get("conversationId").getAsString()));
            List<String> walked = new ArrayList<>();
            String cursor = null;
            for (int guard = 0; guard < 20; guard++) {
                JsonObject page = list(dung, cursor, 1);
                page.getAsJsonArray("items").forEach(e -> walked.add(e.getAsJsonObject().get("conversationId").getAsString()));
                if (!page.get("hasMore").getAsBoolean()) break;
                cursor = page.get("nextCursor").getAsString();
            }
            check(all.size() >= 2 && walked.equals(all), "phan trang lech: " + walked + " vs " + all);
            JsonObject bad = new JsonObject();
            bad.addProperty("cursor", "abc");
            check("VALIDATION_ERROR".equals(error(dung, "CONVERSATIONS.LIST", bad)), "cursor hong bi tu choi");
            JsonObject big = new JsonObject();
            big.addProperty("pageSize", 101);
            check("VALIDATION_ERROR".equals(error(dung, "CONVERSATIONS.LIST", big)), "pageSize > 100 bi tu choi");
        }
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

    private static String open(ClientTransport t, int target) throws Exception {
        JsonObject p = new JsonObject();
        p.addProperty("targetUserId", target);
        return t.request("CONVERSATIONS.OPEN_DIRECT", p).get(10, TimeUnit.SECONDS).get("conversationId").getAsString();
    }

    private static String openError(ClientTransport t, int target) throws Exception {
        JsonObject p = new JsonObject();
        p.addProperty("targetUserId", target);
        return error(t, "CONVERSATIONS.OPEN_DIRECT", p);
    }

    private static JsonObject list(ClientTransport t, String cursor, Integer pageSize) throws Exception {
        JsonObject p = new JsonObject();
        if (cursor != null) p.addProperty("cursor", cursor);
        if (pageSize != null) p.addProperty("pageSize", pageSize);
        return t.request("CONVERSATIONS.LIST", p).get(10, TimeUnit.SECONDS);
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

    private static Set<String> ids(JsonArray items) {
        Set<String> s = new HashSet<>();
        items.forEach(e -> s.add(e.getAsJsonObject().get("conversationId").getAsString()));
        return s;
    }

    private static JsonObject find(JsonArray items, String id) {
        for (var e : items) {
            if (id.equals(e.getAsJsonObject().get("conversationId").getAsString())) return e.getAsJsonObject();
        }
        throw new AssertionError("khong thay conversation " + id + " trong " + items);
    }

    private static int countDirect(int a, int b) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "SELECT count(*) FROM conversations WHERE user_low_id=? AND user_high_id=?")) {
            s.setInt(1, Math.min(a, b));
            s.setInt(2, Math.max(a, b));
            try (var r = s.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    private static List<Integer> participants(long id) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "SELECT user_id FROM conversation_participants WHERE conversation_id=? AND history_visible_from_message_id=1 "
                        + "AND history_visible_through_message_id IS NULL ORDER BY user_id")) {
            s.setLong(1, id);
            List<Integer> result = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) result.add(r.getInt(1));
            }
            return result;
        }
    }

    /** Tao n user test, tra ID dau tien (ID lien tiep trong mot INSERT). */
    private static int createUsers(int n) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "INSERT INTO users(username,password_hash,full_name,email) SELECT 'c01.'||t||'.'||g,'x','C01 '||g,'c01.'||t||'.'||g||'@example.test' "
                        + "FROM generate_series(1,?) g, (SELECT md5(random()::text) t) r RETURNING user_id")) {
            s.setInt(1, n);
            List<Integer> ids = new ArrayList<>();
            try (var r = s.executeQuery()) {
                while (r.next()) ids.add(r.getInt(1));
            }
            ids.sort(null);
            check(ids.get(n - 1) - ids.get(0) == n - 1, "ID user test khong lien tiep");
            return ids.get(0);
        }
    }

    /** Gia lap MESSAGES.SEND (C02): ca hai phia la participant, roi them tin. */
    private static long insertMessage(long conversation, int sender, String text) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "WITH p AS (INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) "
                        + "SELECT conversation_id, unnest(ARRAY[user_low_id,user_high_id]), 1 FROM conversations "
                        + "WHERE conversation_id=? ON CONFLICT DO NOTHING) "
                        + "INSERT INTO messages(conversation_id,sender_id,content) VALUES (?,?,?) RETURNING message_id")) {
            s.setLong(1, conversation);
            s.setLong(2, conversation);
            s.setInt(3, sender);
            s.setString(4, text);
            try (var r = s.executeQuery()) {
                r.next();
                return r.getLong(1);
            }
        }
    }

    private static void hide(int user, long message) throws SQLException {
        try (var c = database.openConnection(); var s = c.prepareStatement(
                "INSERT INTO message_hidden(user_id,message_id) VALUES (?,?)")) {
            s.setInt(1, user);
            s.setLong(2, message);
            s.executeUpdate();
        }
    }
}
