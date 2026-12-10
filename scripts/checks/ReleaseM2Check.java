import com.google.gson.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;

/** Packaged-client-only M2 acceptance; same Server.jar as release preflight, no JDBC/server classpath. */
public final class ReleaseM2Check {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(20,TimeUnit.SECONDS);}
    private static JsonObject p(Object...pairs){var o=new JsonObject();for(int i=0;i<pairs.length;i+=2){if(pairs[i+1] instanceof Number n)o.addProperty(pairs[i].toString(),n);else o.addProperty(pairs[i].toString(),pairs[i+1].toString());}return o;}
    private static JsonObject call(AccountClient c,String action,Object...pairs)throws Exception{return await(c.request(action,p(pairs)));}
    private static int login(AccountClient c,String name,String password)throws Exception{return call(c,"AUTH.LOGIN","username",name,"password",password).getAsJsonObject("user").get("userId").getAsInt();}
    private static JsonArray reports(AccountClient admin)throws Exception{return call(admin,"ADMIN.SPAM.LIST","username","package.friend","status","DISMISSED").getAsJsonArray("items");}
    private static JsonArray activity(AccountClient admin)throws Exception{return call(admin,"ADMIN.ACTIVITY.LIST","from","2026-01-01","until","2027-01-01","query",ReleaseApiCheck.NAME).getAsJsonArray("items");}
    public static void main(String[]args)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server leaked into client");}catch(ClassNotFoundException expected){check(true,"Client-only runtime");}
        boolean restored=args.length>0&&args[0].equals("restored");
        try(var owner=new AccountClient(Runnable::run,s->{});var member=new AccountClient(Runnable::run,s->{});var admin=new AccountClient(Runnable::run,s->{})){
            int ownerId=login(owner,ReleaseApiCheck.USER,ReleaseApiCheck.PASSWORD),memberId=login(member,"package.friend","PackageOld!2026");login(admin,"admin","DemoV1!2026");
            var groups=new GroupClient(owner);var memberGroups=new GroupClient(member);
            if(restored){
                var saved=await(memberGroups.groups(null)).items().stream().filter(g->g.name().equals("Packaged M2 renamed")).findFirst().orElseThrow();var detail=await(memberGroups.group(saved.groupId()));
                check(detail.members().stream().anyMatch(m->m.userId()==memberId&&m.role().equals("OWNER")),"Group owner transfer survives restore");
                check(!reports(admin).isEmpty(),"Dismissed report survives restore");
                check(!activity(admin).isEmpty()&&activity(admin).get(0).getAsJsonObject().get("openCount").getAsLong()>=1,"App-open data survives restore");
            }else{
                var previousActivity=activity(admin);
                long previousOpens=previousActivity.isEmpty()?0:previousActivity.get(0).getAsJsonObject().get("openCount").getAsLong();
                var launch=UUID.randomUUID().toString();call(owner,"APP.OPEN","launchId",launch);call(owner,"APP.OPEN","launchId",launch);
                check(activity(admin).get(0).getAsJsonObject().get("openCount").getAsLong()==previousOpens+1,"Packaged launch retry adds exactly one app open");
                try(var third=new AccountClient(Runnable::run,s->{})){
                    int thirdId=call(third,"AUTH.REGISTER","username","package.m2.third","password","PackageThird!2026","fullName","Packaged third member","email","package.m2.third@example.test","address","","gender","OTHER").get("userId").getAsInt();
                    login(third,"package.m2.third","PackageThird!2026");var group=await(groups.createGroup("Packaged M2 group",List.of(memberId,thirdId)));
                    check(await(new GroupClient(third).group(group.groupId())).members().size()==3,"Packaged group creation has real roster");
                    await(groups.renameGroup(group.groupId(),"Packaged M2 renamed"));check(await(memberGroups.group(group.groupId())).group().name().equals("Packaged M2 renamed"),"Peer sees committed rename");
                    await(groups.setRole(group.groupId(),memberId,"ADMIN"));check(await(memberGroups.group(group.groupId())).members().stream().anyMatch(m->m.userId()==memberId&&m.role().equals("ADMIN")),"Packaged role promotion");
                    await(groups.removeMember(group.groupId(),thirdId));
                    try{await(new GroupClient(third).group(group.groupId()));throw new AssertionError("Removed member still has access");}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&Set.of("NOT_FOUND","FORBIDDEN").contains(r.code()),"Removed member cannot reload roster");}
                    await(groups.leaveGroup(group.groupId(),memberId));check(await(memberGroups.group(group.groupId())).members().stream().anyMatch(m->m.userId()==memberId&&m.role().equals("OWNER")),"Explicit owner transfer on leave");
                }
                long direct=await(new ChatClient(member).openDirect(ownerId));await(new ChatClient(member).send(direct,UUID.randomUUID(),"Packaged incoming message for spam"));
                var spam=new SpamClient(owner);int report=await(spam.report(memberId,"SPAM","Packaged M2 acceptance"));check(await(spam.report(memberId,"SPAM","Packaged M2 acceptance"))==report,"Report deduplicates within unlock cycle");
                check(call(admin,"ADMIN.SPAM.RESOLVE","reportId",report,"resolution","DISMISSED").getAsJsonObject("report").get("status").getAsString().equals("DISMISSED"),"Packaged Admin dismisses report");
                check(!reports(admin).isEmpty(),"Packaged Admin lists report");
            }
        }
        System.out.println("PASS ReleaseM2Check "+(restored?"restored":"full")+": "+checks+" (extracted client JARs; real groups/activity/spam, no group send/crypto claim)");
    }
}
