import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.dao.UserDao;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.net.InetAddress;
import java.util.concurrent.*;

/** Real TLS + PG16 integration, uses the same wiring as ServerMain. Disposable DB only. */
public final class AccountNetworkCheck {
    private static int checks;
    private static JdbcDatabase database;
    private static final String PASSWORD = "Integration!2026";
    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static JsonObject payload(String... pairs) {
        JsonObject p = new JsonObject();
        for (int i = 0; i < pairs.length; i += 2) p.addProperty(pairs[i], pairs[i + 1]);
        return p;
    }
    private static JsonObject call(ClientTransport client, String action, JsonObject p) throws Exception {
        return client.request(action, p).get(10, TimeUnit.SECONDS);
    }
    private static void error(ClientTransport client, String action, JsonObject p, String expected) throws Exception {
        try { call(client, action, p); throw new AssertionError("Expected " + expected); }
        catch (ExecutionException e) {
            check(e.getCause() instanceof ClientTransport.RemoteError, "Business error reaches client");
            check(expected.equals(((ClientTransport.RemoteError)e.getCause()).code()), "Error code " + expected);
        }
    }
    private static void update(int id, String assignment) throws Exception {
        database.inTransaction(c -> {
            try (var s = c.prepareStatement("UPDATE users SET " + assignment + " WHERE user_id=?")) {
                s.setInt(1, id);
                check(s.executeUpdate() == 1, "Update fixture");
            }
            return null;
        });
    }
    private static long version(int id) throws Exception {
        try (var c = database.openConnection()) {
            return new UserDao().findAccessState(c, id).orElseThrow().authVersion();
        }
    }
    public static void main(String[] args) throws Exception {
        try { run(); System.out.println("PASS AccountNetworkCheck: " + checks + " checks"); }
        catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }
    private static void run() throws Exception {
        database = new JdbcDatabase(System.getenv("JDBC_CHECK_URL"), System.getenv("JDBC_CHECK_USER"),
                System.getenv("JDBC_CHECK_PASSWORD"));
        verifyRejectedLoginProof();
        var registry = new SessionRegistry();
        var dispatcher = AccountHandlers.install(new Dispatcher(registry, id -> false), database);
        dispatcher.on("ACCOUNT.TEST", (c, p) -> payload("role", c.role(), "actor", String.valueOf(c.userId())));
        var listener = TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12", "group14secret"), 0);
        var trusted = TLSUtil.clientContext("certs/client-truststore.p12", "group14trust");
        try (var server = new ChatServer(listener, dispatcher, new ChatServer.Settings(4, 32, 8, 64, 90000, 5000))) {
            server.start();
            try (var a = new ClientTransport(TLSUtil.connect(trusted, "localhost", server.port(), 5000), Runnable::run, 8000, 30000, 64, 64);
                 var b = new ClientTransport(TLSUtil.connect(trusted, "localhost", server.port(), 5000), Runnable::run, 8000, 30000, 64, 64)) {
                error(a, "ACCOUNT.TEST", null, "UNAUTHENTICATED");
                error(a, "AUTH.REGISTER", payload("username", "bad", "role", "ADMIN"), "VALIDATION_ERROR");
                error(a, "AUTH.LOGIN", payload("username", "", "password", ""), "VALIDATION_ERROR");
                var register = payload("username", "network.account", "password", PASSWORD, "fullName", "Network Check",
                        "email", "network.account@example.test", "dob", "2005-06-15", "gender", "OTHER");
                int id = call(a, "AUTH.REGISTER", register).get("userId").getAsInt();
                check(id > 0 && version(id) == 1, "New account version 1");
                error(a, "AUTH.REGISTER", register, "CONFLICT");
                error(a, "AUTH.LOGIN", payload("username", "network.account", "password", "wrong"), "INVALID_CREDENTIALS");
                var login = payload("username", "network.account", "password", PASSWORD);
                var response = call(a, "AUTH.LOGIN", login);
                check(response.getAsJsonObject("user").get("dob").getAsString().equals("2005-06-15"), "Date adapter round trip");
                check(!response.toString().contains("password") && !response.toString().contains("authVersion"), "No credential metadata in profile");
                check(response.has("sessionId"), "Session diagnostic ID");
                error(a, "AUTH.LOGIN", login, "CONFLICT");
                call(b, "AUTH.LOGIN", login);
                check(registry.connectionsOf(id).size() == 2, "Two independent sessions");
                check(call(a, "AUTH.LOGOUT", null).get("loggedOut").getAsBoolean(), "Logout succeeds");
                error(a, "ACCOUNT.TEST", null, "UNAUTHENTICATED");
                check(call(b, "ACCOUNT.TEST", null).get("actor").getAsInt() == id, "Other session survives logout");
                update(id, "full_name='Changed profile'");
                check(version(id) == 1, "Profile edits retain auth version");
                update(id, "password_hash=password_hash, role=role, auth_version=999");
                check(version(id) == 1, "No-op cannot manually overwrite version");
                check(call(b, "ACCOUNT.TEST", null).has("actor"), "Profile edits retain session");
                var revoked = new CompletableFuture<JsonObject>();
                b.subscribe("SESSION.REVOKED", revoked::complete);
                update(id, "role='ADMIN'");
                check(version(id) == 2, "Role change increments version");
                error(b, "ACCOUNT.TEST", null, "SESSION_REVOKED");
                check(revoked.get(5, TimeUnit.SECONDS).has("reason"), "Revocation event delivered");
                check(!registry.isOnline(id), "Revoked session detached");
                call(a, "AUTH.LOGIN", login);
                check(call(a, "ACCOUNT.TEST", null).get("role").getAsString().equals("ADMIN"), "Fresh login reads current role");
                update(id, "password_hash='not-a-supported-hash'");
                error(a, "ACCOUNT.TEST", null, "SESSION_REVOKED");
                error(a, "AUTH.LOGIN", login, "INVALID_CREDENTIALS");
                // Deterministic commit-auth -> change password -> bind interleaving.
                update(id, "password_hash='" + org.mindrot.jbcrypt.BCrypt.hashpw(PASSWORD, org.mindrot.jbcrypt.BCrypt.gensalt(4)) + "'");
                var auth = new AuthenticationService(database);
                var proof = auth.authenticateVerified(new LoginRequest("network.account", PASSWORD), InetAddress.getLoopbackAddress());
                update(id, "password_hash='" + org.mindrot.jbcrypt.BCrypt.hashpw("new password", org.mindrot.jbcrypt.BCrypt.gensalt(4)) + "'");
                check(registry.revokeAll(id, "PASSWORD_CHANGED") == 0, "No bound sessions at change commit");
                // Capture an anonymous accepted connection through a harmless public test handler.
                var captured = new CompletableFuture<ClientConnection>();
                // Test-only public seam, never installed by ServerMain.
                dispatcher.on("AUTH.RESET_PASSWORD", (c, p) -> { captured.complete(c); return new JsonObject(); });
                call(a, "AUTH.RESET_PASSWORD", null);
                var connection = captured.get(5, TimeUnit.SECONDS);
                check(registry.bind(id, proof.identity().role(), proof.authVersion(), connection), "Late bind with old proof");
                check(!new AccountAccessService(database).isValid(connection.userId(), connection.role(), connection.authVersion()), "Old password proof fails immediately after bind");
                error(a, "ACCOUNT.TEST", null, "SESSION_REVOKED");
                update(id, "status='LOCKED'");
                error(a, "AUTH.LOGIN", payload("username", "network.account", "password", "new password"), "INVALID_CREDENTIALS");
                try (var c = database.openConnection(); var s = c.prepareStatement(
                        "SELECT count(*) FROM logins WHERE user_id=? AND ip_address='127.0.0.1' AND status='SUCCESS'")) {
                    s.setInt(1, id);
                    try (var rows = s.executeQuery()) { rows.next(); check(rows.getInt(1) >= 3, "Real remote IP audited"); }
                }
                // Serialize guard+handler against logout/new login.
                update(id, "status='ACTIVE'");
                call(a, "AUTH.LOGIN", payload("username", "network.account", "password", "new password"));
                var entered = new CountDownLatch(1);
                var release = new CountDownLatch(1);
                dispatcher.on("ACCOUNT.WAIT", (c, p) -> { entered.countDown(); release.await(5, TimeUnit.SECONDS); return payload("actor", String.valueOf(c.userId())); });
                var waiting = a.request("ACCOUNT.WAIT", null);
                check(entered.await(5, TimeUnit.SECONDS), "Handler started");
                var logout = a.request("AUTH.LOGOUT", null);
                try {
                    Thread.sleep(80);
                    check(!logout.isDone(), "Logout cannot replace actor during authenticated handler");
                } finally { release.countDown(); }
                check(waiting.get(5, TimeUnit.SECONDS).get("actor").getAsInt() == id, "Handler actor stable");
                check(logout.get(5, TimeUnit.SECONDS).get("loggedOut").getAsBoolean(), "Queued logout completes");
                // Bind and revoke are linearizable, registry never loses an attached socket.
                try (var pool = Executors.newFixedThreadPool(2)) {
                    for (int i=0;i<100;i++) {
                        var start = new CountDownLatch(1);
                        var bind = pool.submit(() -> { start.await(); registry.bind(id, "ADMIN", version(id), connection); return null; });
                        var revoke = pool.submit(() -> { start.await(); registry.revokeAll(id, "TEST_RACE"); return null; });
                        start.countDown(); bind.get(5,TimeUnit.SECONDS); revoke.get(5,TimeUnit.SECONDS);
                        check(connection.userId()==null || registry.connectionsOf(id).contains(connection), "Attached actor stays registered after bind/revoke race");
                        registry.unbind(connection);
                    }
                }
                boolean limited = false;
                for (int i=0;i<25 && !limited;i++) {
                    try { call(a,"AUTH.LOGIN",payload("username","","password","")); }
                    catch(ExecutionException e) {
                        check(e.getCause() instanceof ClientTransport.RemoteError,"Admission returns safe error");
                        limited = "RATE_LIMITED".equals(((ClientTransport.RemoteError)e.getCause()).code());
                    }
                }
                check(limited,"Auth rate limit applies before hashing");
                error(b,"AUTH.LOGIN",payload("username","","password",""),"RATE_LIMITED");
            }
        }
    }

    /** Test-only audit trigger invalidates the proof after the locked auth read, before bind. */
    public static void installProofInvalidationTrigger(JdbcDatabase db) throws Exception {
        db.inTransaction(c -> {
            try(var s=c.createStatement()) {
                s.execute("CREATE OR REPLACE FUNCTION test_invalidate_login_proof() RETURNS trigger LANGUAGE plpgsql AS $$ "
                        + "BEGIN IF NEW.status='SUCCESS' AND NEW.attempted_username IN ('net.reject.proof','ui.reject.proof') THEN "
                        + "UPDATE users SET role=CASE WHEN role='USER' THEN 'ADMIN' ELSE 'USER' END WHERE user_id=NEW.user_id; "
                        + "END IF; RETURN NEW; END; $$");
                s.execute("DROP TRIGGER IF EXISTS test_invalidate_login_proof ON logins");
                s.execute("CREATE TRIGGER test_invalidate_login_proof AFTER INSERT ON logins FOR EACH ROW EXECUTE FUNCTION test_invalidate_login_proof()");
            }
            return null;
        });
    }
    private static void verifyRejectedLoginProof() throws Exception {
        int id=new RegistrationService(database).register(new RegistrationRequest("net.reject.proof",PASSWORD,
                "Rejected proof", "net.reject.proof@example.test",null,null,"OTHER"));
        installProofInvalidationTrigger(database);
        var registry=new SessionRegistry();
        var dispatcher=AccountHandlers.install(new Dispatcher(registry,actor -> false),database);
        dispatcher.on("SYSTEM.PING",(c,p)->new JsonObject());
        var listener=TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0);
        try(var server=new ChatServer(listener,dispatcher,new ChatServer.Settings(2,16,8,64,90000,5000))) {
            server.start();
            try(var client=new ClientTransport(TLSUtil.connect(TLSUtil.clientContext("certs/client-truststore.p12","group14trust"),
                    "localhost",server.port(),5000),Runnable::run,8000,30000,64,64)) {
                var events=new java.util.concurrent.atomic.AtomicInteger();
                client.subscribe("SESSION.REVOKED",p->events.incrementAndGet());
                error(client,"AUTH.LOGIN",payload("username","net.reject.proof","password",PASSWORD),"INVALID_CREDENTIALS");
                call(client,"SYSTEM.PING",null);
                check(events.get()==0,"Rejected login proof must not emit a session-revoked event");
                check(!registry.isOnline(id),"Rejected proof detached from registry");
                check(client.isConnected(),"Rejected login keeps socket for corrected form retry");
            }
        }
    }
}
