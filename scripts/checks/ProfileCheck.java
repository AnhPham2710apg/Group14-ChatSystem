import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.server.dao.UserDao;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import com.group14.user.services.AccountClient;
import com.group14.user.services.ProfileClient;
import java.net.InetAddress;
import java.time.*;
import java.util.concurrent.*;

/** Disposable PG16, real TLS, profile authorization/rollback/concurrency regressions. */
public final class ProfileCheck {
    private static int checks;
    private static JdbcDatabase db;
    private static ProfileService service;
    private static final String PASSWORD="Profile!2026";
    private static void check(boolean ok,String message) { checks++;if(!ok)throw new AssertionError(message); }
    private static int create(String name) throws Exception {
        return new RegistrationService(db).register(new RegistrationRequest(name,PASSWORD,"Initial "+name,
                name+"@example.test",null,null,"OTHER"));
    }
    private static ProfileUpdateRequest update(String name,String email) {
        return new ProfileUpdateRequest(name,email,"  New address  ",LocalDate.of(2005,6,15),"female");
    }
    private static JsonObject json(Object value) { return Protocol.GSON.toJsonTree(value).getAsJsonObject(); }
    private static JsonObject login(String name) {
        JsonObject p=new JsonObject();p.addProperty("username",name);p.addProperty("password",PASSWORD);return p;
    }
    private static JsonObject call(ClientTransport client,String action,JsonObject payload) throws Exception {
        return client.request(action,payload).get(10,TimeUnit.SECONDS);
    }
    private static ClientTransport.RemoteError error(ClientTransport c,String action,JsonObject p,String code) throws Exception {
        try { call(c,action,p);throw new AssertionError("Expected "+code); }
        catch(ExecutionException e) {
            check(e.getCause() instanceof ClientTransport.RemoteError,"Safe profile error reaches client");
            var result=(ClientTransport.RemoteError)e.getCause();check(code.equals(result.code()),"Expected "+code+" got "+result.code());return result;
        }
    }
    private static void invalid(int id,ProfileUpdateRequest value,String field) throws Exception {
        try { service.update(id,1,value);throw new AssertionError("Invalid "+field); }
        catch(ProfileException e) { check(e.code()==ProfileException.Code.VALIDATION_ERROR,"Validation before write");check(e.fieldErrors().containsKey(field),"Field error "+field); }
    }
    public static void main(String[] args) throws Exception {
        try {
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            service=new ProfileService(db);
            serviceChecks(); networkChecks(); clientOrdering(false); clientOrdering(true);
            System.out.println("PASS ProfileCheck: "+checks+" checks");
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
    private static void serviceChecks() throws Exception {
        int id=create("profile.service");
        var before=service.get(id,1);
        var saved=service.update(id,1,update("  Họ tên mới  ","profile.new@example.test"));
        check(saved.fullName().equals("Họ tên mới"),"Normalize name");
        check(saved.address().equals("New address") && saved.gender().equals("FEMALE"),"Normalize optional text/gender");
        check(saved.dob().equals(LocalDate.of(2005,6,15)),"Date round trip");
        check(saved.username().equals(before.username()) && saved.role().equals(before.role()),"Protected identity/role unchanged");
        try(var c=db.openConnection()) {
            check(new UserDao().findAccessState(c,id).orElseThrow().authVersion()==1,"Profile save retains authentication version");
        }
        var identity=new AuthenticationService(db).authenticate(new LoginRequest("profile.service",PASSWORD),InetAddress.getLoopbackAddress());
        check(identity.email().equals("profile.new@example.test"),"Relogin reads committed profile");
        service.update(id,1,new ProfileUpdateRequest("Optional date","profile.new@example.test","   ",null,null));
        var optional=service.get(id,1);
        check(optional.address()==null && optional.dob()==null && optional.gender().equals("OTHER"),"Optional fields clear to NULL/default");
        invalid(id,new ProfileUpdateRequest(" ","ok@example.test",null,null,"OTHER"),"fullName");
        invalid(id,new ProfileUpdateRequest("x".repeat(101),"ok@example.test",null,null,"OTHER"),"fullName");
        invalid(id,new ProfileUpdateRequest("name","bad",null,null,"OTHER"),"email");
        invalid(id,new ProfileUpdateRequest("name","ok@example.test","x".repeat(256),null,"OTHER"),"address");
        invalid(id,new ProfileUpdateRequest("name","ok@example.test",null,LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1),"OTHER"),"dob");
        invalid(id,new ProfileUpdateRequest("name","ok@example.test",null,null,"BAD"),"gender");
        invalid(id,new ProfileUpdateRequest("bad\u0000name","ok@example.test",null,null,"OTHER"),"fullName");
        invalid(id,new ProfileUpdateRequest("bad\uD800","ok@example.test",null,null,"OTHER"),"fullName");
        check(service.get(id,1).fullName().equals("Optional date"),"Invalid updates leave DB unchanged");
        String emoji="😀".repeat(100);
        check(service.update(id,1,update(emoji,"profile.new@example.test")).fullName().equals(emoji),"Length counts Unicode code points");
        rollbackAtCommit(id); emailRace();
        int changed=create("profile.version");
        db.inTransaction(c -> {try(var s=c.prepareStatement("UPDATE users SET password_hash='changed-fixture-hash' WHERE user_id=?")){s.setInt(1,changed);s.executeUpdate();}return null;});
        for(boolean write:new boolean[]{false,true}) {
            try {
                if(write)service.update(changed,1,update("Stale proof","stale@example.test"));else service.get(changed,1);
                throw new AssertionError("Stale proof with ACTIVE account must fail");
            }catch(ProfileException e){check(e.code()==ProfileException.Code.SESSION_REVOKED,"Password-only version change rejects stale profile proof");}
        }
        check(service.get(changed,2).fullName().equals("Initial profile.version"),"Valid current proof can read unchanged profile");
    }
    private static void rollbackAtCommit(int id) throws Exception {
        String oldName=service.get(id,1).fullName();
        db.inTransaction(c -> {
            try(var s=c.createStatement()) {
                s.execute("CREATE FUNCTION test_profile_commit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF NEW.full_name='CommitFail profile' THEN RAISE EXCEPTION 'profile commit check' USING ERRCODE='23514'; END IF; RETURN NEW; END; $$");
                s.execute("CREATE CONSTRAINT TRIGGER test_profile_commit_failure AFTER UPDATE ON users DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION test_profile_commit_failure()");
            } return null;
        });
        try {
            try { service.update(id,1,update("CommitFail profile","not.committed@example.test"));throw new AssertionError("Commit failure must propagate"); }
            catch(java.sql.SQLException e){check("23514".equals(e.getSQLState()),"Commit failed after UPDATE RETURNING");}
            var actual=service.get(id,1);
            check(actual.fullName().equals(oldName) && actual.email().equals("profile.new@example.test"),"Commit failure rolls back all profile fields");
        } finally { db.inTransaction(c -> {try(var s=c.createStatement()){s.execute("DROP TRIGGER test_profile_commit_failure ON users");s.execute("DROP FUNCTION test_profile_commit_failure()");}return null;}); }
    }
    private static void emailRace() throws Exception {
        int a=create("profile.race.a"),b=create("profile.race.b");
        try(var pool=Executors.newFixedThreadPool(2)) {
            var start=new CountDownLatch(1);
            var first=pool.submit(() -> compete(a,start));var second=pool.submit(() -> compete(b,start));
            start.countDown();int count=first.get(10,TimeUnit.SECONDS)+second.get(10,TimeUnit.SECONDS);
            check(count==1,"Exactly one concurrent claimant of email succeeds");
            var one=service.get(a,1);var two=service.get(b,1);
            check(one.email().equals("claimed@example.test") != two.email().equals("claimed@example.test"),"Unique email preserved");
            var loser=one.email().equals("claimed@example.test")?two:one;
            check(loser.fullName().startsWith("Initial "),"Conflict rolls back other edited fields");
        }
    }
    private static int compete(int id,CountDownLatch start) throws Exception {
        start.await();
        try {service.update(id,1,update("Claimed","claimed@example.test"));return 1;}
        catch(ProfileException e){if(e.code()!=ProfileException.Code.CONFLICT)throw e;return 0;}
    }
    /** Delay only a fixture handler to exercise client ordering and session boundaries over TLS. */
    private static void clientOrdering(boolean reset) throws Exception {
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var gotRead=new CountDownLatch(1);
        var state=new java.util.concurrent.atomic.AtomicReference<>("Before");
        var connections=new java.util.concurrent.atomic.AtomicInteger();
        var dispatcher=new Dispatcher(new SessionRegistry(),id -> true);
        dispatcher.on("AUTH.LOGIN",(c,p) -> {dispatcher.registry().bind(1,"USER",c);return new JsonObject();});
        java.util.function.Supplier<JsonObject> profile=() -> {
            var result=new JsonObject();result.add("user",Protocol.GSON.toJsonTree(new ProfileClient.Profile(
                    1,"fixture",state.get(),"fixture@example.test",null,null,"OTHER")));return result;
        };
        dispatcher.on("ACCOUNT.UPDATE",(c,p) -> {
            entered.countDown();if(!release.await(5,TimeUnit.SECONDS))throw new AssertionError("Fixture release timed out");
            state.set("After");return profile.get();
        });
        dispatcher.on("ACCOUNT.GET",(c,p) -> {gotRead.countDown();return profile.get();});
        var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        var listener=TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0);
        try(var server=new ChatServer(listener,dispatcher,new ChatServer.Settings(4,32,8,64,90000,5000))) {
            server.start();
            try(var account=new AccountClient(Runnable::run,ignored -> {},callbacks -> {
                connections.incrementAndGet();return new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),callbacks,8000,30000,64,64);
            })) {
                account.request("AUTH.LOGIN",null).get(5,TimeUnit.SECONDS);
                var client=new ProfileClient(account);
                var save=client.update(new ProfileClient.Update("After","fixture@example.test",null,null,"OTHER"));
                check(entered.await(5,TimeUnit.SECONDS),"Save is running at server before reopening profile");
                var reload=client.get();
                check(!gotRead.await(400,TimeUnit.MILLISECONDS),"Reopened profile cannot read before pending save completes");
                if(reset) {
                    account.reset();release.countDown();
                    try {reload.get(5,TimeUnit.SECONDS);throw new AssertionError("Queued old-session read accepted");}
                    catch(ExecutionException expected){check(true,"Queued read fails when its captured session ends");}
                    check(connections.get()==1,"Queued old profile never opens a connection for another actor");
                } else {
                    release.countDown();save.get(5,TimeUnit.SECONDS);
                    check(reload.get(5,TimeUnit.SECONDS).fullName().equals("After"),"Reopened profile reads acknowledged saved state");
                }
            } finally {release.countDown();}
        }
    }

    private static void networkChecks() throws Exception {
        int a=create("profile.network"),b=create("profile.other");
        var registry=new SessionRegistry();var dispatcher=AccountHandlers.install(new Dispatcher(registry,id->false),db);
        ProfileHandlers.install(dispatcher,db);
        var listener=TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0);
        var trusted=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        try(var server=new ChatServer(listener,dispatcher,new ChatServer.Settings(4,32,8,64,90000,5000))) {
            server.start();
            try(var client=new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,8000,30000,64,64)) {
                error(client,"ACCOUNT.GET",null,"UNAUTHENTICATED");
                call(client,"AUTH.LOGIN",login("profile.network"));
                var read=call(client,"ACCOUNT.GET",null).getAsJsonObject("user");
                check(read.get("userId").getAsInt()==a,"Profile identity comes from socket");
                check(!read.has("passwordHash") && !read.has("password_hash") && !read.has("authVersion")
                        && !read.has("auth_version") && !read.has("password"),"No credential/version metadata");
                var forgedRead=new JsonObject();forgedRead.addProperty("actorId",b);
                error(client,"ACCOUNT.GET",forgedRead,"VALIDATION_ERROR");
                var wrongType=json(update("Name","profile.typed@example.test"));wrongType.addProperty("fullName",42);
                error(client,"ACCOUNT.UPDATE",wrongType,"VALIDATION_ERROR");
                for(String field:new String[]{"targetUserId","actorId","username","role","status","auth_version","password"}) {
                    var forged=json(update("Forged","forged@example.test"));forged.addProperty(field,b);
                    error(client,"ACCOUNT.UPDATE",forged,"VALIDATION_ERROR");
                }
                check(service.get(b,1).email().equals("profile.other@example.test"),"Other profile cannot be changed via ID spoofing");
                var duplicate=error(client,"ACCOUNT.UPDATE",json(update("Not saved","PROFILE.OTHER@example.test")),"CONFLICT");
                check(duplicate.fieldErrors().containsKey("email"),"Case-insensitive duplicate maps email field");
                var malformed=json(update("New","profile.tls@example.test"));malformed.addProperty("dob","2026-02-30");
                error(client,"ACCOUNT.UPDATE",malformed,"VALIDATION_ERROR");
                var result=call(client,"ACCOUNT.UPDATE",json(update("Saved via TLS","profile.tls@example.test"))).getAsJsonObject("user");
                check(result.get("fullName").getAsString().equals("Saved via TLS"),"TLS update returns committed state");
                call(client,"AUTH.LOGOUT",null);call(client,"AUTH.LOGIN",login("profile.network"));
                check(call(client,"ACCOUNT.GET",null).getAsJsonObject("user").get("email").getAsString().equals("profile.tls@example.test"),"Profile persists across logout/login");
                // Guard sees ACTIVE via MVCC; profile service then waits for the row lock and rechecks.
                try(var blocker=db.openConnection();var s=blocker.prepareStatement("SELECT user_id FROM users WHERE user_id=? FOR UPDATE")) {
                    blocker.setAutoCommit(false);s.setInt(1,a);try(var rows=s.executeQuery()){rows.next();}
                    var pending=client.request("ACCOUNT.UPDATE",json(update("Must not save","must.not@example.test")));
                    long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);boolean waiting=false;
                    while(System.nanoTime()<until) {
                        try(var probe=blocker.createStatement();var rows=probe.executeQuery("SELECT EXISTS(SELECT 1 FROM pg_locks WHERE NOT granted AND pid<>pg_backend_pid() AND pg_backend_pid()=ANY(pg_blocking_pids(pid)))")) {
                            rows.next();waiting=rows.getBoolean(1);
                        }
                        if(waiting)break;Thread.sleep(10);
                    }
                    check(waiting,"Profile handler reached the account row lock after dispatcher guard");
                    check(!pending.isDone(),"Profile update waits for existing account lock");
                    try(var lock=blocker.prepareStatement("UPDATE users SET status='LOCKED' WHERE user_id=?")){lock.setInt(1,a);lock.executeUpdate();}
                    blocker.commit();
                    try {pending.get(10,TimeUnit.SECONDS);throw new AssertionError("Locked actor must not save");}
                    catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r && r.code().equals("SESSION_REVOKED"),"Locked actor denied inside profile transaction");}
                }
                try(var c=db.openConnection();var s=c.prepareStatement("SELECT email FROM users WHERE user_id=?")){s.setInt(1,a);try(var rows=s.executeQuery()){rows.next();check(rows.getString(1).equals("profile.tls@example.test"),"Denied raced update did not write");}}
                check(!registry.isOnline(a),"Session detached when transaction detects invalid actor");
            }
        }
    }
}
