import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import java.nio.file.*;
import java.util.*;
public final class ReleaseFaultServer {
    public static void main(String[]args)throws Exception{
        try{Class.forName("com.group14.user.UserApp");throw new AssertionError("User application in Server process");}catch(ClassNotFoundException expected){}
        if(!Path.of(ServerMain.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getFileName().toString().equals("ChatServer.jar"))throw new AssertionError("Server not from RC JAR");
        var config=new Properties();try(var in=Files.newInputStream(Path.of("config.properties"))){config.load(in);}
        var control=System.out;System.setOut(System.err);
        var db=new JdbcDatabase(config.getProperty("db.url"),config.getProperty("db.user"),config.getProperty("db.password"));
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No SMTP in fault fixture");},p->{throw new AssertionError("No provider in fault fixture");});
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();control.println(Protocol.GSON.toJson(Map.of("port",server.port())));while(System.in.read()!=-1){}
        }
    }
}
