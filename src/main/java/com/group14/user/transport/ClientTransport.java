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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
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
 */
public final class ClientTransport implements AutoCloseable {
    /** Server tra success=false. */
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
    private final Map<String, Pending> pending = new ConcurrentHashMap<>();
    private final List<Subscription> subscriptions = new CopyOnWriteArrayList<>();
    private final List<Consumer<Throwable>> disconnectListeners = new CopyOnWriteArrayList<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(Thread.ofVirtual().name("client-writer").factory());
    private final ScheduledExecutorService pinger = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("client-ping").factory());
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile long epoch;
    private volatile long lastWriteNanos = System.nanoTime();

    public ClientTransport(Socket socket, Executor callbackExecutor, long timeoutMillis, long pingIntervalMillis)
            throws IOException {
        this.socket = socket;
        this.callbackExecutor = callbackExecutor;
        this.timeoutMillis = timeoutMillis;
        this.out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        Thread.ofVirtual().name("client-reader").start(() -> readLoop(in));
        // Giu ket noi song qua idle timeout cua server; chi ping khi khong gui gi trong mot chu ky.
        pinger.scheduleAtFixedRate(() -> {
            if (System.nanoTime() - lastWriteNanos >= TimeUnit.MILLISECONDS.toNanos(pingIntervalMillis)) {
                request("SYSTEM.PING", null);
            }
        }, pingIntervalMillis, pingIntervalMillis, TimeUnit.MILLISECONDS);
    }

    /** Ket noi TLS theo config.properties (server.host/port, truststore, timeout, ping). */
    public static ClientTransport connect(Executor callbackExecutor) throws IOException {
        Socket socket = TLSUtil.createSSLSocket(AppConfig.getServerHost(), AppConfig.getServerPort());
        return new ClientTransport(socket, callbackExecutor,
                AppConfig.getInt("client.request.timeout.ms", 15_000),
                AppConfig.getInt("client.ping.interval.ms", 30_000));
    }

    /** Gui request, tra ngay. Future: payload khi thanh cong; RemoteError, TimeoutException,
     *  StaleSessionException hoac ConnectionLostException khi that bai. */
    public CompletableFuture<JsonObject> request(String action, JsonObject payload) {
        CompletableFuture<JsonObject> future = new CompletableFuture<>();
        if (closed.get()) {
            future.completeExceptionally(new ConnectionLostException("Mất kết nối tới máy chủ.", null));
            return future;
        }
        String requestId = UUID.randomUUID().toString();
        pending.put(requestId, new Pending(future, epoch));
        future.orTimeout(timeoutMillis, TimeUnit.MILLISECONDS).whenComplete((r, e) -> pending.remove(requestId));
        String json = Protocol.GSON.toJson(Protocol.request(requestId, action, payload));
        try {
            writer.execute(() -> {
                try {
                    Frames.write(out, json);
                    lastWriteNanos = System.nanoTime();
                } catch (IOException e) {
                    disconnect(e);
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            future.completeExceptionally(new ConnectionLostException("Mất kết nối tới máy chủ.", e));
        }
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
     * that bai voi StaleSessionException, phan hoi tre bi bo, listener cu khong nhan event moi.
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
        shutdown();
        ConnectionLostException lost = new ConnectionLostException("Mất kết nối tới máy chủ.", cause);
        pending.values().forEach(p -> p.future().completeExceptionally(lost));
        pending.clear();
        for (Consumer<Throwable> listener : disconnectListeners) {
            callbackExecutor.execute(() -> listener.accept(lost));
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        shutdown();
        ConnectionLostException closedByClient = new ConnectionLostException("Đã đóng kết nối.", null);
        pending.values().forEach(p -> p.future().completeExceptionally(closedByClient));
        pending.clear();
    }

    private void shutdown() {
        pinger.shutdownNow();
        writer.shutdownNow();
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
