import com.google.gson.*;
import com.group14.user.services.*;
import java.util.*;
import java.util.concurrent.*;

/** Packaged client API acceptance of GROUP/rejoin before and after DB restore. */
public final class ReleaseGroupCheck {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(20,TimeUnit.SECONDS);}
    private static int login(AccountClient account,String name,String password)throws Exception{var p=new JsonObject();p.addProperty("username",name);p.addProperty("password",password);return await(account.request("AUTH.LOGIN",p)).getAsJsonObject("user").get("userId").getAsInt();}
    public static void main(String[]args)throws Exception{
        boolean restored=args.length>0&&args[0].equals("restored");
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server class leaked");}catch(ClassNotFoundException expected){check(true,"Client-only classpath");}
        try(var a=new AccountClient(Runnable::run,s->{});var b=new AccountClient(Runnable::run,s->{})){
            login(a,ReleaseApiCheck.USER,ReleaseApiCheck.PASSWORD);int member=login(b,"package.friend","PackageOld!2026");var groups=new GroupClient(a);var ca=new ChatClient(a);var cb=new ChatClient(b);
            long conversation;
            if(restored){conversation=Long.parseLong(await(groups.groups(null)).items().stream().filter(g->g.name().equals("Packaged GROUP intervals")).findFirst().orElseThrow().conversationId());}
            else{
                var group=await(groups.createGroup("Packaged GROUP intervals",List.of(member)));conversation=Long.parseLong(group.conversationId());
                var incoming=new LinkedBlockingQueue<ChatClient.Message>();try(var sub=cb.subscribe(incoming::add,()->{})){
                    var first=await(ca.send(conversation,UUID.randomUUID(),"authorized before departure"));var event=incoming.poll(10,TimeUnit.SECONDS);check(event!=null&&event.id()==first.id(),"Packaged GROUP creates recipient event");
                    await(groups.removeMember(group.groupId(),member));await(ca.send(conversation,UUID.randomUUID(),"absent private interval"));await(groups.addMembers(group.groupId(),List.of(member)));
                    var nonce=UUID.randomUUID();var sent=await(cb.send(conversation,nonce,"authorized after return"));check(await(cb.send(conversation,nonce,"authorized after return")).id()==sent.id(),"Packaged group retry same stored message");
                }
            }
            var history=await(cb.history(conversation,null)).items();check(history.stream().anyMatch(m->"authorized before departure".equals(m.content())),"Pre-departure history retained");check(history.stream().anyMatch(m->"authorized after return".equals(m.content())),"Post-return history visible");check(history.stream().noneMatch(m->"absent private interval".equals(m.content())),"Absence remains invisible");
            check(await(cb.search("absent private interval",conversation,null)).items().isEmpty(),"Search excludes absence after restore/rejoin");
        }
        System.out.println("PASS ReleaseGroupCheck "+(restored?"restored":"full")+": "+checks+" (extracted client JAR/lib, regular GROUP/rejoin; no crypto claim)");
    }
}
