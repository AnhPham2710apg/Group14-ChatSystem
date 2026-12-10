import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.dao.*;
import com.group14.server.models.BlockDirectory.*;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.social.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** S03: real PG16/TLS, ownership, atomic cleanup, both block directions and exact lock barriers. */
public final class BlockCheck {
    private static int checks;private static JdbcDatabase db;private static BlockService blocks;private static FriendshipService friends;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static int create(String name)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO users(username,password_hash,full_name,email) SELECT ?,password_hash,?,? FROM users WHERE username='admin' RETURNING user_id")){
            s.setString(1,"block102."+name);s.setString(2,"Block_% "+name);s.setString(3,"block102."+name+"@example.test");try(var r=s.executeQuery()){r.next();return r.getInt(1);}
        }
    }
    private static void sql(String text,Object...args)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(text)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.execute();}}
    private static boolean owned(int a,int b)throws Exception{try(var c=db.openConnection()){return new BlockDao().owned(c,a,b);}}
    private static boolean related(int a,int b)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement("SELECT 1 FROM friendships WHERE user_id1=? AND user_id2=?")){s.setInt(1,Math.min(a,b));s.setInt(2,Math.max(a,b));try(var r=s.executeQuery()){return r.next();}}}
    private static void legacy(int a,int b)throws Exception{sql("INSERT INTO friendships(user_id1,user_id2,requested_by,status) VALUES(?,?,?,'ACCEPTED')",Math.min(a,b),Math.max(a,b),a);}
    @FunctionalInterface private interface Work {Object run()throws Exception;}
    private static void fail(String code,Work work)throws Exception{try{work.run();throw new AssertionError("Expected "+code);}catch(BlockException e){check(e.code().name().equals(code),"Safe block error "+code);}}
    private static void friendshipBlocked(Work work)throws Exception{try{work.run();throw new AssertionError("Friendship must be denied");}catch(FriendshipException e){check(e.code()==FriendshipException.Code.FORBIDDEN,"Block prevents relationship mutation");}}
    private static Object attempt(Work work)throws Exception{try{return work.run();}catch(FriendshipException e){return e.code().name();}}
    private static Set<Integer> ids(Page page){Set<Integer> ids=new HashSet<>();for(var row:page.items())ids.add(row.userId());return ids;}
    private static void serviceChecks()throws Exception{
        int a=create("a"),b=create("b"),c=create("locked"),d=create("deleted"),e=create("extra");
        int invitation=friends.send(a,1,b).friendshipId();friends.accept(b,1,invitation);
        check(blocks.add(a,1,b).changed()&&owned(a,b)&&!related(a,b),"Block atomically removes accepted relation");
        check(!blocks.add(a,1,b).changed(),"Block retry is no-op");
        check(blocks.list(b,1,null,null,50).items().isEmpty(),"List does not reveal who blocked actor");
        friendshipBlocked(()->friends.send(a,1,b));friendshipBlocked(()->friends.send(b,1,a));
        check(blocks.add(b,1,a).changed()&&owned(a,b)&&owned(b,a),"Block directions independent");
        check(blocks.remove(a,1,b).changed()&&!owned(a,b)&&owned(b,a),"Unblock only actor direction");
        check(!blocks.remove(a,1,b).changed()&&owned(b,a),"Unblock retry cannot remove reverse block");
        blocks.remove(b,1,a);check(!related(a,b),"Unblock never restores friendship");
        int pending=friends.send(a,1,b).friendshipId();blocks.add(b,1,a);check(!related(a,b),"Block deletes pending too");
        friendshipBlocked(()->friends.send(a,1,b));blocks.remove(b,1,a);check(!related(a,b),"No invitation restored");
        blocks.add(a,1,b);legacy(a,b);check(blocks.add(a,1,b).changed()&&!related(a,b),"Repeated block cleans inconsistent legacy relation");
        legacy(a,b);blocks.remove(a,1,b);check(!related(a,b),"Unblock also prevents legacy relationship revival");
        sql("UPDATE users SET status='LOCKED' WHERE user_id=?",c);sql("UPDATE users SET deleted_at=now() WHERE user_id=?",d);
        blocks.add(a,1,c);blocks.add(a,1,d);blocks.add(a,1,e);
        check(ids(blocks.list(a,1,null,null,100)).equals(Set.of(c,d,e)),"Owner can find and unblock locked/deleted historical targets");
        check(blocks.list(a,1,"_%",null,100).items().size()==3,"Search percent/underscore literal");
        Set<Integer> found=new HashSet<>();String cursor=null;
        do{var page=blocks.list(a,1,null,cursor,1);for(var item:page.items())check(found.add(item.userId()),"Block keyset no duplicate");check(page.hasMore()==(page.nextCursor()!=null),"Block page envelope");cursor=page.nextCursor();
            if(cursor!=null){String token=cursor;fail("VALIDATION_ERROR",()->blocks.list(b,1,null,token,1));fail("VALIDATION_ERROR",()->blocks.list(a,1,"changed",token,1));}
        }while(cursor!=null);
        check(found.equals(Set.of(c,d,e)),"All owned blocks paginated");
        var directory=new SocialDirectoryService(db);String otherCursor=directory.list(a,1,com.group14.server.models.SocialDirectory.Kind.USERS,null,false,null,1,Map.of()).nextCursor();
        check(otherCursor!=null,"S01 cursor fixture");fail("VALIDATION_ERROR",()->blocks.list(a,1,null,otherCursor,1));
        fail("VALIDATION_ERROR",()->blocks.list(a,1,null,"bad!",1));fail("VALIDATION_ERROR",()->blocks.list(a,1,"x".repeat(101),null,1));
        fail("VALIDATION_ERROR",()->blocks.list(a,1,"x\0",null,1));fail("VALIDATION_ERROR",()->blocks.list(a,1,null,null,101));
        fail("VALIDATION_ERROR",()->blocks.add(a,1,a));fail("VALIDATION_ERROR",()->blocks.remove(a,1,0));
        fail("FORBIDDEN",()->blocks.add(a,1,Integer.MAX_VALUE));check(!blocks.remove(a,1,Integer.MAX_VALUE).changed(),"Unblock absent target no-op");
        fail("SESSION_REVOKED",()->blocks.add(a,99,b));fail("SESSION_REVOKED",()->blocks.list(a,99,null,null,50));
        blocks.remove(a,1,d);check(!owned(a,d),"Can clean owned block on deleted target");
    }
    private static void races()throws Exception{
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()){
            int a=create("race-a"),b=create("race-b");
            try(var lock=db.openConnection()){
                DatabaseBarriers.lockUsers(lock,a,b);var add=executor.submit(()->blocks.add(a,1,b));var send=executor.submit(()->attempt(()->friends.send(b,1,a)));
                DatabaseBarriers.waiters(lock,2);lock.commit();add.get(15,TimeUnit.SECONDS);send.get(15,TimeUnit.SECONDS);
                check(owned(a,b)&&!related(a,b),"Concurrent SEND/BLOCK ends blocked without relationship");
            }
            blocks.remove(a,1,b);int invitation=friends.send(a,1,b).friendshipId();
            try(var lock=db.openConnection()){
                DatabaseBarriers.lockUsers(lock,a,b);var add=executor.submit(()->blocks.add(a,1,b));var accept=executor.submit(()->attempt(()->friends.accept(b,1,invitation)));
                DatabaseBarriers.waiters(lock,2);lock.commit();add.get(15,TimeUnit.SECONDS);accept.get(15,TimeUnit.SECONDS);
                check(owned(a,b)&&!related(a,b),"Concurrent ACCEPT/BLOCK cannot leave friends");
            }
            blocks.remove(a,1,b);
            try(var lock=db.openConnection()){
                DatabaseBarriers.lockUsers(lock,a,b);var ab=executor.submit(()->blocks.add(a,1,b));var ba=executor.submit(()->blocks.add(b,1,a));
                DatabaseBarriers.waiters(lock,2);lock.commit();ab.get(15,TimeUnit.SECONDS);ba.get(15,TimeUnit.SECONDS);
                check(owned(a,b)&&owned(b,a),"Opposite blocks do not overwrite each other");
            }
            blocks.remove(a,1,b);check(owned(b,a),"Reverse block survives removal");
            int x=create("proof-a"),y=create("proof-b");
            try(var lock=db.openConnection()){
                DatabaseBarriers.lockUsers(lock,x,y);var future=executor.submit(()->{try{return blocks.add(x,1,y);}catch(BlockException ex){return ex.code();}});
                DatabaseBarriers.waiters(lock,1);try(var s=lock.prepareStatement("UPDATE users SET role='ADMIN' WHERE user_id=?")){s.setInt(1,x);s.executeUpdate();}lock.commit();
                check(future.get(15,TimeUnit.SECONDS)==BlockException.Code.SESSION_REVOKED&&!owned(x,y),"Actor proof rechecked after lock despite ACTIVE status");
            }
        }
    }
    private static JsonObject p(String key,int value){var p=new JsonObject();p.addProperty(key,value);return p;}
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(20,TimeUnit.SECONDS);}
    private static void error(ClientTransport c,String action,JsonObject p,String code)throws Exception{try{call(c,action,p);throw new AssertionError("Expected "+code);}catch(ExecutionException ex){check(ex.getCause() instanceof ClientTransport.RemoteError e&&e.code().equals(code),"Remote "+code);}}
    private static ClientTransport client(javax.net.ssl.SSLContext trust,int port)throws Exception{return new ClientTransport(TLSUtil.connect(trust,"localhost",port,5000),Runnable::run,18000,30000,64,64);}
    private static void login(ClientTransport c,String name)throws Exception{var p=new JsonObject();p.addProperty("username","block102."+name);p.addProperty("password","DemoV1!2026");call(c,"AUTH.LOGIN",p);}
    private static void event(BlockingQueue<JsonObject> q,int peer)throws Exception{var e=q.poll(5,TimeUnit.SECONDS);check(e!=null&&e.get("peerUserId").getAsInt()==peer&&e.get("relationState").getAsString().equals("REFRESH_REQUIRED"),"Scoped refresh after commit");}
    private static void network()throws Exception{
        int a=create("net-a"),b=create("net-b"),other=create("net-other");var registry=new SessionRegistry();var dispatcher=AccountHandlers.install(new Dispatcher(registry,id->false),db);
        ProfileHandlers.install(dispatcher,db);SocialDirectoryHandlers.install(dispatcher,db);FriendshipHandlers.install(dispatcher,db);BlockHandlers.install(dispatcher,db);
        dispatcher.on("SYSTEM.PING",(c,p)->new JsonObject());var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0),dispatcher,new ChatServer.Settings(6,64,8,128,90000,5000))){
            server.start();try(var ac=client(trust,server.port());var bc=client(trust,server.port());var b2=client(trust,server.port());var oc=client(trust,server.port())){
                for(String action:List.of("BLOCKS.ADD","BLOCKS.REMOVE","BLOCKS.LIST"))error(ac,action,null,"UNAUTHENTICATED");
                login(ac,"net-a");login(bc,"net-b");login(b2,"net-b");login(oc,"net-other");
                var aq=new LinkedBlockingQueue<JsonObject>();var bq=new LinkedBlockingQueue<JsonObject>();var b2q=new LinkedBlockingQueue<JsonObject>();var unrelated=new AtomicInteger();var revoked=new AtomicInteger();
                ac.subscribe("FRIENDS.CHANGED",aq::add);bc.subscribe("FRIENDS.CHANGED",bq::add);b2.subscribe("FRIENDS.CHANGED",b2q::add);oc.subscribe("FRIENDS.CHANGED",e->unrelated.incrementAndGet());ac.subscribe("SESSION.REVOKED",e->revoked.incrementAndGet());bc.subscribe("SESSION.REVOKED",e->revoked.incrementAndGet());
                for(String action:List.of("BLOCKS.ADD","BLOCKS.REMOVE")){
                    for(JsonElement bad:List.of(new JsonPrimitive("1"),new JsonPrimitive(0),new JsonPrimitive(-1),new JsonPrimitive(1.2),new JsonPrimitive(2147483648L),JsonNull.INSTANCE,new JsonArray())){var input=new JsonObject();input.add("targetUserId",bad);error(ac,action,input,"VALIDATION_ERROR");}
                    for(String extra:List.of("actorId","blockerId","blockedId","role","authVersion")){var input=p("targetUserId",b);input.addProperty(extra,a);error(ac,action,input,"VALIDATION_ERROR");}
                }
                for(String extra:List.of("actorId","blockerId","targetUserId"))error(ac,"BLOCKS.LIST",p(extra,b),"VALIDATION_ERROR");
                error(ac,"BLOCKS.LIST",p("pageSize",101),"VALIDATION_ERROR");error(ac,"BLOCKS.LIST",p("query",1),"VALIDATION_ERROR");
                int invitation=friends.send(a,1,b).friendshipId();friends.accept(b,1,invitation);
                check(call(ac,"BLOCKS.ADD",p("targetUserId",b)).get("blocked").getAsBoolean(),"TLS block returns final state");event(aq,b);event(bq,a);event(b2q,a);
                check(call(ac,"FRIENDS.LIST",null).getAsJsonArray("items").isEmpty()&&call(bc,"FRIENDS.LIST",null).getAsJsonArray("items").isEmpty(),"Both friend views clear");
                var list=call(ac,"BLOCKS.LIST",null);check(list.getAsJsonArray("items").size()==1&&list.getAsJsonArray("items").get(0).getAsJsonObject().keySet().equals(Set.of("userId","username","fullName")),"Owned blocked directory has only public target fields");
                check(call(bc,"BLOCKS.LIST",null).getAsJsonArray("items").isEmpty(),"Reverse socket cannot list blocker identities");
                call(ac,"BLOCKS.ADD",p("targetUserId",b));check(aq.isEmpty()&&bq.isEmpty()&&b2q.isEmpty(),"Block retry no duplicate notification");
                call(bc,"BLOCKS.ADD",p("targetUserId",a));event(aq,b);event(bq,a);event(b2q,a);
                call(ac,"BLOCKS.REMOVE",p("targetUserId",b));event(aq,b);event(bq,a);event(b2q,a);
                check(!owned(a,b)&&owned(b,a),"API removes only caller direction");
                call(ac,"BLOCKS.REMOVE",p("targetUserId",b));check(aq.isEmpty()&&bq.isEmpty()&&b2q.isEmpty(),"Unblock retry no duplicate notification");
                call(bc,"BLOCKS.REMOVE",p("targetUserId",a));event(aq,b);event(bq,a);event(b2q,a);
                check(!related(a,b)&&registry.isOnline(a)&&registry.isOnline(b)&&revoked.get()==0&&call(ac,"ACCOUNT.GET",null).has("user")&&call(bc,"ACCOUNT.GET",null).has("user"),"Unblock restores no friend and block never revokes account sessions");
                sql("CREATE TABLE block_test_mode(mode text NOT NULL)");sql("INSERT INTO block_test_mode VALUES('NONE')");
                sql("CREATE FUNCTION block_commit_fixture() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN IF (SELECT mode FROM block_test_mode)='FAIL' THEN RAISE EXCEPTION 'block commit fixture' USING ERRCODE='42501'; ELSIF (SELECT mode FROM block_test_mode)='WAIT' THEN PERFORM pg_advisory_xact_lock(10220261204); END IF; RETURN NULL; END $$");
                sql("CREATE CONSTRAINT TRIGGER block_commit_fixture AFTER INSERT OR DELETE ON user_blocks DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION block_commit_fixture()");
                try{
                    int id=friends.send(a,1,b).friendshipId();friends.accept(b,1,id);sql("UPDATE block_test_mode SET mode='WAIT'");
                    try(var lock=db.openConnection();var s=lock.createStatement()){
                        s.execute("SELECT pg_advisory_lock(10220261204)");var pending=ac.request("BLOCKS.ADD",p("targetUserId",b));DatabaseBarriers.waiters(lock,1);
                        check(!pending.isDone()&&aq.isEmpty()&&bq.isEmpty()&&b2q.isEmpty()&&!owned(a,b)&&related(a,b),"Block+friend cleanup invisible and no ACK/event before commit");s.execute("SELECT pg_advisory_unlock(10220261204)");pending.get(15,TimeUnit.SECONDS);
                    }
                    sql("UPDATE block_test_mode SET mode='NONE'");event(aq,b);event(bq,a);event(b2q,a);
                    call(ac,"BLOCKS.REMOVE",p("targetUserId",b));event(aq,b);event(bq,a);event(b2q,a);
                    int req=friends.send(a,1,b).friendshipId();friends.accept(b,1,req);sql("UPDATE block_test_mode SET mode='FAIL'");
                    error(ac,"BLOCKS.ADD",p("targetUserId",b),"DEPENDENCY_UNAVAILABLE");check(!owned(a,b)&&related(a,b)&&aq.isEmpty()&&bq.isEmpty()&&b2q.isEmpty(),"Block failure rolls back both relation deletion and new block");
                    sql("UPDATE block_test_mode SET mode='NONE'");blocks.add(a,1,b);legacy(a,b);sql("UPDATE block_test_mode SET mode='FAIL'");
                    error(ac,"BLOCKS.REMOVE",p("targetUserId",b),"DEPENDENCY_UNAVAILABLE");check(owned(a,b)&&related(a,b)&&aq.isEmpty()&&bq.isEmpty()&&b2q.isEmpty(),"Unblock failure rolls back legacy cleanup and deletion together");
                }finally{sql("UPDATE block_test_mode SET mode='NONE'");sql("DROP TRIGGER block_commit_fixture ON user_blocks");sql("DROP FUNCTION block_commit_fixture()");sql("DROP TABLE block_test_mode");}
                call(oc,"SYSTEM.PING",null);check(unrelated.get()==0&&revoked.get()==0,"No events outside pair or account revocation");
                try(var lock=db.openConnection()){
                    DatabaseBarriers.lockUsers(lock,a,b);var pending=ac.request("BLOCKS.REMOVE",p("targetUserId",b));DatabaseBarriers.waiters(lock,1);
                    try(var s=lock.prepareStatement("UPDATE users SET role='ADMIN' WHERE user_id=?")){s.setInt(1,a);s.executeUpdate();}lock.commit();
                    try{pending.get(10,TimeUnit.SECONDS);throw new AssertionError("Expected stale proof");}catch(ExecutionException ex){check(ex.getCause() instanceof ClientTransport.RemoteError e&&e.code().equals("SESSION_REVOKED")&&owned(a,b),"Actor proof invalidated while waiting prevents unblock");}
                }
            }
        }
    }
    public static void main(String[]args)throws Exception{
        try{db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));blocks=new BlockService(db);friends=new FriendshipService(db);serviceChecks();races();network();System.out.println("PASS BlockCheck: "+checks+" checks");}
        catch(Throwable e){e.printStackTrace();System.exit(1);}
    }
}
