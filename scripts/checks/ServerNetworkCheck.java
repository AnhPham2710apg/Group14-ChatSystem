import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.group14.common.protocol.Frames;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.ClientConnection;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.ProtocolException;
import com.group14.server.session.SessionRegistry;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;

/**
 * F04 (#90): framing, dispatcher, envelope, gioi han, registry phien, dong ket noi/worker.
 * Chay tu goc repo sau khi bien dich: java -cp "bin;lib/gson-2.10.1.jar" scripts/checks/ServerNetworkCheck.java
 */
public class ServerNetworkCheck {
    private static int checks;
    private static final Set<Integer> inactive = ConcurrentHashMap.newKeySet();

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        // Luong accept/worker cua server khong phai daemon: thoat ro rang de check fail khong bi treo.
        try {
            run();
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run() throws Exception {
        SSLContext serverTls = TLSUtil.serverContext("certs/server-keystore.p12", "group14secret");
        SSLContext clientTls = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        SessionRegistry registry = new SessionRegistry();
        Dispatcher dispatcher = new Dispatcher(registry, userId -> !inactive.contains(userId));
        CountDownLatch slowGate = new CountDownLatch(1);
        CountDownLatch holdStarted = new CountDownLatch(1);
        CountDownLatch holdGate = new CountDownLatch(1);
        var heldConnection = new java.util.concurrent.atomic.AtomicReference<ClientConnection>();
        List<ClientConnection> grabbed = new CopyOnWriteArrayList<>();
        dispatcher
                .on("SYSTEM.PING", (c, p) -> new JsonObject())
                .on("AUTH.LOGIN", (c, p) -> {
                    int userId = p.get("userId").getAsInt();
                    if (!registry.bind(userId, "USER", c)) {
                        throw new ProtocolException("CONFLICT", "Đã đăng nhập.");
                    }
                    JsonObject r = new JsonObject();
                    r.addProperty("sessionId", c.sessionId());
                    return r;
                })
                .on("AUTH.LOGOUT", (c, p) -> {
                    registry.unbind(c);
                    return new JsonObject();
                })
                .on("TEST.ECHO", (c, p) -> {
                    Thread.sleep(ThreadLocalRandom.current().nextInt(0, 15));
                    JsonObject r = new JsonObject();
                    r.add("value", p.get("value"));
                    r.addProperty("actor", c.userId());
                    return r;
                })
                .on("TEST.FAIL", (c, p) -> {
                    throw new IllegalStateException("loi gia lap, khong duoc lo ra client");
                })
                .on("TEST.SLOW", (c, p) -> {
                    slowGate.await(10, TimeUnit.SECONDS);
                    return new JsonObject();
                })
                .on("TEST.HOLD", (c, p) -> {
                    heldConnection.set(c);
                    Integer before = c.userId();
                    holdStarted.countDown();
                    holdGate.await(5, TimeUnit.SECONDS);
                    JsonObject r = new JsonObject();
                    r.addProperty("before", before);
                    r.addProperty("after", c.userId());
                    return r;
                })
                .on("TEST.GRAB", (c, p) -> {
                    grabbed.add(c);
                    return new JsonObject();
                });

        var settings = new ChatServer.Settings(8, 64, 4, 64, 3000, 3000);
        ChatServer server = new ChatServer(TLSUtil.createSSLServerSocket(serverTls, 0), dispatcher, settings);
        server.start();
        int port = server.port();

        // 1. Truoc dang nhap chi action public; dang nhap gan actor; dang nhap lan hai CONFLICT.
        try (Client a = new Client(clientTls, port)) {
            check(code(a.call("TEST.ECHO", value(1))).equals("UNAUTHENTICATED"), "lenh can dang nhap chay khi chua login");
            check(a.call("SYSTEM.PING", new JsonObject()).get("success").getAsBoolean(), "PING public that bai");
            check(a.call("AUTH.LOGIN", user(7)).get("success").getAsBoolean(), "login that bai");
            check(registry.isOnline(7), "registry khong thay user 7 online");
            check(code(a.call("AUTH.LOGIN", user(8))).equals("CONFLICT"), "login lan hai tren cung socket khong bi chan");
            check(a.call("TEST.ECHO", value(5)).getAsJsonObject("payload").get("actor").getAsInt() == 7,
                    "actor lay sai tu session");
            check(code(a.call("NO.SUCH", new JsonObject())).equals("UNKNOWN_ACTION"), "action la khong tra UNKNOWN_ACTION");
            JsonObject failed = a.call("TEST.FAIL", new JsonObject());
            check(code(failed).equals("INTERNAL_ERROR") && !failed.toString().contains("loi gia lap"),
                    "loi noi bo khong an hoac lo chi tiet: " + failed);
            check(a.call("SYSTEM.PING", new JsonObject()).get("success").getAsBoolean(), "ket noi hong sau loi handler");
            JsonObject bad = Protocol.request(UUID.randomUUID().toString(), "SYSTEM.PING", null);
            bad.addProperty("version", 2);
            check(code(a.roundTrip(bad)).equals("UNSUPPORTED_VERSION"), "version 2 khong bi tu choi");
            JsonObject noType = Protocol.request(UUID.randomUUID().toString(), "SYSTEM.PING", null);
            noType.addProperty("type", "EVENT");
            check(code(a.roundTrip(noType)).equals("VALIDATION_ERROR"), "type sai khong bi tu choi");
            JsonObject badPayload = Protocol.request(UUID.randomUUID().toString(), "SYSTEM.PING", null);
            badPayload.addProperty("payload", "x");
            check(code(a.roundTrip(badPayload)).equals("VALIDATION_ERROR"), "payload khong phai object van chay");
            check(a.call("AUTH.LOGOUT", new JsonObject()).get("success").getAsBoolean(), "logout that bai");
            check(!registry.isOnline(7), "logout khong go registry");
            check(code(a.call("TEST.ECHO", value(1))).equals("UNAUTHENTICATED"), "request sau logout khong bi tu choi");
        }

        // 2. Nhieu client gui xen ke, pipeline khong cho phan hoi: moi phan hoi ve dung requestId va gia tri.
        int clients = 6;
        int perClient = 60;
        List<Thread> workers = new ArrayList<>();
        List<Throwable> failures = new ArrayList<>();
        for (int i = 0; i < clients; i++) {
            int userId = 100 + i;
            Thread t = new Thread(() -> {
                try (Client c = new Client(clientTls, port)) {
                    c.call("AUTH.LOGIN", user(userId));
                    Map<String, Integer> expected = new HashMap<>();
                    int sent = 0;
                    int received = 0;
                    while (received < perClient) {
                        // Giu toi da 4 request dang bay = maxInFlight, nen khong co RATE_LIMITED o day.
                        while (sent < perClient && sent - received < 4) {
                            int v = userId * 1000 + sent++;
                            expected.put(c.send("TEST.ECHO", value(v)), v);
                        }
                        JsonObject r = c.next();
                        Integer v = expected.remove(r.get("requestId").getAsString());
                        if (v == null || !r.get("success").getAsBoolean()
                                || r.getAsJsonObject("payload").get("value").getAsInt() != v
                                || r.getAsJsonObject("payload").get("actor").getAsInt() != userId) {
                            throw new AssertionError("phan hoi lech: " + r);
                        }
                        received++;
                    }
                } catch (Throwable e) {
                    synchronized (failures) {
                        failures.add(e);
                    }
                }
            });
            workers.add(t);
            t.start();
        }
        for (Thread t : workers) t.join(30_000);
        check(failures.isEmpty(), "client xen ke loi: " + failures);

        // 3. Vuot gioi han request dang xu ly moi ket noi: RATE_LIMITED, ket noi van dung duoc.
        try (Client c = new Client(clientTls, port)) {
            c.call("AUTH.LOGIN", user(300));
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < 6; i++) ids.add(c.send("TEST.SLOW", new JsonObject()));
            int limited = 0;
            for (int i = 0; i < 2; i++) limited += code(c.next()).equals("RATE_LIMITED") ? 1 : 0;
            check(limited == 2, "request thu 5, 6 khong bi RATE_LIMITED");
            slowGate.countDown();
            for (int i = 0; i < 4; i++) check(c.next().get("success").getAsBoolean(), "request cham khong hoan tat");
            check(c.call("SYSTEM.PING", new JsonObject()).get("success").getAsBoolean(), "ket noi hong sau RATE_LIMITED");
        }

        // 4. Thu hoi phien: moi socket cua user nhan SESSION.REVOKED; tai khoan bi khoa bi tu choi o request ke tiep.
        try (Client a1 = new Client(clientTls, port); Client a2 = new Client(clientTls, port);
             Client b = new Client(clientTls, port)) {
            a1.call("AUTH.LOGIN", user(400));
            a2.call("AUTH.LOGIN", user(400));
            b.call("AUTH.LOGIN", user(401));
            check(registry.connectionsOf(400).size() == 2, "hai socket cung user khong cung duoc gan");
            check(registry.revokeAll(400, "PASSWORD_CHANGED") == 2, "revokeAll khong thu hoi du 2 phien");
            for (Client c : List.of(a1, a2)) {
                JsonObject e = c.next();
                check(e.get("type").getAsString().equals("EVENT") && e.get("action").getAsString().equals("SESSION.REVOKED")
                        && e.getAsJsonObject("payload").get("reason").getAsString().equals("PASSWORD_CHANGED"),
                        "khong nhan SESSION.REVOKED: " + e);
                check(code(c.call("TEST.ECHO", value(1))).equals("UNAUTHENTICATED"), "phien bi thu hoi van chay lenh");
            }
            inactive.add(401);
            String locked = b.send("TEST.ECHO", value(1));
            List<JsonObject> frames = List.of(b.next(), b.next());
            check(frames.stream().anyMatch(f -> f.has("requestId") && f.get("requestId").getAsString().equals(locked)
                    && code(f).equals("SESSION_REVOKED")), "tai khoan khoa van chay lenh: " + frames);
            check(frames.stream().anyMatch(f -> f.get("type").getAsString().equals("EVENT")
                    && f.get("action").getAsString().equals("SESSION.REVOKED")), "khoa tai khoan khong gui SESSION.REVOKED");
            check(!registry.isOnline(401), "tai khoan khoa van online");
        }

        // 5. Client loi khong lam dung server: frame qua lon, JSON hong, thieu requestId, EOF giua frame.
        byte[][] attacks = {
                header(Frames.MAX_BYTES + 1),
                header(0),
                frame("khong phai json"),
                frame("[1,2]"),
                frame("{\"version\":1,\"type\":\"REQUEST\",\"action\":\"SYSTEM.PING\"}"),
                concat(header(100), "{\"cut".getBytes(StandardCharsets.UTF_8)),
        };
        for (int i = 0; i < attacks.length; i++) {
            try (Client bad = new Client(clientTls, port)) {
                bad.raw(attacks[i], i == attacks.length - 1);
                check(bad.closedByServer(), "server khong dong ket noi sau du lieu hong");
            }
        }
        try (Client c = new Client(clientTls, port)) {
            check(c.call("SYSTEM.PING", new JsonObject()).get("success").getAsBoolean(), "server ngung phuc vu sau client loi");
        }

        // 6. Socket im lang qua idle timeout bi dong; client dong thi ket noi va phien duoc giai phong.
        try (Client idle = new Client(clientTls, port)) {
            idle.call("AUTH.LOGIN", user(500));
            Thread.sleep(settings.idleTimeoutMs() + 800);
            check(idle.closedByServer(), "socket im lang khong bi dong");
            check(!registry.isOnline(500), "phien socket het han van online");
        }
        waitUntil(() -> server.connectionCount() == 0, "con ket noi treo sau khi moi client da dong: " + server.connectionCount());

        // 6b. Kiem phien va handler cung mot vung khoa: AUTH.LOGOUT khong doi actor giua chung,
        //     va chi chay sau khi request thuong dang chay xong.
        try (Client c = new Client(clientTls, port)) {
            c.call("AUTH.LOGIN", user(700));
            String hold = c.send("TEST.HOLD", new JsonObject());
            check(holdStarted.await(2, TimeUnit.SECONDS), "TEST.HOLD khong chay");
            // Observe actual write-lock admission instead of assuming worker/response ordering.
            var field = ClientConnection.class.getDeclaredField("sessionLock");
            field.setAccessible(true);
            var sessionLock = (java.util.concurrent.locks.ReentrantReadWriteLock) field.get(heldConnection.get());
            String logout = c.send("AUTH.LOGOUT", new JsonObject());
            waitUntil(sessionLock::hasQueuedThreads, "AUTH.LOGOUT khong cho khoa cua TEST.HOLD");
            holdGate.countDown();
            JsonObject first = c.next();
            JsonObject second = c.next();
            JsonObject holdResponse = first.get("requestId").getAsString().equals(hold) ? first : second;
            JsonObject logoutResponse = first.get("requestId").getAsString().equals(logout) ? first : second;
            check(holdResponse.get("requestId").getAsString().equals(hold) && holdResponse.get("success").getAsBoolean(),
                    "Khong nhan duoc phan hoi TEST.HOLD: " + holdResponse);
            JsonObject held = holdResponse.getAsJsonObject("payload");
            check(held.get("before").getAsInt() == 700 && !held.get("after").isJsonNull() && held.get("after").getAsInt() == 700,
                    "actor doi giua luc kiem phien va handler: " + held);
            check(logoutResponse.get("requestId").getAsString().equals(logout) && logoutResponse.get("success").getAsBoolean(),
                    "logout sau request thuong that bai: " + logoutResponse);
        }

        // 6c. Registry: bind xen voi unbind phien cuoi cua user khong de ket noi da gan nam ngoai registry.
        try (Client x = new Client(clientTls, port); Client y = new Client(clientTls, port)) {
            x.call("AUTH.LOGIN", user(800));
            x.call("TEST.GRAB", new JsonObject());
            y.call("AUTH.LOGIN", user(801));
            y.call("TEST.GRAB", new JsonObject());
            ClientConnection cx = grabbed.get(0);
            ClientConnection cy = grabbed.get(1);
            registry.unbind(cx);
            registry.unbind(cy);
            int lost = -1;
            for (int i = 0; i < 3000 && lost < 0; i++) {
                registry.bind(900, "USER", cy);
                CountDownLatch go = new CountDownLatch(1);
                Thread bind = Thread.ofPlatform().start(() -> awaitQuietly(go, () -> registry.bind(900, "USER", cx)));
                Thread unbind = Thread.ofPlatform().start(() -> awaitQuietly(go, () -> registry.unbind(cy)));
                go.countDown();
                bind.join();
                unbind.join();
                if (cx.userId() != null && !registry.connectionsOf(900).contains(cx)) lost = i;
                registry.unbind(cx);
                registry.unbind(cy);
            }
            check(lost < 0, "ket noi da gan nhung mat khoi registry o vong " + lost);
            check(!registry.isOnline(900), "registry con user 900 sau khi unbind het");
        }
        ClientConnection closedConn = grabbed.get(0);
        waitUntil(closedConn::isClosed, "ket noi chua dong sau khi client dong");
        check(!registry.bind(901, "USER", closedConn) && !registry.isOnline(901), "bind ket noi da dong van vao registry");

        // 7. Tat server: listener, ket noi dang mo va executor deu dong.
        Client open = new Client(clientTls, port);
        open.call("AUTH.LOGIN", user(600));
        server.close();
        check(server.isTerminated(), "executor/listener chua dong sau close()");
        check(open.closedByServer(), "ket noi dang mo khong bi dong khi tat server");
        check(!registry.isOnline(600), "phien con online sau khi tat server");
        open.close();
        try (Socket ignored = new Socket("127.0.0.1", port)) {
            check(false, "listener van nhan ket noi sau close()");
        } catch (IOException expected) {
            checks++;
        }

        System.out.println("PASS ServerNetworkCheck: " + checks + " checks");
    }

    private static void awaitQuietly(CountDownLatch go, Runnable action) {
        try {
            go.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        action.run();
    }

    private static void waitUntil(java.util.function.BooleanSupplier condition, String message) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (!condition.getAsBoolean() && System.currentTimeMillis() < deadline) Thread.sleep(20);
        check(condition.getAsBoolean(), message);
    }

    private static String code(JsonObject response) {
        return response.has("error") ? response.getAsJsonObject("error").get("code").getAsString() : "OK";
    }

    private static JsonObject value(int v) {
        JsonObject o = new JsonObject();
        o.addProperty("value", v);
        return o;
    }

    private static JsonObject user(int id) {
        JsonObject o = new JsonObject();
        o.addProperty("userId", id);
        return o;
    }

    private static byte[] header(int length) {
        return new byte[]{(byte) (length >>> 24), (byte) (length >>> 16), (byte) (length >>> 8), (byte) length};
    }

    private static byte[] frame(String json) {
        return concat(header(json.getBytes(StandardCharsets.UTF_8).length), json.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] r = new byte[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    /** Client thu toi gian: mot luong doc dua moi frame vao hang doi. */
    private static final class Client implements AutoCloseable {
        private final Socket socket;
        private final DataOutputStream out;
        private final BlockingQueue<Object> inbox = new LinkedBlockingQueue<>();
        private static final Object EOF = new Object();

        Client(SSLContext tls, int port) throws IOException {
            socket = TLSUtil.connect(tls, "localhost", port, 3000);
            out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());
            Thread.ofVirtual().start(() -> {
                try {
                    String f;
                    while ((f = Frames.read(in)) != null) inbox.add(JsonParser.parseString(f).getAsJsonObject());
                } catch (IOException ignored) {
                    // Server dong ket noi.
                }
                inbox.add(EOF);
            });
        }

        String send(String action, JsonObject payload) throws IOException {
            String id = UUID.randomUUID().toString();
            write(Protocol.request(id, action, payload));
            return id;
        }

        JsonObject call(String action, JsonObject payload) throws Exception {
            String id = send(action, payload);
            JsonObject r = next();
            if (!id.equals(r.has("requestId") ? r.get("requestId").getAsString() : null)) {
                throw new AssertionError("phan hoi khong khop requestId " + id + ": " + r);
            }
            return r;
        }

        JsonObject roundTrip(JsonObject envelope) throws Exception {
            write(envelope);
            return next();
        }

        JsonObject next() throws InterruptedException {
            Object o = inbox.poll(5, TimeUnit.SECONDS);
            if (o == null || o == EOF) throw new AssertionError("khong nhan duoc frame (" + (o == null ? "timeout" : "EOF") + ")");
            return (JsonObject) o;
        }

        boolean closedByServer() throws InterruptedException {
            Object o = inbox.poll(5, TimeUnit.SECONDS);
            return o == EOF;
        }

        void raw(byte[] bytes, boolean thenEof) throws IOException {
            out.write(bytes);
            out.flush();
            if (thenEof) socket.shutdownOutput();
        }

        private synchronized void write(JsonObject envelope) throws IOException {
            Frames.write(out, Protocol.GSON.toJson(envelope));
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
