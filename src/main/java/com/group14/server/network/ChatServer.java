package com.group14.server.network;

import com.group14.common.config.AppConfig;
import java.io.Closeable;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Vong accept + executor co gioi han cho request. Dong server dong moi ket noi va worker. */
public final class ChatServer implements Closeable {
    public record Settings(int workers, int requestQueue, int maxInFlight, int writeQueue,
                           int idleTimeoutMs, int handshakeTimeoutMs) {
        public static Settings fromConfig() {
            return new Settings(
                    AppConfig.getInt("server.workers", 16),
                    AppConfig.getInt("server.request.queue", 256),
                    AppConfig.getInt("server.connection.max.inflight", 8),
                    AppConfig.getInt("server.connection.write.queue", 256),
                    AppConfig.getInt("server.idle.timeout.ms", 90_000),
                    AppConfig.getInt("server.handshake.timeout.ms", 10_000));
        }
    }

    private final ServerSocket listener;
    private final Dispatcher dispatcher;
    private final Settings settings;
    private final ExecutorService executor;
    private final Set<ClientConnection> connections = ConcurrentHashMap.newKeySet();
    private volatile boolean closing;
    private Thread acceptor;

    public ChatServer(ServerSocket listener, Dispatcher dispatcher, Settings settings) {
        this.listener = listener;
        this.dispatcher = dispatcher;
        this.settings = settings;
        AtomicInteger index = new AtomicInteger();
        this.executor = new ThreadPoolExecutor(settings.workers(), settings.workers(), 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(settings.requestQueue()),
                task -> new Thread(task, "request-worker-" + index.incrementAndGet()));
    }

    public synchronized void start() {
        acceptor = new Thread(this::acceptLoop, "accept-" + listener.getLocalPort());
        acceptor.start();
    }

    private void acceptLoop() {
        while (!closing) {
            Socket socket;
            try {
                socket = listener.accept();
            } catch (IOException e) {
                if (closing || listener.isClosed()) {
                    break;
                }
                System.err.println("[ERROR] accept: " + e.getMessage());
                continue;
            }
            ClientConnection connection = new ClientConnection(socket, this);
            connections.add(connection);
            if (closing) {
                connection.close();
                break;
            }
            Thread.ofVirtual().name("reader-" + socket.getRemoteSocketAddress()).start(connection::run);
        }
    }

    @Override
    public void close() {
        closing = true;
        try {
            listener.close();
        } catch (IOException ignored) {
            // Dang tat server.
        }
        connections.forEach(ClientConnection::close);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
            Thread a = acceptor;
            if (a != null) {
                a.join(5000);
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public int connectionCount() {
        return connections.size();
    }

    public boolean isTerminated() {
        return executor.isTerminated() && listener.isClosed();
    }

    public int port() {
        return listener.getLocalPort();
    }

    void removed(ClientConnection connection) {
        connections.remove(connection);
    }

    Settings settings() {
        return settings;
    }

    Dispatcher dispatcher() {
        return dispatcher;
    }

    ExecutorService executor() {
        return executor;
    }
}
