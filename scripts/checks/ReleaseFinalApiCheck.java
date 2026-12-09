import com.google.gson.*;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;
import java.time.LocalDate;
/** Additional semantic boundaries from the exact RC client JAR; UI controls have separate runners. */
public final class ReleaseFinalApiCheck {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static JsonObject p(Object...v){var o=new JsonObject();for(int i=0;i<v.length;i+=2){if(v[i+1] instanceof Number n)o.addProperty(v[i].toString(),n);else o.addProperty(v[i].toString(),v[i+1].toString());}return o;}
    private static JsonObject call(AccountClient c,String action,Object...v)throws Exception{return c.request(action,p(v)).get(20,TimeUnit.SECONDS);}
    private static JsonArray items(AccountClient c,String action,Object...v)throws Exception{return call(c,action,v).getAsJsonArray("items");}
    private static List<Integer> ids(JsonArray rows){var out=new ArrayList<Integer>();rows.forEach(x->out.add(x.getAsJsonObject().get("userId").getAsInt()));return out;}
    private static void denied(AccountClient c,String action,JsonObject data,String...codes)throws Exception{
        try{c.request(action,data).get(20,TimeUnit.SECONDS);throw new AssertionError("Unauthorized action succeeded: "+action);}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&Set.of(codes).contains(r.code()),"Server denies unauthorized "+action);}
    }
    public static void main(String[]args)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server leaked into RC client");}catch(ClassNotFoundException expected){check(true,"Client-only classpath");}
        try(var admin=new AccountClient(Runnable::run,x->{});var user=new AccountClient(Runnable::run,x->{});var stranger=new AccountClient(Runnable::run,x->{})){
            call(admin,"AUTH.LOGIN","username","admin","password","DemoV1!2026");call(user,"AUTH.LOGIN","username","workspace.member","password","WorkspaceM2!2026");
            var workspace=items(admin,"ADMIN.USERS.LIST","query","workspace.");check(workspace.size()==2,"Two workspace fixture users are present");
            for(String sort:List.of("NAME_ASC","NAME_DESC","CREATED_ASC","CREATED_DESC")){
                var all=items(admin,"ADMIN.USERS.LIST","query","workspace.","sort",sort);check(all.size()==2,"User sort keeps exact filtered fixture set: "+sort);
            }
            var first=call(admin,"ADMIN.USERS.LIST","query","workspace.","pageSize",1,"sort","NAME_ASC");
            check(first.getAsJsonArray("items").size()==1&&!first.get("nextCursor").isJsonNull(),"User paging returns a bounded first page");
            var second=call(admin,"ADMIN.USERS.LIST","query","workspace.","pageSize",1,"sort","NAME_ASC","cursor",first.get("nextCursor").getAsString());
            check(second.getAsJsonArray("items").size()==1&&!ids(first.getAsJsonArray("items")).equals(ids(second.getAsJsonArray("items"))),"Cursor page does not repeat user");
            int owner=workspace.asList().stream().map(JsonElement::getAsJsonObject).filter(o->o.get("username").getAsString().equals("workspace.owner")).findFirst().orElseThrow().get("userId").getAsInt();
            int member=workspace.asList().stream().map(JsonElement::getAsJsonObject).filter(o->o.get("username").getAsString().equals("workspace.member")).findFirst().orElseThrow().get("userId").getAsInt();
            var logins=items(admin,"ADMIN.LOGINS.LIST","targetUserId",owner,"order","DESC");check(!logins.isEmpty()&&logins.asList().stream().allMatch(x->{var o=x.getAsJsonObject();return o.get("userId").getAsInt()==owner&&o.has("fullName")&&o.has("attemptedUsername")&&o.has("loginTime");}),"Login audit includes username/name/time for exactly selected user");
            check(ids(items(admin,"ADMIN.FRIENDS.LIST","targetUserId",owner)).equals(List.of(member)),"Admin friend detail is scoped to selected user");
            for(String comparator:List.of("LT","EQ","GT","LE","GE")){
                var rows=items(admin,"ADMIN.FRIEND_STATS.LIST","query","workspace.","comparator",comparator,"threshold",1);
                int expected=Set.of("EQ","LE","GE").contains(comparator)?2:0;check(rows.size()==expected,"Friend comparison uses strict/equal boundary: "+comparator);
                for(var x:rows){var o=x.getAsJsonObject();check(o.get("directFriends").getAsInt()==1&&o.get("friendsWithTwoHops").getAsInt()==1,"Direct and two-hop counts exclude self/duplicates");}
            }
            var from=LocalDate.now().minusDays(1).toString();var until=LocalDate.now().plusDays(1).toString();
            var registrations=items(admin,"ADMIN.REGISTRATIONS.LIST","from",from,"until",until,"query","workspace.","sort","CREATED_ASC");check(registrations.size()==2,"Registration date/name filters include exactly new fixture users");
            check(items(admin,"ADMIN.REGISTRATIONS.LIST","from","2000-01-01","until","2000-01-02","query","workspace.").isEmpty(),"Registration empty date interval remains empty");
            var activity=items(admin,"ADMIN.ACTIVITY.LIST","from",from,"until",until,"query","workspace.");check(!activity.isEmpty(),"Activity records are present for actual UserApp launch");
            for(String comparator:List.of("LT","EQ","GT","LE","GE")){
                var rows=items(admin,"ADMIN.ACTIVITY.LIST","from",from,"until",until,"query","workspace.","comparator",comparator,"threshold",1);
                for(var x:rows){long n=x.getAsJsonObject().get("openCount").getAsLong();check(switch(comparator){case "LT"->n<1;case "EQ"->n==1;case "GT"->n>1;case "LE"->n<=1;default->n>=1;},"Activity numerical boundary: "+comparator);}
                var expected=activity.asList().stream().filter(x->{long n=x.getAsJsonObject().get("openCount").getAsLong();return switch(comparator){case "LT"->n<1;case "EQ"->n==1;case "GT"->n>1;case "LE"->n<=1;default->n>=1;};}).map(x->x.getAsJsonObject().get("userId").getAsInt()).collect(java.util.stream.Collectors.toSet());
                check(new HashSet<>(ids(rows)).equals(expected),"Activity filter returns exact boundary subset: "+comparator);
            }
            for(String type:List.of("REGISTRATIONS","ACTIVITY")){var months=items(admin,"ADMIN.STATS.MONTHLY","year",LocalDate.now().getYear(),"type",type);check(months.size()==12,"Monthly statistics has twelve months: "+type);}
            var groups=items(admin,"ADMIN.GROUPS.LIST","query","Workspace group","sort","NAME_ASC");check(groups.size()==1,"Group name filter finds exact created group");
            var detail=call(admin,"ADMIN.GROUPS.GET","groupId",groups.get(0).getAsJsonObject().get("groupId").getAsInt());
            check(detail.getAsJsonArray("members").size()==2&&detail.getAsJsonArray("members").asList().stream().filter(x->x.getAsJsonObject().get("role").getAsString().equals("OWNER")).count()==1,"Admin group detail distinguishes current OWNER from members");
            var spam=items(admin,"ADMIN.SPAM.LIST","username","workspace.owner","status","DISMISSED","sort","USERNAME_ASC");check(spam.size()==1,"Spam UI dismissal persists under username/status/sort filters");
            denied(user,"ADMIN.USERS.LIST",new JsonObject(),"FORBIDDEN");denied(user,"ADMIN.GROUPS.GET",p("groupId",groups.get(0).getAsJsonObject().get("groupId").getAsInt()),"FORBIDDEN");denied(stranger,"ADMIN.LOGINS.LIST",new JsonObject(),"UNAUTHENTICATED");
            check(items(admin,"ADMIN.USERS.LIST","query","audit.form.user","status","DELETED").size()==1,"Admin soft delete from UI persists");
        }
        System.out.println("PASS ReleaseFinalApiCheck: "+checks+" (RC client JAR/TLS, Admin semantic filters/paging/counts/audit/roles; not UI-only claims)");
    }
}
