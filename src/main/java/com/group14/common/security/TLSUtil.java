package com.group14.common.security;

import com.group14.common.config.AppConfig;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;

/**
 * TLS cho socket chat. Server dung keystore chua khoa rieng, client chi dung truststore
 * chua chung chi cong khai va xac minh ten may chu (hostname/IP trong SAN).
 */
public final class TLSUtil {
    private static final String[] PROTOCOLS = {"TLSv1.3", "TLSv1.2"};
    private static SSLContext serverContext;
    private static SSLContext clientContext;

    private TLSUtil() {
    }

    public static SSLServerSocket createSSLServerSocket(int port) throws IOException {
        synchronized (TLSUtil.class) {
            if (serverContext == null) {
                serverContext = serverContext(AppConfig.getTlsKeystorePath(), AppConfig.getTlsKeystorePassword());
            }
        }
        return createSSLServerSocket(serverContext, port);
    }

    public static SSLSocket createSSLSocket(String host, int port) throws IOException {
        synchronized (TLSUtil.class) {
            if (clientContext == null) {
                clientContext = clientContext(AppConfig.getTlsTruststorePath(), AppConfig.getTlsTruststorePassword());
            }
        }
        return connect(clientContext, host, port, AppConfig.getInt("client.tls.connect.timeout.ms", 5000));
    }

    public static SSLContext serverContext(String keystorePath, String password) throws IOException {
        try {
            KeyStore keyStore = load(keystorePath, password, "keystore server");
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(keyStore, password.toCharArray());
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(kmf.getKeyManagers(), null, null);
            return context;
        } catch (GeneralSecurityException e) {
            throw new IOException("Keystore server khong dung duoc: " + keystorePath + " (" + e.getMessage() + ")", e);
        }
    }

    public static SSLContext clientContext(String truststorePath, String password) throws IOException {
        try {
            KeyStore trustStore = load(truststorePath, password, "truststore client");
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(trustStore);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, tmf.getTrustManagers(), null);
            return context;
        } catch (GeneralSecurityException e) {
            throw new IOException("Truststore client khong dung duoc: " + truststorePath + " (" + e.getMessage() + ")", e);
        }
    }

    public static SSLServerSocket createSSLServerSocket(SSLContext context, int port) throws IOException {
        SSLServerSocket serverSocket = (SSLServerSocket) context.getServerSocketFactory().createServerSocket(port);
        serverSocket.setEnabledProtocols(PROTOCOLS);
        return serverSocket;
    }

    /** Ket noi va bat tay ngay, de loi chung chi/hostname hien ra luc ket noi thay vi luc gui tin dau tien. */
    public static SSLSocket connect(SSLContext context, String host, int port, int timeoutMillis) throws IOException {
        SSLSocket socket = (SSLSocket) context.getSocketFactory().createSocket();
        try {
            socket.setEnabledProtocols(PROTOCOLS);
            SSLParameters parameters = socket.getSSLParameters();
            parameters.setEndpointIdentificationAlgorithm("HTTPS");
            socket.setSSLParameters(parameters);
            socket.connect(new InetSocketAddress(host, port), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            socket.startHandshake();
            socket.setSoTimeout(0);
            return socket;
        } catch (SSLHandshakeException e) {
            socket.close();
            SSLHandshakeException clear = new SSLHandshakeException("Khong xac minh duoc may chu " + host + ":" + port
                    + ". Chung chi khong nam trong truststore hoac khong khop ten may chu.");
            clear.initCause(e);
            throw clear;
        } catch (java.net.SocketTimeoutException e) {
            socket.close();
            throw new java.net.SocketTimeoutException("May chu " + host + ":" + port
                    + " khong phan hoi ket noi/bat tay TLS sau " + timeoutMillis + " ms.");
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    // Tim file theo thu muc chay truoc, sau do moi tim trong classpath.
    private static KeyStore load(String path, String password, String label)
            throws IOException, GeneralSecurityException {
        if (path == null || path.isBlank()) {
            throw new IOException("Chua cau hinh duong dan " + label + ".");
        }
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = open(path)) {
            if (in == null) {
                throw new IOException("Khong tim thay " + label + " tai: " + Path.of(path).toAbsolutePath());
            }
            store.load(in, password == null ? null : password.toCharArray());
        } catch (IOException e) {
            if (e.getCause() instanceof java.security.UnrecoverableKeyException) {
                throw new IOException("Sai mat khau " + label + ": " + path, e);
            }
            throw e;
        }
        return store;
    }

    private static InputStream open(String path) throws IOException {
        Path file = Path.of(path);
        if (Files.isRegularFile(file)) {
            return new FileInputStream(file.toFile());
        }
        return TLSUtil.class.getClassLoader().getResourceAsStream(path);
    }
}
