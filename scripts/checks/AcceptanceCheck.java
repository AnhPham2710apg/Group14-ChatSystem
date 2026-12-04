import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Production dispatcher assembly over TLS/PG16; only mail and LLM are test doubles. */
public final class AcceptanceCheck {
    private static int checks;
    private static final String OLD="AcceptanceOld!2026",NEXT="AcceptanceNew!2026";
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static JsonObject payload(Object...pairs){
        var p=new JsonObject();for(int i=0;i<pairs.length;i+=2){String key=(String)pairs[i];Object v=pairs[i+1];
            if(v instanceof Number n)p.addProperty(key,n);else if(v instanceof Boolean b)p.addProperty(key,b);else p.addProperty(key,(String)v);}
        return p;
    }
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(20,TimeUnit.SECONDS);}
    private static void login(ClientTransport c,String username,String password)throws Exception{call(c,"AUTH.LOGIN",payload("username",username,"password",password));}
    private static void denied(ClientTransport c,String action,JsonObject p,String...codes)throws Exception{
        try{call(c,action,p);throw new AssertionError("Expected denial for "+action);}
        catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&Set.of(codes).contains(r.code()),"Authoritative denial for "+action);}
    }
    private static ClientTransport client(int port)throws Exception{return new ClientTransport(TLSUtil.createSSLSocket("localhost",port),Runnable::run,20000,60000,64,64);}
    private static int register(JdbcDatabase db,String username)throws Exception{return new RegistrationService(db).register(new RegistrationRequest(username,OLD,"Acceptance "+username,username+"@example.test","",null,"OTHER"));}
    private static void event(BlockingQueue<JsonObject> queue,String reason)throws Exception{
        var p=queue.poll(10,TimeUnit.SECONDS);check(p!=null&&reason.equals(p.get("reason").getAsString()),"Session event "+reason);
    }
    private static void presence(BlockingQueue<JsonObject> queue,int user,boolean online)throws Exception{
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);boolean observed=false;
        while(System.nanoTime()<until){
            var p=queue.poll(100,TimeUnit.MILLISECONDS);
            if(p!=null&&p.get("userId").getAsInt()==user&&p.get("online").getAsBoolean()==online){observed=true;break;}
        }
        check(observed,"Friend presence="+online);
    }
    private static long conversation(JdbcDatabase db,int target,int friend)throws Exception{
        return db.inTransaction(c->{
            long id;
            try(var s=c.prepareStatement("INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',?,?) RETURNING conversation_id")){
                s.setInt(1,Math.min(target,friend));s.setInt(2,Math.max(target,friend));try(var r=s.executeQuery()){r.next();id=r.getLong(1);}
            }
            try(var s=c.prepareStatement("INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(?,?,1),(?,?,1)")){
                s.setLong(1,id);s.setInt(2,target);s.setLong(3,id);s.setInt(4,friend);s.executeUpdate();
            }
            return id;
        });
    }
    public static void main(String[]args)throws Exception{
        var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        int target=register(db,"acceptance.target"),friend=register(db,"acceptance.friend");register(db,"acceptance.other");
        var registry=new SessionRegistry();var mailed=new AtomicReference<String>();var mailCount=new AtomicInteger();
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        var dispatcher=ServerMain.createDispatcher(db,registry,(email,password)->{mailed.set(password);mailCount.incrementAndGet();},
            prompt->{entered.countDown();if(!release.await(20,TimeUnit.SECONDS))throw new AssertionError("Provider barrier");return "Late response";});
        try(var publisher=new PresencePublisher(dispatcher,db);var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();
            try(var admin=client(server.port());var a=client(server.port());var b=client(server.port());
                var viewer=client(server.port());var other=client(server.port());var reset=client(server.port())){
                login(admin,"admin","DemoV1!2026");login(a,"acceptance.target",OLD);login(b,"acceptance.target",OLD);
                login(viewer,"acceptance.friend",OLD);login(other,"acceptance.other",OLD);
                var revokedA=new LinkedBlockingQueue<JsonObject>();var revokedB=new LinkedBlockingQueue<JsonObject>();var online=new LinkedBlockingQueue<JsonObject>();
                try(var sa=a.subscribe("SESSION.REVOKED",revokedA::add);var sb=b.subscribe("SESSION.REVOKED",revokedB::add);
                    var sv=viewer.subscribe("PRESENCE.CHANGED",online::add)){
                    var invitation=call(a,"FRIEND_REQUESTS.SEND",payload("targetUserId",friend));
                    call(viewer,"FRIEND_REQUESTS.ACCEPT",payload("friendshipId",invitation.get("friendshipId").getAsInt()));
                    check(call(viewer,"FRIENDS.LIST",new JsonObject()).getAsJsonArray("items").get(0).getAsJsonObject().get("online").getAsBoolean(),"Integrated directory sees authenticated target");
                    check(call(reset,"AUTH.RESET_PASSWORD",payload("username","acceptance.target","email","acceptance.target@example.test")).get("accepted").getAsBoolean(),"Reset accepted through production dispatcher");
                    check(mailed.get()!=null&&mailCount.get()==1,"Injected mailer called once");
                    call(admin,"ADMIN.USERS.SET_PASSWORD",payload("targetUserId",target,"newPassword",NEXT));
                    event(revokedA,"PASSWORD_CHANGED");event(revokedB,"PASSWORD_CHANGED");presence(online,target,false);
                    denied(reset,"AUTH.LOGIN",payload("username","acceptance.target","password",mailed.get()),"INVALID_CREDENTIALS");
                    check(call(other,"FRIENDS.LIST",new JsonObject()).has("items"),"Unrelated authenticated user remains valid");
                    login(reset,"acceptance.target",NEXT);presence(online,target,true);
                    call(admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",target,"state","ACTIVE"));
                    check(call(reset,"ACCOUNT.GET",new JsonObject()).has("user"),"No-op unlock preserves the new session");
                    long conversation=conversation(db,target,friend);
                    var request=payload("conversationId",conversation,"draft","Please rewrite this","style","NEUTRAL","consent",true);request.add("contextMessageIds",new JsonArray());
                    var ai=reset.request("LLM.REWRITE",request);check(entered.await(10,TimeUnit.SECONDS),"Authorized request reached injected provider");
                    call(admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",target,"state","LOCKED"));presence(online,target,false);
                    release.countDown();
                    try{ai.get(10,TimeUnit.SECONDS);throw new AssertionError("Late AI response crossed revoked session");}
                    catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals("SESSION_REVOKED"),"Late AI result rejected after Admin commit");}
                    call(admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",target,"state","ACTIVE"));
                    denied(reset,"ACCOUNT.GET",new JsonObject(),"UNAUTHENTICATED","SESSION_REVOKED");
                    try(var fresh=client(server.port())){
                        login(fresh,"acceptance.target",NEXT);check(call(fresh,"ACCOUNT.GET",new JsonObject()).has("user"),"Fresh login works after unlock");
                        call(admin,"ADMIN.USERS.SET_STATE",payload("targetUserId",target,"state","DELETED"));
                        denied(fresh,"ACCOUNT.GET",new JsonObject(),"UNAUTHENTICATED","SESSION_REVOKED");
                    }
                    check(call(viewer,"FRIENDS.LIST",new JsonObject()).getAsJsonArray("items").isEmpty(),"Deleted account disappears from social query");
                    check(call(other,"ACCOUNT.GET",new JsonObject()).has("user"),"Other account still works after lock/unlock/delete");
                }
            }
        }finally{release.countDown();}
        System.out.println("PASS AcceptanceCheck: "+checks+" checks (production assembly; external dependencies doubled)");
    }
}
