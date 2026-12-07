import com.google.gson.*;
import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.*;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.llm.*;
import com.group14.server.session.SessionRegistry;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Explicit opt-in only: real SMTP/Gemini through production assembly, disposable PG16 and synthetic chat. */
public final class LiveServicesCheck {
    private static int checks,failures;
    private static void check(boolean ok,String name){checks++;System.out.println((ok?"PASS ":"FAIL ")+name);if(!ok)failures++;}
    private static JsonObject p(Object...pairs){var o=new JsonObject();for(int i=0;i<pairs.length;i+=2)o.addProperty((String)pairs[i],(String)pairs[i+1]);return o;}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(35,TimeUnit.SECONDS);}
    private static ClientTransport connect(int port)throws Exception{return new ClientTransport(TLSUtil.createSSLSocket("localhost",port),Runnable::run,30000,60000,64,64);}
    private static void login(ClientTransport c,String user,String password)throws Exception{await(c.request("AUTH.LOGIN",p("username",user,"password",password)));}
    private static String category(Throwable t){
        while((t instanceof ExecutionException || t instanceof CompletionException)&&t.getCause()!=null)t=t.getCause();
        return t instanceof ClientTransport.RemoteError r?r.code():t.getClass().getSimpleName();
    }
    private static void generation(ClientTransport c,long conversation,long message,boolean rewrite)throws Exception{
        var request=new JsonObject();request.addProperty("conversationId",conversation);request.addProperty("draft",rewrite?"Please review the draft tomorrow.":"");
        request.addProperty("style","FRIENDLY");request.addProperty("consent",true);
        var ids=new JsonArray();if(!rewrite)ids.add(message);request.add("contextMessageIds",ids);
        String name=rewrite?"LIVE_GEMINI_REWRITE":"LIVE_GEMINI_SUGGEST";
        try{
            var result=await(c.request(rewrite?"LLM.REWRITE":"LLM.SUGGEST",request));
            String text=rewrite?result.get("rewrittenText").getAsString():result.getAsJsonArray("suggestions").get(0).getAsString();
            check(!text.isBlank()&&text.length()<=4000,name+" nonempty bounded output; characters="+text.length());
        }catch(Exception e){check(false,name+" category="+category(e));}
    }
    private static boolean denied(ClientTransport c,String action,JsonObject payload,String...codes)throws Exception{
        try{await(c.request(action,payload));return false;}
        catch(ExecutionException e){return e.getCause() instanceof ClientTransport.RemoteError r&&Set.of(codes).contains(r.code());}
    }
    public static void main(String[]args)throws Exception{
        var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        String suffix=UUID.randomUUID().toString().substring(0,8),user="live.anh."+suffix,peer="live.peer."+suffix;
        String original=UUID.randomUUID()+"!Aa7";
        String inbox=System.getenv("CHAT_TEST_INBOX");
        var reg=new RegistrationService(db);
        int actor=reg.register(new RegistrationRequest(user,original,"Live synthetic user",inbox,"",null,"OTHER"));
        int friend=reg.register(new RegistrationRequest(peer,original,"Live synthetic peer","live."+suffix+"@example.test","",null,"OTHER"));
        var pendingSecret=new AtomicReference<String>();var mailFailure=new AtomicReference<String>();
        var actualMailer=new SmtpResetMailer();var actualProvider=GeminiProvider.fromConfig();var calls=new AtomicInteger();
        ResetMailer mailer=(email,password)->{
            try{actualMailer.send(email,password);pendingSecret.set(password);}
            catch(Exception e){mailFailure.set(e.getClass().getSimpleName());throw e;}
        };
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),mailer,prompt->{calls.incrementAndGet();return actualProvider.generate(prompt);});
        System.out.println("LIVE model="+System.getenv("CHAT_LLM_MODEL")+"; synthetic data only; no secret/output text logging");
        try(var presence=new PresencePublisher(dispatcher,db);var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();
            try(var a=connect(server.port());var b=connect(server.port());var old=connect(server.port());var reset=connect(server.port());var fresh=connect(server.port())){
                login(a,user,original);login(old,user,original);login(b,peer,original);
                var open=new JsonObject();open.addProperty("targetUserId",friend);
                long conversation=await(a.request("CONVERSATIONS.OPEN_DIRECT",open)).get("conversationId").getAsLong();
                var send=new JsonObject();send.addProperty("conversationId",Long.toString(conversation));send.addProperty("clientMessageId",UUID.randomUUID().toString());send.addProperty("content","Can we review the synthetic test draft tomorrow?");
                long message=await(a.request("MESSAGES.SEND",send)).getAsJsonObject("message").get("messageId").getAsLong();
                generation(a,conversation,message,true);generation(b,conversation,message,false);
                check(calls.get()==2,"LIVE_GEMINI two provider invocations through authorization/service path");
                await(reset.request("AUTH.RESET_PASSWORD",p("username",user,"email",inbox)));
                String next=pendingSecret.getAndSet(null);
                check(next!=null,"LIVE_SMTP submission accepted"+(mailFailure.get()==null?"":" category="+mailFailure.get()));
                if(next!=null){
                    login(fresh,user,original);check(true,"LIVE_RESET old password remains valid before activation");
                    login(reset,user,next);check(true,"LIVE_RESET pending password activates through AUTH.LOGIN (secret held in memory, not read from inbox)");
                    check(denied(old,"ACCOUNT.GET",new JsonObject(),"UNAUTHENTICATED","SESSION_REVOKED"),"LIVE_RESET old authenticated session revoked");
                    check(denied(a,"AUTH.LOGIN",p("username",user,"password",original),"INVALID_CREDENTIALS"),"LIVE_RESET old password rejected after activation");
                    login(a,user,next);check(await(a.request("ACCOUNT.GET",new JsonObject())).has("user"),"LIVE_RESET activated password usable for fresh login");
                    next=null;
                    try(var c=db.openConnection();var s=c.prepareStatement("SELECT count(*) FROM password_reset_pending WHERE user_id=?")){
                        s.setInt(1,actor);try(var r=s.executeQuery()){r.next();check(r.getInt(1)==0,"LIVE_RESET pending reservation consumed");}
                    }
                }
            }
        }finally{pendingSecret.set(null);}
        System.out.println("PENDING HUMAN: confirm actual inbox receipt; do not paste the reset password in chat. Activation above is automated using an in-memory observation of the real SMTP adapter.");
        System.out.println("LIVE_SUMMARY checks="+checks+" failures="+failures+"; source integration, not full packaged UI/RC acceptance");
        if(failures>0)System.exit(1);
    }
}
