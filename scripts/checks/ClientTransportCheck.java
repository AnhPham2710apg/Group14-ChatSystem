import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.group14.common.protocol.Frames;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.ProtocolException;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;

/**
 * F05 (#91): client transport bat dong bo tren server F04 that qua TLS.
 * Chay tu goc repo sau khi bien dich: java -cp "bin;lib/gson-2.10.1.jar" scripts/checks/ClientTransportCheck.java
 */
public class ClientTransportCheck {
    private static int checks;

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
        SSLContext serverTls = TLSUtil.serverContext("certs/server-keystore.p12", "group14secret");
        SSLContext clientTls = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        SessionRegistry registry = new SessionRegistry();
        Dispatcher dispatcher = new Dispatcher(registry, userId -> true);
        AtomicInteger loginSeq = new AtomicInteger(1);
        dispatcher
                .on("SYSTEM.PING", (c, p) -> new JsonObject())
                .on("AUTH.LOGIN", (c, p) -> {
                    registry.bind(loginSeq.getAndIncrement(), "USER", c);
                    return new JsonObject();
                })
                .on("TEST.ECHO", (c, p) -> {
                    Thread.sleep(ThreadLocalRandom.current().nextInt(0, 10));
                    JsonObject r = new JsonObject();
                    r.add("value", p.get("value"));
                    return r;
                })
                .on("TEST.SLOW", (c, p) -> {
                    Thread.sleep(p.get("ms").getAsLong());
                    JsonObject r = new JsonObject();
                    r.addProperty("late", true);
                    return r;
                })
                .on("TEST.REJECT", (c, p) -> {
                    throw new ProtocolException("CONFLICT", "Trạng thái đã đổi.");
                })
                .on("TEST.EMIT", (c, p) -> {
                    c.send(Protocol.event(p.get("event").getAsString(), p));
                    return new JsonObject();
                });
        var settings = new ChatServer.Settings(8, 512, 512, 1024, 800, 3000);
        ChatServer server = new ChatServer(TLSUtil.createSSLServerSocket(serverTls, 0), dispatcher, settings);
        server.start();

        // Callback executor gia lap JavaFX Application Thread: mot luong co ten rieng.
        ExecutorService fxThread = Executors.newSingleThreadExecutor(r -> new Thread(r, "fake-fx"));
        ClientTransport t = new ClientTransport(TLSUtil.connect(clientTls, "localhost", server.port(), 3000),
                fxThread, 5000, 200, 512, 512);
        t.request("AUTH.LOGIN", null).get(2, TimeUnit.SECONDS);

        // 1. request() khong chan luong goi du server cham (UI khong do).
        long start = System.nanoTime();
        CompletableFuture<JsonObject> slow = t.request("TEST.SLOW", ms(300));
        check(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) < 50, "request() chan luong goi");
        check(slow.get(2, TimeUnit.SECONDS).get("late").getAsBoolean(), "request cham khong hoan tat");

        // 2. Nhieu luong goi dong thoi: moi future nhan dung phan hoi cua no.
        ExecutorService callers = Executors.newFixedThreadPool(8);
        List<CompletableFuture<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            int v = i;
            results.add(CompletableFuture.supplyAsync(() -> t.request("TEST.ECHO", value(v)), callers)
                    .thenCompose(f -> f).thenApply(r -> r.get("value").getAsInt() == v));
        }
        for (CompletableFuture<Boolean> r : results) check(r.get(5, TimeUnit.SECONDS), "phan hoi ghep sai request");
        callers.shutdown();

        // 3. Loi server -> RemoteError co ma; ket noi van dung duoc.
        Throwable rejected = failure(t.request("TEST.REJECT", null));
        check(rejected instanceof ClientTransport.RemoteError e && e.code().equals("CONFLICT"), "khong nhan RemoteError: " + rejected);

        // 4. Timeout: future that bai TimeoutException; phan hoi tre den sau bi bo, khong lam hong ket noi.
        // Keep the timeout assertion on its own short-deadline transport. The 400-request
        // correlation case above is functional, not a 400 ms throughput benchmark on every host.
        try (var timed = new ClientTransport(TLSUtil.connect(clientTls, "localhost", server.port(), 3000),
                fxThread, 400, 200, 64, 64)) {
            timed.request("AUTH.LOGIN", null).get(2, TimeUnit.SECONDS);
            Throwable timeout = failure(timed.request("TEST.SLOW", ms(700)));
            check(timeout instanceof TimeoutException, "khong timeout: " + timeout);
            Thread.sleep(500);
            check(timed.request("SYSTEM.PING", null).get(2, TimeUnit.SECONDS) != null, "phan hoi tre lam hong ket noi");
        }

        // 5. Doi phien: request cu that bai StaleSessionException, phan hoi tre khong vao phien moi,
        //    listener phien cu khong nhan event cua phien moi.
        List<String> oldEvents = new CopyOnWriteArrayList<>();
        t.subscribe("TEST.EVENT", p -> oldEvents.add(p.get("tag").getAsString()));
        CompletableFuture<JsonObject> beforeLogout = t.request("TEST.SLOW", ms(250));
        t.newSession();
        Throwable stale = failure(beforeLogout);
        check(stale instanceof ClientTransport.StaleSessionException, "request phien cu khong bi huy: " + stale);
        t.request("AUTH.LOGIN", null).get(2, TimeUnit.SECONDS);
        List<String> threads = new CopyOnWriteArrayList<>();
        List<String> newEvents = new CopyOnWriteArrayList<>();
        CountDownLatch gotEvent = new CountDownLatch(1);
        AutoCloseable sub = t.subscribe("TEST.EVENT", p -> {
            newEvents.add(p.get("tag").getAsString());
            threads.add(Thread.currentThread().getName());
            gotEvent.countDown();
        });
        t.request("TEST.EMIT", emit("TEST.EVENT", "a")).get(2, TimeUnit.SECONDS);
        check(gotEvent.await(2, TimeUnit.SECONDS), "khong nhan event");
        Thread.sleep(400); // cho phan hoi tre cua beforeLogout ve va bi bo
        check(newEvents.equals(List.of("a")), "event phien moi sai: " + newEvents);
        check(oldEvents.isEmpty(), "listener phien cu van nhan event: " + oldEvents);
        check(threads.equals(List.of("fake-fx")), "event khong chay tren callback executor: " + threads);

        // 6. Huy dang ky khi roi man hinh: khong nhan event nua. Event khac ten khong goi listener.
        sub.close();
        t.request("TEST.EMIT", emit("TEST.EVENT", "b")).get(2, TimeUnit.SECONDS);
        t.request("TEST.EMIT", emit("OTHER.EVENT", "c")).get(2, TimeUnit.SECONDS);
        Thread.sleep(300);
        check(newEvents.equals(List.of("a")), "listener da huy van nhan event: " + newEvents);

        // 7. Ping giu ket noi song qua idle timeout cua server (800 ms) khi client khong gui gi.
        Thread.sleep(2000);
        check(t.isConnected() && t.request("SYSTEM.PING", null).get(2, TimeUnit.SECONDS) != null, "ket noi chet khi ranh");

        // 8. Mat ket noi: thong bao tren callback executor, request dang cho va request moi that bai ngay.
        CountDownLatch disconnected = new CountDownLatch(1);
        List<String> disconnectThread = new CopyOnWriteArrayList<>();
        t.onDisconnect(e -> {
            disconnectThread.add(Thread.currentThread().getName());
            disconnected.countDown();
        });
        CompletableFuture<JsonObject> inFlight = t.request("TEST.SLOW", ms(2000));
        Thread.sleep(100);
        server.close();
        check(disconnected.await(3, TimeUnit.SECONDS), "khong bao mat ket noi");
        check(disconnectThread.equals(List.of("fake-fx")), "thong bao mat ket noi sai luong: " + disconnectThread);
        check(failure(inFlight) instanceof ClientTransport.ConnectionLostException, "request dang cho khong that bai khi mat ket noi");
        check(!t.isConnected(), "transport van bao dang ket noi");
        check(failure(t.request("SYSTEM.PING", null)) instanceof ClientTransport.ConnectionLostException,
                "request sau mat ket noi khong that bai ngay");

        // 9. Client tu dong: khong bao mat ket noi.
        ChatServer server2 = new ChatServer(TLSUtil.createSSLServerSocket(serverTls, 0), dispatcher, settings);
        server2.start();
        ClientTransport t2 = new ClientTransport(TLSUtil.connect(clientTls, "localhost", server2.port(), 3000),
                fxThread, 400, 200, 512, 512);
        CountDownLatch notified = new CountDownLatch(1);
        t2.onDisconnect(e -> notified.countDown());
        t2.close();
        check(!notified.await(500, TimeUnit.MILLISECONDS), "close() chu dong van bao mat ket noi");
        server2.close();

        // 10. Gioi han request dang cho: vuot maxPending thi that bai RATE_LIMITED ngay, khong xep hang.
        List<String> ignored = new CopyOnWriteArrayList<>();
        Peer silent = new Peer(serverTls, ignored);
        ClientTransport tp = new ClientTransport(silent.connect(clientTls), fxThread, 2000, 60_000, 3, 16);
        for (int i = 0; i < 3; i++) tp.request("TEST.WAIT", null);
        CompletableFuture<JsonObject> over = tp.request("TEST.WAIT", null);
        check(over.isDone(), "request vuot maxPending khong that bai ngay");
        check(failure(over) instanceof ClientTransport.RemoteError e && e.code().equals("RATE_LIMITED"),
                "vuot maxPending khong tra RATE_LIMITED");
        tp.close();
        silent.close();

        // 11. Peer khong doc: hang doi ghi co gioi han, day thi dong ket noi; request() khong chan luong goi.
        Peer stuck = new Peer(serverTls, ignored);
        ClientTransport tq = new ClientTransport(stuck.connect(clientTls), fxThread, 10_000, 60_000, 64, 4);
        CountDownLatch overflowLost = new CountDownLatch(1);
        tq.onDisconnect(e -> overflowLost.countDown());
        List<CompletableFuture<JsonObject>> big = new ArrayList<>();
        long slowestCall = 0;
        for (int i = 0; i < 12; i++) {
            long t0 = System.nanoTime();
            big.add(tq.request("TEST.BIG", blob()));
            slowestCall = Math.max(slowestCall, System.nanoTime() - t0);
        }
        check(TimeUnit.NANOSECONDS.toMillis(slowestCall) < 500, "request() bi chan khi peer khong doc: "
                + TimeUnit.NANOSECONDS.toMillis(slowestCall) + " ms");
        check(overflowLost.await(3, TimeUnit.SECONDS), "hang doi ghi day khong dong ket noi");
        check(!tq.isConnected(), "transport van bao ket noi sau khi hang doi day");
        for (CompletableFuture<JsonObject> f : big) {
            check(failure(f) instanceof ClientTransport.ConnectionLostException, "request khong that bai khi hang doi day");
        }
        check(failure(tq.request("TEST.WAIT", null)) instanceof ClientTransport.ConnectionLostException,
                "request sau khi hang doi day khong that bai ngay");
        stuck.close();

        // 12. Hold the peer until a frame is writing and the queued request has timed out.
        //     Frame chua gui cua request da timeout bi bo; request sau do van gui.
        List<String> seenTimeout = new CopyOnWriteArrayList<>();
        Peer slowA = new Peer(serverTls, seenTimeout);
        ClientTransport ta = new ClientTransport(slowA.connect(clientTls), fxThread, 1000, 60_000, 64, 16);
        ta.request("TEST.BIG", blob());
        check(slowA.writeStarted.await(5, TimeUnit.SECONDS), "first frame did not enter socket writer");
        CompletableFuture<JsonObject> timedOut = ta.request("TEST.TIMEDOUT", null);
        check(failure(timedOut) instanceof TimeoutException, "request trong hang doi khong timeout");
        slowA.startReading();
        awaitSeen(seenTimeout, "TEST.BIG");
        ta.request("TEST.AFTER", null);
        awaitSeen(seenTimeout, "TEST.AFTER");
        check(seenTimeout.equals(List.of("TEST.BIG", "TEST.AFTER")), "frame da timeout van duoc gui: " + seenTimeout);
        ta.close();
        slowA.close();

        // 13. Doi phien khi writer dang ket: frame chua gui cua phien cu bi bo, frame phien moi van gui.
        List<String> seenSession = new CopyOnWriteArrayList<>();
        Peer slowB = new Peer(serverTls, seenSession);
        ClientTransport tb = new ClientTransport(slowB.connect(clientTls), fxThread, 5000, 60_000, 64, 16);
        tb.request("TEST.BIG", blob());
        check(slowB.writeStarted.await(5, TimeUnit.SECONDS), "old-session frame did not enter socket writer");
        CompletableFuture<JsonObject> oldSession = tb.request("TEST.OLD", null);
        tb.newSession();
        check(failure(oldSession) instanceof ClientTransport.StaleSessionException, "request phien cu trong hang doi khong bi huy");
        slowB.startReading();
        awaitSeen(seenSession, "TEST.BIG");
        tb.request("TEST.NEW", null);
        awaitSeen(seenSession, "TEST.NEW");
        check(seenSession.equals(List.of("TEST.BIG", "TEST.NEW")), "frame phien cu van duoc gui: " + seenSession);
        JsonObject huge = new JsonObject();
        huge.addProperty("blob", "x".repeat(Frames.MAX_BYTES));
        check(failure(tb.request("TEST.HUGE", huge)) instanceof IllegalArgumentException, "frame qua 1 MiB khong bi tu choi");
        check(tb.isConnected(), "frame qua 1 MiB lam dong ket noi");
        tb.close();
        slowB.close();
        fxThread.shutdown();

        // Peer dong ngay luc khoi tao (EOF tuc thi): reader goi shutdown() trong khi constructor chua xong.
        // Truoc ban sua: writer con null (NPE o luong doc) hoac pinger da shutdown (RejectedExecutionException).
        AtomicInteger uncaught = new AtomicInteger();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> uncaught.incrementAndGet());
        int ctorFailures = 0;
        for (int i = 0; i < 2000; i++) {
            Socket eof = new Socket() {
                @Override
                public java.io.InputStream getInputStream() {
                    return java.io.InputStream.nullInputStream();
                }

                @Override
                public java.io.OutputStream getOutputStream() {
                    return java.io.OutputStream.nullOutputStream();
                }
            };
            try {
                new ClientTransport(eof, Runnable::run, 10_000, 60_000, 64, 64).close();
            } catch (Exception e) {
                ctorFailures++;
            }
        }
        Thread.sleep(500); // cho cac luong doc ao ket thuc
        check(ctorFailures == 0 && uncaught.get() == 0,
                "EOF ngay luc khoi tao: " + ctorFailures + " loi constructor, " + uncaught.get() + " loi luong nen");

        System.out.println("PASS ClientTransportCheck: " + checks + " checks");
    }

    private static Throwable failure(CompletableFuture<?> future) throws InterruptedException {
        try {
            future.get(5, TimeUnit.SECONDS);
            return null;
        } catch (java.util.concurrent.ExecutionException e) {
            return e.getCause() instanceof CompletionException c ? c.getCause() : e.getCause();
        } catch (TimeoutException e) {
            throw new AssertionError("future khong hoan tat trong 5 s");
        }
    }

    /** TLS peer held by a latch; records wire order without replying. */
    private static final class Peer implements AutoCloseable {
        private final SSLServerSocket listener;
        private final List<Socket> accepted = new CopyOnWriteArrayList<>();
        private final CountDownLatch reading = new CountDownLatch(1);
        private final CountDownLatch writeStarted = new CountDownLatch(1);
        private final Thread reader;

        Peer(SSLContext tls, List<String> actions) throws Exception {
            listener = (SSLServerSocket) tls.getServerSocketFactory().createServerSocket();
            listener.setReceiveBufferSize(4096); // dat truoc bind de socket nhan ke thua: peer cham lam day nhanh
            listener.bind(new InetSocketAddress(0));
            reader = Thread.ofVirtual().start(() -> {
                try {
                    SSLSocket s = (SSLSocket) listener.accept();
                    accepted.add(s);
                    s.startHandshake();
                    reading.await();
                    // The small initial window blocks the sender. Once released, drain promptly
                    // rather than make platform-specific TCP window delays part of the assertion.
                    s.setReceiveBufferSize(1 << 20);
                    DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
                    String frame;
                    while ((frame = Frames.read(in)) != null) {
                        actions.add(JsonParser.parseString(frame).getAsJsonObject().get("action").getAsString());
                    }
                } catch (Exception e) {
                    // Peer dong hoac client dong ket noi.
                }
            });
        }

        Socket connect(SSLContext clientTls) throws Exception {
            Socket s = TLSUtil.connect(clientTls, "localhost", listener.getLocalPort(), 3000);
            s.setSendBufferSize(4096);
            return new Socket() {
                @Override public java.io.InputStream getInputStream() throws java.io.IOException { return s.getInputStream(); }
                @Override public java.io.OutputStream getOutputStream() throws java.io.IOException {
                    return new java.io.FilterOutputStream(s.getOutputStream()) {
                        @Override public void write(byte[] b, int off, int len) throws java.io.IOException {
                            writeStarted.countDown(); out.write(b, off, len);
                        }
                        @Override public void write(int b) throws java.io.IOException { writeStarted.countDown(); out.write(b); }
                    };
                }
                @Override public void close() throws java.io.IOException { s.close(); }
            };
        }

        void startReading() { reading.countDown(); }

        @Override
        public void close() throws Exception {
            for (Socket s : accepted) s.close();
            reading.countDown();reader.interrupt();
            listener.close();
        }
    }

    private static void awaitSeen(List<String> seen, String action) throws InterruptedException {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (!seen.contains(action) && System.nanoTime() < until) Thread.sleep(20);
        if (!seen.contains(action)) throw new AssertionError("Peer did not drain through " + action + ": " + seen);
    }

    private static JsonObject blob() {
        JsonObject o = new JsonObject();
        o.addProperty("blob", "x".repeat(900_000));
        return o;
    }

    private static JsonObject value(int v) {
        JsonObject o = new JsonObject();
        o.addProperty("value", v);
        return o;
    }

    private static JsonObject ms(long v) {
        JsonObject o = new JsonObject();
        o.addProperty("ms", v);
        return o;
    }

    private static JsonObject emit(String event, String tag) {
        JsonObject o = new JsonObject();
        o.addProperty("event", event);
        o.addProperty("tag", tag);
        return o;
    }
}
