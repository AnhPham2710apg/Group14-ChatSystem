package com.group14.user.transport;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.group14.common.config.AppConfig;
import com.group14.common.protocol.Frames;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Ket noi client toi server (contract V2 muc 2). Moi I/O chay ngoai JavaFX Application Thread:
 * request() tra CompletableFuture ngay, mot luong doc nen ghep phan hoi theo requestId, mot luong ghi.
 * Event va thong bao mat ket noi chay tren callbackExecutor (Platform::runLater trong app).
 * Future hoan tat tren luong doc: UI dung thenAcceptAsync(..., Platform::runLater).
 *
 * Backpressure: toi da maxPending request dang cho (vuot thi RemoteError RATE_LIMITED ngay) va hang doi
 * ghi co gioi han writeQueue frame. Hang doi day (server khong doc) thi dong ket noi, khong giu them
 * frame trong bo nho.
 * Ranh gioi phien: frame chua bat dau gui khi newSession() chay thi bi bo; frame da bat dau gui thuoc
 * phien cu va phan hoi cua no bi bo qua.
 */
public final class ClientTransport implements AutoCloseable {
    /** Server tra success=false (hoac client tu tu choi RATE_LIMITED khi qua nhieu request dang cho). */
    public static final class RemoteError extends Exception {
        private final String code;
        private final Map<String, String> fieldErrors;

        RemoteError(String code, String message, Map<String, String> fieldErrors) {
            super(message);
            this.code = code;
            this.fieldErrors = Map.copyOf(fieldErrors);
        }

        public String code() {
            return code;
        }

        public Map<String, String> fieldErrors() {
            return fieldErrors;
        }
    }

    /** Request thuoc phien da ket thuc (logout/dang nhap lai): khong cap nhat UI tu ket qua nay. */
    public static final class StaleSessionException extends Exception {
        StaleSessionException() {
            super("Phiên đã thay đổi, kết quả cũ bị bỏ qua.");
        }
    }

    /** Mat ket noi hoac transport da dong. */
    public static final class ConnectionLostException extends IOException {
        ConnectionLostException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private record Pending(CompletableFuture<JsonObject> future, long epoch) {
    }

    private record Outgoing(byte[] body, CompletableFuture<JsonObject> future) {
    }

    private final class Subscription implements AutoCloseable {
        final String event;
        final Consumer<JsonObject> listener;
        final long epoch;
        volatile boolean active = true;

        Subscription(String event, Consumer<JsonObject> listener, long epoch) {
            this.event = event;
            this.listener = listener;
            this.epoch = epoch;
        }

        @Override
        public void close() {
            active = false;
            subscriptions.remove(this);
        }
    }

    private final Socket socket;
    private final DataOutputStream out;
    private final Executor callbackExecutor;
    private final long timeoutMillis;
    private final int maxPending;
    private final BlockingQueue<Outgoing> outbox;
    private final Map<String, Pending> pending = new ConcurrentHashMap<>();
    private final List<Subscription> subscriptions = new CopyOnWriteArrayList<>();
    private final List<Consumer<Throwable>> disconnectListeners = new CopyOnWriteArrayList<>();
    private final Thread writer;
    private final ScheduledExecutorService pinger = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("client-ping").factory());
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile long epoch; // chi doi duoi khoa this (newSession)
    private volatile long lastWriteNanos = System.nanoTime();

    public ClientTransport(Socket socket, Executor callbackExecutor, long timeoutMillis, long pingIntervalMillis,
            int maxPending, int writeQueue) throws IOException {
        this.socket = socket;
        this.callbackExecutor = callbackExecutor;
        this.timeoutMillis = timeoutMillis;
        this.maxPending = maxPending;
        this.outbox = new ArrayBlockingQueue<>(writeQueue);
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        // Gan writer va hen pinger truoc khi chay vong doc/ghi: EOF ngay luc khoi tao goi shutdown(),
        // shutdown() can writer khac null va pinger da hen lich (shutdown truoc schedule -> RejectedExecutionException).
        writer = Thread.ofVirtual().name("client-writer").unstarted(this::writeLoop);
        // Giu ket noi song qua idle timeout cua server; chi ping khi khong gui gi trong mot chu ky.
        pinger.scheduleAtFixedRate(() -> {
            if (System.nanoTime() - lastWriteNanos >= TimeUnit.MILLISECONDS.toNanos(pingIntervalMillis)) {
                request("SYSTEM.PING", null);
            }
        }, pingIntervalMillis, pingIntervalMillis, TimeUnit.MILLISECONDS);
        writer.start();
        Thread.ofVirtual().name("client-reader").start(() -> readLoop(in));
    }

    /** Ket noi TLS theo config.properties (server.host/port, truststore, timeout, ping, gioi han hang doi). */
    public static ClientTransport connect(Executor callbackExecutor) throws IOException {
        Socket socket = TLSUtil.createSSLSocket(AppConfig.getServerHost(), AppConfig.getServerPort());
        return new ClientTransport(socket, callbackExecutor,
                AppConfig.getInt("client.request.timeout.ms", 15_000),
                AppConfig.getInt("client.ping.interval.ms", 30_000),
                AppConfig.getInt("client.max.pending", 64),
                AppConfig.getInt("client.write.queue", 64));
    }

    /** Gui request, tra ngay, khong chan luong goi. Future: payload khi thanh cong; RemoteError (ca
     *  RATE_LIMITED khi qua maxPending request dang cho), TimeoutException, StaleSessionException,
     *  ConnectionLostException hoac IllegalArgumentException (frame qua 1 MiB) khi that bai. */
    public CompletableFuture<JsonObject> request(String action, JsonObject payload) {
        CompletableFuture<JsonObject> future = new CompletableFuture<>();
        String requestId = UUID.randomUUID().toString();
        byte[] body = Protocol.GSON.toJson(Protocol.request(requestId, action, payload)).getBytes(StandardCharsets.UTF_8);
        if (body.length > Frames.MAX_BYTES) {
            future.completeExceptionally(new IllegalArgumentException("Yêu cầu vượt quá 1 MiB."));
            return future;
        }
        boolean full;
        synchronized (this) { // cung khoa voi newSession: request thuoc dung mot phien
            if (closed.get()) {
                future.completeExceptionally(new ConnectionLostException("Mất kết nối tới máy chủ.", null));
                return future;
            }
            if (pending.size() >= maxPending) {
                future.completeExceptionally(new RemoteError("RATE_LIMITED", "Quá nhiều yêu cầu đang chờ.", Map.of()));
                return future;
            }
            Outgoing item = new Outgoing(body, future);
            pending.put(requestId, new Pending(future, epoch));
            full = !outbox.offer(item); // writer ket qua writeQueue frame: server khong doc
        }
        if (full) {
            // Chay nen: dong SSLSocket co the phai cho luong ghi dang ket, khong duoc chan luong goi (UI).
            Thread.ofVirtual().start(() -> disconnect(new IOException("Hàng đợi gửi đầy, máy chủ không nhận dữ liệu.")));
            return future; // that bai ConnectionLostException khi disconnect chay
        }
        future.orTimeout(timeoutMillis, TimeUnit.MILLISECONDS).whenComplete((r, e) -> pending.remove(requestId));
        return future;
    }

    /** Nghe event cho phien hien tai. Dong AutoCloseable khi roi man hinh. */
    public AutoCloseable subscribe(String event, Consumer<JsonObject> listener) {
        Subscription subscription = new Subscription(event, listener, epoch);
        subscriptions.add(subscription);
        return subscription;
    }

    /** Thong bao mat ket noi (khong goi khi chinh client close()). Chay tren callbackExecutor. */
    public void onDisconnect(Consumer<Throwable> listener) {
        disconnectListeners.add(listener);
    }

    /**
     * Ket thuc phien hien tai (logout, dang nhap tai khoan khac, SESSION.REVOKED): request dang cho
     * that bai voi StaleSessionException, frame chua gui bi bo, phan hoi tre bi bo, listener cu khong
     * nhan event moi.
     */
    public synchronized void newSession() {
        long current = ++epoch;
        subscriptions.removeIf(s -> s.epoch != current);
        pending.values().removeIf(p -> {
            if (p.epoch() == current) {
                return false;
            }
            p.future().completeExceptionally(new StaleSessionException());
            return true;
        });
    }

    public boolean isConnected() {
        return !closed.get();
    }

    private void writeLoop() {
        try {
            while (true) {
                Outgoing item = outbox.take();
                // newSession/timeout/close hoan tat future: hoac future da xong luc kiem (bo frame),
                // hoac frame bat dau gui truoc do va thuoc phien cu (phan hoi bi bo qua).
                if (item.future().isDone()) {
                    continue;
                }
                Frames.write(out, item.body());
                lastWriteNanos = System.nanoTime();
            }
        } catch (InterruptedException e) {
            // Dang dong.
        } catch (IOException e) {
            disconnect(e);
        }
    }

    private void readLoop(DataInputStream in) {
        Throwable cause = null;
        try {
            String frame;
            while ((frame = Frames.read(in)) != null) {
                handle(JsonParser.parseString(frame).getAsJsonObject());
            }
        } catch (IOException | RuntimeException e) {
            cause = e;
        }
        disconnect(cause == null ? new IOException("Máy chủ đã đóng kết nối.") : cause);
    }

    private void handle(JsonObject message) {
        String type = message.has("type") ? message.get("type").getAsString() : "";
        if ("RESPONSE".equals(type)) {
            Pending p = pending.remove(message.get("requestId").getAsString());
            if (p == null || p.epoch() != epoch) {
                return; // Het han, da huy hoac thuoc phien cu.
            }
            if (message.get("success").getAsBoolean()) {
                p.future().complete(message.has("payload") ? message.getAsJsonObject("payload") : new JsonObject());
            } else {
                JsonObject error = message.getAsJsonObject("error");
                p.future().completeExceptionally(new RemoteError(error.get("code").getAsString(),
                        error.get("message").getAsString(), fieldErrors(error)));
            }
        } else if ("EVENT".equals(type)) {
            String action = message.get("action").getAsString();
            JsonObject payload = message.has("payload") ? message.getAsJsonObject("payload") : new JsonObject();
            for (Subscription s : subscriptions) {
                if (s.event.equals(action)) {
                    // Kiem lai luc chay: callbackExecutor co the chay sau khi man hinh da dong hoac doi phien.
                    callbackExecutor.execute(() -> {
                        if (s.active && s.epoch == epoch) {
                            s.listener.accept(payload);
                        }
                    });
                }
            }
        }
    }

    private void disconnect(Throwable cause) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        ConnectionLostException lost = new ConnectionLostException("Mất kết nối tới máy chủ.", cause);
        failPending(lost);
        for (Consumer<Throwable> listener : disconnectListeners) {
            callbackExecutor.execute(() -> listener.accept(lost));
        }
        shutdown();
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        failPending(new ConnectionLostException("Đã đóng kết nối.", null));
        shutdown();
    }

    /** Hoan tat future truoc khi dong socket: dong SSLSocket co the cho luong ghi dang ket. */
    private void failPending(ConnectionLostException cause) {
        synchronized (this) { // request() kiem closed duoi khoa nay: khong con request moi lot vao sau
            pending.values().forEach(p -> p.future().completeExceptionally(cause));
            pending.clear();
            outbox.clear();
        }
    }

    private void shutdown() {
        pinger.shutdownNow();
        writer.interrupt();
        subscriptions.clear();
        try {
            socket.close();
        } catch (IOException ignored) {
            // Dang dong.
        }
    }

    private static Map<String, String> fieldErrors(JsonObject error) {
        Map<String, String> result = new LinkedHashMap<>();
        JsonElement fields = error.get("fieldErrors");
        if (fields != null && fields.isJsonObject()) {
            fields.getAsJsonObject().entrySet().forEach(e -> result.put(e.getKey(), e.getValue().getAsString()));
        }
        return result;
    }
}
