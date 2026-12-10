import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Real AUTH/TLS/PG16, fault injection in framed TLS relay, no stale-session or privilege probes. */
public final class DirectFailureCheck {
    private static int checks;private static JdbcDatabase db;
    private static final String PASSWORD="FailureDirect!2026";
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static <T>T await(CompletableFuture<T> pending)throws Exception{return pending.get(15,TimeUnit.SECONDS);}
    private static JsonObject p(Object...pairs){var o=new JsonObject();for(int i=0;i<pairs.length;i+=2)o.addProperty(pairs[i].toString(),pairs[i+1].toString());return o;}
    private static AccountClient login(int port,String name,long timeout)throws Exception{
        var a=new AccountClient(Runnable::run,s->{},cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",port),cb,timeout,60000,8,8));
        try{await(a.request("AUTH.LOGIN",p("username",name,"password",PASSWORD)));return a;}catch(Exception e){a.close();throw e;}
    }
    private static void failed(CompletableFuture<?> f,Class<?> kind)throws Exception{
        try{await(f);throw new AssertionError("Expected failed operation");}catch(ExecutionException e){Throwable t=e.getCause();while(t.getCause()!=null)t=t.getCause();check(kind.isInstance(t),"Expected "+kind.getSimpleName()+", got "+t);}
    }
    private static int count(int actor,UUID nonce)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement("SELECT count(*) FROM messages WHERE sender_id=? AND client_message_id=?")){s.setInt(1,actor);s.setObject(2,nonce);try(var r=s.executeQuery()){r.next();return r.getInt(1);}}}
    private static ChatServer server()throws Exception{return new ChatServer(TLSUtil.createSSLServerSocket(0),ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No mail");},p->{throw new AssertionError("No provider");}),ChatServer.Settings.fromConfig());}
    public static void main(String[]args)throws Exception{
        db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var reg=new RegistrationService(db);
        int actor=reg.register(new RegistrationRequest("failure.a",PASSWORD,"Failure A","failure.a@example.test","",null,"OTHER"));
        int peer=reg.register(new RegistrationRequest("failure.b",PASSWORD,"Failure B","failure.b@example.test","",null,"OTHER"));
        ChatServer original=server(),replacement=null;original.start();var upstream=new AtomicInteger(original.port());
        try(var relay=new TlsFaultRelay(upstream::get);var b=login(original.port(),"failure.b",10000)){
            var cb=new ChatClient(b);var events=new LinkedBlockingQueue<ChatClient.Message>();
            try(var listener=cb.subscribe(events::add,()->{})){
                long id;
                UUID committed=UUID.randomUUID();
                try(var a=login(relay.port(),"failure.a",5000)){
                    var ca=new ChatClient(a);id=await(ca.openDirect(peer));
                    var fault=relay.arm(TlsFaultRelay.Mode.CLOSE_AFTER_RESPONSE,"MESSAGES.SEND");var send=ca.send(id,committed,"committed response lost");fault.await();
                    check(fault.frame.get("success").getAsBoolean(),"Lost response was successful production response");
                    failed(send,java.io.IOException.class);check(count(actor,committed)==1,"Response loss occurred after exactly one commit");
                    var event=events.poll(10,TimeUnit.SECONDS);check(event!=null&&event.clientId().equals(committed.toString()),"Peer receives committed message despite response loss");
                }
                try(var a=login(relay.port(),"failure.a",5000)){
                    var ca=new ChatClient(a);var retry=await(ca.send(id,committed,"committed response lost"));check(count(actor,committed)==1,"Retry after fresh login has one DB row");
                    check(events.poll(250,TimeUnit.MILLISECONDS)==null,"Retry after response loss does not republish");
                    check(await(cb.history(id,null)).items().stream().filter(m->m.id()==retry.id()).count()==1,"Peer history contains one retried message");
                    var unsent=UUID.randomUUID();var before=relay.arm(TlsFaultRelay.Mode.CLOSE_BEFORE_REQUEST,"MESSAGES.SEND");var attempt=ca.send(id,unsent,"disconnect before delivery");before.await();failed(attempt,java.io.IOException.class);check(count(actor,unsent)==0,"Disconnect before relay forwards creates no row");
                    try(var fresh=login(relay.port(),"failure.a",5000)){await(new ChatClient(fresh).send(id,unsent,"disconnect before delivery"));check(count(actor,unsent)==1,"Retry unsent nonce creates exactly one row");}
                }
                try(var a=login(relay.port(),"failure.a",1200)){
                    var ca=new ChatClient(a);var nonce=UUID.randomUUID();var held=relay.arm(TlsFaultRelay.Mode.HOLD_RESPONSE,"MESSAGES.SEND");var attempt=ca.send(id,nonce,"timeout after commit");held.await();failed(attempt,TimeoutException.class);check(count(actor,nonce)==1,"Timed-out send was committed");held.release.countDown();
                    var retry=await(ca.send(id,nonce,"timeout after commit"));check(retry.clientId().equals(nonce.toString())&&count(actor,nonce)==1,"Late response plus retry remains idempotent");
                }
                try(var transport=new ClientTransport(TLSUtil.createSSLSocket("localhost",relay.port()),Runnable::run,10000,60000,2,2)){
                    await(transport.request("AUTH.LOGIN",p("username","failure.a","password",PASSWORD)));
                    var held=relay.arm(TlsFaultRelay.Mode.HOLD_RESPONSE,"SYSTEM.PING");var one=transport.request("SYSTEM.PING",new JsonObject());held.await();var two=transport.request("SYSTEM.PING",new JsonObject());
                    try{await(transport.request("SYSTEM.PING",new JsonObject()));throw new AssertionError("Pending bound was ignored");}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&r.code().equals("RATE_LIMITED"),"Pending limit rejects overflow");}
                    held.release.countDown();check(await(one).has("serverTime")&&await(two).has("serverTime"),"Admitted pending requests complete after stall");
                }
                try(var a=login(relay.port(),"failure.a",5000)){
                    var ca=new ChatClient(a);var nonce=UUID.randomUUID();var saved=await(ca.send(id,nonce,"before server restart"));original.close();check(original.isTerminated(),"Server closes and terminates workers");
                    replacement=server();replacement.start();upstream.set(replacement.port());
                    try(var reconnect=login(relay.port(),"failure.a",5000)){
                        var cc=new ChatClient(reconnect);check(await(cc.history(id,null)).items().stream().anyMatch(m->m.id()==saved.id()),"History survives server restart on same DB");
                        check(await(cc.send(id,nonce,"before server restart")).id()==saved.id()&&count(actor,nonce)==1,"Retry across server restart does not duplicate");
                    }
                }
            }
        }finally{original.close();if(replacement!=null)replacement.close();}
        System.out.println("PASS DirectFailureCheck: "+checks+" (TLS frame faults, real AUTH/PG16; no stale-session probes or live services)");
    }
}
