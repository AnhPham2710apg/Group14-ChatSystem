import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** TEST ONLY: compiled with pinned, unmodified C01/C02; production AUTH.LOGIN/TLS, no mock actor binding. */
public final class BlockChatCheck {
    private static JdbcDatabase db;private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static void sql(String text,Object...args)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(text)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.execute();}}
    private static long scalar(String text,Object...args)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(text)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
    private static int create(String name)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement("INSERT INTO users(username,password_hash,full_name,email) SELECT ?,password_hash,?,? FROM users WHERE username='admin' RETURNING user_id")){
            s.setString(1,"blockchat."+name);s.setString(2,"Block chat "+name);s.setString(3,"blockchat."+name+"@example.test");try(var r=s.executeQuery()){r.next();return r.getInt(1);}
        }
    }
    private static JsonObject target(int id){var p=new JsonObject();p.addProperty("targetUserId",id);return p;}
    private static JsonObject message(long conversation,UUID client,String text){var p=new JsonObject();p.addProperty("conversationId",Long.toString(conversation));p.addProperty("clientMessageId",client.toString());p.addProperty("content",text);return p;}
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(25,TimeUnit.SECONDS);}
    private static void denied(CompletableFuture<JsonObject> pending,String code)throws Exception{
        try{pending.get(25,TimeUnit.SECONDS);throw new AssertionError("Expected "+code);}catch(ExecutionException ex){check(ex.getCause() instanceof ClientTransport.RemoteError e&&e.code().equals(code),"Expected chat error "+code);}
    }
    private static long messageId(JsonObject result){return result.getAsJsonObject("message").get("messageId").getAsLong();}
    private static void event(BlockingQueue<JsonObject> q,long id)throws Exception{var value=q.poll(5,TimeUnit.SECONDS);check(value!=null&&value.getAsJsonObject("message").get("messageId").getAsLong()==id,"One committed message event");}
    private static final class Harness implements AutoCloseable {
        final int a,b,other;final ChatServer server;final ClientTransport ac,bc,oc;
        final BlockingQueue<JsonObject> ae=new LinkedBlockingQueue<>(),be=new LinkedBlockingQueue<>();final AtomicInteger unrelated=new AtomicInteger();
        Harness(String prefix)throws Exception{
            a=create(prefix+"-a");b=create(prefix+"-b");other=create(prefix+"-other");
            var registry=new SessionRegistry();var d=AccountHandlers.install(new Dispatcher(registry,id->false),db);
            ProfileHandlers.install(d,db);FriendshipHandlers.install(d,db);SocialDirectoryHandlers.install(d,db);BlockHandlers.install(d,db);
            ConversationHandlers.install(d,db);MessageHandlers.install(d,db);d.on("SYSTEM.PING",(c,p)->new JsonObject());
            server=new ChatServer(TLSUtil.createSSLServerSocket(TLSUtil.serverContext("certs/server-keystore.p12","group14secret"),0),d,new ChatServer.Settings(8,64,16,128,90000,5000));server.start();
            var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
            ac=new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),Runnable::run,25000,30000,64,64);
            bc=new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),Runnable::run,25000,30000,64,64);
            oc=new ClientTransport(TLSUtil.connect(trust,"localhost",server.port(),5000),Runnable::run,25000,30000,64,64);
            login(ac,prefix+"-a");login(bc,prefix+"-b");login(oc,prefix+"-other");
            ac.subscribe("MESSAGE.CREATED",ae::add);bc.subscribe("MESSAGE.CREATED",be::add);oc.subscribe("MESSAGE.CREATED",e->unrelated.incrementAndGet());
        }
        private static void login(ClientTransport c,String name)throws Exception{var p=new JsonObject();p.addProperty("username","blockchat."+name);p.addProperty("password","DemoV1!2026");call(c,"AUTH.LOGIN",p);}
        long open()throws Exception{return call(ac,"CONVERSATIONS.OPEN_DIRECT",target(b)).get("conversationId").getAsLong();}
        public void close(){ac.close();bc.close();oc.close();server.close();}
    }
    private static void history(int actor,long conversation,long id)throws Exception{
        check(scalar("SELECT count(*) FROM public.visible_messages(?,?) WHERE message_id=?",actor,conversation,id)==1,"Block preserves entitled historical message");
    }
    private static void normal()throws Exception{
        try(var h=new Harness("flow")){
            long conversation=h.open();UUID original=UUID.randomUUID();long old=messageId(call(h.ac,"MESSAGES.SEND",message(conversation,original,"historical")));event(h.ae,old);event(h.be,old);
            call(h.ac,"BLOCKS.ADD",target(h.b));
            denied(h.bc.request("CONVERSATIONS.OPEN_DIRECT",target(h.a)),"FORBIDDEN");denied(h.ac.request("CONVERSATIONS.OPEN_DIRECT",target(h.b)),"FORBIDDEN");
            denied(h.ac.request("MESSAGES.SEND",message(conversation,UUID.randomUUID(),"must not store")),"FORBIDDEN");
            history(h.a,conversation,old);history(h.b,conversation,old);
            var listed=call(h.bc,"CONVERSATIONS.LIST",null);check(listed.getAsJsonArray("items").asList().stream().anyMatch(v->v.getAsJsonObject().get("conversationId").getAsLong()==conversation),"Old conversation stays listed after block");
            var duplicate=call(h.ac,"MESSAGES.SEND",message(conversation,original,"historical"));check(duplicate.get("duplicate").getAsBoolean()&&messageId(duplicate)==old&&h.ae.isEmpty()&&h.be.isEmpty(),"Retry committed message after block creates no new row/event");
            call(h.bc,"BLOCKS.ADD",target(h.a));call(h.ac,"BLOCKS.REMOVE",target(h.b));denied(h.ac.request("MESSAGES.SEND",message(conversation,UUID.randomUUID(),"reverse block")),"FORBIDDEN");call(h.bc,"BLOCKS.REMOVE",target(h.a));
            check(h.open()==conversation,"Unblock reopens the same DIRECT");
            UUID sentFirst=UUID.randomUUID();sql("CREATE FUNCTION chat_message_barrier() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN PERFORM pg_advisory_xact_lock(102040401); RETURN NULL; END $$");
            sql("CREATE CONSTRAINT TRIGGER chat_message_barrier AFTER INSERT ON messages DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION chat_message_barrier()");
            long committed;
            try(var lock=db.openConnection();var s=lock.createStatement()){
                s.execute("SELECT pg_advisory_lock(102040401)");var send=h.ac.request("MESSAGES.SEND",message(conversation,sentFirst,"send wins"));DatabaseBarriers.waiters(lock,1);
                var block=h.bc.request("BLOCKS.ADD",target(h.a));DatabaseBarriers.waiters(lock,2);
                check(!send.isDone()&&!block.isDone(),"Block waits while send retains ordered user locks through commit");s.execute("SELECT pg_advisory_unlock(102040401)");
                committed=messageId(send.get(20,TimeUnit.SECONDS));check(block.get(20,TimeUnit.SECONDS).get("blocked").getAsBoolean(),"Send-first then block both commit");
            }finally{sql("DROP TRIGGER chat_message_barrier ON messages");sql("DROP FUNCTION chat_message_barrier()");}
            event(h.ae,committed);event(h.be,committed);history(h.a,conversation,committed);history(h.b,conversation,committed);
            var retry=call(h.ac,"MESSAGES.SEND",message(conversation,sentFirst,"send wins"));check(retry.get("duplicate").getAsBoolean()&&messageId(retry)==committed&&h.ae.isEmpty()&&h.be.isEmpty(),"Send-first retry is idempotent after block");
            call(h.bc,"BLOCKS.REMOVE",target(h.a));long before=scalar("SELECT count(*) FROM messages WHERE conversation_id=?",conversation);
            sql("CREATE FUNCTION chat_block_barrier() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN PERFORM pg_advisory_xact_lock(102040402); RETURN NULL; END $$");
            sql("CREATE CONSTRAINT TRIGGER chat_block_barrier AFTER INSERT ON user_blocks DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION chat_block_barrier()");
            try(var lock=db.openConnection();var s=lock.createStatement()){
                s.execute("SELECT pg_advisory_lock(102040402)");var block=h.bc.request("BLOCKS.ADD",target(h.a));DatabaseBarriers.waiters(lock,1);
                var send=h.ac.request("MESSAGES.SEND",message(conversation,UUID.randomUUID(),"block wins"));DatabaseBarriers.waiters(lock,2);
                check(!block.isDone()&&!send.isDone(),"Send waits while block retains user locks through commit");s.execute("SELECT pg_advisory_unlock(102040402)");
                check(block.get(20,TimeUnit.SECONDS).get("blocked").getAsBoolean(),"Block-first commits");denied(send,"FORBIDDEN");
            }finally{sql("DROP TRIGGER chat_block_barrier ON user_blocks");sql("DROP FUNCTION chat_block_barrier()");}
            check(scalar("SELECT count(*) FROM messages WHERE conversation_id=?",conversation)==before&&h.ae.isEmpty()&&h.be.isEmpty(),"Block-first stores/publishes no message");
            history(h.a,conversation,old);history(h.b,conversation,old);call(h.oc,"SYSTEM.PING",null);check(h.unrelated.get()==0,"No MESSAGE.CREATED outside the conversation");
        }
    }
    public static void main(String[]args)throws Exception{
        try{
            if(args.length!=0)throw new IllegalArgumentException("BlockChatCheck only checks block/chat behavior; no auth probe mode.");
            db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
            normal();System.out.println("PASS BlockChatCheck: "+checks+" checks");
        }
        catch(Throwable failure){failure.printStackTrace();System.exit(1);}
    }
}
