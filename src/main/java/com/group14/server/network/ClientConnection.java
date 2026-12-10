package com.group14.server.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.group14.common.protocol.Frames;
import com.group14.common.protocol.Protocol;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import javax.net.ssl.SSLSocket;

/**
 * Mot ket noi client (ClientHandler): mot luong doc frame, mot luong ghi qua hang doi co gioi han.
 * Request chay tren executor chung cua server; moi ket noi gioi han so request dang xu ly.
 */
public final class ClientConnection {
    private final Socket socket;
    private final ChatServer server;
    private final String sessionId = UUID.randomUUID().toString();
    private final BlockingQueue<JsonObject> outbox;
    private final Semaphore inFlight;
    private final AtomicBoolean closed = new AtomicBoolean();
    // Doc: request thuong (kiem phien + handler). Ghi: AUTH.* doi actor. Fair de AUTH khong bi bo doi.
    private final ReentrantReadWriteLock sessionLock = new ReentrantReadWriteLock(true);
    private volatile Thread writer;
    private Integer userId;
    private String role;

    private final java.time.OffsetDateTime acceptedAt=java.time.OffsetDateTime.now();
    public java.time.OffsetDateTime acceptedAt(){return acceptedAt;}

    ClientConnection(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
        this.outbox = new ArrayBlockingQueue<>(server.settings().writeQueue());
        this.inFlight = new Semaphore(server.settings().maxInFlight());
    }

    void run() {
        try {
            socket.setSoTimeout(server.settings().handshakeTimeoutMs());
            if (socket instanceof SSLSocket ssl) {
                ssl.startHandshake();
            }
            socket.setSoTimeout(server.settings().idleTimeoutMs());
            var in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            var out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            writer = Thread.ofVirtual().name("writer-" + sessionId).start(() -> writeLoop(out));
            String frame;
            while (!closed.get() && (frame = Frames.read(in)) != null) {
                handleFrame(frame);
            }
        } catch (Frames.MalformedFrameException e) {
            log("dong ket noi, framing hong: " + e.getMessage());
        } catch (SocketTimeoutException e) {
            log("dong ket noi, qua thoi gian khong nhan du lieu/bat tay");
        } catch (IOException e) {
            if (!closed.get()) {
                log("ket noi loi: " + e.getMessage());
            }
        } finally {
            close();
        }
    }

    private void handleFrame(String text) throws Frames.MalformedFrameException {
        JsonObject envelope;
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) {
                throw new Frames.MalformedFrameException("frame khong phai JSON object");
            }
            envelope = parsed.getAsJsonObject();
        } catch (JsonParseException e) {
            throw new Frames.MalformedFrameException("JSON khong hop le");
        }
        String requestId = string(envelope, "requestId");
        if (requestId == null || !isUuid(requestId)) {
            // Khong co requestId thi khong ghep duoc phan hoi: coi nhu giao thuc hong.
            throw new Frames.MalformedFrameException("thieu requestId UUID");
        }
        String action = string(envelope, "action");
        JsonElement version = envelope.get("version");
        if (version == null || !version.isJsonPrimitive() || !version.getAsJsonPrimitive().isNumber()
                || version.getAsDouble() != Protocol.VERSION) {
            send(Protocol.error(requestId, action, "UNSUPPORTED_VERSION", "Phiên bản giao thức không được hỗ trợ."));
            return;
        }
        if (!"REQUEST".equals(string(envelope, "type")) || action == null || action.isBlank()) {
            send(Protocol.error(requestId, action, "VALIDATION_ERROR", "Yêu cầu thiếu type REQUEST hoặc action."));
            return;
        }
        JsonElement payload = envelope.get("payload");
        if (payload != null && !payload.isJsonNull() && !payload.isJsonObject()) {
            send(Protocol.error(requestId, action, "VALIDATION_ERROR", "payload phải là object."));
            return;
        }
        JsonObject body = payload == null || payload.isJsonNull() ? new JsonObject() : payload.getAsJsonObject();
        if (!inFlight.tryAcquire()) {
            send(Protocol.error(requestId, action, "RATE_LIMITED", "Quá nhiều yêu cầu đang xử lý, hãy thử lại."));
            return;
        }
        try {
            server.executor().execute(() -> {
                JsonObject response;
                try {
                    response = server.dispatcher().dispatch(this, requestId, action, body);
                } finally {
                    // Nha truoc khi gui: client nhan phan hoi roi gui tiep ngay khong bi RATE_LIMITED gia.
                    inFlight.release();
                }
                send(response);
            });
        } catch (RejectedExecutionException e) {
            inFlight.release();
            send(Protocol.error(requestId, action, "RATE_LIMITED", "Máy chủ đang bận, hãy thử lại."));
        }
    }

    /** Dua thong diep vao hang doi ghi. Hang doi day = client doc qua cham: dong ket noi. */
    public boolean send(JsonObject message) {
        if (closed.get()) {
            return false;
        }
        if (!outbox.offer(message)) {
            log("dong ket noi, hang doi ghi day (" + outbox.size() + ")");
            close();
            return false;
        }
        return true;
    }

    private void writeLoop(DataOutputStream out) {
        try {
            while (!closed.get()) {
                Frames.write(out, Protocol.GSON.toJson(outbox.take()));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            if (!closed.get()) {
                log("ghi that bai: " + e.getMessage());
            }
        } finally {
            close();
        }
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        server.dispatcher().registry().unbind(this);
        try {
            socket.close();
        } catch (IOException ignored) {
            // Dang dong; khong con gi de giai phong them.
        }
        Thread w = writer;
        if (w != null) {
            w.interrupt();
        }
        outbox.clear();
        server.removed(this);
    }

    /** Gan actor; false neu ket noi da dang nhap hoac da dong. Chi SessionRegistry goi. */
    public synchronized boolean attach(int userId, String role) {
        return attach(userId, role, 0);
    }

    private long authVersion;

    public synchronized boolean attach(int userId, String role, long authVersion) {
        if (this.userId != null || closed.get()) {
            return false;
        }
        this.userId = userId;
        this.role = role;
        this.authVersion = authVersion;
        return true;
    }

    /** Go actor, tra userId cu (null neu chua dang nhap). Chi SessionRegistry goi. */
    public synchronized Integer detach() {
        Integer previous = userId;
        userId = null;
        role = null;
        authVersion = 0;
        return previous;
    }

    public synchronized Integer userId() {
        return userId;
    }

    public synchronized String role() {
        return role;
    }

    public synchronized long authVersion() { return authVersion; }
    public record SessionProof(int userId,long authVersion) {}
    /** One immutable snapshot: disconnect may detach while a handler is starting. */
    public synchronized SessionProof requireSession() throws ProtocolException {
        if(userId==null)throw new ProtocolException("UNAUTHENTICATED","Vui lòng đăng nhập lại.");
        return new SessionProof(userId,authVersion);
    }

    public String sessionId() {
        return sessionId;
    }

    public boolean isClosed() {
        return closed.get();
    }

    public Socket socket() {
        return socket;
    }

    /** Khoa ghi cho AUTH.* (doi actor), khoa doc cho request thuong. */
    Lock dispatchLock(boolean auth) {
        return auth ? sessionLock.writeLock() : sessionLock.readLock();
    }

    private void log(String message) {
        System.out.println("[CONN " + socket.getRemoteSocketAddress() + "] " + message);
    }

    private static String string(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
    }

    private static boolean isUuid(String value) {
        try {
            return UUID.fromString(value).toString().equalsIgnoreCase(value);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
