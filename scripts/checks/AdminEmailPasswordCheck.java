import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Run only with a fresh disposable PG16 demo database. Uses no external provider. */
public class AdminEmailPasswordCheck {
    static final String ACTION="ADMIN.USERS.EMAIL_PASSWORD";
    static int checks;
    static void check(boolean ok,String label) {
        if (!ok) throw new AssertionError(label);
        checks++;
    }
    static JsonObject call(ClientTransport c,String name,JsonObject p)throws Exception {
        return c.request(name,p).get(20,TimeUnit.SECONDS);
    }
    static JsonObject login(String name,String password) {
        JsonObject p=new JsonObject();
        p.addProperty("username",name);
        p.addProperty("password",password);
        return p;
    }
    static JsonObject target(JdbcDatabase db,String name)throws Exception {
        try(var c=db.openConnection();var s=c.prepareStatement("SELECT user_id FROM users WHERE username=?")){
            s.setString(1,name);
            try(var r=s.executeQuery()){
                if (!r.next()) throw new AssertionError("missing demo user");
                JsonObject p=new JsonObject();
                p.addProperty("targetUserId",r.getInt(1));
                return p;
            }
        }
    }
    static void reject(ClientTransport c,JsonObject p,String expected)throws Exception {
        try { call(c,ACTION,p); throw new AssertionError("Unexpected success"); }
        catch (ExecutionException e) {
            check(e.getCause() instanceof ClientTransport.RemoteError r && r.code().equals(expected),expected);
        }
    }
    public static void main(String[] args)throws Exception {
        var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        var deliveries=new AtomicInteger();
        var temporary=new AtomicReference<String>();
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(recipient,password)->{
            deliveries.incrementAndGet();
            if ("khoa@example.test".equals(recipient)) throw new java.io.IOException("fixture");
            if (!"other@example.test".equals(recipient)) throw new AssertionError("wrong recipient");
            temporary.set(password);
        },null);
        var listener=TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0);
        var trusted=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        try(var server=new ChatServer(listener,dispatcher,new ChatServer.Settings(4,32,8,64,90000,5000))){
            server.start();
            try(var admin=new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,20000,30000,64,64);
                var user=new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,20000,30000,64,64);
                var other=new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,20000,30000,64,64)){
                String demo="DemoV1!2026";
                var p=target(db,"other.demo");
                reject(admin,p,"UNAUTHENTICATED");
                call(admin,"AUTH.LOGIN",login("admin",demo));
                call(user,"AUTH.LOGIN",login("anh.demo",demo));
                reject(user,p,"FORBIDDEN");
                reject(admin,target(db,"admin"),"FORBIDDEN");
                reject(admin,target(db,"locked.demo"),"FORBIDDEN");
                reject(admin,target(db,"deleted.demo"),"NOT_FOUND");
                var extra=p.deepCopy();
                extra.addProperty("email","alternate@example.test");
                reject(admin,extra,"VALIDATION_ERROR");
                check(deliveries.get()==0,"no unauthorized delivery");
                var result=call(admin,ACTION,p);
                check(result.size()==1 && result.get("sent").getAsBoolean(),"receipt only");
                check(temporary.get()!=null && temporary.get().length()==32,"random password");
                reject(admin,p,"DEPENDENCY_UNAVAILABLE");
                check(deliveries.get()==1,"cooldown");
                reject(admin,target(db,"khoa.demo"),"DEPENDENCY_UNAVAILABLE");
                check(call(other,"AUTH.LOGIN",login("khoa.demo",demo)).has("user"),"old password after failure");
                var auth=new com.group14.server.services.account.AuthenticationService(db,true);
                var verified=auth.authenticateVerified(new com.group14.server.services.account.LoginRequest("other.demo",temporary.getAndSet(null)),java.net.InetAddress.getLoopbackAddress());
                check(verified.resetActivated(),"activate via pending password");
                try {
                    auth.authenticate(new com.group14.server.services.account.LoginRequest("other.demo",demo),java.net.InetAddress.getLoopbackAddress());
                    throw new AssertionError("old password remained active");
                } catch (com.group14.server.services.account.AuthenticationException expected){checks++;}
            }
        }
        System.out.println("PASS AdminEmailPasswordCheck: "+checks);
    }
}
