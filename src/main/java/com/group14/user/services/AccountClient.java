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
        return requestAfter(action, payload, CompletableFuture.completedFuture(null));
    }

    /** Listener belongs to the connection generation captured now; never reconnect on subscription. */
    public AutoCloseable subscribe(String event, Consumer<JsonObject> listener) {
        ClientTransport current;
        long expected;
        synchronized (this) { current = transport; expected = generation; }
        if (current == null) return () -> {};
        return current.subscribe(event, payload -> {
            synchronized (this) { if (generation != expected || transport != current) return; }
            listener.accept(payload);
        });
    }

    /** Capture this session now, even when a profile operation must wait for an earlier save. */
    CompletableFuture<JsonObject> requestAfter(String action, JsonObject payload, CompletableFuture<?> before) {
        long expected;
        CompletableFuture<ClientTransport> selected;
        synchronized (this) { expected = generation; selected = connection(); }
        return selected.thenCompose(c -> before.handle((v, e) -> null).thenCompose(ignored -> {
            synchronized (this) {
                if (expected != generation) return CompletableFuture.failedFuture(new IOException("Phiên đã thay đổi."));
            }
            // Transport completes futures while holding its lifecycle lock on disconnect.
            // Never take that lock while holding the AccountClient monitor (inverse callback order).
            return c.request(action, payload);
        })).thenApply(response -> {
            synchronized (this) {
                if (expected != generation) throw new CompletionException(new IOException("Phiên đã thay đổi."));
            }
            return response;
        }).whenComplete((r, e) -> {
            Throwable cause = e;
            while (cause instanceof CompletionException && cause.getCause() != null) cause = cause.getCause();
            // LOGIN may have committed and bound a session after the client timed out. Retire only
            // this attempt's connection; a late callback must never reset a newer generation.
            if ("AUTH.LOGIN".equals(action) && cause != null && !(cause instanceof ClientTransport.RemoteError)) {
                resetIfCurrent(expected);
            }
            synchronized (this) {
                if (connecting != null && connecting.isCompletedExceptionally()) connecting = null;
            }
        });
    }

    private void invalidate(ClientTransport source, String reason) {
        long noticeGeneration;
        synchronized (this) {
            if (transport != source) return;
            generation++;
            noticeGeneration = generation;
            transport = null; connecting = null;
        }
        release(source);
        callbacks.execute(() -> {
            synchronized (this) { if (noticeGeneration != generation) return; }
            invalidated.accept(reason);
        });
    }

    /** Logout only the existing socket. Offline logout must not dial a new server connection. */
    public CompletableFuture<JsonObject> logout() {
        ClientTransport current;
        synchronized (this) { current = transport; }
        if (current == null || !current.isConnected()) {
            reset();
            JsonObject result = new JsonObject(); result.addProperty("loggedOut", true);
            return CompletableFuture.completedFuture(result);
        }
        return current.request("AUTH.LOGOUT", new JsonObject());
    }

    /** Use a new physical connection after logout. No queued write from the old actor is reused. */
    public void reset() {
        ClientTransport previous;
        synchronized (this) {
            generation++;
            previous = transport;
            transport = null; connecting = null;
        }
        release(previous);
    }

    private void resetIfCurrent(long expected) {
        ClientTransport previous;
        synchronized (this) {
            if (generation != expected) return;
            generation++;
            previous = transport;
            transport = null; connecting = null;
        }
        release(previous);
    }

    private static void release(ClientTransport previous) {
        if (previous == null) return;
        previous.newSession();
        // SSLSocket.close may wait for a blocked writer. Keep that wait off the UI thread.
        Thread.ofVirtual().name("account-dispose").start(previous::close);
    }

    @Override public void close() {
        synchronized (this) { closed = true; }
        reset(); io.shutdownNow();
    }
}
