import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import com.google.gson.JsonObject;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** One packaged client per JVM. The release wrapper starts peer and sender as separate processes. */
public final class ReleaseDirectCheck {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(20,TimeUnit.SECONDS);}
    public static void main(String[]args)throws Exception{
        boolean peer=args[0].equals("peer");Path sync=Path.of(args[1]);
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server leaked into client");}catch(ClassNotFoundException expected){check(true,"Client-only classpath");}
        try(var account=new AccountClient(Runnable::run,s->{})){
            var p=new JsonObject();p.addProperty("username",peer?"package.friend":ReleaseApiCheck.USER);p.addProperty("password",peer?"PackageOld!2026":ReleaseApiCheck.PASSWORD);await(account.request("AUTH.LOGIN",p));
            var chat=new ChatClient(account);var incoming=new LinkedBlockingQueue<ChatClient.Message>();
            try(var sub=chat.subscribe(incoming::add,()->{})){
                if(peer){
                    Files.writeString(sync.resolve("peer.ready"),"ready");
                    ChatClient.Message message=null;long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);
                    while(System.nanoTime()<end){var next=incoming.poll(200,TimeUnit.MILLISECONDS);if(next!=null&&"packaged process hello".equals(next.content())){message=next;break;}}
                    check(message!=null,"Independent peer process receives event");
                    long receivedId=message.id();check(await(chat.history(message.conversation(),null)).items().stream().anyMatch(m->m.id()==receivedId),"Peer loads committed message");
                    await(chat.ack(message.conversation(),message.id(),true));
                    await(chat.send(message.conversation(),UUID.randomUUID(),"packaged process reply"));
                }else{
                    long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);while(!Files.exists(sync.resolve("peer.ready"))&&System.nanoTime()<end)Thread.sleep(100);
                    check(Files.exists(sync.resolve("peer.ready")),"Peer is authenticated before send");
                    var friends=await(new SocialClient(account).list(SocialClient.Directory.FRIENDS,"package.friend",false,null));check(friends.items().size()==1,"Real peer from friend directory");
                    long id=await(chat.openDirect(friends.items().getFirst().userId()));var nonce=UUID.randomUUID();var sent=await(chat.send(id,nonce,"packaged process hello"));check(await(chat.send(id,nonce,"packaged process hello")).id()==sent.id(),"Packaged retry is idempotent");
                    boolean reply=false;end=System.nanoTime()+TimeUnit.SECONDS.toNanos(30);while(System.nanoTime()<end){var next=incoming.poll(200,TimeUnit.MILLISECONDS);if(next!=null&&"packaged process reply".equals(next.content())){reply=true;break;}}
                    check(reply,"Sender receives independent peer reply event");check(await(chat.history(id,null)).items().stream().filter(m->"packaged process hello".equals(m.content())).count()==1,"Stored history has one retried message");
                }
            }
        }
        System.out.println("PASS ReleaseDirectCheck "+args[0]+": "+checks+" (separate client JVM, extracted User.jar/lib only)");
    }
}
