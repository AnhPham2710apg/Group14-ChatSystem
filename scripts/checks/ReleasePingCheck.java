import com.group14.user.transport.ClientTransport;
import java.util.concurrent.TimeUnit;

/**
 * R01 (#132): client trong ChatUser.jar ket noi TLS toi ChatServer.jar theo config.properties cua thu muc hien tai.
 * Chay tu release/: java -cp "ChatUser.jar;lib/*" ../scripts/checks/ReleasePingCheck.java
 */
public final class ReleasePingCheck {
    public static void main(String[] args) throws Exception {
        try (var t = ClientTransport.connect(Runnable::run)) {
            var r = t.request("SYSTEM.PING", new com.google.gson.JsonObject()).get(10, TimeUnit.SECONDS);
            if (!r.has("serverTime")) throw new AssertionError("SYSTEM.PING sai: " + r);
            System.out.println("PASS ReleasePingCheck serverTime=" + r.get("serverTime").getAsString());
        }
    }
}
