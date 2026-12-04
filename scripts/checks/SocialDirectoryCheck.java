import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.models.SocialDirectory.*;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** S01: fresh PG16/TLS; fixtures are isolated by username, never a personal database. */
public final class SocialDirectoryCheck {
    private static int checks;
    private static JdbcDatabase db;
    private static SocialDirectoryService service;
    private static final Map<String,Integer> ids = new LinkedHashMap<>();
    private static void check(boolean ok,String why) { checks++; if(!ok) throw new AssertionError(why); }
    private static int id(String key) { return ids.get(key); }
    private static JsonObject payload(Object... pairs) {
        var p = new JsonObject();
        for(int i=0;i<pairs.length;i+=2) {
            String key=(String)pairs[i];Object value=pairs[i+1];
            if(value instanceof Number n)p.addProperty(key,n);
            else if(value instanceof Boolean b)p.addProperty(key,b);
            else p.addProperty(key,(String)value);
        }
        return p;
    }
    private static void execute(String sql,Object... args)throws Exception {
        try(var c=db.openConnection();var s=c.prepareStatement(sql)) {
            for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]); s.executeUpdate();
        }
    }
    private static void fixture()throws Exception {
        for(String name:List.of("actor","other","friend-online","friend-offline","locked","deleted","blocks-me","blocked-by-me","incoming","outgoing","stranger","literal","stale","third-incoming","third-recipient")) {
            try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO users(username,password_hash,full_name,email) SELECT ?,password_hash,?,? FROM users WHERE username='admin' RETURNING user_id")) {
                s.setString(1,"social100."+name); s.setString(2,name.equals("literal")?"A_% Nguyễn O'Neil":"Nguyễn "+name);
                s.setString(3,"social100."+name+"@example.test");
                try(var r=s.executeQuery()){check(r.next(),"Fixture inserted");ids.put(name,r.getInt(1));}
            }
        }
        for(String friend:List.of("friend-online","friend-offline","locked","deleted","blocks-me","blocked-by-me","stale")) relation("actor",friend,"ACCEPTED","actor");
        relation("actor","incoming","PENDING","incoming");relation("actor","outgoing","PENDING","actor");
        relation("third-incoming","third-recipient","PENDING","third-incoming");
        execute("UPDATE users SET status='LOCKED' WHERE user_id=?",id("locked"));
        execute("UPDATE users SET deleted_at=now() WHERE user_id=?",id("deleted"));
        // Intentionally retain friendships, proving visibility is safe even with legacy inconsistent rows.
        execute("INSERT INTO user_blocks(blocker_id,blocked_id) VALUES(?,?),(?,?)",id("blocks-me"),id("actor"),id("actor"),id("blocked-by-me"));
    }
    private static void relation(String a,String b,String status,String requester)throws Exception {
        execute("INSERT INTO friendships(user_id1,user_id2,requested_by,status) VALUES(?,?,?,?)",Math.min(id(a),id(b)),Math.max(id(a),id(b)),id(requester),status);
    }
    private static Page list(Kind kind,String query,boolean online,String cursor,int size)throws Exception {
        return service.list(id("actor"),1,kind,query,online,cursor,size,Map.of());
    }
    private static Set<Integer> users(Page page) {
        Set<Integer> result=new HashSet<>();for(var user:page.items())result.add(user.userId());return result;
    }
    private static void invalid(Kind kind,String query,boolean online,String cursor,int size)throws Exception {
        try { list(kind,query,online,cursor,size);throw new AssertionError("Expected validation"); }
        catch(SocialDirectoryException e){check(e.code()==SocialDirectoryException.Code.VALIDATION_ERROR,"Safe validation code");}
    }
    private static void serviceChecks()throws Exception {
        var all=list(Kind.USERS,"social100.",false,null,100);var seen=users(all);
        check(all.items().size()==11&&all.nextCursor()==null,"Self, deleted and both block directions excluded");
        for(String hidden:List.of("actor","deleted","blocks-me","blocked-by-me"))check(!seen.contains(id(hidden)),"Hidden "+hidden);
        var friends=list(Kind.FRIENDS,null,false,null,100);
        check(users(friends).equals(Set.of(id("friend-online"),id("friend-offline"),id("locked"),id("stale"))),"Only accepted visible friends; LOCKED remains a friend");
        check(friends.items().stream().allMatch(u->u.relationship().equals("FRIEND")&&u.friendshipId()!=null&&!u.online()),"Friend IDs and offline snapshot");
        var pending=list(Kind.REQUESTS,null,false,null,100);
        check(users(pending).equals(Set.of(id("incoming")))&&pending.items().getFirst().relationship().equals("PENDING_IN"),"Only incoming pending for actor, no third-party/outgoing");
        for(var user:all.items())if(user.userId()==id("outgoing"))check(user.relationship().equals("PENDING_OUT"),"Outgoing metadata on search");
        check(list(Kind.USERS,"SOCIAL100.FRIEND",false,null,100).items().size()==2,"Case-insensitive username substring");
        check(list(Kind.USERS,"Nguyễn",false,null,100).items().size()==11,"Vietnamese full name substring");
        check(users(list(Kind.USERS,"_%",false,null,100)).equals(Set.of(id("literal"))),"Percent/underscore are literal text");
        check(list(Kind.USERS,"' OR TRUE --",false,null,100).items().isEmpty(),"SQL payload is literal");
        Set<Integer> paged=new LinkedHashSet<>();String cursor=null;int previous=0;
        do {
            var page=list(Kind.USERS,"social100.",false,cursor,3);
            check(page.hasMore()==(page.nextCursor()!=null),"hasMore matches cursor on each page");
            for(var user:page.items()){check(user.userId()>previous&&paged.add(user.userId()),"Keyset increases without duplicate");previous=user.userId();}
            cursor=page.nextCursor();
            if(cursor!=null) {
                invalid(Kind.FRIENDS,"social100.",false,cursor,3);
                invalid(Kind.USERS,"different",false,cursor,3);
                try { service.list(id("other"),1,Kind.USERS,"social100.",false,cursor,3,Map.of());throw new AssertionError("Cursor actor"); }
                catch(SocialDirectoryException e){check(e.code()==SocialDirectoryException.Code.VALIDATION_ERROR,"Cursor scoped to actor");}
            }
            execute("UPDATE users SET full_name='Renamed friend' WHERE user_id=?",id("friend-offline"));
        }while(cursor!=null);
        check(paged.equals(seen),"All visible results traversed despite display-name change");
        invalid(Kind.USERS,"x".repeat(101),false,null,50);invalid(Kind.USERS,"x\u0000",false,null,50);
        invalid(Kind.USERS,"x\uD800",false,null,50);invalid(Kind.USERS,null,false,"bad!",50);
        invalid(Kind.USERS,null,false,"x".repeat(1025),50);invalid(Kind.USERS,null,false,"",50);
        invalid(Kind.USERS,null,false,null,0);invalid(Kind.USERS,null,false,null,101);invalid(Kind.USERS,null,true,null,10);
        var online=service.list(id("actor"),1,Kind.FRIENDS,null,true,null,1,Map.of(id("friend-online"),Set.of(1L),id("locked"),Set.of(2L),id("stale"),Set.of(99L)));
        check(users(online).equals(Set.of(id("friend-online")))&&online.nextCursor()==null,"Online filter before LIMIT, only current ACTIVE proof");
        try { service.list(id("actor"),99,Kind.USERS,null,false,null,10,Map.of());throw new AssertionError("Stale actor"); }
        catch(SocialDirectoryException e){check(e.code()==SocialDirectoryException.Code.SESSION_REVOKED,"Service rechecks version inside transaction");}
    }
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(15,TimeUnit.SECONDS);}
    private static void error(ClientTransport c,String action,JsonObject p,String code)throws Exception {
        try { call(c,action,p);throw new AssertionError("Expected "+code); }
        catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError,"Typed remote error");check(((ClientTransport.RemoteError)e.getCause()).code().equals(code),"Expected "+code);}
    }
    private static void login(ClientTransport c,String key)throws Exception {
        call(c,"AUTH.LOGIN",payload("username","social100."+key,"password","DemoV1!2026"));
    }
    private static Set<Integer> items(JsonObject page) {
        Set<Integer> result=new HashSet<>();for(var v:page.getAsJsonArray("items"))result.add(v.getAsJsonObject().get("userId").getAsInt());return result;
    }
    private static boolean onlineOf(JsonObject page,int id) {
        for(var value:page.getAsJsonArray("items")) {
            var user=value.getAsJsonObject();if(user.get("userId").getAsInt()==id)return user.get("online").getAsBoolean();
        }
        throw new AssertionError("Missing expected visible user "+id);
    }
    private static ClientTransport client(javax.net.ssl.SSLContext trust,int port)throws Exception {
        return new ClientTransport(TLSUtil.connect(trust,"localhost",port,5000),Runnable::run,12000,30000,64,64);
    }
    private static void await(BooleanSupplier ready)throws Exception {
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);while(!ready.getAsBoolean()&&System.nanoTime()<until)Thread.sleep(10);check(ready.getAsBoolean(),"Connection cleanup completed");
    }
    private static void networkChecks()throws Exception {
        var registry=new SessionRegistry();var d=AccountHandlers.install(new Dispatcher(registry,a->false),db);SocialDirectoryHandlers.install(d,db);
        var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0),d,new ChatServer.Settings(4,32,8,64,90000,5000))) {
            server.start();
            try(var actor=client(trust,server.port());var friend=client(trust,server.port());var second=client(trust,server.port());var stranger=client(trust,server.port());var stale=client(trust,server.port())) {
                for(String action:List.of("USERS.SEARCH","FRIENDS.LIST","FRIEND_REQUESTS.LIST"))error(actor,action,null,"UNAUTHENTICATED");
                login(actor,"actor");login(friend,"friend-online");login(second,"friend-online");login(stranger,"other");login(stale,"stale");
                try(var incoming=client(trust,server.port());var outgoing=client(trust,server.port())) {
                    login(incoming,"incoming");login(outgoing,"outgoing");
                    var search=call(actor,"USERS.SEARCH",payload("query","social100."));
                    check(onlineOf(search,id("friend-online")),"Accepted friend can see online");
                    for(String hidden:List.of("other","incoming","outgoing"))
                        check(!onlineOf(search,id(hidden)),"Live stranger/pending proof does not disclose online: "+hidden);
                    check(!onlineOf(call(actor,"FRIEND_REQUESTS.LIST",null),id("incoming")),"Pending inbox never reveals live sender presence");
                    execute("UPDATE friendships SET status='ACCEPTED' WHERE user_id1=? AND user_id2=?",Math.min(id("actor"),id("incoming")),Math.max(id("actor"),id("incoming")));
                    check(onlineOf(call(actor,"USERS.SEARCH",payload("query","social100.incoming")),id("incoming")),"Presence becomes visible only after friendship accepted");
                    execute("DELETE FROM friendships WHERE user_id1=? AND user_id2=?",Math.min(id("actor"),id("incoming")),Math.max(id("actor"),id("incoming")));
                    check(!onlineOf(call(actor,"USERS.SEARCH",payload("query","social100.incoming")),id("incoming")),"Unfriend hides presence while peer remains logged in");
                    relation("actor","incoming","PENDING","incoming");
                }
                for(String action:List.of("USERS.SEARCH","FRIENDS.LIST","FRIEND_REQUESTS.LIST")) {
                    for(String field:List.of("actorId","userId","targetUserId","role","authVersion"))error(actor,action,payload(field,1),"VALIDATION_ERROR");
                    error(actor,action,payload("query",2),"VALIDATION_ERROR");error(actor,action,payload("cursor",true),"VALIDATION_ERROR");
                    for(var wrong:List.of(new JsonPrimitive("2"),new JsonPrimitive(1.5),new JsonPrimitive(-1),new JsonPrimitive(101),JsonNull.INSTANCE)) {
                        var p=new JsonObject();p.add("pageSize",wrong);error(actor,action,p,"VALIDATION_ERROR");
                    }
                }
                error(actor,"USERS.SEARCH",payload("onlineOnly",false),"VALIDATION_ERROR");
                error(actor,"FRIENDS.LIST",payload("onlineOnly","true"),"VALIDATION_ERROR");
                var page=call(actor,"USERS.SEARCH",payload("query","social100.","pageSize",2));
                check(page.keySet().equals(Set.of("items","hasMore","nextCursor"))&&page.get("hasMore").getAsBoolean(),"Wire paging matches common contract");
                check(!page.get("nextCursor").isJsonNull(),"Wire cursor available");
                error(stranger,"USERS.SEARCH",payload("query","social100.","pageSize",2,"cursor",page.get("nextCursor").getAsString()),"VALIDATION_ERROR");
                for(var entry:page.getAsJsonArray("items"))check(entry.getAsJsonObject().keySet().equals(Set.of("userId","username","fullName","friendshipId","relationship","online")),"Strict public field allowlist");
                check(items(call(actor,"FRIEND_REQUESTS.LIST",null)).equals(Set.of(id("incoming"))),"TLS incoming actor scope");
                execute("UPDATE users SET role='ADMIN' WHERE user_id=?",id("stale"));
                var online=payload("onlineOnly",true,"pageSize",1);
                check(items(call(actor,"FRIENDS.LIST",online)).equals(Set.of(id("friend-online"))),"Stale but registered proof is not online");
                call(friend,"AUTH.LOGOUT",null);
                check(items(call(actor,"FRIENDS.LIST",online)).equals(Set.of(id("friend-online"))),"One remaining socket keeps friend online");
                second.close();await(()->!registry.isOnline(id("friend-online")));
                check(items(call(actor,"FRIENDS.LIST",online)).isEmpty(),"Last socket loss changes next read to offline");
                check(items(call(actor,"FRIENDS.LIST",null)).contains(id("locked")),"Locked friend remains listed");
                execute("INSERT INTO user_blocks(blocker_id,blocked_id) VALUES(?,?)",id("incoming"),id("actor"));
                check(items(call(actor,"FRIEND_REQUESTS.LIST",null)).isEmpty(),"Fresh reads reapply changed block predicate");
                try(var blocker=db.openConnection();var s=blocker.prepareStatement("SELECT user_id FROM users WHERE user_id=? FOR UPDATE")) {
                    blocker.setAutoCommit(false);s.setInt(1,id("actor"));try(var r=s.executeQuery()){r.next();}
                    var pending=actor.request("USERS.SEARCH",null);
                    long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);boolean waiting=false;
                    while(System.nanoTime()<until) {
                        try(var probe=blocker.createStatement();var r=probe.executeQuery("SELECT EXISTS(SELECT 1 FROM pg_locks WHERE NOT granted AND pid<>pg_backend_pid() AND pg_backend_pid()=ANY(pg_blocking_pids(pid)))")) {
                            r.next();waiting=r.getBoolean(1);
                        }
                        if(waiting)break;Thread.sleep(10);
                    }
                    check(waiting&&!pending.isDone(),"Directory waits for actor lock after dispatcher guard");
                    try(var update=blocker.prepareStatement("UPDATE users SET status='LOCKED' WHERE user_id=?")){update.setInt(1,id("actor"));update.executeUpdate();}
                    blocker.commit();
                    try {pending.get(10,TimeUnit.SECONDS);throw new AssertionError("Expected raced revoke");}
                    catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals("SESSION_REVOKED"),"Service denies actor locked while waiting");}
                }
                check(!registry.isOnline(id("actor")),"DB guard removes revoked actor");
            }
        }
    }
    public static void main(String[]args)throws Exception {
        try {
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            service=new SocialDirectoryService(db);fixture();serviceChecks();networkChecks();
            System.out.println("PASS SocialDirectoryCheck: "+checks+" checks");
        }catch(Throwable e){e.printStackTrace();System.exit(1);}
    }
}
