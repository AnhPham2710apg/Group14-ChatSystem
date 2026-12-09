import com.google.gson.*;
import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.account.*;
import com.group14.server.services.llm.*;
import com.group14.server.session.SessionRegistry;
import com.group14.common.security.TLSUtil;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.atomic.AtomicInteger;
/** Test assembler from the actual RC Server JAR. Stdout is PRIVATE IPC, never an evidence log. */
public final class ReleaseServicesServer {
    public static void main(String[]args)throws Exception{
        if(!"1".equals(System.getenv("RC_PRIVATE_SERVICE_IPC"))||System.console()!=null)throw new IllegalStateException("Use the guarded private-process wrapper; never log Server stdout");
        if(args.length!=1||!Set.of("fixture","fixture-stale","fixture-mail-failure","fixture-stale-mail-failure","live").contains(args[0]))throw new IllegalArgumentException("Explicit provider mode required");
        boolean staleChecks=args[0].contains("stale"),mailFailureChecks=args[0].contains("mail-failure");
        boolean fixture=!args[0].equals("live");
        try{Class.forName("com.group14.user.UserApp");throw new AssertionError("User application in Server role");}catch(ClassNotFoundException expected){}
        if(!Path.of(ServerMain.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals("ChatServer.jar"))throw new AssertionError("Server runtime not from RC JAR");
        var control=System.out;System.setOut(System.err);
        var props=new Properties();try(var in=Files.newInputStream(Path.of("config.properties"))){props.load(in);}
        var db=new JdbcDatabase(props.getProperty("db.url"),props.getProperty("db.user"),props.getProperty("db.password"));
        String suffix=UUID.randomUUID().toString().substring(0,8),user="rc.services."+suffix,password=UUID.randomUUID()+"!Aa7";
        String inbox=fixture?"rc.fixture@example.test":Objects.requireNonNull(System.getenv("CHAT_TEST_INBOX"));
        var registration=new RegistrationService(db);
        int actor=registration.register(new RegistrationRequest(user,password,"RC services fixture",inbox,"",null,"OTHER"));
        int peer=registration.register(new RegistrationRequest("rc.peer."+suffix,password,"Synthetic peer","peer."+suffix+"@example.test","",null,"OTHER"));
        int thirdPeer=staleChecks?registration.register(new RegistrationRequest("rc.third."+suffix,password,"Synthetic third peer","third."+suffix+"@example.test","",null,"OTHER")):0;
        String failedUser="rc.failed-mail."+suffix,failedInbox="failed-mail."+suffix+"@example.test";
        int failedActor=mailFailureChecks?registration.register(new RegistrationRequest(failedUser,password,"RC failed reset fixture",failedInbox,"",null,"OTHER")):0;
        var failedMails=new AtomicInteger();
        ResetMailer mailer=fixture?(e,p)->{}:new SmtpResetMailer();
        LlmProvider provider=fixture?prompt->"Fixture suggestion for the synthetic draft.":GeminiProvider.fromConfig();
        var calls=new AtomicInteger();var mail=new AtomicInteger();
        var gate=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CountDownLatch>();
        var failNext=new java.util.concurrent.atomic.AtomicBoolean();
        java.util.function.Consumer<JsonObject> publish=o->{synchronized(control){control.println(o);control.flush();}};
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(email,pw)->{
            if(mailFailureChecks&&email.equals(failedInbox)){
                var failed=new JsonObject();failed.addProperty("type","mail-failure");failed.addProperty("count",failedMails.incrementAndGet());failed.addProperty("password",pw);publish.accept(failed);
                throw new IOException("Injected fixture mail delivery failure");
            }
            mailer.send(email,pw);var o=new JsonObject();o.addProperty("type","mail");o.addProperty("count",mail.incrementAndGet());o.addProperty("password",pw);publish.accept(o);
        },prompt->{
            var o=new JsonObject();o.addProperty("type","call");o.addProperty("count",calls.incrementAndGet());publish.accept(o);
            try{
                var held=gate.get();
                if(held!=null){
                    if(!held.await(30,java.util.concurrent.TimeUnit.SECONDS))throw new AssertionError("Fixture generation gate timed out");
                    if(!gate.compareAndSet(held,null))throw new AssertionError("Fixture gate changed during generation");
                    if(failNext.getAndSet(false))throw new LlmException("DEPENDENCY_UNAVAILABLE","Injected fixture failure");
                }
                String value=provider.generate(prompt);o=new JsonObject();o.addProperty("type","success");publish.accept(o);return value;}
            catch(Exception e){o=new JsonObject();o.addProperty("type","failure");o.addProperty("code",e instanceof LlmException x?x.code():e.getClass().getSimpleName());publish.accept(o);throw e;}
        });
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();control.println(server.port());control.flush();
            var settings=new JsonObject();settings.addProperty("type","settings");settings.addProperty("username",user);settings.addProperty("password",password);settings.addProperty("inbox",inbox);settings.addProperty("actor",actor);settings.addProperty("peer",peer);if(staleChecks)settings.addProperty("thirdPeer",thirdPeer);settings.addProperty("peerUsername","rc.peer."+suffix);if(mailFailureChecks){settings.addProperty("failedUsername",failedUser);settings.addProperty("failedInbox",failedInbox);}publish.accept(settings);password=null;
            try(var input=new BufferedReader(new InputStreamReader(System.in,java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=input.readLine())!=null){
                if(staleChecks&&(line.equals("ARM")||line.equals("ARM_FAIL"))){
                    if(!gate.compareAndSet(null,new java.util.concurrent.CountDownLatch(1)))throw new AssertionError("Generation gate already armed");
                    failNext.set(line.equals("ARM_FAIL"));var o=new JsonObject();o.addProperty("type","armed");publish.accept(o);continue;
                }
                if(staleChecks&&line.equals("RELEASE")){
                    var held=gate.get();if(held==null)throw new AssertionError("No generation gate to release");held.countDown();continue;
                }
                if(mailFailureChecks&&line.equals("CHECK_FAILED_RESET")){
                    try(var c=db.openConnection();var q=c.prepareStatement("SELECT count(*),count(*) FILTER(WHERE NOT delivered) FROM password_reset_pending WHERE user_id=?")){
                        q.setInt(1,failedActor);try(var r=q.executeQuery()){r.next();var o=new JsonObject();o.addProperty("type","failed-reset-state");o.addProperty("rows",r.getInt(1));o.addProperty("disabled",r.getInt(2));publish.accept(o);}
                    }continue;
                }
                if(!line.equals("CHECK_PENDING"))throw new IllegalArgumentException("Unknown IPC request");
                try(var c=db.openConnection();var q=c.prepareStatement("SELECT count(*) FROM password_reset_pending WHERE user_id=?")){q.setInt(1,actor);try(var r=q.executeQuery()){r.next();var o=new JsonObject();o.addProperty("type","pending");o.addProperty("count",r.getInt(1));publish.accept(o);}}
            }}
            if(calls.get()!=(staleChecks?7:2)||mail.get()!=1||failedMails.get()!=(mailFailureChecks?1:0))throw new AssertionError("Service budget differs from explicit fixture/live mode");
        }
    }
}
