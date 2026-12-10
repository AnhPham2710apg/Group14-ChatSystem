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
import java.sql.SQLException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.mindrot.jbcrypt.BCrypt;

/** Disposable PG16 + real TLS; commit/revoke, row-lock races and password boundaries. */
public final class PasswordChangeCheck {
    private static int checks;
    private static JdbcDatabase db;
    private static PasswordChangeService service;
    private static final String OLD="  Old Password!  ", NEXT="  New Password!  ";
    private static synchronized void check(boolean ok,String message) {checks++;if(!ok)throw new AssertionError(message);}
    private static int create(String name) throws Exception {
        return new RegistrationService(db).register(new RegistrationRequest(name,OLD,"Password fixture",name+"@example.test",null,null,"OTHER"));
    }
    private static UserDao.Credentials credentials(int id) throws Exception {
        try(var c=db.openConnection()){return new UserDao().findForPasswordChange(c,id,false).orElseThrow();}
    }
    private static void denied(int id,long version,PasswordChangeRequest request,PasswordChangeException.Code code) throws Exception {
        try {service.change(id,version,request);throw new AssertionError("Expected "+code);}
        catch(PasswordChangeException e){check(e.code()==code,"Expected "+code+" got "+e.code());}
    }
    private static JsonObject payload(String current,String next) {
        var result=new JsonObject();result.addProperty("currentPassword",current);result.addProperty("newPassword",next);return result;
    }
    private static JsonObject login(String name,String password) {
        var result=new JsonObject();result.addProperty("username",name);result.addProperty("password",password);return result;
    }
    private static JsonObject call(ClientTransport client,String action,JsonObject value) throws Exception {
        return client.request(action,value).get(15,TimeUnit.SECONDS);
    }
    private static void error(ClientTransport client,String action,JsonObject value,String code) throws Exception {
        try {call(client,action,value);throw new AssertionError("Expected "+code);}
        catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r && r.code().equals(code),"Wire error "+code);}
    }
    public static void main(String[] args) throws Exception {
        try {
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            service=new PasswordChangeService(db);
            serviceChecks();race(false);race(true);networkChecks();
            System.out.println("PASS PasswordChangeCheck: "+checks+" checks");
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
    private static void serviceChecks() throws Exception {
        int id=create("password.service");
        String before=credentials(id).passwordHash();
        var invalid=new PasswordChangeRequest[]{null,new PasswordChangeRequest(null,NEXT),new PasswordChangeRequest(OLD,null),
                new PasswordChangeRequest(" ",NEXT),new PasswordChangeRequest(OLD," "),new PasswordChangeRequest(OLD,"x".repeat(73)),
                new PasswordChangeRequest(OLD,"é".repeat(37)),new PasswordChangeRequest(OLD,"x\0"),
                new PasswordChangeRequest(OLD,"x\uD800"),new PasswordChangeRequest(OLD,OLD),new PasswordChangeRequest("x".repeat(73),NEXT)};
        for(var input:invalid)denied(id,1,input,PasswordChangeException.Code.VALIDATION_ERROR);
        denied(id,1,new PasswordChangeRequest(OLD.trim(),NEXT),PasswordChangeException.Code.INVALID_CREDENTIALS);
        check(credentials(id).passwordHash().equals(before)&&credentials(id).authVersion()==1,"Invalid/current-password errors do not mutate hash/version");
        check(!new PasswordChangeRequest(OLD,NEXT).toString().contains(OLD),"Request toString redacts passwords");
        service.change(id,1,new PasswordChangeRequest(OLD,NEXT));
        var changed=credentials(id);
        check(changed.authVersion()==2,"Password trigger increments auth version exactly once");
        check(changed.passwordHash().startsWith("$2a$12$")&&BCrypt.checkpw(NEXT,changed.passwordHash()),"New BCrypt cost12 preserves surrounding spaces");
        var auth=new AuthenticationService(db);
        try{auth.authenticate(new LoginRequest("password.service",OLD),InetAddress.getLoopbackAddress());throw new AssertionError("Old password works");}
        catch(AuthenticationException e){check(e.code()==AuthenticationException.Code.INVALID_CREDENTIALS,"Old password no longer authenticates");}
        check(auth.authenticate(new LoginRequest("password.service",NEXT),InetAddress.getLoopbackAddress()).userId()==id,"New password authenticates");
        denied(id,1,new PasswordChangeRequest(NEXT,"Another!"),PasswordChangeException.Code.SESSION_REVOKED);
        service.change(id,2,new PasswordChangeRequest(NEXT,"😀".repeat(18)));
        check(BCrypt.checkpw("😀".repeat(18),credentials(id).passwordHash()),"Exactly 72 UTF8 bytes are supported");
        int locked=create("password.locked"),deleted=create("password.deleted");
        try(var c=db.openConnection();var s=c.createStatement()) {
            s.executeUpdate("UPDATE users SET status='LOCKED' WHERE user_id="+locked);
            s.executeUpdate("UPDATE users SET deleted_at=CURRENT_TIMESTAMP WHERE user_id="+deleted);
        }
        denied(locked,2,new PasswordChangeRequest(OLD,NEXT),PasswordChangeException.Code.SESSION_REVOKED);
        denied(deleted,2,new PasswordChangeRequest(OLD,NEXT),PasswordChangeException.Code.SESSION_REVOKED);
    }
    private static void waitForLocks(java.sql.Connection blocker,int count) throws Exception {
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(20);
        while(System.nanoTime()<until) {
            try(var s=blocker.createStatement();var rows=s.executeQuery("SELECT count(DISTINCT pid) FROM pg_locks WHERE NOT granted AND pid<>pg_backend_pid()")) {
                rows.next();if(rows.getInt(1)>=count){check(true,"Password change reached final row lock");return;}
            }
            Thread.sleep(10);
        }
        throw new AssertionError("Password transaction did not reach lock barrier");
    }
    private static void race(boolean stateChange) throws Exception {
        int id=create(stateChange?"password.race-lock":"password.race-two");
        try(var pool=Executors.newFixedThreadPool(2)) {
            try(var blocker=db.openConnection()) {
                blocker.setAutoCommit(false);
                try(var s=blocker.prepareStatement("SELECT user_id FROM users WHERE user_id=? FOR UPDATE")){s.setInt(1,id);s.executeQuery().close();}
                Callable<Boolean> change=() -> {
                    try{service.change(id,1,new PasswordChangeRequest(OLD,NEXT));return true;}
                    catch(PasswordChangeException e){check(e.code()==PasswordChangeException.Code.SESSION_REVOKED,"Raced stale credential/version rejected");return false;}
                };
                var first=pool.submit(change);var second=stateChange?null:pool.submit(change);
                waitForLocks(blocker,stateChange?1:2);
                if(stateChange)try(var s=blocker.prepareStatement("UPDATE users SET status='LOCKED' WHERE user_id=?")){s.setInt(1,id);s.executeUpdate();}
                blocker.commit();
                boolean a=first.get(20,TimeUnit.SECONDS);
                if(stateChange)check(!a&&BCrypt.checkpw(OLD,credentials(id).passwordHash()),"Concurrent account lock prevents password write");
                else check(a!=second.get(20,TimeUnit.SECONDS)&&credentials(id).authVersion()==2,"Two changes from same version produce exactly one commit");
            }
        }
    }
    private static void networkChecks() throws Exception {
        int id=create("password.network");create("password.rollback");
        var registry=new SessionRegistry();
        var dispatcher=AccountHandlers.install(new Dispatcher(registry,user -> false),db);
        ProfileHandlers.install(dispatcher,db);PasswordHandlers.install(dispatcher,db);
        var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        var listener=TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0);
        try(var server=new ChatServer(listener,dispatcher,new ChatServer.Settings(4,32,8,64,90000,5000))) {
            server.start();
            try(var a=new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),Runnable::run,10000,30000,64,64);
                var b=new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),Runnable::run,10000,30000,64,64)) {
                error(a,"ACCOUNT.CHANGE_PASSWORD",payload(OLD,NEXT),"UNAUTHENTICATED");
                call(a,"AUTH.LOGIN",login("password.network",OLD));call(b,"AUTH.LOGIN",login("password.network",OLD));
                var events=new AtomicInteger();var revoked=new CountDownLatch(2);
                java.util.function.Consumer<JsonObject> onEvent=p -> {
                    check(p.get("reason").getAsString().equals("PASSWORD_CHANGED"),"Canonical revoke reason");
                    try{check(BCrypt.checkpw(NEXT,credentials(id).passwordHash()),"Revoke event is emitted only after committed hash is visible");}
                    catch(Exception e){throw new AssertionError(e);}
                    events.incrementAndGet();revoked.countDown();
                };
                a.subscribe("SESSION.REVOKED",onEvent);b.subscribe("SESSION.REVOKED",onEvent);
                for(String extra:new String[]{"userId","targetId","role","authVersion"}) {
                    var forged=payload(OLD,NEXT);forged.addProperty(extra,1);error(a,"ACCOUNT.CHANGE_PASSWORD",forged,"VALIDATION_ERROR");
                }
                var wrongType=payload(OLD,NEXT);wrongType.addProperty("newPassword",123);error(a,"ACCOUNT.CHANGE_PASSWORD",wrongType,"VALIDATION_ERROR");
                error(a,"ACCOUNT.CHANGE_PASSWORD",payload("wrong",NEXT),"INVALID_CREDENTIALS");
                check(events.get()==0&&registry.connectionsOf(id).size()==2,"Failed changes do not revoke sessions");
                check(call(a,"ACCOUNT.CHANGE_PASSWORD",payload(OLD,NEXT)).get("changed").getAsBoolean(),"Wire success confirms committed change");
                check(revoked.await(10,TimeUnit.SECONDS)&&events.get()==2,"Every existing socket receives revoke");
                check(!registry.isOnline(id),"Registry clears old account sessions");
                error(b,"ACCOUNT.GET",null,"UNAUTHENTICATED");
                error(a,"AUTH.LOGIN",login("password.network",OLD),"INVALID_CREDENTIALS");
                call(a,"AUTH.LOGIN",login("password.network",NEXT));
                check(call(a,"ACCOUNT.GET",null).getAsJsonObject("user").get("userId").getAsInt()==id,"Relogin with new password restores authorized requests");
            }
            try(var client=new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),Runnable::run,10000,30000,64,64)) {
                int rollbackId=call(client,"AUTH.LOGIN",login("password.rollback",OLD)).getAsJsonObject("user").get("userId").getAsInt();
                var events=new AtomicInteger();client.subscribe("SESSION.REVOKED",p -> events.incrementAndGet());
                try(var c=db.openConnection();var s=c.createStatement()) {
                    s.execute("CREATE FUNCTION password_commit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF NEW.username='password.rollback' THEN RAISE EXCEPTION 'password rollback test' USING ERRCODE='42501'; END IF; RETURN NEW; END $$");
                    s.execute("CREATE CONSTRAINT TRIGGER password_commit_failure AFTER UPDATE ON users DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION password_commit_failure()");
                }
                try {
                    error(client,"ACCOUNT.CHANGE_PASSWORD",payload(OLD,NEXT),"DEPENDENCY_UNAVAILABLE");
                    check(credentials(rollbackId).authVersion()==1&&BCrypt.checkpw(OLD,credentials(rollbackId).passwordHash()),"Commit failure rolls back password and version");
                    check(events.get()==0&&registry.isOnline(rollbackId),"Commit failure keeps sessions valid and emits no revoke");
                    check(call(client,"ACCOUNT.GET",null).has("user"),"Session still authorized after rollback");
                } finally {
                    try(var c=db.openConnection();var s=c.createStatement()){s.execute("DROP TRIGGER password_commit_failure ON users");s.execute("DROP FUNCTION password_commit_failure()");}
                }
            }
        }
    }
}
