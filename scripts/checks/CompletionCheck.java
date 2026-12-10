import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.llm.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.net.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Fresh PG16 + real TLS adapters; fake mail/provider dependencies never count as live delivery. */
public final class CompletionCheck {
    private static int checks;
    private static JdbcDatabase db;
    private static final String ORIGINAL="Completion-old-pass!";
    private static final InetAddress LOOP=InetAddress.getLoopbackAddress();
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static void sql(String statement,Object...args)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement(statement)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.execute();}
    }
    private static long scalar(String statement,Object...args)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement(statement)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}
    }
    private static int register(String name)throws Exception{return new RegistrationService(db).register(new RegistrationRequest(name,ORIGINAL,"Nguyễn "+name,name+"@example.test","",null,"OTHER"));}
    private static AuthenticationService.VerifiedAccount login(String name,String password)throws Exception{
        return new AuthenticationService(db,true).authenticateVerified(new LoginRequest(name,password),LOOP);
    }
    private static void denied(String name,String password)throws Exception{
        try{login(name,password);throw new AssertionError("Password accepted unexpectedly");}catch(AuthenticationException expected){check(expected.code()==AuthenticationException.Code.INVALID_CREDENTIALS,"Generic login denial");}
    }
    public static void main(String[]args)throws Exception{
        db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        reset(); llm(); provider(); network(); groupRaces(); presence();
        System.out.println("PASS CompletionCheck: "+checks+" checks (local dependencies; no live email/provider claim)");
    }
    private static void reset()throws Exception{
        int user=register("completion.reset");var delivered=new AtomicReference<String>();var sends=new AtomicInteger();
        ResetMailer mailbox=(recipient,password)->{check(recipient.equals("completion.reset@example.test"),"Registered email only");delivered.set(password);sends.incrementAndGet();};
        var service=new PasswordResetService(db,mailbox);
        service.request("completion.missing","missing@example.test");check(sends.get()==0,"Unknown account not mailed");
        new PasswordResetService(db,mailbox).request("completion.reset","wrong@example.test");check(sends.get()==0,"Mismatched identity not mailed");
        long oldVersion=login("completion.reset",ORIGINAL).authVersion();
        service.request("completion.reset","completion.reset@example.test");String password=delivered.get();
        check(password!=null && password.length()==32,"192-bit generated password");
        check(login("completion.reset",ORIGINAL).authVersion()==oldVersion,"Old password remains valid before activation");
        check(scalar("SELECT count(*) FROM password_reset_pending WHERE user_id=? AND password_hash<>? AND delivered",user,password)==1,"Hash-only delivered reservation");
        service.request("completion.reset","completion.reset@example.test");check(sends.get()==1,"Account request cooldown");
        var activated=login("completion.reset",password);check(activated.resetActivated() && activated.authVersion()>oldVersion,"Activation advances auth version");
        check(scalar("SELECT count(*) FROM password_reset_pending WHERE user_id=?",user)==0,"Pending consumed atomically");
        denied("completion.reset",ORIGINAL);check(!login("completion.reset",password).resetActivated(),"Activated password is reusable normal credential");
        new PasswordResetService(db,mailbox).request("completion.reset","completion.reset@example.test");String expired=delivered.get();
        sql("UPDATE password_reset_pending SET expires_at=clock_timestamp()-interval '1 second' WHERE user_id=?",user);
        denied("completion.reset",expired);check(login("completion.reset",password)!=null,"Expiry preserves active password");
        var failedPassword=new AtomicReference<String>();
        new PasswordResetService(db,(email,value)->{failedPassword.set(value);throw new java.io.IOException("Ambiguous send");})
            .request("completion.reset","completion.reset@example.test");
        denied("completion.reset",failedPassword.get());check(login("completion.reset",password)!=null,"Failed delivery preserves active password");
        new PasswordResetService(db,mailbox).request("completion.reset","completion.reset@example.test");String invalidated=delivered.get();
        sql("UPDATE users SET status='LOCKED' WHERE user_id=?",user);sql("UPDATE users SET status='ACTIVE' WHERE user_id=?",user);
        denied("completion.reset",invalidated);check(scalar("SELECT count(*) FROM password_reset_pending WHERE user_id=?",user)==0,"Account-state trigger removes pending");
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var earlier=new AtomicReference<String>();
        try(var workers=Executors.newVirtualThreadPerTaskExecutor()){
            var first=workers.submit(()->{new PasswordResetService(db,(email,value)->{earlier.set(value);entered.countDown();if(!release.await(15,TimeUnit.SECONDS))throw new AssertionError("reset barrier");}).request("completion.reset","completion.reset@example.test");return null;});
            check(entered.await(10,TimeUnit.SECONDS),"First mail waits without DB locks");
            new PasswordResetService(db,mailbox).request("completion.reset","completion.reset@example.test");String newer=delivered.get();
            release.countDown();first.get(10,TimeUnit.SECONDS);denied("completion.reset",earlier.get());
            check(login("completion.reset",newer).resetActivated(),"Late older email cannot supersede new reservation");
        }
        new PasswordResetService(db,mailbox).request("completion.reset","completion.reset@example.test");String beforeChange=delivered.get();
        var proof=login("completion.reset",delivered.get());
        // Separate pending after activation; explicit change invalidates it via the shared trigger.
        new PasswordResetService(db,mailbox).request("completion.reset","completion.reset@example.test");String toInvalidate=delivered.get();
        new PasswordChangeService(db).change(user,proof.authVersion(),new PasswordChangeRequest(beforeChange,"Completion-changed!"));
        denied("completion.reset",toInvalidate);check(login("completion.reset","Completion-changed!")!=null,"Password change invalidates pending");
        new PasswordResetService(db,mailbox).request("completion.reset","completion.reset@example.test");String oldEmailPassword=delivered.get();
        sql("UPDATE users SET email='completion.newmail@example.test' WHERE user_id=?",user);
        denied("completion.reset",oldEmailPassword);
        check(scalar("SELECT count(*) FROM password_reset_pending WHERE user_id=?",user)==0,"Email change invalidates pending");
    }
    private static void llm()throws Exception{
        int actor=register("completion.ai"),peer=register("completion.peer"),outsider=register("completion.outside");
        long version=login("completion.ai",ORIGINAL).authVersion();
        long conversation=scalar("INSERT INTO conversations(type,user_low_id,user_high_id) VALUES('DIRECT',?,?) RETURNING conversation_id",Math.min(actor,peer),Math.max(actor,peer));
        sql("INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(?,?,1),(?,?,1)",conversation,actor,conversation,peer);
        long visible=scalar("INSERT INTO messages(conversation_id,sender_id,content) VALUES(?,?,?) RETURNING message_id",conversation,peer,"Hello from context");
        long hidden=scalar("INSERT INTO messages(conversation_id,sender_id,content) VALUES(?,?,?) RETURNING message_id",conversation,peer,"Hidden secret");
        sql("INSERT INTO message_hidden(user_id,message_id) VALUES(?,?)",actor,hidden);
        var calls=new AtomicInteger();var prompt=new AtomicReference<String>();
        LlmProvider fake=value->{calls.incrementAndGet();prompt.set(value);return "A helpful reply";};
        var service=new LlmService(db,fake);
        check(service.preview(actor,version,conversation).size()==1,"Context respects hidden messages");
        expect("FORBIDDEN",()->service.preview(outsider,1,conversation));
        expect("SESSION_REVOKED",()->service.preview(actor,version+1,conversation));
        expect("VALIDATION_ERROR",()->service.generate(actor,version,conversation,"draft","NEUTRAL",List.of(),false,true));
        expect("FORBIDDEN",()->service.generate(actor,version,conversation,"","NEUTRAL",List.of(hidden),true,false));
        check(calls.get()==0,"Rejected context never reaches provider");
        check(service.generate(actor,version,conversation,"","FRIENDLY",List.of(visible),true,false).equals("A helpful reply"),"Authorized suggestion");
        check(prompt.get().contains("Hello from context") && !prompt.get().contains("Hidden secret"),"Only approved visible context is sent");
        expect("RATE_LIMITED",()->service.generate(actor,version,conversation,"draft","NEUTRAL",List.of(),true,true));
        var revokeDuring=new LlmService(db,p->{sql("UPDATE users SET status='LOCKED' WHERE user_id=?",actor);return "late reply";});
        expect("SESSION_REVOKED",()->revokeDuring.generate(actor,version,conversation,"draft","NEUTRAL",List.of(),true,true));
        sql("UPDATE users SET status='ACTIVE' WHERE user_id=?",actor);
        long group=scalar("WITH g AS (INSERT INTO chat_groups(group_name,is_encrypted) VALUES('Private',true) RETURNING group_id), "
            + "m AS (INSERT INTO group_members(group_id,user_id,role) SELECT group_id,?,'OWNER' FROM g RETURNING group_id) SELECT group_id FROM m",peer);
        sql("INSERT INTO group_members(group_id,user_id,role) VALUES(?,?,'MEMBER')",group,actor);
        long encrypted=scalar("INSERT INTO conversations(type,group_id) VALUES('GROUP',?) RETURNING conversation_id",group);
        sql("INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(?,?,1)",encrypted,actor);
        long current=login("completion.ai",ORIGINAL).authVersion();
        expect("FORBIDDEN",()->service.preview(actor,current,encrypted));
        expect("FORBIDDEN",()->service.generate(actor,current,encrypted,"draft","NEUTRAL",List.of(),true,true));
    }
    @FunctionalInterface interface Work{void run()throws Exception;}
    private static void expect(String code,Work work)throws Exception{
        try{work.run();throw new AssertionError("Expected "+code);}catch(LlmException e){check(e.code().equals(code),"LLM error "+code);}
    }
    private static void provider()throws Exception{
        var server=com.sun.net.httpserver.HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        var status=new AtomicInteger(200);var mode=new AtomicInteger();
        server.createContext("/generate",exchange->{
            check("test-key".equals(exchange.getRequestHeaders().getFirst("x-goog-api-key")),"Provider key only in header");
            exchange.getRequestBody().readAllBytes();
            if(mode.get()==3){try{Thread.sleep(1000);}catch(InterruptedException e){Thread.currentThread().interrupt();} }
            byte[] response=(mode.get()==1?"x".repeat(70000):mode.get()==2?"{}":"{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Provider reply\"}]},\"finishReason\":\"STOP\"}]}").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            try{exchange.sendResponseHeaders(status.get(),response.length);try(var out=exchange.getResponseBody()){out.write(response);}}
            catch(java.io.IOException disconnected){ /* expected after the timeout case */ }
        });server.start();
        try{
            var provider=new GeminiProvider(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/generate"),"test-key",Duration.ofSeconds(2));
            check(provider.generate("synthetic").equals("Provider reply"),"Provider REST parsing");
            status.set(401);expect("DEPENDENCY_UNAVAILABLE",()->provider.generate("synthetic"));
            status.set(429);expect("RATE_LIMITED",()->provider.generate("synthetic"));
            status.set(503);expect("DEPENDENCY_UNAVAILABLE",()->provider.generate("synthetic"));
            status.set(200);mode.set(1);expect("DEPENDENCY_UNAVAILABLE",()->provider.generate("synthetic"));
            mode.set(2);expect("DEPENDENCY_UNAVAILABLE",()->provider.generate("synthetic"));
            mode.set(3);
            var shortTimeout=new GeminiProvider(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/generate"),"test-key",Duration.ofMillis(150));
            expect("DEPENDENCY_UNAVAILABLE",()->shortTimeout.generate("synthetic timeout"));
        }finally{server.stop(0);}
    }
    private static void groupRaces()throws Exception{
        int actor=register("completion.race"),owner=register("completion.race.owner");
        for(boolean encryption:List.of(true,false)){
            long group=scalar("WITH g AS (INSERT INTO chat_groups(group_name,is_encrypted) VALUES('Race group',false) RETURNING group_id), "
                +"m AS (INSERT INTO group_members(group_id,user_id,role) SELECT group_id,?,'OWNER' FROM g RETURNING group_id) SELECT group_id FROM m",owner);
            sql("INSERT INTO group_members(group_id,user_id,role) VALUES(?,?,'MEMBER')",group,actor);
            long conversation=scalar("INSERT INTO conversations(type,group_id) VALUES('GROUP',?) RETURNING conversation_id",group);
            sql("INSERT INTO conversation_participants(conversation_id,user_id,history_visible_from_message_id) VALUES(?,?,1)",conversation,actor);
            long version=login("completion.race",ORIGINAL).authVersion();var calls=new AtomicInteger();
            var service=new LlmService(db,p->{calls.incrementAndGet();return "must not be called";});
            try(var workers=Executors.newVirtualThreadPerTaskExecutor();var blocker=db.openConnection()){
                blocker.setAutoCommit(false);
                try {
                    try(var s=blocker.prepareStatement(encryption?"UPDATE chat_groups SET is_encrypted=true WHERE group_id=?":
                        "DELETE FROM group_members WHERE group_id=? AND user_id=?")){
                        s.setLong(1,group);if(!encryption)s.setInt(2,actor);s.executeUpdate();
                    }
                    var response=workers.submit(()->service.generate(actor,version,conversation,"draft","NEUTRAL",List.of(),true,true));
                    boolean waiting=false;long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
                    while(!response.isDone()&&System.nanoTime()<until){
                        try(var s=blocker.createStatement();var r=s.executeQuery("SELECT EXISTS(SELECT 1 FROM pg_locks WHERE NOT granted AND pg_backend_pid()=ANY(pg_blocking_pids(pid)))")){
                            r.next();if(r.getBoolean(1)){waiting=true;break;}
                        }
                        Thread.sleep(10);
                    }
                    check(waiting,"LLM must wait for concurrent "+(encryption?"encryption":"membership")+" mutation before reading context");
                    blocker.commit();
                    try{response.get(10,TimeUnit.SECONDS);throw new AssertionError("Group mutation ignored");}
                    catch(ExecutionException e){check(e.getCause() instanceof LlmException failure&&failure.code().equals("FORBIDDEN"),"Committed group mutation denies AI");}
                    check(calls.get()==0,"Group race sends no context to provider");
                    if(encryption){
                        sql("UPDATE chat_groups SET is_encrypted=false WHERE group_id=?",group);
                        var modeDuringCall=new LlmService(db,p->{sql("UPDATE chat_groups SET is_encrypted=true WHERE group_id=?",group);return "late group reply";});
                        expect("FORBIDDEN",()->modeDuringCall.generate(actor,version,conversation,"draft","NEUTRAL",List.of(),true,true));
                    }
                } finally {blocker.rollback();}
            }
        }
    }
    private static JsonObject json(Object...pairs){var p=new JsonObject();for(int i=0;i<pairs.length;i+=2)p.addProperty((String)pairs[i],(String)pairs[i+1]);return p;}
    private static void presence()throws Exception{
        int subject=register("completion.presence"),friend=register("completion.presence.friend");register("completion.presence.stranger");
        sql("INSERT INTO friendships(user_id1,user_id2,status,requested_by) VALUES(?,?,'ACCEPTED',?)",Math.min(subject,friend),Math.max(subject,friend),subject);
        var registry=new SessionRegistry();var dispatcher=AccountHandlers.install(new Dispatcher(registry,id->false),db);
        FriendshipHandlers.install(dispatcher,db);BlockHandlers.install(dispatcher,db);
        try(var publisher=new PresencePublisher(dispatcher,db);var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();
            var friendEvents=new LinkedBlockingQueue<JsonObject>();var strangerEvents=new LinkedBlockingQueue<JsonObject>();
            try(var viewer=wire(server.port());var stranger=wire(server.port())){
                wireLogin(viewer,"completion.presence.friend");wireLogin(stranger,"completion.presence.stranger");
                try(var subscription=viewer.subscribe("PRESENCE.CHANGED",friendEvents::add);var privateSubscription=stranger.subscribe("PRESENCE.CHANGED",strangerEvents::add)){
                    try(var first=wire(server.port());var second=wire(server.port())){
                        wireLogin(first,"completion.presence");presenceEvent(friendEvents,subject,true);
                        wireLogin(second,"completion.presence");check(registry.connectionsOf(subject).size()==2,"Two subject sockets registered");
                        first.request("AUTH.LOGOUT",new JsonObject()).get(10,TimeUnit.SECONDS);
                        check(registry.connectionsOf(subject).size()==1,"First logout keeps second session online");
                        check(friendEvents.poll(300,TimeUnit.MILLISECONDS)==null,"No redundant transition for second bind/first logout");
                        second.request("AUTH.LOGOUT",new JsonObject()).get(10,TimeUnit.SECONDS);presenceEvent(friendEvents,subject,false);
                    }
                    try(var disconnected=wire(server.port())){wireLogin(disconnected,"completion.presence");presenceEvent(friendEvents,subject,true);}
                    presenceEvent(friendEvents,subject,false);
                    var block=new JsonObject();block.addProperty("targetUserId",subject);viewer.request("BLOCKS.ADD",block).get(10,TimeUnit.SECONDS);
                    try(var blocked=wire(server.port())){
                        wireLogin(blocked,"completion.presence");check(friendEvents.poll(500,TimeUnit.MILLISECONDS)==null,"Blocked pair receives no presence event");
                    }
                    check(strangerEvents.poll(300,TimeUnit.MILLISECONDS)==null,"Stranger receives no presence event");
                }
            }
        }
    }
    private static ClientTransport wire(int port)throws Exception{return new ClientTransport(TLSUtil.createSSLSocket("localhost",port),Runnable::run,10000,60000,64,64);}
    private static void wireLogin(ClientTransport client,String username)throws Exception{client.request("AUTH.LOGIN",json("username",username,"password",ORIGINAL)).get(10,TimeUnit.SECONDS);}
    private static void presenceEvent(BlockingQueue<JsonObject> events,int subject,boolean online)throws Exception{
        var event=events.poll(10,TimeUnit.SECONDS);
        check(event!=null&&event.get("userId").getAsInt()==subject&&event.get("online").getAsBoolean()==online,"Authorized first/last presence="+online);
    }
    private static void network()throws Exception{
        register("completion.socket");var mailed=new AtomicReference<String>();
        var registry=new SessionRegistry();var dispatcher=new Dispatcher(registry,id->false);
        var reset=new PasswordResetService(db,(email,password)->mailed.set(password));
        AccountHandlers.install(dispatcher,db,reset);SocialDirectoryHandlers.install(dispatcher,db);
        FriendshipHandlers.install(dispatcher,db);BlockHandlers.install(dispatcher,db);
        LlmHandlers.install(dispatcher,new LlmService(db,p->"Network reply"));
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();
            AccountClient.Connector connector=callbacks->new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),callbacks,10000,60000,64,64);
            var revoked=new AtomicInteger();
            try(var old=new AccountClient(Runnable::run,r->revoked.incrementAndGet(),connector);var fresh=new AccountClient(Runnable::run,r->{},connector)){
                old.request("AUTH.LOGIN",json("username","completion.socket","password",ORIGINAL)).get(10,TimeUnit.SECONDS);
                check(fresh.request("AUTH.RESET_PASSWORD",json("username","completion.socket","email","completion.socket@example.test")).get(10,TimeUnit.SECONDS).get("accepted").getAsBoolean(),"Public reset response");
                fresh.request("AUTH.LOGIN",json("username","completion.socket","password",mailed.get())).get(10,TimeUnit.SECONDS);
                long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);while(revoked.get()==0 && System.nanoTime()<until)Thread.sleep(10);
                check(revoked.get()==1,"Reset activation revokes older socket");
                var social=new SocialClient(fresh);var page=social.list(SocialClient.Directory.SEARCH,"completion.peer",false,null).get(10,TimeUnit.SECONDS);
                check(page.items().size()==1 && !page.items().getFirst().online(),"Typed directory with stranger presence privacy");
                int peer=page.items().getFirst().userId();social.change("FRIEND_REQUESTS.SEND",peer).get(10,TimeUnit.SECONDS);
                check(social.list(SocialClient.Directory.SEARCH,"completion.peer",false,null).get(10,TimeUnit.SECONDS).items().getFirst().relationship().equals("PENDING_OUT"),"Typed send action");
                social.change("BLOCKS.ADD",peer).get(10,TimeUnit.SECONDS);
                check(social.list(SocialClient.Directory.BLOCKS,"",false,null).get(10,TimeUnit.SECONDS).items().size()==1,"Owned block list adapter");
                social.change("BLOCKS.REMOVE",peer).get(10,TimeUnit.SECONDS);
                check(social.list(SocialClient.Directory.BLOCKS,"",false,null).get(10,TimeUnit.SECONDS).items().isEmpty(),"Typed unblock action");
                var payload=json("username","absent","email","absent@example.test");payload.addProperty("actorId",1);
                try{fresh.request("AUTH.RESET_PASSWORD",payload).get(10,TimeUnit.SECONDS);throw new AssertionError("Extra reset field accepted");}
                catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r && r.code().equals("VALIDATION_ERROR"),"Reset rejects extra fields");}
            }
        }
    }
}
