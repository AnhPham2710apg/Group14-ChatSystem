import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;

/** Spec-derived boundary tests via production AUTH/TLS/PG16, including null-user audit pagination. */
public final class AdminFinalCheck {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static JsonObject payload(Object...pairs){var p=new JsonObject();for(int i=0;i<pairs.length;i+=2){if(pairs[i+1] instanceof Number n)p.addProperty((String)pairs[i],n);else p.addProperty((String)pairs[i],(String)pairs[i+1]);}return p;}
    private static JsonObject call(ClientTransport c,String action,JsonObject p)throws Exception{return c.request(action,p).get(20,TimeUnit.SECONDS);}
    private static Set<Integer> filtered(ClientTransport c,String action,String prefix,String comparator,int threshold)throws Exception{
        String cursor=null;var ids=new HashSet<Integer>();int pages=0;
        do{
            var p=payload("query",prefix,"comparator",comparator,"threshold",threshold,"pageSize",1);
            if(action.equals("ADMIN.ACTIVITY.LIST")){p.addProperty("from","2000-01-01");p.addProperty("until","2100-01-01");}
            if(cursor!=null)p.addProperty("cursor",cursor);
            var page=call(c,action,p);for(var row:page.getAsJsonArray("items"))check(ids.add(row.getAsJsonObject().get("userId").getAsInt()),"No duplicate across keyset pages");
            cursor=page.has("nextCursor")&&!page.get("nextCursor").isJsonNull()?page.get("nextCursor").getAsString():null;
            check(++pages<20,"Bounded keyset pagination");
        }while(cursor!=null);
        return ids;
    }
    public static void main(String[]args)throws Exception{
        var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        String prefix="CodeA "+UUID.randomUUID().toString().substring(0,8),pass="CodeA-test!2026";
        int[] users=new int[4];var reg=new RegistrationService(db);
        for(int i=0;i<4;i++)users[i]=reg.register(new RegistrationRequest("codea."+i+"."+UUID.randomUUID().toString().substring(0,8),pass,prefix+" "+i,"codea."+i+"."+UUID.randomUUID()+"@example.test","",null,"OTHER"));
        db.inTransaction(c->{
            try(var s=c.prepareStatement("INSERT INTO friendships(user_id1,user_id2,status,requested_by) VALUES(?,?,'ACCEPTED',?)")){
                for(int i:List.of(1,2)){s.setInt(1,Math.min(users[i],users[3]));s.setInt(2,Math.max(users[i],users[3]));s.setInt(3,users[3]);s.executeUpdate();}
            }
            try(var s=c.prepareStatement("INSERT INTO app_open_events(user_id,launch_id,opened_at) VALUES(?,?,CURRENT_TIMESTAMP)")){
                for(int i=0;i<3;i++)for(int n=0;n<=i;n++){s.setInt(1,users[i]);s.setObject(2,UUID.randomUUID());s.executeUpdate();}
            }
            return null;
        });
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No SMTP in Admin checks");},p->{throw new AssertionError("No provider in Admin checks");});
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();try(var admin=new ClientTransport(TLSUtil.createSSLSocket("localhost",server.port()),Runnable::run,20000,60000,64,64)){
                call(admin,"AUTH.LOGIN",payload("username","admin","password","DemoV1!2026"));
                for(var operator:List.of("LT","EQ","GT","LE","GE")){
                    Set<Integer> expected=switch(operator){case "LT"->Set.of(users[0]);case "EQ"->Set.of(users[1],users[2]);case "GT"->Set.of(users[3]);case "LE"->Set.of(users[0],users[1],users[2]);default->Set.of(users[1],users[2],users[3]);};
                    check(filtered(admin,"ADMIN.FRIEND_STATS.LIST",prefix,operator,1).equals(expected),"Friend count "+operator+" respects strict/inclusive boundary");
                    expected=switch(operator){case "LT"->Set.of(users[0]);case "EQ"->Set.of(users[1]);case "GT"->Set.of(users[2]);case "LE"->Set.of(users[0],users[1]);default->Set.of(users[1],users[2]);};
                    check(filtered(admin,"ADMIN.ACTIVITY.LIST",prefix,operator,2).equals(expected),"Activity count "+operator+" respects strict/inclusive boundary");
                }
                check(filtered(admin,"ADMIN.FRIEND_STATS.LIST",prefix,"LT",0).isEmpty(),"Strict less than zero returns no users");
                String historical="codea.hist."+UUID.randomUUID();int[] logIds=new int[3];
                db.inTransaction(c->{
                    try(var s=c.prepareStatement("UPDATE users SET full_name=?,username=? WHERE user_id=?")){s.setString(1,prefix+" renamed");s.setString(2,"codea.renamed."+UUID.randomUUID().toString().substring(0,8));s.setInt(3,users[0]);s.executeUpdate();}
                    try(var s=c.prepareStatement("INSERT INTO logins(user_id,attempted_username,status,login_time) VALUES(?,?,'FAILED','2026-01-01T00:00:00Z') RETURNING login_id")){
                        for(int i=0;i<3;i++){if(i==1)s.setNull(1,java.sql.Types.INTEGER);else s.setInt(1,users[0]);s.setString(2,historical);try(var r=s.executeQuery()){r.next();logIds[i]=r.getInt(1);}}
                    }
                    return null;
                });
                db.inTransaction(c->{try(var s=c.prepareStatement("SELECT change_account_state(?,'LOCKED',true)")){s.setInt(1,users[0]);s.execute();}return null;});
                int maxPages=db.inTransaction(c->{try(var query=c.createStatement();var r=query.executeQuery("SELECT count(*) FROM logins")){r.next();return r.getInt(1)+10;}});
                for(String order:List.of("ASC","DESC")){
                    var found=new ArrayList<Integer>();String cursor=null;int pages=0;
                    do{
                        var p=payload("order",order,"pageSize",1);if(cursor!=null)p.addProperty("cursor",cursor);
                        var page=call(admin,"ADMIN.LOGINS.LIST",p);
                        for(var value:page.getAsJsonArray("items")){
                            var r=value.getAsJsonObject();int id=r.get("loginId").getAsInt();
                            if(Arrays.stream(logIds).anyMatch(n->n==id)){
                                found.add(id);check(r.get("attemptedUsername").getAsString().equals(historical),"Historical username retained after rename");
                                check(r.get("fullName").getAsString().equals(id==logIds[1]?"":prefix+" renamed"),"Current linked name and missing user represented without dropping audit row");
                            }
                        }
                        cursor=page.has("nextCursor")&&!page.get("nextCursor").isJsonNull()?page.get("nextCursor").getAsString():null;
                        check(++pages<=maxPages,"Login cursor finishes");
                    }while(cursor!=null);
                    var expected=order.equals("ASC")?List.of(logIds[0],logIds[1],logIds[2]):List.of(logIds[2],logIds[1],logIds[0]);
                    check(found.equals(expected),"Tied timestamps retain stable "+order+" audit ordering including null user");
                }
            }
        }
        System.out.println("PASS AdminFinalCheck: "+checks+" (real AUTH/TLS/PG16; name/null-user audit and LT/EQ/GT/LE/GE boundaries/pagination)");
    }
}
