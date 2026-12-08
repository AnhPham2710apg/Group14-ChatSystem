import com.group14.common.security.TLSUtil;
import com.group14.server.ServerMain;
import com.group14.server.network.ChatServer;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.session.SessionRegistry;
import com.group14.user.crypto.DeviceKeys;
import com.group14.user.crypto.GroupMessageCipher;
import com.group14.user.services.*;
import com.group14.user.transport.ClientTransport;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Production TLS requests contend behind an actual user-row barrier, with real encrypted frames. */
public final class E2eeMembershipRaceCheck {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return E2eeDeviceCheck.await(f);}
    private static long scalar(JdbcDatabase db,String sql,Object...args)throws Exception{
        try(var c=db.openConnection();var s=c.prepareStatement(sql)){
            for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);
            try(var r=s.executeQuery()){if(!r.next())throw new AssertionError("Missing scalar row");return r.getLong(1);}
        }
    }
    private static boolean sendSucceeded(CompletableFuture<?> send)throws Exception{
        try{await(send);return true;}
        catch(ExecutionException e){
            if(!(e.getCause() instanceof ClientTransport.RemoteError r))throw e;
            check(Set.of("NOT_FOUND","FORBIDDEN","CONFLICT","SESSION_REVOKED").contains(r.code()),
                    "Concurrent send must fail with a permission/epoch result, never an internal/deadlock error: "+r.code());
            return false;
        }
    }
    public static void main(String[]args)throws Exception{
        var db=new JdbcDatabase(System.getenv("JDBC_CHECK_URL"),System.getenv("JDBC_CHECK_USER"),System.getenv("JDBC_CHECK_PASSWORD"));
        var dispatcher=ServerMain.createDispatcher(db,new SessionRegistry(),(e,p)->{throw new AssertionError("No SMTP");},p->{throw new AssertionError("No provider");});
        var trust=TLSUtil.clientContext("certs/client-truststore.p12","group14trust");
        try(var server=new ChatServer(TLSUtil.createSSLServerSocket(0),dispatcher,ChatServer.Settings.fromConfig())){
            server.start();
            try(var owner=E2eeDeviceCheck.account(trust,server.port());var member=E2eeDeviceCheck.account(trust,server.port());
                var memberAgain=E2eeDeviceCheck.account(trust,server.port());var admin=E2eeDeviceCheck.account(trust,server.port())){
                int a=E2eeDeviceCheck.registerAccount(owner,"e2ee.race.owner");
                int b=E2eeDeviceCheck.registerAccount(member,"e2ee.race.member");
                E2eeDeviceCheck.login(memberAgain,"e2ee.race.member");
                await(admin.request("AUTH.LOGIN",E2eeDeviceCheck.json(Map.of("username","admin","password","DemoV1!2026"))));
                var ka=DeviceKeys.generate(a);var kb=DeviceKeys.generate(b);
                var ownerKeys=new KeyClient(owner);var memberKeys=new KeyClient(member);
                E2eeDeviceCheck.register(ownerKeys,ka);E2eeDeviceCheck.register(memberKeys,kb);
                for(String mode:List.of("kick","leave","owner-lock")){
                    var groups=new GroupClient(owner);var group=await(groups.createGroup("Encrypted race "+mode,List.of(b)));
                    int id=group.groupId();long conversation=Long.parseLong(group.conversationId());
                    await(ownerKeys.setEncryption(id,true));var prepared=await(ownerKeys.prepare(id,ka.identity().deviceId()));
                    var key=GroupMessageCipher.generateGroupKey();
                    await(ownerKeys.publish(id,prepared.keyVersion(),ka.identity().deviceId(),E2eeDeviceCheck.wrap(id,ka,prepared,key,ka,kb)));
                    UUID nonce=UUID.randomUUID();byte[] frame=GroupMessageCipher.encrypt(key,
                            new GroupMessageCipher.Context(id,conversation,prepared.keyVersion(),b,kb.identity().deviceId(),nonce),
                            ("fixture encrypted race "+mode).getBytes(StandardCharsets.UTF_8));
                    var chat=new ChatClient(member);CompletableFuture<ChatClient.Message> send;
                    try(var barrier=db.openConnection()){
                        DatabaseBarriers.lockUsers(barrier,a,b);
                        send=chat.sendEncrypted(conversation,nonce,frame,prepared.keyVersion(),kb.identity().deviceId());
                        CompletableFuture<?> change=switch(mode){
                            case "kick"->groups.removeMember(id,b);
                            case "leave"->new GroupClient(memberAgain).leaveGroup(id,null);
                            default->admin.request("ADMIN.USERS.SET_STATE",E2eeDeviceCheck.json(Map.of("targetUserId",a,"state","LOCKED")));
                        };
                        DatabaseBarriers.waiters(barrier,2);barrier.commit();
                        await(change);
                    }
                    boolean sent=sendSucceeded(send);
                    long rows=scalar(db,"SELECT count(*) FROM messages WHERE conversation_id=?",conversation);
                    long counter=scalar(db,"SELECT messages_sent FROM group_key_epochs WHERE group_id=? AND key_version=?",id,prepared.keyVersion());
                    check(rows==(sent?1:0)&&counter==rows,mode+": committed row count and epoch counter agree");
                    check(scalar(db,"SELECT count(*) FROM messages WHERE conversation_id=? AND (content IS NOT NULL OR ciphertext IS NULL)",conversation)==0,
                            mode+": no plaintext fallback or incomplete encrypted row");
                    check(scalar(db,"SELECT count(*) FROM group_key_epochs WHERE group_id=? AND state='ACTIVE'",id)==0,
                            mode+": membership/owner mutation retires the active epoch");
                    var retry=chat.sendEncrypted(conversation,nonce,frame,prepared.keyVersion(),kb.identity().deviceId());
                    check(!sendSucceeded(retry),mode+": permission/epoch guards reject a post-change retry");
                    check(scalar(db,"SELECT count(*) FROM messages WHERE conversation_id=?",conversation)==rows,
                            mode+": rejected retry inserts no row");
                    check(scalar(db,"SELECT messages_sent FROM group_key_epochs WHERE group_id=? AND key_version=?",id,prepared.keyVersion())==counter,
                            mode+": rejected retry consumes no additional quota");
                    System.out.println("PASS encrypted SEND/"+mode+" barrier: rows="+rows+", counter="+counter);
                }
            }
        }
        System.out.println("PASS E2eeMembershipRaceCheck: "+checks+" checks (three contention scenarios, TLS/PG16/client crypto)");
    }
}