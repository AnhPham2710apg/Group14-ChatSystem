import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.ProtocolException;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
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
                fxThread, 400, 200);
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
        Throwable timeout = failure(t.request("TEST.SLOW", ms(700)));
        check(timeout instanceof TimeoutException, "khong timeout: " + timeout);
        Thread.sleep(500);
        check(t.request("SYSTEM.PING", null).get(2, TimeUnit.SECONDS) != null, "phan hoi tre lam hong ket noi");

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
                fxThread, 400, 200);
        CountDownLatch notified = new CountDownLatch(1);
        t2.onDisconnect(e -> notified.countDown());
        t2.close();
        check(!notified.await(500, TimeUnit.MILLISECONDS), "close() chu dong van bao mat ket noi");
        server2.close();
        fxThread.shutdown();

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
