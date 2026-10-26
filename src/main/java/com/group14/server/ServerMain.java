package com.group14.server;

import com.group14.common.config.AppConfig;
import com.group14.common.security.TLSUtil;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Khoi dong Socket Server ho tro ca che do TLS ma hoa va Plain TCP
 * Nhom 14 - Lop 24KTPM2
 */
public class ServerMain {
    private static final int PORT = AppConfig.getServerPort();
    private static final boolean TLS_ENABLED = AppConfig.isTlsEnabled();
    private static final ExecutorService threadPool = Executors.newCachedThreadPool();

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("   HE THONG CHAT SERVER - NHOM 14 (PORT " + PORT + ")");
        System.out.println("   BAO MAT DUONG TRUYEN TLS: " + (TLS_ENABLED ? "DANG BAT [ENCRYPTED]" : "TAT [PLAIN]"));
        System.out.println("   CO SO DU LIEU: POSTGRESQL 16");
        System.out.println("==================================================");

        try {
            ServerSocket serverSocket;
            if (TLS_ENABLED) {
                serverSocket = TLSUtil.createSSLServerSocket(PORT);
                System.out.println("[TLS] Da khoi tao SSLServerSocket voi chung chi PKCS12 thanh cong.");
            } else {
                serverSocket = new ServerSocket(PORT);
                System.out.println("[TCP] Khoi dong ServerSocket TCP thuan thanh cong.");
            }

            System.out.println("[INFO] Server dang lang nghe ket noi tai cong " + PORT + "...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[CONNECT] Client moi ket noi tu: " + clientSocket.getRemoteSocketAddress());
                // Ném client vao ThreadPool de xu ly doc lap
                // threadPool.execute(new ClientHandler(clientSocket));
            }
        } catch (Exception e) {
            System.err.println("[ERROR] Loi Server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
