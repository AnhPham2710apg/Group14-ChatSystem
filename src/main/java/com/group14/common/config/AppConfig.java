package com.group14.common.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Doc cau hinh tu config.properties (PostgreSQL, Port 8814, TLS, Mail, LLM)
 * Nhom 14 - Lop 24KTPM2
 */
public class AppConfig {
    private static final Properties properties = new Properties();

    static {
        try (InputStream is = new FileInputStream("config.properties")) {
            properties.load(is);
        } catch (IOException e) {
            try (InputStream is = AppConfig.class.getClassLoader().getResourceAsStream("config.properties")) {
                if (is != null) {
                    properties.load(is);
                } else {
                    // JAR phat hanh khong nhung config: chay tu thu muc release (run-*.bat) de doc file canh JAR.
                    System.err.println("[WARN] Khong thay config.properties trong " + System.getProperty("user.dir")
                            + ", dung gia tri mac dinh.");
                }
            } catch (IOException ex) {
                System.err.println("[WARN] Khong the doc config.properties: " + ex.getMessage());
            }
        }
    }

    public static String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public static int getInt(String key, int defaultValue) {
        String val = properties.getProperty(key);
        if (val == null) return defaultValue;
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String val = properties.getProperty(key);
        if (val == null) return defaultValue;
        return Boolean.parseBoolean(val.trim());
    }

    public static String getServerHost() { return get("server.host", "127.0.0.1"); }
    public static int getServerPort() { return getInt("server.port", 8814); }

    public static boolean isTlsEnabled() { return getBoolean("server.tls.enabled", true); }
    public static String getTlsKeystorePath() { return get("server.tls.keystore.file", "certs/server-keystore.p12"); }
    public static String getTlsKeystorePassword() { return get("server.tls.keystore.password", "group14secret"); }
    public static String getTlsTruststorePath() { return get("client.tls.truststore.file", "certs/client-truststore.p12"); }
    public static String getTlsTruststorePassword() { return get("client.tls.truststore.password", "group14trust"); }

    public static String getDbUrl() {
        return get("db.url", "jdbc:postgresql://localhost:5432/chat_system_group14?characterEncoding=UTF-8");
    }
    public static String getDbUser() { return get("db.user", "postgres"); }
    public static String getDbPassword() { return get("db.password", "postgres"); }
}
