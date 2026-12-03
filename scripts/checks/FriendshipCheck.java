import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.dao.FriendshipDao;
import com.group14.server.models.FriendshipChange;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.*;
import com.group14.server.services.account.AccountAccessService;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

/** S02: real PG16/TLS, exact DB lock barriers, deferred-commit rollback and event checks. */
public final class FriendshipCheck {
    private static JdbcDatabase db;
    private static FriendshipService service;
    private static final FriendshipDao dao=new FriendshipDao();
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static int create(String name)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO users(username,password_hash,full_name,email) SELECT ?,password_hash,?,? FROM users WHERE username='admin' RETURNING user_id")){
            s.setString(1,"friend101."+name);s.setString(2,"Friendship "+name);s.setString(3,"friend101."+name+"@example.test");
            try(var r=s.executeQuery()){if(!r.next())throw new AssertionError("Missing seed admin");return r.getInt(1);}
        }
    }
    private static void sql(String text,Object...args)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement(text)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.execute();}
    }
    private static FriendshipDao.Relation row(int a,int b)throws Exception{
        try(var c=db.openConnection()){return dao.pair(c,a,b);}
    }
    @FunctionalInterface private interface Work {FriendshipChange run()throws Exception;}
    private static void failure(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("Expected "+code);}catch(FriendshipException e){check(e.code().name().equals(code),"Expected "+code+", got "+e.code());}
    }
    private static Object attempt(Work work)throws Exception{try{return work.run();}catch(FriendshipException e){return e.code().name();}}
    private static void flows()throws Exception{
        int a=create("flow-a"),b=create("flow-b"),outsider=create("flow-outsider");
        var sent=service.send(a,1,b);int id=sent.friendshipId();
        check(sent.changed()&&sent.relationship().equals("PENDING_OUT"),"Send creates pending");
        check(!service.send(a,1,b).changed()&&service.send(a,1,b).friendshipId()==id,"Send retry preserves same request");
        var reverse=service.send(b,1,a);check(!reverse.changed()&&reverse.relationship().equals("PENDING_IN")&&row(a,b).status().equals("PENDING"),"Crossed send never auto-accepts");
        failure("FORBIDDEN",()->service.accept(outsider,1,id));failure("FORBIDDEN",()->service.reject(outsider,1,id));
        failure("FORBIDDEN",()->service.accept(a,1,id));failure("FORBIDDEN",()->service.reject(a,1,id));
        check(service.accept(b,1,id).changed()&&row(a,b).status().equals("ACCEPTED"),"Recipient accepts");
        check(!service.accept(b,1,id).changed()&&!service.send(a,1,b).changed(),"Accept/send existing friend are no-ops");
        failure("CONFLICT",()->service.reject(b,1,id));
        check(service.remove(b,1,a).changed()&&row(a,b)==null,"Either endpoint removes friend");
        check(!service.remove(a,1,b).changed(),"Repeated remove no-op");
        var newer=service.send(a,1,b);check(newer.friendshipId()!=id,"New invitation has new identity");
        check(!service.remove(b,1,a).changed()&&row(a,b).id()==newer.friendshipId(),"Remove retry preserves newer pending invitation");
        check(!service.reject(b,1,id).changed()&&row(a,b).id()==newer.friendshipId(),"Reject old ID never deletes new invitation");
        failure("NOT_FOUND",()->service.accept(b,1,id));
        check(service.reject(b,1,newer.friendshipId()).changed()&&row(a,b)==null,"Recipient rejects pending");
        check(!service.reject(b,1,newer.friendshipId()).changed(),"Repeated reject no-op");
        failure("VALIDATION_ERROR",()->service.send(a,1,a));failure("VALIDATION_ERROR",()->service.remove(a,1,0));failure("VALIDATION_ERROR",()->service.accept(a,1,-1));
        failure("SESSION_REVOKED",()->service.send(a,99,b));
        failure("FORBIDDEN",()->service.send(a,1,Integer.MAX_VALUE));check(!service.remove(a,1,Integer.MAX_VALUE).changed(),"Missing target cannot leave a friendship");
        sql("INSERT INTO user_blocks(blocker_id,blocked_id) VALUES(?,?)",a,b);failure("FORBIDDEN",()->service.send(a,1,b));failure("FORBIDDEN",()->service.send(b,1,a));
        sql("DELETE FROM user_blocks WHERE blocker_id=? AND blocked_id=?",a,b);
        var pending=service.send(a,1,b);
        sql("UPDATE users SET status='LOCKED' WHERE user_id=?",a);
        failure("FORBIDDEN",()->service.send(b,1,a));
        failure("FORBIDDEN",()->service.accept(b,1,pending.friendshipId()));check(service.reject(b,1,pending.friendshipId()).changed(),"Reject can clean up a locked peer's invitation");
        sql("UPDATE users SET status='ACTIVE' WHERE user_id=?",a);
        var next=service.send(a,3,b);service.accept(b,1,next.friendshipId());
        sql("UPDATE users SET deleted_at=now() WHERE user_id=?",a);
        check(service.remove(b,1,a).changed(),"Can remove a soft-deleted peer");failure("FORBIDDEN",()->service.send(b,1,a));
    }
    private static void lock(Connection c,int a,int b)throws Exception{
        c.setAutoCommit(false);
        try(var s=c.prepareStatement("SELECT user_id FROM users WHERE user_id IN(?,?) ORDER BY user_id FOR UPDATE")){s.setInt(1,a);s.setInt(2,b);try(var r=s.executeQuery()){while(r.next()){} }}
    }
    private static void waiters(Connection blocker,int count)throws Exception{
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);int actual=0;
        while(System.nanoTime()<until){
            // Row-lock waiters can queue behind each other, not directly behind the owner.
            // pg_locks is live; pg_stat_activity may retain a transaction snapshot missing new backends.
            try(var s=blocker.createStatement();var r=s.executeQuery("WITH RECURSIVE waiting(pid) AS (SELECT DISTINCT pid FROM pg_locks WHERE NOT granted AND pid<>pg_backend_pid() AND pg_backend_pid()=ANY(pg_blocking_pids(pid)) UNION SELECT l.pid FROM pg_locks l JOIN waiting w ON w.pid=ANY(pg_blocking_pids(l.pid)) WHERE NOT l.granted) SELECT count(*) FROM waiting")){r.next();actual=r.getInt(1);}
            if(actual>=count)break;Thread.sleep(10);
        }
        check(actual>=count,"Operations reached exact DB lock barrier: "+count);
    }
    private static void races()throws Exception{
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()){
            int a=create("race-a"),b=create("race-b");
            try(var blocker=db.openConnection()){
                lock(blocker,a,b);
                var first=executor.submit(()->service.send(a,1,b));var second=executor.submit(()->service.send(b,1,a));
                waiters(blocker,2);blocker.commit();
                var x=first.get(15,TimeUnit.SECONDS);var y=second.get(15,TimeUnit.SECONDS);
                check(x.friendshipId().equals(y.friendshipId())&&x.changed()!=y.changed(),"Opposite sends create exactly one request");
                var current=row(a,b);check(current.status().equals("PENDING"),"Race does not silently accept");
                int receiver=current.requestedBy()==a?b:a;
                lock(blocker,a,b);
                var accept1=executor.submit(()->service.accept(receiver,1,current.id()));var accept2=executor.submit(()->service.accept(receiver,1,current.id()));
                waiters(blocker,2);blocker.commit();
                check(accept1.get(15,TimeUnit.SECONDS).changed()!=accept2.get(15,TimeUnit.SECONDS).changed(),"Concurrent accept changes once");
                check(row(a,b).status().equals("ACCEPTED"),"Accepted final state");
            }
            for(int iteration=0;iteration<3;iteration++){
                int x=create("decision-a"+iteration),y=create("decision-b"+iteration);int id=service.send(x,1,y).friendshipId();
                try(var blocker=db.openConnection()){
                    lock(blocker,x,y);
                    var accept=executor.submit(()->attempt(()->service.accept(y,1,id)));var reject=executor.submit(()->attempt(()->service.reject(y,1,id)));
                    waiters(blocker,2);blocker.commit();var av=accept.get(15,TimeUnit.SECONDS);var rv=reject.get(15,TimeUnit.SECONDS);var state=row(x,y);
                    check(state==null?av.equals("NOT_FOUND")&&rv instanceof FriendshipChange:state.status().equals("ACCEPTED")&&av instanceof FriendshipChange&&rv.equals("CONFLICT"),"Accept/reject serialize to one valid decision");
                }
            }
            int x=create("block-a"),y=create("block-b");
            try(var blocker=db.openConnection()){
                lock(blocker,x,y);var send=executor.submit(()->attempt(()->service.send(x,1,y)));waiters(blocker,1);
                try(var s=blocker.prepareStatement("SELECT block_user(?,?)")){s.setInt(1,y);s.setInt(2,x);s.execute();}blocker.commit();
                check(send.get(15,TimeUnit.SECONDS).equals("FORBIDDEN")&&row(x,y)==null,"Block commits before send: no pending row");
            }
            sql("DELETE FROM user_blocks WHERE blocker_id=? AND blocked_id=?",y,x);int old=service.send(x,1,y).friendshipId();
            try(var blocker=db.openConnection()){
                lock(blocker,x,y);var accept=executor.submit(()->attempt(()->service.accept(y,1,old)));waiters(blocker,1);
                try(var s=blocker.prepareStatement("SELECT block_user(?,?)")){s.setInt(1,x);s.setInt(2,y);s.execute();}blocker.commit();
                check(accept.get(15,TimeUnit.SECONDS).equals("NOT_FOUND")&&row(x,y)==null,"Block deleting pending wins over stale accept");
            }
            sql("DELETE FROM user_blocks WHERE blocker_id=? AND blocked_id=?",x,y);int previous=service.send(x,1,y).friendshipId();
            try(var blocker=db.openConnection()){
                lock(blocker,x,y);var accept=executor.submit(()->attempt(()->service.accept(y,1,previous)));waiters(blocker,1);
                try(var s=blocker.prepareStatement("DELETE FROM friendships WHERE id=?")){s.setInt(1,previous);s.executeUpdate();}
                dao.create(blocker,x,y);blocker.commit();
                check(accept.get(15,TimeUnit.SECONDS).equals("NOT_FOUND")&&row(x,y).status().equals("PENDING")&&row(x,y).id()!=previous,"Hint re-read cannot accept a replacement invitation");
            }
            int sa=create("state-a"),sb=create("state-b");
            try(var blocker=db.openConnection()){
                lock(blocker,sa,sb);var pending=executor.submit(()->attempt(()->service.send(sa,1,sb)));waiters(blocker,1);
                try(var s=blocker.prepareStatement("UPDATE users SET status='LOCKED' WHERE user_id=?")){s.setInt(1,sb);s.executeUpdate();}blocker.commit();
                check(pending.get(15,TimeUnit.SECONDS).equals("FORBIDDEN")&&row(sa,sb)==null,"Target availability rechecked after row lock");
            }
        }
    }
    private static JsonObject p(String key,int value){var p=new JsonObject();p.addProperty(key,value);return p;}
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(20,TimeUnit.SECONDS);}
    private static void error(ClientTransport c,String action,JsonObject p,String code)throws Exception{
        try{call(c,action,p);throw new AssertionError("Expected "+code);}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals(code),"Expected remote "+code);}
    }
    private static ClientTransport client(javax.net.ssl.SSLContext trust,int port)throws Exception{return new ClientTransport(TLSUtil.connect(trust,"localhost",port,5000),Runnable::run,18000,30000,64,64);}
    private static void login(ClientTransport c,String name)throws Exception{var p=new JsonObject();p.addProperty("username","friend101."+name);p.addProperty("password","DemoV1!2026");call(c,"AUTH.LOGIN",p);}
    private static void event(BlockingQueue<JsonObject> events,int peer)throws Exception{
        var value=events.poll(5,TimeUnit.SECONDS);check(value!=null&&value.keySet().equals(Set.of("peerUserId","relationState"))&&value.get("peerUserId").getAsInt()==peer&&value.get("relationState").getAsString().equals("REFRESH_REQUIRED"),"Scoped refresh event");
    }
    private static void network()throws Exception{
        int a=create("net-a"),b=create("net-b"),outsider=create("net-other");var registry=new SessionRegistry();
        var dispatcher=AccountHandlers.install(new Dispatcher(registry,id->false),db);FriendshipHandlers.install(dispatcher,db);SocialDirectoryHandlers.install(dispatcher,db);
        var failNotification=new AtomicBoolean();var access=new AccountAccessService(db);
        dispatcher.withSessionCheck(c->{if(failNotification.get()&&Integer.valueOf(b).equals(c.userId()))throw new SQLException("Notification guard fixture");return access.isValid(c.userId(),c.role(),c.authVersion());});
        dispatcher.on("SYSTEM.PING",(c,p)->new JsonObject());
        var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0),dispatcher,new ChatServer.Settings(6,64,8,128,90000,5000))){
            server.start();
            try(var ac=client(trust,server.port());var bc=client(trust,server.port());var b2=client(trust,server.port());var oc=client(trust,server.port())){
                String[] actions={"FRIEND_REQUESTS.SEND","FRIEND_REQUESTS.ACCEPT","FRIEND_REQUESTS.REJECT","FRIENDS.REMOVE"};
                for(String action:actions)error(ac,action,null,"UNAUTHENTICATED");
                login(ac,"net-a");login(bc,"net-b");login(b2,"net-b");login(oc,"net-other");
                var ae=new LinkedBlockingQueue<JsonObject>();var be=new LinkedBlockingQueue<JsonObject>();var b2e=new LinkedBlockingQueue<JsonObject>();var unrelated=new AtomicInteger();
                ac.subscribe("FRIENDS.CHANGED",ae::add);bc.subscribe("FRIENDS.CHANGED",be::add);b2.subscribe("FRIENDS.CHANGED",b2e::add);oc.subscribe("FRIENDS.CHANGED",v->unrelated.incrementAndGet());
                for(String action:actions){
                    String field=action.endsWith("SEND")||action.endsWith("REMOVE")?"targetUserId":"friendshipId";
                    error(ac,action,new JsonObject(),"VALIDATION_ERROR");
                    for(JsonElement value:List.of(new JsonPrimitive("1"),new JsonPrimitive(1.5),new JsonPrimitive(0),new JsonPrimitive(-1),new JsonPrimitive(2147483648L),JsonNull.INSTANCE,new JsonArray())){
                        var payload=new JsonObject();payload.add(field,value);error(ac,action,payload,"VALIDATION_ERROR");
                    }
                    for(String extra:List.of("actorId","userId","role","authVersion")){var payload=p(field,b);payload.addProperty(extra,a);error(ac,action,payload,"VALIDATION_ERROR");}
                }
                sql("CREATE TABLE friendship_test_mode(mode text NOT NULL)");sql("INSERT INTO friendship_test_mode VALUES('NONE')");
                sql("CREATE FUNCTION friendship_commit_fixture() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF (SELECT mode FROM friendship_test_mode)='FAIL' THEN RAISE EXCEPTION 'friendship commit fixture' USING ERRCODE='42501'; ELSIF (SELECT mode FROM friendship_test_mode)='WAIT' THEN PERFORM pg_advisory_xact_lock(10120261203); END IF; RETURN NULL; END $$");
                sql("CREATE CONSTRAINT TRIGGER friendship_commit_fixture AFTER INSERT OR UPDATE OR DELETE ON friendships DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION friendship_commit_fixture()");
                try{
                    sql("UPDATE friendship_test_mode SET mode='WAIT'");
                    try(var blocker=db.openConnection();var s=blocker.createStatement()){
                        s.execute("SELECT pg_advisory_lock(10120261203)");
                        var pending=ac.request("FRIEND_REQUESTS.SEND",p("targetUserId",b));waiters(blocker,1);
                        check(!pending.isDone()&&ae.isEmpty()&&be.isEmpty()&&b2e.isEmpty(),"No ACK/event before deferred commit releases");
                        s.execute("SELECT pg_advisory_unlock(10120261203)");
                        var response=pending.get(15,TimeUnit.SECONDS);check(response.keySet().equals(Set.of("friendshipId","relationship","changed"))&&response.get("changed").getAsBoolean(),"Public mutation response allowlist");
                    }
                    sql("UPDATE friendship_test_mode SET mode='NONE'");event(ae,b);event(be,a);event(b2e,a);check(row(a,b).status().equals("PENDING"),"Event observes committed pending");
                    int id=row(a,b).id();error(oc,"FRIEND_REQUESTS.ACCEPT",p("friendshipId",id),"FORBIDDEN");error(ac,"FRIEND_REQUESTS.REJECT",p("friendshipId",id),"FORBIDDEN");
                    check(!call(bc,"FRIEND_REQUESTS.SEND",p("targetUserId",a)).get("changed").getAsBoolean()&&ae.isEmpty()&&be.isEmpty()&&b2e.isEmpty(),"Crossed retry emits no duplicate event");
                    check(call(bc,"FRIEND_REQUESTS.ACCEPT",p("friendshipId",id)).get("relationship").getAsString().equals("FRIEND"),"TLS recipient accepts");event(ae,b);event(be,a);event(b2e,a);
                    check(call(ac,"FRIENDS.LIST",null).getAsJsonArray("items").size()==1,"S01 reads committed friendship");
                    call(oc,"FRIENDS.REMOVE",p("targetUserId",b));
                    check(row(a,b).status().equals("ACCEPTED")&&ae.isEmpty()&&be.isEmpty()&&b2e.isEmpty(),"Third-party remove cannot delete another pair");
                    call(ac,"FRIENDS.REMOVE",p("targetUserId",b));event(ae,b);event(be,a);event(b2e,a);check(row(a,b)==null,"TLS removes friendship");
                    for(String action:actions){
                        sql("UPDATE friendship_test_mode SET mode='NONE'");sql("DELETE FROM friendships WHERE user_id1=? AND user_id2=?",Math.min(a,b),Math.max(a,b));
                        int request=0;if(!action.endsWith("SEND")){request=service.send(a,1,b).friendshipId();if(action.endsWith("REMOVE"))service.accept(b,1,request);}
                        var before=row(a,b);sql("UPDATE friendship_test_mode SET mode='FAIL'");
                        error(action.endsWith("ACCEPT")||action.endsWith("REJECT")?bc:ac,action,p(action.endsWith("SEND")||action.endsWith("REMOVE")?"targetUserId":"friendshipId",action.endsWith("SEND")||action.endsWith("REMOVE")?b:request),"DEPENDENCY_UNAVAILABLE");
                        check(Objects.equals(row(a,b),before)&&ae.isEmpty()&&be.isEmpty()&&b2e.isEmpty(),"Commit failure rolls back "+action+" without event");
                    }
                }finally{sql("UPDATE friendship_test_mode SET mode='NONE'");sql("DROP TRIGGER friendship_commit_fixture ON friendships");sql("DROP FUNCTION friendship_commit_fixture()");sql("DROP TABLE friendship_test_mode");}
                call(b2,"AUTH.LOGOUT",null);login(b2,"net-other");
                sql("UPDATE users SET role='ADMIN' WHERE user_id=?",b);
                call(ac,"FRIENDS.REMOVE",p("targetUserId",b));event(ae,b);
                call(bc,"SYSTEM.PING",null);call(b2,"SYSTEM.PING",null);call(oc,"SYSTEM.PING",null);
                check(be.isEmpty()&&b2e.isEmpty()&&unrelated.get()==0,"No event to stale proof, switched account or unrelated user");
                failNotification.set(true);
                check(call(ac,"FRIEND_REQUESTS.SEND",p("targetUserId",b)).get("changed").getAsBoolean()&&row(a,b).status().equals("PENDING"),"Notification DB failure does not falsely fail committed mutation");
                event(ae,b);failNotification.set(false);
                try(var blocker=db.openConnection()){
                    lock(blocker,a,b);var pending=ac.request("FRIENDS.REMOVE",p("targetUserId",b));waiters(blocker,1);
                    try(var s=blocker.prepareStatement("UPDATE users SET status='LOCKED' WHERE user_id=?")){s.setInt(1,a);s.executeUpdate();}blocker.commit();
                    try{pending.get(10,TimeUnit.SECONDS);throw new AssertionError("Expected revoked actor");}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals("SESSION_REVOKED"),"Actor rechecked inside mutation transaction");}
                }
                check(!registry.isOnline(a),"Revoked actor detached");
            }
        }
    }
    public static void main(String[]args)throws Exception{
        try{db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));service=new FriendshipService(db);flows();races();network();System.out.println("PASS FriendshipCheck: "+checks+" checks");}
        catch(Throwable e){e.printStackTrace();System.exit(1);}
    }
}
