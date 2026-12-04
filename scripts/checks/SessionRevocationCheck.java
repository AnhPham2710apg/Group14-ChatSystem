import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.dao.UserDao;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.admin.AdminService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.net.InetAddress;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.mindrot.jbcrypt.BCrypt;

/** A07: real Admin API/TLS/PG16, multiple sockets, rollback and exact post-commit bind races. */
public final class SessionRevocationCheck {
    private static int checks;
    private static JdbcDatabase db;
    private static final String OLD="Revocation!2026",NEXT="RevocationNew!2026";
    private static synchronized void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static int create(String name)throws Exception{return new RegistrationService(db).register(
            new RegistrationRequest(name,OLD,"Revocation fixture",name+"@example.test",null,null,"OTHER"));}
    private static JsonObject payload(Object... pairs){var p=new JsonObject();for(int i=0;i<pairs.length;i+=2){if(pairs[i+1] instanceof Number n)p.addProperty((String)pairs[i],n);else p.addProperty((String)pairs[i],(String)pairs[i+1]);}return p;}
    private static JsonObject login(String name,String password){return payload("username",name,"password",password);}
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(25,TimeUnit.SECONDS);}
    private static ClientTransport.RemoteError error(ClientTransport c,String action,JsonObject p,String code)throws Exception{
        try{call(c,action,p);throw new AssertionError("Expected "+code);}catch(ExecutionException e){
            check(e.getCause() instanceof ClientTransport.RemoteError,"Remote business error, not transport failure");
            var r=(ClientTransport.RemoteError)e.getCause();check(r.code().equals(code),"Expected "+code+", got "+r.code());return r;
        }
    }
    private static UserDao.Credentials state(int id)throws Exception{try(var c=db.openConnection()){return new UserDao().findForPasswordChange(c,id,false).orElseThrow();}}
    private static final class Harness implements AutoCloseable {
        final SessionRegistry registry=new SessionRegistry();
        final javax.net.ssl.SSLContext trusted;
        final ChatServer server;
        final ClientTransport admin;
        final int adminId;
        final CompletableFuture<ClientConnection> anonymous=new CompletableFuture<>();
        Harness()throws Exception{
            var d=AccountHandlers.install(new Dispatcher(registry,id->false),db);
            ProfileHandlers.install(d,db);PasswordHandlers.install(d,db);AdminHandlers.install(d,db);
            // Explicit test seam to pause a real handler before notification, never installed by ServerMain.
            d.on("SYSTEM.PING",(c,p)->{anonymous.complete(c);return new JsonObject();});
            trusted=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
            server=new ChatServer(TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0),d,
                    new ChatServer.Settings(4,32,8,64,90000,5000));server.start();
            admin=client();adminId=call(admin,"AUTH.LOGIN",login("admin","DemoV1!2026")).getAsJsonObject("user").get("userId").getAsInt();
        }
        ClientTransport client()throws Exception{return new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,20000,30000,64,64);}
        @Override public void close(){admin.close();server.close();}
    }
    private static void normal(String operation)throws Exception{
        String name="rev."+operation.toLowerCase();int id=create(name),other=create(name+".other");
        try(var h=new Harness();var a=h.client();var b=h.client();var outsider=h.client()){
            call(a,"AUTH.LOGIN",login(name,OLD));call(b,"AUTH.LOGIN",login(name,OLD));call(outsider,"AUTH.LOGIN",login(name+".other",OLD));
            var events=new LinkedBlockingQueue<JsonObject>();a.subscribe("SESSION.REVOKED",events::add);b.subscribe("SESSION.REVOKED",events::add);
            var unrelated=new AtomicInteger();outsider.subscribe("SESSION.REVOKED",p->unrelated.incrementAndGet());
            error(a,"ADMIN.USERS.SET_STATE",payload("targetUserId",other,"state","LOCKED"),"FORBIDDEN");
            error(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",id,"state","LOCKED","actorId",h.adminId),"VALIDATION_ERROR");
            error(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",h.adminId,"state","LOCKED"),"FORBIDDEN");
            long before=state(id).authVersion();
            if(operation.equals("PASSWORD"))call(h.admin,"ADMIN.USERS.SET_PASSWORD",payload("targetUserId",id,"newPassword",NEXT));
            else call(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",id,"state",operation));
            String reason=operation.equals("PASSWORD")?"PASSWORD_CHANGED":operation.equals("DELETED")?"ACCOUNT_DELETED":"ACCOUNT_LOCKED";
            for(int i=0;i<2;i++){var event=events.poll(5,TimeUnit.SECONDS);check(event!=null&&event.get("reason").getAsString().equals(reason),"Canonical revoke reaches each target socket");}
            check(state(id).authVersion()==before+1,"Mutation commits one version change");
            check(!h.registry.isOnline(id)&&h.registry.isOnline(other),"Only target registry sessions removed");
            error(a,"ACCOUNT.GET",null,"UNAUTHENTICATED");error(b,"ACCOUNT.GET",null,"UNAUTHENTICATED");
            check(call(outsider,"ACCOUNT.GET",null).getAsJsonObject("user").get("userId").getAsInt()==other&&unrelated.get()==0,"Unrelated account remains authorized");
            if(operation.equals("LOCKED")){
                error(a,"AUTH.LOGIN",login(name,OLD),"INVALID_CREDENTIALS");
                call(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",id,"state","ACTIVE"));
                error(b,"ACCOUNT.GET",null,"UNAUTHENTICATED");
                call(a,"AUTH.LOGIN",login(name,OLD));
                long version=state(id).authVersion();call(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",id,"state","ACTIVE"));
                check(state(id).authVersion()==version&&call(a,"ACCOUNT.GET",null).has("user")&&events.isEmpty(),"No-op/unlock does not kill fresh session or revive old one");
            } else if(operation.equals("PASSWORD")){
                error(a,"AUTH.LOGIN",login(name,OLD),"INVALID_CREDENTIALS");call(a,"AUTH.LOGIN",login(name,NEXT));
                check(call(a,"ACCOUNT.GET",null).has("user"),"Admin-set new password logs in");
            } else {
                error(a,"AUTH.LOGIN",login(name,OLD),"INVALID_CREDENTIALS");
                long version=state(id).authVersion();call(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",id,"state","DELETED"));
                check(state(id).authVersion()==version&&events.isEmpty(),"Repeated delete is a no-op");
                error(h.admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",id,"state","ACTIVE"),"NOT_FOUND");
            }
        }
    }
    private static void waitVersion(int id,long before)throws Exception{
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
        while(System.nanoTime()<until){if(state(id).authVersion()>before){check(true,"Handler committed before notification barrier");return;}Thread.sleep(10);}
        throw new AssertionError("Mutation did not commit while registry notification was paused");
    }
    private static void freshBindRace(boolean unlock)throws Exception{
        String name=unlock?"rev.fresh-unlock":"rev.fresh-password";int id=create(name);
        try(var h=new Harness();var old=h.client();var fresh=h.client()){
            call(old,"AUTH.LOGIN",login(name,OLD));call(fresh,"SYSTEM.PING",null);
            var accepted=h.anonymous.get(5,TimeUnit.SECONDS);var revoked=new CompletableFuture<JsonObject>();old.subscribe("SESSION.REVOKED",revoked::complete);
            CompletableFuture<JsonObject> pending;
            synchronized(h.registry){
                pending=h.admin.request(unlock?"ADMIN.USERS.SET_STATE":"ADMIN.USERS.SET_PASSWORD",unlock?
                        payload("targetUserId",id,"state","LOCKED"):payload("targetUserId",id,"newPassword",NEXT));
                waitVersion(id,1);
                if(unlock)new AdminService(db).state(new AdminService.Actor(h.adminId,1),id,"ACTIVE");
                var proof=new AuthenticationService(db).authenticateVerified(new LoginRequest(name,unlock?OLD:NEXT),InetAddress.getLoopbackAddress());
                check(h.registry.bind(id,proof.identity().role(),proof.authVersion(),accepted),"Fresh validated proof binds before old notification");
                check(new AccountAccessService(db).isValid(id,accepted.role(),accepted.authVersion()),"Fresh proof matches committed DB state");
            }
            pending.get(15,TimeUnit.SECONDS);revoked.get(5,TimeUnit.SECONDS);
            check(call(fresh,"ACCOUNT.GET",null).has("user"),"Post-commit notification preserves new-version login");
            check(h.registry.connectionsOf(id).size()==1,"Only fresh binding remains online");
        }
    }
    private static void rollback(boolean password)throws Exception{
        String name=password?"rev.rollback-password":"rev.rollback-state";int id=create(name);
        try(var h=new Harness();var user=h.client()){
            call(user,"AUTH.LOGIN",login(name,OLD));var events=new AtomicInteger();user.subscribe("SESSION.REVOKED",p->events.incrementAndGet());
            String original=state(id).passwordHash();
            try(var c=db.openConnection();var s=c.createStatement()){
                s.execute("CREATE FUNCTION revocation_commit_failure() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF NEW.username LIKE 'rev.rollback-%' THEN RAISE EXCEPTION 'revocation commit check' USING ERRCODE='42501'; END IF; RETURN NEW; END $$");
                s.execute("CREATE CONSTRAINT TRIGGER revocation_commit_failure AFTER UPDATE ON users DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION revocation_commit_failure()");
            }
            try{
                error(h.admin,password?"ADMIN.USERS.SET_PASSWORD":"ADMIN.USERS.SET_STATE",password?
                        payload("targetUserId",id,"newPassword",NEXT):payload("targetUserId",id,"state","LOCKED"),"DEPENDENCY_UNAVAILABLE");
                var account=state(id);check(account.authVersion()==1&&account.passwordHash().equals(original)&&account.identity().status().equals("ACTIVE"),"Commit failure rolls back hash/state/version");
                check(events.get()==0&&h.registry.isOnline(id)&&call(user,"ACCOUNT.GET",null).has("user"),"Rollback emits no revoke and keeps authorized session");
            } finally{try(var c=db.openConnection();var s=c.createStatement()){s.execute("DROP TRIGGER revocation_commit_failure ON users");s.execute("DROP FUNCTION revocation_commit_failure()");}}
        }
    }
    private static void missedEventAndInput()throws Exception{
        int id=create("rev.missed");
        try(var h=new Harness();var user=h.client()){
            call(user,"AUTH.LOGIN",login("rev.missed",OLD));
            // Test the service boundary directly: UTF-8 serialization replaces an isolated
            // surrogate before it reaches the server, so a transport round trip changes this input.
            try { new AdminService(db).password(new AdminService.Actor(h.adminId,state(h.adminId).authVersion()),id,"x\uD800");
                throw new AssertionError("Expected invalid surrogate rejection");
            } catch (IllegalArgumentException expected) { check(true,"Service rejects isolated surrogate"); }
            check(state(id).authVersion()==1,"Invalid surrogate password is rejected before write");
            // Deliberately omit notification, simulating a lost event after commit.
            new PasswordChangeService(db).change(id,1,new PasswordChangeRequest(OLD,NEXT));
            error(user,"ACCOUNT.GET",null,"SESSION_REVOKED");
            check(!h.registry.isOnline(id),"Per-request DB/version guard evicts missed-event session");
        }
    }
    public static void main(String[]args)throws Exception{
        try{
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            normal("LOCKED");normal("PASSWORD");normal("DELETED");freshBindRace(false);freshBindRace(true);rollback(false);rollback(true);missedEventAndInput();
            System.out.println("PASS SessionRevocationCheck: "+checks+" checks");
        }catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
}
