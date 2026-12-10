import com.google.gson.JsonObject;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.util.concurrent.*;

/** Network boundary smoke test on a disposable local seeded PG16 database. */
public final class AdminNetworkCheck {
 static int checks;static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);checks++;}
 static JsonObject login(String username){JsonObject p=new JsonObject();p.addProperty("username",username);p.addProperty("password","DemoV1!2026");return p;}
 static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(12,TimeUnit.SECONDS);}
 static void error(ClientTransport c,String name,String code)throws Exception{try{call(c,name,new JsonObject());throw new AssertionError("Expected error");}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals(code),code);}}
 public static void main(String[]args)throws Exception{var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var dispatcher=AccountHandlers.install(new Dispatcher(new SessionRegistry(),id->false),db);AdminHandlers.install(dispatcher,db);var listener=TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0);var trusted=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
 try(var server=new ChatServer(listener,dispatcher,new ChatServer.Settings(4,32,8,64,90000,5000))){server.start();try(var admin=new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,8000,30000,64,64);var user=new ClientTransport(TLSUtil.connect(trusted,"localhost",server.port(),5000),Runnable::run,8000,30000,64,64)){
  error(user,"ADMIN.USERS.LIST","UNAUTHENTICATED");call(admin,"AUTH.LOGIN",login("admin"));var u=call(user,"AUTH.LOGIN",login("other.demo"));error(user,"ADMIN.USERS.LIST","FORBIDDEN");var rows=call(admin,"ADMIN.USERS.LIST",new JsonObject()).getAsJsonArray("items");check(rows.size()>0&&!rows.get(0).getAsJsonObject().has("passwordHash"),"safe payload");var revoked=new CompletableFuture<JsonObject>();user.subscribe("SESSION.REVOKED",revoked::complete);JsonObject p=new JsonObject();p.addProperty("targetUserId",u.getAsJsonObject("user").get("userId").getAsInt());p.addProperty("state","LOCKED");check(call(admin,"ADMIN.USERS.SET_STATE",p).getAsJsonObject("user").get("status").getAsString().equals("LOCKED"),"state committed");check(revoked.get(5,TimeUnit.SECONDS).has("reason"),"post-commit revoke event");error(user,"ADMIN.USERS.LIST","UNAUTHENTICATED");}}
 System.out.println("PASS AdminNetworkCheck: "+checks+" checks");}
}
