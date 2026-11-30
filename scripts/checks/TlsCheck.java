import com.group14.common.security.TLSUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;

/**
 * F03 (#89): client tin dung chung chi thi ket noi duoc, chung chi la / sai ten may chu bi tu choi.
 * Chay tu goc repo sau khi bien dich: java -cp bin scripts/checks/TlsCheck.java
 */
public class TlsCheck {
    private static int checks;

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        SSLContext server = TLSUtil.serverContext("certs/server-keystore.p12", "group14secret");
        SSLContext trusted = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        SSLContext stranger = TLSUtil.clientContext(strangerTruststore().toString(), "otherpass");

        try (SSLServerSocket listener = TLSUtil.createSSLServerSocket(server, 0)) {
            check(List.of(listener.getEnabledProtocols()).equals(List.of("TLSv1.3", "TLSv1.2")),
                    "server bat giao thuc ngoai TLSv1.2/1.3: " + Arrays.toString(listener.getEnabledProtocols()));
            Thread acceptor = new Thread(() -> serve(listener), "tls-check-acceptor");
            acceptor.setDaemon(true);
            acceptor.start();
            int port = listener.getLocalPort();

            for (String host : List.of("localhost", "127.0.0.1")) {
                try (SSLSocket socket = TLSUtil.connect(trusted, host, port, 3000)) {
                    socket.getOutputStream().write(42);
                    socket.getOutputStream().flush();
                    check(socket.getInputStream().read() == 42, "khong doc duoc byte echo qua TLS tu " + host);
                    String protocol = socket.getSession().getProtocol();
                    check(protocol.equals("TLSv1.3") || protocol.equals("TLSv1.2"), "giao thuc la: " + protocol);
                }
            }
            expectHandshakeFailure(stranger, "localhost", port, "chung chi la van duoc chap nhan");
            expectHandshakeFailure(trusted, "127.0.0.2", port, "ten may chu khong co trong SAN van duoc chap nhan");
        }

        expectConfigError(() -> TLSUtil.clientContext("certs/khong-ton-tai.p12", "x"), "Khong tim thay");
        expectConfigError(() -> TLSUtil.clientContext("certs/client-truststore.p12", "sai"), "Sai mat khau");
        expectConfigError(() -> TLSUtil.serverContext("certs/server-keystore.p12", "sai"), "Sai mat khau");
        expectConfigError(() -> TLSUtil.clientContext(" ", "x"), "Chua cau hinh");

        System.out.println("PASS TlsCheck: " + checks + " checks");
    }

    private static void serve(SSLServerSocket listener) {
        while (!listener.isClosed()) {
            try (SSLSocket socket = (SSLSocket) listener.accept()) {
                int value = socket.getInputStream().read();
                if (value >= 0) {
                    socket.getOutputStream().write(value);
                    socket.getOutputStream().flush();
                }
            } catch (IOException expectedForRejectedClients) {
                // Client bi tu choi lam handshake phia server that bai; tiep tuc nhan ket noi sau.
            }
        }
    }

    private static void expectHandshakeFailure(SSLContext context, String host, int port, String message) {
        try (SSLSocket ignored = TLSUtil.connect(context, host, port, 3000)) {
            check(false, message);
        } catch (SSLHandshakeException e) {
            check(e.getMessage().startsWith("Khong xac minh duoc may chu " + host), "thong bao loi khong ro: " + e.getMessage());
        } catch (IOException e) {
            check(false, message + " (loi khac: " + e + ")");
        }
    }

    private interface Action {
        void run() throws IOException;
    }

    private static void expectConfigError(Action action, String expected) {
        try {
            action.run();
            check(false, "cau hinh sai khong bao loi, mong doi: " + expected);
        } catch (IOException e) {
            check(e.getMessage().contains(expected), "thong bao '" + e.getMessage() + "' khong chua '" + expected + "'");
        }
    }

    /** Truststore chua mot chung chi tu ky khac, tao bang keytool trong thu muc tam. */
    private static Path strangerTruststore() throws Exception {
        Path dir = Files.createTempDirectory("tls-check");
        Path keystore = dir.resolve("stranger.p12");
        Path cer = dir.resolve("stranger.cer");
        Path truststore = dir.resolve("stranger-trust.p12");
        run("keytool", "-genkeypair", "-alias", "x", "-keyalg", "RSA", "-keysize", "2048", "-validity", "2",
                "-dname", "CN=localhost", "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-storetype", "PKCS12",
                "-keystore", keystore.toString(), "-storepass", "otherpass");
        run("keytool", "-exportcert", "-alias", "x", "-keystore", keystore.toString(), "-storepass", "otherpass",
                "-file", cer.toString());
        run("keytool", "-importcert", "-noprompt", "-alias", "x", "-file", cer.toString(), "-storetype", "PKCS12",
                "-keystore", truststore.toString(), "-storepass", "otherpass");
        return truststore;
    }

    private static void run(String... command) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        if (process.waitFor() != 0) throw new IllegalStateException(String.join(" ", command) + "\n" + output);
    }
}
