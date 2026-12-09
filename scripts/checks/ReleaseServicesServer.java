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
        boolean fixture=args.length==1&&args[0].equals("fixture");
        if(!fixture&&!(args.length==1&&args[0].equals("live")))throw new IllegalArgumentException("Explicit provider mode required");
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
        ResetMailer mailer=fixture?(e,p)->{}:new SmtpResetMailer();
        LlmProvider provider=fixture?prompt->"Fixture suggestion for the synthetic draft.":GeminiProvider.fromConfig();
        var calls=new AtomicInteger();var mail=new AtomicInteger();
        java.util.function.Consumer<JsonObject> publish=o->{synchronized(control){control.println(o);control.flush();}};
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(email,pw)->{
            mailer.send(email,pw);var o=new JsonObject();o.addProperty("type","mail");o.addProperty("count",mail.incrementAndGet());o.addProperty("password",pw);publish.accept(o);
        },prompt->{
            var o=new JsonObject();o.addProperty("type","call");o.addProperty("count",calls.incrementAndGet());publish.accept(o);
            try{String value=provider.generate(prompt);o=new JsonObject();o.addProperty("type","success");publish.accept(o);return value;}
            catch(Exception e){o=new JsonObject();o.addProperty("type","failure");o.addProperty("code",e instanceof LlmException x?x.code():e.getClass().getSimpleName());publish.accept(o);throw e;}
        });
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();control.println(server.port());control.flush();
            var settings=new JsonObject();settings.addProperty("type","settings");settings.addProperty("username",user);settings.addProperty("password",password);settings.addProperty("inbox",inbox);settings.addProperty("actor",actor);settings.addProperty("peer",peer);publish.accept(settings);password=null;
            try(var input=new BufferedReader(new InputStreamReader(System.in,java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=input.readLine())!=null){
                if(!line.equals("CHECK_PENDING"))throw new IllegalArgumentException("Unknown IPC request");
                try(var c=db.openConnection();var q=c.prepareStatement("SELECT count(*) FROM password_reset_pending WHERE user_id=?")){q.setInt(1,actor);try(var r=q.executeQuery()){r.next();var o=new JsonObject();o.addProperty("type","pending");o.addProperty("count",r.getInt(1));publish.accept(o);}}
            }}
            if(calls.get()!=2||mail.get()!=1)throw new AssertionError("Service budget differs from exactly two generation requests and one accepted mail");
        }
    }
}
