package com.group14.server;

import com.google.gson.JsonObject;
import com.group14.common.config.AppConfig;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.ChatServer;
import com.group14.server.network.AccountHandlers;
import com.group14.server.network.ProfileHandlers;
import com.group14.server.network.PasswordHandlers;
import com.group14.server.network.SocialDirectoryHandlers;
import com.group14.server.network.FriendshipHandlers;
import com.group14.server.network.BlockHandlers;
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
    /** Shared production assembly; tests replace external dependencies, never authorization. */
    public static Dispatcher createDispatcher(JdbcDatabase database, SessionRegistry registry,
            com.group14.server.services.account.ResetMailer mailer,
            com.group14.server.services.llm.LlmProvider provider) {
        Dispatcher dispatcher = new Dispatcher(registry, userId -> {
            throw new ProtocolException("DEPENDENCY_UNAVAILABLE", "Máy chủ chưa sẵn sàng kiểm tra tài khoản.");
        });
        var resets = new com.group14.server.services.account.PasswordResetService(database,mailer);
        AccountHandlers.install(dispatcher, database, resets);
        ProfileHandlers.install(dispatcher,database);
        PasswordHandlers.install(dispatcher,database);
        com.group14.server.network.AdminHandlers.install(dispatcher,database,resets);
        SocialDirectoryHandlers.install(dispatcher,database);
        FriendshipHandlers.install(dispatcher,database);
        BlockHandlers.install(dispatcher,database);
        com.group14.server.network.GroupHandlers.install(dispatcher,database);
        com.group14.server.network.DeviceHandlers.install(dispatcher,database);
        com.group14.server.network.GroupKeyHandlers.install(dispatcher,database);
        com.group14.server.network.ActivitySpamHandlers.install(dispatcher,database);
        com.group14.server.network.ConversationHandlers.install(dispatcher,database);
        com.group14.server.network.MessageHandlers.install(dispatcher,database);
        com.group14.server.network.LlmHandlers.install(dispatcher,new com.group14.server.services.llm.LlmService(database,provider));
        dispatcher.on("SYSTEM.PING",(connection,payload)->{
            var result=new JsonObject();result.addProperty("serverTime",Instant.now().toString());return result;
        });
        return dispatcher;
    }
    public static void main(String[] args) throws Exception {
        int port = AppConfig.getServerPort();
        boolean tls = AppConfig.isTlsEnabled();
        System.out.println("==================================================");
        System.out.println("   HE THONG CHAT SERVER - NHOM 14 (PORT " + port + ")");
        System.out.println("   BAO MAT DUONG TRUYEN TLS: " + (tls ? "DANG BAT [ENCRYPTED]" : "TAT [PLAIN]"));
        System.out.println("==================================================");

        ServerSocket listener = tls ? TLSUtil.createSSLServerSocket(port) : new ServerSocket(port);
        SessionRegistry registry = new SessionRegistry();
        JdbcDatabase database=JdbcDatabase.fromConfig();
        Dispatcher dispatcher=createDispatcher(database,registry,new com.group14.server.services.account.SmtpResetMailer(),
            com.group14.server.services.llm.GeminiProvider.fromConfig());

        ChatServer server = new ChatServer(listener, dispatcher, ChatServer.Settings.fromConfig());
        var presence=new com.group14.server.network.PresencePublisher(dispatcher,database);
        Runtime.getRuntime().addShutdownHook(new Thread(()->{presence.close();server.close();}, "server-shutdown"));
        server.start();
        System.out.println("[INFO] Server dang lang nghe ket noi tai cong " + server.port() + "...");
    }
}
