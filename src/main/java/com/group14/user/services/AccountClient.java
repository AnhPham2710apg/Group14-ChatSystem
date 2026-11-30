package com.group14.user.services;

import com.google.gson.JsonObject;
import com.group14.user.transport.ClientTransport;
import java.io.IOException;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Client account adapter, owns the connection and never connects on the JavaFX thread. */
public final class AccountClient implements AutoCloseable {
    @FunctionalInterface public interface Connector { ClientTransport connect(Executor callbacks) throws IOException; }
    private final Executor callbacks;
    private final Consumer<String> invalidated;
    private final Connector connector;
    private final ExecutorService io = Executors.newVirtualThreadPerTaskExecutor();
    private CompletableFuture<ClientTransport> connecting;
    private ClientTransport transport;
    private long generation;
    private boolean closed;

    public AccountClient(Executor callbacks, Consumer<String> invalidated) {
        this(callbacks, invalidated, ClientTransport::connect);
    }

    public AccountClient(Executor callbacks, Consumer<String> invalidated, Connector connector) {
        this.callbacks = callbacks; this.invalidated = invalidated; this.connector = connector;
    }

    private synchronized CompletableFuture<ClientTransport> connection() {
        if (closed) return CompletableFuture.failedFuture(new IOException("Ứng dụng đã đóng."));
        if (transport != null && transport.isConnected()) return CompletableFuture.completedFuture(transport);
        if (connecting != null && !connecting.isDone()) return connecting;
        connecting = null;
        long expected = generation;
        connecting = CompletableFuture.supplyAsync(() -> {
            try {
                ClientTransport next = connector.connect(callbacks);
                synchronized (this) {
                    if (closed || expected != generation) { next.close(); throw new IOException("Phiên đã thay đổi."); }
                    transport = next;
                    next.onDisconnect(error -> invalidate(next, "Mất kết nối. Vui lòng đăng nhập lại."));
                    next.subscribe("SESSION.REVOKED", p -> invalidate(next, "Phiên đã kết thúc. Vui lòng đăng nhập lại."));
                    if (!next.isConnected()) {
                        transport = null;
                        next.close();
                        throw new IOException("Máy chủ đã đóng kết nối.");
                    }
                    return next;
                }
            } catch (IOException e) { throw new CompletionException(e); }
        }, io);
        return connecting;
    }

    public CompletableFuture<JsonObject> request(String action, JsonObject payload) {
        long expected;
        CompletableFuture<ClientTransport> selected;
        synchronized (this) { expected = generation; selected = connection(); }
        return selected.thenCompose(c -> {
            synchronized (this) {
                if (expected != generation) return CompletableFuture.failedFuture(new IOException("Phiên đã thay đổi."));
                return c.request(action, payload);
            }
        }).thenApply(response -> {
            synchronized (this) {
                if (expected != generation) throw new CompletionException(new IOException("Phiên đã thay đổi."));
            }
            return response;
        }).whenComplete((r, e) -> {
            synchronized (this) {
                if (connecting != null && connecting.isCompletedExceptionally()) connecting = null;
            }
        });
    }

    private void invalidate(ClientTransport source, String reason) {
        synchronized (this) {
            if (transport != source) return;
            reset();
        }
        callbacks.execute(() -> invalidated.accept(reason));
    }

    /** Use a new physical connection after logout. No queued write from the old actor is reused. */
    public synchronized void reset() {
        generation++;
        if (transport != null) { transport.newSession(); transport.close(); }
        transport = null; connecting = null;
    }

    @Override public synchronized void close() { closed = true; reset(); io.shutdownNow(); }
}
