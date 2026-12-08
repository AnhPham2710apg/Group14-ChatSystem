import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.services.*;
import com.group14.user.services.ChatClient.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;

/** Real AUTH.LOGIN/TLS/production assembly and typed client, no stale-session probes or fake LOGIN. */
public final class DirectChatCheck {
    private static int checks;
    private static final String PASSWORD="DirectChat!2026";
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(20,TimeUnit.SECONDS);}
    private static JsonObject p(Object...items){var o=new JsonObject();for(int i=0;i<items.length;i+=2){if(items[i+1] instanceof Number n)o.addProperty((String)items[i],n);else o.addProperty((String)items[i],items[i+1].toString());}return o;}
    private static AccountClient login(int port,String name)throws Exception{
        var account=new AccountClient(Runnable::run,s->{},cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",port),cb,20000,60000,64,64));
        try{await(account.request("AUTH.LOGIN",p("username",name,"password",PASSWORD)));return account;}catch(Exception e){account.close();throw e;}
    }
    private static void denied(CompletableFuture<?> f,String code)throws Exception{try{await(f);throw new AssertionError("Expected "+code);}catch(ExecutionException e){Throwable t=e.getCause();while(t.getCause()!=null)t=t.getCause();check(t instanceof ClientTransport.RemoteError r&&r.code().equals(code),"Expected "+code+", got "+t);}}
    public static void main(String[]args)throws Exception{
        var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        var registration=new RegistrationService(db);
        int aId=registration.register(new RegistrationRequest("direct.a",PASSWORD,"Direct A","direct.a@example.test","",null,"OTHER"));
        int bId=registration.register(new RegistrationRequest("direct.b",PASSWORD,"Direct B","direct.b@example.test","",null,"OTHER"));
        int cId=registration.register(new RegistrationRequest("direct.c",PASSWORD,"Direct C","direct.c@example.test","",null,"OTHER"));
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(email,pw)->{throw new AssertionError("No mail in DIRECT acceptance");},prompt->{throw new AssertionError("No live provider in DIRECT acceptance");});
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();
            try(var a=login(server.port(),"direct.a");var b=login(server.port(),"direct.b");var c=login(server.port(),"direct.c")){
                var ca=new ChatClient(a);var cb=new ChatClient(b);var cc=new ChatClient(c);
                check(await(ca.conversations(null)).items().isEmpty(),"A initially empty");
                long id=await(ca.openDirect(bId));check(id==await(ca.openDirect(bId)),"DIRECT pair unique on reopen");
                check(await(ca.conversations(null)).items().size()==1,"Opener sees empty conversation");
                check(await(cb.conversations(null)).items().isEmpty(),"Recipient does not see unopened empty conversation");
                denied(cc.history(id,null),"NOT_FOUND");denied(ca.openDirect(aId),"VALIDATION_ERROR");
                var received=new LinkedBlockingQueue<Message>();var deliveries=new LinkedBlockingQueue<Boolean>();
                try(var sub=cb.subscribe(received::add,()->{});var reads=ca.subscribe(m->{},()->deliveries.add(true))){
                    var nonce=UUID.randomUUID();var first=await(ca.send(id,nonce,"hello DIRECT ✓"));var duplicate=await(ca.send(id,nonce,"hello DIRECT ✓"));
                    check(first.id()==duplicate.id(),"Retry uses same stored message");
                    var event=received.poll(10,TimeUnit.SECONDS);check(event!=null&&event.id()==first.id(),"Recipient receives real MESSAGE.CREATED");
                    check(received.poll(250,TimeUnit.MILLISECONDS)==null,"Duplicate retry does not republish");
                    check(await(cb.conversations(null)).items().size()==1,"First commit makes conversation visible to recipient");
                    check(await(cb.history(id,null)).items().getFirst().content().equals("hello DIRECT ✓"),"Typed history round trip");
                    await(cb.ack(id,first.id(),true));check(deliveries.poll(10,TimeUnit.SECONDS)!=null,"Delivery/read event published");
                    check(await(ca.search("DIRECT",id,null)).items().getFirst().message()==first.id(),"Search uses real visibility");
                    check(await(ca.around(id,first.id())).getFirst().id()==first.id(),"Around locates target");
                    await(ca.hide(id,first.id()));check(await(ca.history(id,null)).items().isEmpty(),"Hide is actor local");
                    check(await(cb.history(id,null)).items().size()==1,"Peer still sees hidden message");
                    check(await(ca.search("DIRECT",id,null)).items().isEmpty(),"Hidden content absent from search");
                    await(cb.clear(id,first.id()));check(await(cb.history(id,null)).items().isEmpty(),"Clear actor history");
                    check(await(cb.conversations(null)).items().size()==1&&await(ca.conversations(null)).items().size()==1,"CLEAR/HIDE preserve conversation membership");
                    long ac=await(ca.openDirect(cId));check(ac==await(cc.openDirect(aId)),"Peer explicitly opens same empty DIRECT");
                    check(await(cc.conversations(null)).items().size()==1,"Explicit peer open visible");
                    check(await(c.request("MESSAGES.CLEAR",p("conversationId",Long.toString(ac)))).get("clearedBeforeMessageId").getAsString().equals("0"),
                            "CLEAR without visible messages succeeds with no watermark");
                    denied(cc.clear(id),"NOT_FOUND");
                    var old=await(ca.send(id,UUID.randomUUID(),"old watermark"));
                    var latest=await(ca.send(id,UUID.randomUUID(),"latest watermark"));
                    await(cb.clear(id,old.id()));
                    check(await(cb.history(id,null)).items().stream().map(Message::id).toList().equals(List.of(latest.id())),
                            "Legacy explicit CLEAR keeps messages newer than its validated watermark");
                    var other=await(ca.send(ac,UUID.randomUUID(),"different conversation watermark"));
                    denied(cb.clear(id,other.id()),"NOT_FOUND");
                    var cleared=await(b.request("MESSAGES.CLEAR",p("conversationId",Long.toString(id))));
                    check(cleared.get("clearedBeforeMessageId").getAsLong()==latest.id()&&await(cb.history(id,null)).items().isEmpty(),
                            "Server CLEAR returns its latest visible watermark and hides the whole history");
                    var fresh=await(ca.send(id,UUID.randomUUID(),"after server CLEAR"));
                    check(await(cb.history(id,null)).items().stream().map(Message::id).toList().equals(List.of(fresh.id())),
                            "Message sent after server CLEAR remains visible");
                    check(await(ca.history(id,null)).items().stream().map(Message::id).toList().equals(List.of(old.id(),latest.id(),fresh.id())),
                            "Server CLEAR preserves the peer's history and existing HIDE");
                    var concurrentNonce=UUID.randomUUID();var one=ca.send(id,concurrentNonce,"concurrent retry");var two=ca.send(id,concurrentNonce,"concurrent retry");check(await(one).id()==await(two).id(),"Concurrent retry single message");
                    try(var reconnected=login(server.port(),"direct.a")){check(await(new ChatClient(reconnected).send(id,concurrentNonce,"concurrent retry")).id()==await(one).id(),"Retry after fresh login retains idempotency");}
                    await(b.request("BLOCKS.ADD",p("targetUserId",aId)));denied(ca.send(id,UUID.randomUUID(),"blocked"),"FORBIDDEN");denied(ca.openDirect(bId),"FORBIDDEN");
                    await(b.request("BLOCKS.REMOVE",p("targetUserId",aId)));check(await(ca.send(id,UUID.randomUUID(),"after unblock")).id()>first.id(),"Fresh send after unblock");
                    denied(a.request("MESSAGES.SEND",p("conversationId",Long.toString(id),"clientMessageId",UUID.randomUUID().toString(),"content","spoof","senderUserId",bId)),"VALIDATION_ERROR");
                    denied(cc.send(id,UUID.randomUUID(),"outsider"),"NOT_FOUND");
                    b.close();await(ca.send(id,UUID.randomUUID(),"offline catchup"));
                    try(var reconnected=login(server.port(),"direct.b")){check(await(new ChatClient(reconnected).history(id,null)).items().stream().anyMatch(m->"offline catchup".equals(m.content())),"Offline messages load after relogin");}
                    for(int i=0;i<4;i++)await(ca.send(id,UUID.randomUUID(),"page "+i));
                    var page=await(a.request("MESSAGES.LIST",p("conversationId",Long.toString(id),"pageSize",2)));check(page.getAsJsonArray("items").size()==2&&page.get("hasMore").getAsBoolean(),"Keyset latest page bounded");
                    var previous=await(a.request("MESSAGES.LIST",p("conversationId",Long.toString(id),"pageSize",2,"beforeMessageId",page.get("nextCursor").getAsString())));check(previous.getAsJsonArray("items").size()==2,"Keyset older page");
                    try(var conn=db.openConnection();var s=conn.prepareStatement("SELECT count(*) FROM messages WHERE sender_id=? AND client_message_id=?")){s.setInt(1,aId);s.setObject(2,concurrentNonce);try(var rs=s.executeQuery()){rs.next();check(rs.getInt(1)==1,"DB confirms one nonce row");}}
                }
            }
        }
        System.out.println("PASS DirectChatCheck: "+checks+" (production AUTH/TLS/PG16; no stale-session probes, live mail or provider)");
    }
}
