import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.group.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;

/** Three clients, real production AUTH/TLS/PG16 and regular GROUP sends; no rejoin policy assumption. */
public final class GroupSendCheck {
    private static int checks;private static JdbcDatabase db;
    private static final String PASSWORD="GroupSend!2026";
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(20,TimeUnit.SECONDS);}
    private static JsonObject p(Object...pairs){var o=new JsonObject();for(int i=0;i<pairs.length;i+=2){if(pairs[i+1] instanceof Number n)o.addProperty(pairs[i].toString(),n);else o.addProperty(pairs[i].toString(),pairs[i+1].toString());}return o;}
    private static AccountClient login(int port,String name)throws Exception{var a=new AccountClient(Runnable::run,s->{},cb->new ClientTransport(TLSUtil.createSSLSocket("localhost",port),cb,15000,60000,64,64));try{await(a.request("AUTH.LOGIN",p("username",name,"password",PASSWORD)));return a;}catch(Exception e){a.close();throw e;}}
    private static void denied(CompletableFuture<?> f,String...codes)throws Exception{try{await(f);throw new AssertionError("Expected denial");}catch(ExecutionException e){Throwable t=e.getCause();while(t.getCause()!=null)t=t.getCause();check(t instanceof ClientTransport.RemoteError r&&Set.of(codes).contains(r.code()),"Server denial "+t);}}
    private static long scalar(String sql,Object...args)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
    private static void sql(String sql,Object...args)throws Exception{try(var c=db.openConnection();var s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.execute();}}
    private static ChatClient.Message event(BlockingQueue<ChatClient.Message> queue,String text)throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);while(System.nanoTime()<end){var m=queue.poll(100,TimeUnit.MILLISECONDS);if(m!=null&&text.equals(m.content()))return m;}throw new AssertionError("Missing group event "+text);}
    public static void main(String[]args)throws Exception{
        db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));var registration=new RegistrationService(db);var users=new ArrayList<Integer>();
        for(String name:List.of("owner","member","third","outsider"))users.add(registration.register(new RegistrationRequest("groupsend."+name,PASSWORD,"Group "+name,"groupsend."+name+"@example.test","",null,"OTHER")));
        int owner=users.get(0),member=users.get(1),third=users.get(2);var registry=new SessionRegistry();
        var dispatcher=ServerMain.createDispatcher(db,registry,(e,pw)->{throw new AssertionError("No SMTP");},prompt->{throw new AssertionError("No provider");});
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){server.start();
            try(var a=login(server.port(),"groupsend.owner");var b=login(server.port(),"groupsend.member");var c=login(server.port(),"groupsend.third");var outsider=login(server.port(),"groupsend.outsider")){
                var ga=new GroupClient(a);var ca=new ChatClient(a);var cb=new ChatClient(b);var cc=new ChatClient(c);var group=await(ga.createGroup("Regular group",List.of(member,third)));long id=Long.parseLong(group.conversationId());
                var eb=new LinkedBlockingQueue<ChatClient.Message>();var ec=new LinkedBlockingQueue<ChatClient.Message>();var eo=new LinkedBlockingQueue<ChatClient.Message>();var delivery=new LinkedBlockingQueue<Boolean>();
                try(var sb=cb.subscribe(eb::add,()->{});var sc=cc.subscribe(ec::add,()->{});var so=new ChatClient(outsider).subscribe(eo::add,()->{});var sd=ca.subscribe(m->{},()->delivery.add(true))){
                    var nonce=UUID.randomUUID();var first=await(ca.send(id,nonce,"group hello"));check(event(eb,"group hello").id()==first.id()&&event(ec,"group hello").id()==first.id(),"Both members receive committed message");check(eo.poll(250,TimeUnit.MILLISECONDS)==null,"Outsider receives no group event");
                    check(await(cb.history(id,null)).items().getFirst().id()==first.id(),"Shared history path works for GROUP");await(cb.ack(id,first.id(),true));check(delivery.poll(10,TimeUnit.SECONDS)!=null,"GROUP ACK uses delivery event path");
                    check(await(ca.send(id,nonce,"group hello")).id()==first.id(),"Sequential group retry same message");check(eb.poll(250,TimeUnit.MILLISECONDS)==null&&ec.poll(250,TimeUnit.MILLISECONDS)==null,"Retry creates no extra event");
                    UUID parallel=UUID.randomUUID();var one=cb.send(id,parallel,"concurrent group retry");var two=cb.send(id,parallel,"concurrent group retry");check(await(one).id()==await(two).id()&&scalar("SELECT count(*) FROM messages WHERE sender_id=? AND client_message_id=?",member,parallel)==1,"Concurrent retry one DB row");
                    denied(new ChatClient(outsider).send(id,UUID.randomUUID(),"outsider"),"NOT_FOUND","FORBIDDEN");denied(new ChatClient(outsider).history(id,null),"NOT_FOUND");
                    check(await(cb.search("group hello",id,null)).items().size()==1&&await(cb.around(id,first.id())).stream().anyMatch(m->m.id()==first.id()),"GROUP search and around use shared visibility");
                    await(cb.hide(id,first.id()));check(await(cb.search("group hello",id,null)).items().isEmpty()&&await(cc.history(id,null)).items().stream().anyMatch(m->m.id()==first.id()),"GROUP HIDE remains actor-local");
                    c.close();var offline=await(ca.send(id,UUID.randomUUID(),"offline GROUP"));try(var fresh=login(server.port(),"groupsend.third")){check(await(new ChatClient(fresh).history(id,null)).items().stream().anyMatch(m->m.id()==offline.id()),"Offline member catches up on fresh login");}
                    await(ga.removeMember(group.groupId(),member));eb.clear();var after=await(ca.send(id,UUID.randomUUID(),"after kick"));check(eb.poll(250,TimeUnit.MILLISECONDS)==null,"Removed member receives no new event");denied(cb.send(id,UUID.randomUUID(),"removed"),"NOT_FOUND","FORBIDDEN");
                    check(await(cb.history(id,null)).items().stream().noneMatch(m->m.id()==after.id()),"Departed member cannot read post-kick history");
                    sql("UPDATE chat_groups SET is_encrypted=true WHERE group_id=?",group.groupId());denied(ca.send(id,UUID.randomUUID(),"plaintext in encrypted"),"FORBIDDEN");sql("UPDATE chat_groups SET is_encrypted=false WHERE group_id=?",group.groupId());
                    sql("UPDATE chat_groups SET closed_at=clock_timestamp() WHERE group_id=?",group.groupId());denied(ca.send(id,UUID.randomUUID(),"closed group"),"FORBIDDEN");sql("UPDATE chat_groups SET closed_at=NULL WHERE group_id=?",group.groupId());
                    await(ga.addMembers(group.groupId(),List.of(member)));var rejoined=await(ca.send(id,UUID.randomUUID(),"after rejoin"));
                    var visible=await(cb.history(id,null)).items();check(visible.stream().anyMatch(m->m.id()==offline.id())&&visible.stream().anyMatch(m->m.id()==rejoined.id())&&visible.stream().noneMatch(m->m.id()==after.id()),"Rejoin retains authorized old history but hides absent interval");
                    check(visible.stream().noneMatch(m->m.id()==first.id()),"HIDE survives rejoin");
                    check(await(cb.search("after kick",id,null)).items().isEmpty(),"Search excludes absent interval after rejoin");denied(cb.around(id,after.id()),"NOT_FOUND");
                    await(cb.ack(id,offline.id(),true));check(true,"ACK old authorized interval after rejoin");
                    await(cb.clear(id,offline.id()));check(await(cb.history(id,null)).items().stream().noneMatch(m->m.id()<=offline.id()),"CLEAR still applies across preserved intervals");
                    await(cb.clear(id));check(await(cb.history(id,null)).items().isEmpty(),"Server CLEAR hides remaining visible history after rejoin");
                    check(await(ca.history(id,null)).items().stream().anyMatch(m->m.id()==rejoined.id()),"Server CLEAR leaves other group members' history intact");
                    try(var freshOwner=login(server.port(),"groupsend.owner")){
                        var cf=new ChatClient(freshOwner);var gf=new GroupClient(freshOwner);var race=await(gf.createGroup("kick first",List.of(member)));long raceId=Long.parseLong(race.conversationId());
                        // Real send waits for membership transaction, then observes committed removal.
                        var membership=new GroupMembershipService(db);
                        try(var blocker=db.openConnection()){
                            DatabaseBarriers.lockUsers(blocker,owner,member);var removal=CompletableFuture.supplyAsync(()->{try{return membership.remove(new GroupMembershipService.Actor(owner,scalar("SELECT auth_version FROM users WHERE user_id=?",owner)),race.groupId(),member);}catch(Exception e){throw new CompletionException(e);}});
                            DatabaseBarriers.waiters(blocker,1);var pending=cb.send(raceId,UUID.randomUUID(),"must reject after kick");DatabaseBarriers.waiters(blocker,2);blocker.commit();await(removal);denied(pending,"FORBIDDEN","NOT_FOUND");check(scalar("SELECT count(*) FROM messages WHERE conversation_id=?",raceId)==0,"Kick-first lock ordering prevents insert");
                        }
                        // Send holds conversation SHARE until commit, so leave boundary includes that message.
                        var sendFirst=await(gf.createGroup("send first",List.of(member)));long sid=Long.parseLong(sendFirst.conversationId());
                        try(var barrier=db.openConnection()){
                            barrier.setAutoCommit(false);try(var s=barrier.prepareStatement("SELECT conversation_id FROM conversations WHERE conversation_id=? FOR UPDATE")){s.setLong(1,sid);s.executeQuery().close();}
                            var sending=cb.send(sid,UUID.randomUUID(),"before leave commit");DatabaseBarriers.waiters(barrier,1);var leaving=gf.removeMember(sendFirst.groupId(),member);DatabaseBarriers.waiters(barrier,2);barrier.commit();var sent=await(sending);await(leaving);check(await(cb.history(sid,null)).items().stream().anyMatch(m->m.id()==sent.id()),"Send-first is inside departure history boundary");
                        }
                        check(await(cf.send(id,UUID.randomUUID(),"still active")).id()>first.id(),"Regular group remains usable");
                    }
                }
            }
        }
        System.out.println("PASS GroupSendCheck: "+checks+" (regular GROUP, three AUTH/TLS clients, PG16, lock barriers; rejoin visibility checked; E2EE not certified)");
    }
}
