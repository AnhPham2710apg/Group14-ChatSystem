package com.group14.server;

import com.google.gson.JsonObject;
import com.group14.common.config.AppConfig;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.AccountHandlers;
import com.group14.server.network.ActivitySpamHandlers;
import com.group14.server.network.AdminHandlers;
import com.group14.server.network.ConversationHandlers;
import com.group14.server.network.GroupHandlers;
import com.group14.server.network.MessageHandlers;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.network.Dispatcher;
import com.group14.server.network.ProtocolException;
import com.group14.server.session.SessionRegistry;
import java.net.ServerSocket;
import java.time.Instant;

/**
 * Khoi dong Socket Server ho tro ca che do TLS ma hoa va Plain TCP
 * Nhom 14 - Lop 24KTPM2
 */
public class ServerMain {
    public static void main(String[] args) throws Exception {
        int port = AppConfig.getServerPort();
        boolean tls = AppConfig.isTlsEnabled();
        System.out.println("==================================================");
        System.out.println("   HE THONG CHAT SERVER - NHOM 14 (PORT " + port + ")");
        System.out.println("   BAO MAT DUONG TRUYEN TLS: " + (tls ? "DANG BAT [ENCRYPTED]" : "TAT [PLAIN]"));
        System.out.println("==================================================");

        ServerSocket listener = tls ? TLSUtil.createSSLServerSocket(port) : new ServerSocket(port);
        SessionRegistry registry = new SessionRegistry();
        // AccountHandlers installs the authoritative DB/version guard for authenticated actions.
        Dispatcher dispatcher = new Dispatcher(registry, userId -> {
            throw new ProtocolException("DEPENDENCY_UNAVAILABLE", "Máy chủ chưa sẵn sàng kiểm tra tài khoản.");
        });
        var database = JdbcDatabase.fromConfig();
        AccountHandlers.install(dispatcher, database);
        installApplicationHandlers(dispatcher, database);
        dispatcher.on("SYSTEM.PING", (connection, payload) -> {
            JsonObject result = new JsonObject();
            result.addProperty("serverTime", Instant.now().toString());
            return result;
        });

        ChatServer server = new ChatServer(listener, dispatcher, ChatServer.Settings.fromConfig());
        Runtime.getRuntime().addShutdownHook(new Thread(server::close, "server-shutdown"));
        server.start();
        System.out.println("[INFO] Server dang lang nghe ket noi tai cong " + server.port() + "...");
    }

    public static void installApplicationHandlers(Dispatcher dispatcher, JdbcDatabase database) {
        AdminHandlers.install(dispatcher, database);
        ConversationHandlers.install(dispatcher, database);
        MessageHandlers.install(dispatcher, database);
        GroupHandlers.install(dispatcher, database);
        ActivitySpamHandlers.install(dispatcher, database);
    }
}
