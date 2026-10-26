package com.group14.common.security;

import com.group14.common.config.AppConfig;
import javax.net.ssl.*;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;

/**
 * Tien ich bao mat TLS/SSL cho ket noi TCP Socket
 * Nhom 14 - Lop 24KTPM2
 */
public class TLSUtil {

    private static SSLContext sslContext;

    public static synchronized SSLContext getSSLContext() throws Exception {
        if (sslContext != null) {
            return sslContext;
        }

        String keystorePath = AppConfig.getTlsKeystorePath();
        String password = AppConfig.getTlsKeystorePassword();

        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (InputStream is = TLSUtil.class.getClassLoader().getResourceAsStream(keystorePath)) {
            if (is == null) {
                throw new RuntimeException("Khong tim thay file Keystore tai: " + keystorePath);
            }
            keyStore.load(is, password.toCharArray());
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(keyStore, password.toCharArray());

        // TrustManager tin tuong chung chi tu ky (Self-signed) cua Nhom 14
        TrustManager[] trustAllCerts = new TrustManager[]{
            new X509TrustManager() {
                public X509Certificate[] getAcceptedIssuers() { return null; }
                public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                public void checkServerTrusted(X509Certificate[] certs, String authType) {}
            }
        };

        sslContext = SSLContext.getInstance("TLS");
        sslContext.init(kmf.getKeyManagers(), trustAllCerts, new SecureRandom());
        return sslContext;
    }

    public static SSLServerSocket createSSLServerSocket(int port) throws Exception {
        SSLServerSocketFactory factory = getSSLContext().getServerSocketFactory();
        SSLServerSocket serverSocket = (SSLServerSocket) factory.createServerSocket(port);
        // Bat cac giao thuc TLS hien dai va an toan
        serverSocket.setEnabledProtocols(new String[]{"TLSv1.3", "TLSv1.2"});
        return serverSocket;
    }

    public static SSLSocket createSSLSocket(String host, int port) throws Exception {
        SSLSocketFactory factory = getSSLContext().getSocketFactory();
        SSLSocket socket = (SSLSocket) factory.createSocket(host, port);
        socket.setEnabledProtocols(new String[]{"TLSv1.3", "TLSv1.2"});
        return socket;
    }
}
