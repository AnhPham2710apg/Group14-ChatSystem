package com.group14.server.network;

import com.group14.common.config.AppConfig;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Bounded per-IP admission before BCrypt/DB, shared across reconnects and sockets. */
final class AuthRateLimiter {
    private record Window(long start, int attempts) {}
    private final Map<InetAddress, Window> peers = new HashMap<>();
    private final int permits = Math.max(1, AppConfig.getInt("server.auth.attempts.per.window", 20));
    private final int seconds = Math.max(1, AppConfig.getInt("server.auth.window.seconds", 60));
    private final int capacity = Math.max(1, AppConfig.getInt("server.auth.max.tracked.peers", 4096));
    private final long window = TimeUnit.SECONDS.toNanos(seconds);

    synchronized void acquire(InetAddress address) throws ProtocolException {
        long now = System.nanoTime();
        Window current = peers.get(address);
        if (current == null || now-current.start() >= window) {
            if (current == null && peers.size() >= capacity) {
                peers.values().removeIf(value -> now-value.start() >= window);
                if (peers.size() >= capacity) throw limited();
            }
            peers.put(address, new Window(now, 1));
        } else {
            if (current.attempts() >= permits) throw limited();
            peers.put(address, new Window(current.start(), current.attempts()+1));
        }
    }
    private ProtocolException limited() {
        return new ProtocolException("RATE_LIMITED", "Quá nhiều yêu cầu xác thực. Vui lòng thử lại sau " + seconds + " giây.");
    }
}
