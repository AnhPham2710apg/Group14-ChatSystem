import com.google.gson.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;

/** Compiled and run only against extracted client JARs, never target/classes. */
public final class ReleaseApiCheck {
    private static int checks;
    public static final String USER="package.preflight",PASSWORD="PackageNew!2026",NAME="Packaged profile verified";
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static JsonObject p(Object...items){var o=new JsonObject();for(int i=0;i<items.length;i+=2){if(items[i+1] instanceof Number n)o.addProperty((String)items[i],n);else o.addProperty((String)items[i],(String)items[i+1]);}return o;}
    private static JsonObject call(ClientTransport c,String action,JsonObject data)throws Exception{return c.request(action,data).get(15,TimeUnit.SECONDS);}
    private static void login(ClientTransport c,String name,String password)throws Exception{call(c,"AUTH.LOGIN",p("username",name,"password",password));}
    private static ClientTransport connect()throws Exception{return ClientTransport.connect(Runnable::run);}
    private static void denied(ClientTransport c,String action,JsonObject data,String...codes)throws Exception{
        try{call(c,action,data);throw new AssertionError("Expected rejection");}catch(ExecutionException e){check(e.getCause() instanceof ClientTransport.RemoteError r&&Set.of(codes).contains(r.code()),"Server authorization rejection");}
    }
    public static void main(String[]args)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Client classpath contains server application");}
        catch(ClassNotFoundException expected){check(true,"Client-only application classpath");}
        String mode=args.length==0?"full":args[0];
        if(mode.equals("ping")){
            Exception last=null;
            for(int i=0;i<20;i++)try(var c=connect()){check(call(c,"SYSTEM.PING",new JsonObject()).has("serverTime"),"TLS ping from client JAR");System.out.println("PASS ReleaseApiCheck ping: "+checks);return;}
                catch(java.io.IOException e){last=e;Thread.sleep(250);}
            throw new AssertionError("Packaged server did not start",last);
        }
        if(mode.equals("restored")){
            try(var c=connect()){login(c,USER,PASSWORD);check(call(c,"ACCOUNT.GET",new JsonObject()).getAsJsonObject("user").get("fullName").getAsString().equals(NAME),"Profile/password survive V2 restore");
                check(call(c,"FRIENDS.LIST",new JsonObject()).getAsJsonArray("items").size()==1,"Friendship survives V2 restore");}
            System.out.println("PASS ReleaseApiCheck restored: "+checks);return;
        }
        String old="PackageOld!2026";
        try(var a=connect();var b=connect();var peer=connect();var admin=connect()){
            var created=call(a,"AUTH.REGISTER",p("username",USER,"password",old,"fullName","Packaged user","email","package.preflight@example.test","address","","gender","OTHER"));
            int user=created.get("userId").getAsInt();check(user>0,"Register through packaged server");
            int friend=call(peer,"AUTH.REGISTER",p("username","package.friend","password",old,"fullName","Package friend","email","package.friend@example.test","address","","gender","OTHER")).get("userId").getAsInt();
            login(a,USER,old);login(b,USER,old);login(peer,"package.friend",old);login(admin,"admin","DemoV1!2026");
            check(call(a,"ACCOUNT.UPDATE",p("fullName",NAME,"email","package.preflight@example.test","address","Release test","dob","2005-01-01","gender","OTHER")).getAsJsonObject("user").get("fullName").getAsString().equals(NAME),"Profile update from client JAR");
            int invitation=call(a,"FRIEND_REQUESTS.SEND",p("targetUserId",friend)).get("friendshipId").getAsInt();
            call(peer,"FRIEND_REQUESTS.ACCEPT",p("friendshipId",invitation));
            check(call(a,"FRIENDS.LIST",new JsonObject()).getAsJsonArray("items").size()==1,"Real friendship in packaged runtime");
            var revoked=new LinkedBlockingQueue<JsonObject>();
            try(var listener=b.subscribe("SESSION.REVOKED",revoked::add)){
                check(call(a,"ACCOUNT.CHANGE_PASSWORD",p("currentPassword",old,"newPassword",PASSWORD)).get("changed").getAsBoolean(),"Change password");
                check(revoked.poll(10,TimeUnit.SECONDS)!=null,"Other packaged client session revoked");
            }
            denied(b,"ACCOUNT.GET",new JsonObject(),"UNAUTHENTICATED","SESSION_REVOKED");
            denied(b,"AUTH.LOGIN",p("username",USER,"password",old),"INVALID_CREDENTIALS");
            login(b,USER,PASSWORD);
            call(admin,"ADMIN.USERS.SET_STATE",p("targetUserId",user,"state","LOCKED"));
            denied(b,"ACCOUNT.GET",new JsonObject(),"UNAUTHENTICATED","SESSION_REVOKED");
            call(admin,"ADMIN.USERS.SET_STATE",p("targetUserId",user,"state","ACTIVE"));
            login(b,USER,PASSWORD);check(call(b,"ACCOUNT.GET",new JsonObject()).getAsJsonObject("user").get("fullName").getAsString().equals(NAME),"Unlock permits fresh login and preserves profile");
            call(b,"BLOCKS.ADD",p("targetUserId",friend));check(call(b,"BLOCKS.LIST",new JsonObject()).getAsJsonArray("items").size()==1,"Block directory");
            call(b,"BLOCKS.REMOVE",p("targetUserId",friend));check(call(b,"FRIENDS.LIST",new JsonObject()).getAsJsonArray("items").isEmpty(),"Unblock does not restore friendship");
            invitation=call(b,"FRIEND_REQUESTS.SEND",p("targetUserId",friend)).get("friendshipId").getAsInt();call(peer,"FRIEND_REQUESTS.ACCEPT",p("friendshipId",invitation));
        }
        System.out.println("PASS ReleaseApiCheck full: "+checks+" (actual Server.jar/client.jar over TLS; no live mail/provider)");
    }
}
