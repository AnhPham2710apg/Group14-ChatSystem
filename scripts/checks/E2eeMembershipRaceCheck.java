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

/** Production TLS requests contend behind an actual user/group row barriers, with real encrypted frames. */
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
    // Only used on the disposable verify-jdbc cluster. Fail at COMMIT, after all writes.
    private static void expectRollback(JdbcDatabase db,String mutation,
            java.util.function.Supplier<CompletableFuture<?>> request,BlockingQueue<String> events)throws Exception{
        try(var c=db.openConnection();var s=c.createStatement()){
            s.execute("CREATE FUNCTION reject_race_commit() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN RAISE EXCEPTION 'race fixture' USING ERRCODE='42501'; END $$");
            try{
                s.execute("CREATE CONSTRAINT TRIGGER reject_race AFTER "+mutation+
                        " DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION reject_race_commit()");
                try{
                    await(request.get());
                    throw new AssertionError("Expected commit failure: "+mutation);
                }catch(ExecutionException ex){
                    check(ex.getCause() instanceof ClientTransport.RemoteError r && r.code().equals("DEPENDENCY_UNAVAILABLE"),
                            "Unexpected rollback response: "+ex.getCause());
                }
                check(events.poll(500,TimeUnit.MILLISECONDS)==null,"Event before commit: "+mutation);
            }finally{
                s.execute("DROP FUNCTION reject_race_commit() CASCADE");
            }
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
                // An owner may have a higher ID than another member.
                int b=E2eeDeviceCheck.registerAccount(member,"e2ee.race.member");
                int a=E2eeDeviceCheck.registerAccount(owner,"e2ee.race.owner");
                E2eeDeviceCheck.login(memberAgain,"e2ee.race.member");
                await(admin.request("AUTH.LOGIN",E2eeDeviceCheck.json(Map.of("username","admin","password","DemoV1!2026"))));
                var ka=DeviceKeys.generate(a);var kb=DeviceKeys.generate(b);
                var ownerKeys=new KeyClient(owner);var memberKeys=new KeyClient(member);
                E2eeDeviceCheck.register(ownerKeys,ka);E2eeDeviceCheck.register(memberKeys,kb);
                for(String mode:List.of("rollback","kick","leave","mode-send-first","mode-disable-first","owner-lock")){
                    var groups=new GroupClient(owner);var group=await(groups.createGroup("Encrypted race "+mode,List.of(b)));
                    int id=group.groupId();long conversation=Long.parseLong(group.conversationId());
                    await(ownerKeys.setEncryption(id,true));var prepared=await(ownerKeys.prepare(id,ka.identity().deviceId()));
                    var key=GroupMessageCipher.generateGroupKey();
                    var envelopes=E2eeDeviceCheck.wrap(id,ka,prepared,key,ka,kb);
                    if(mode.equals("rollback")){
                        var events=new LinkedBlockingQueue<String>();
                        try(var keys=member.subscribe("GROUP_KEYS.CHANGED",p->{
                                if(p.get("groupId").getAsInt()==id)events.add("key-"+p.get("keyVersion").getAsInt());
                            });
                            var membership=member.subscribe("GROUP.CHANGED",p->{
                                if(p.get("groupId").getAsInt()==id && p.get("changeType").getAsString().equals("ACCESS_LOST"))
                                    events.add("ACCESS_LOST");
                            });
                            var remaining=owner.subscribe("GROUP.CHANGED",p->{
                                if(p.get("groupId").getAsInt()==id && p.get("changeType").getAsString().equals("MEMBERS_CHANGED"))
                                    events.add("MEMBERS_CHANGED");
                            })){
                            expectRollback(db,"UPDATE ON group_key_epochs",
                                    ()->ownerKeys.publish(id,prepared.keyVersion(),ka.identity().deviceId(),envelopes),events);
                            check(scalar(db,"SELECT count(*) FROM group_key_epochs WHERE group_id=? AND state='PENDING'",id)==1,
                                    "Failed publish preserves the pending epoch");
                            await(ownerKeys.publish(id,prepared.keyVersion(),ka.identity().deviceId(),envelopes));
                            check(("key-"+prepared.keyVersion()).equals(events.poll(5,TimeUnit.SECONDS)),"Committed publish notifies peer");
                            expectRollback(db,"DELETE ON group_members",()->groups.removeMember(id,b),events);
                            check(scalar(db,"SELECT count(*) FROM group_members WHERE group_id=? AND user_id=?",id,b)==1
                                    &&scalar(db,"SELECT count(*) FROM group_key_epochs WHERE group_id=? AND state='ACTIVE'",id)==1,
                                    "Failed kick preserves member and active epoch");
                            await(groups.removeMember(id,b));
                            var observed=new HashSet<String>();
                            observed.add(events.poll(5,TimeUnit.SECONDS));
                            observed.add(events.poll(5,TimeUnit.SECONDS));
                            check(observed.equals(Set.of("MEMBERS_CHANGED","ACCESS_LOST")),"Committed kick notifies both parties");
                            System.out.println("PASS PUBLISH and kick rollback, silence and committed controls");
                        }
                        continue;
                    }
                    await(ownerKeys.publish(id,prepared.keyVersion(),ka.identity().deviceId(),envelopes));
                    UUID nonce=UUID.randomUUID();byte[] frame=GroupMessageCipher.encrypt(key,
                            new GroupMessageCipher.Context(id,conversation,prepared.keyVersion(),b,kb.identity().deviceId(),nonce),
                            ("fixture encrypted race "+mode).getBytes(StandardCharsets.UTF_8));
                    var chat=new ChatClient(member);CompletableFuture<ChatClient.Message> send;
                    // Force coverage of an already committed message before the owner-lock race.
                    // Locking A transfers ownership to active B; B may fetch its old committed result.
                    UUID committedNonce=UUID.randomUUID();ChatClient.Message committed=null;
                    byte[] committedFrame=GroupMessageCipher.encrypt(key,
                            new GroupMessageCipher.Context(id,conversation,prepared.keyVersion(),b,kb.identity().deviceId(),committedNonce),
                            "pre-lock committed fixture".getBytes(StandardCharsets.UTF_8));
                    if(mode.equals("owner-lock"))committed=await(chat.sendEncrypted(conversation,committedNonce,committedFrame,prepared.keyVersion(),kb.identity().deviceId()));
                    long baseline=committed==null?0:1;
                    try(var barrier=db.openConnection()){
                        CompletableFuture<?> change;
                        if(mode.startsWith("mode-")){
                            // Queue both TLS requests at the group row, observing the first waiter
                            // before dispatching the second. Each order has its own fresh epoch.
                            barrier.setAutoCommit(false);
                            try(var lock=barrier.prepareStatement("SELECT group_id FROM chat_groups WHERE group_id=? FOR UPDATE")){
                                lock.setInt(1,id);
                                try(var row=lock.executeQuery()){check(row.next(),"Missing group barrier");}
                            }
                            if(mode.equals("mode-send-first")){
                                send=chat.sendEncrypted(conversation,nonce,frame,prepared.keyVersion(),kb.identity().deviceId());
                                DatabaseBarriers.waiters(barrier,1);
                                change=ownerKeys.setEncryption(id,false);
                            }else{
                                change=ownerKeys.setEncryption(id,false);
                                DatabaseBarriers.waiters(barrier,1);
                                send=chat.sendEncrypted(conversation,nonce,frame,prepared.keyVersion(),kb.identity().deviceId());
                            }
                        }else{
                            DatabaseBarriers.lockUsers(barrier,a,b);
                            send=chat.sendEncrypted(conversation,nonce,frame,prepared.keyVersion(),kb.identity().deviceId());
                            change=switch(mode){
                                case "kick"->groups.removeMember(id,b);
                                case "leave"->new GroupClient(memberAgain).leaveGroup(id,null);
                                default->admin.request("ADMIN.USERS.SET_STATE",E2eeDeviceCheck.json(Map.of("targetUserId",a,"state","LOCKED")));
                            };
                        }
                        DatabaseBarriers.waiters(barrier,2);barrier.commit();
                        await(change);
                    }
                    boolean sent=sendSucceeded(send);
                    if(mode.startsWith("mode-")){
                        check(sent==mode.equals("mode-send-first"),mode+": SEND must follow the observed lock order");
                        check(scalar(db,"SELECT count(*) FROM chat_groups WHERE group_id=? AND NOT is_encrypted",id)==1,
                                "Concurrent disable committed");
                    }
                    long rows=scalar(db,"SELECT count(*) FROM messages WHERE conversation_id=?",conversation);
                    long counter=scalar(db,"SELECT messages_sent FROM group_key_epochs WHERE group_id=? AND key_version=?",id,prepared.keyVersion());
                    check(rows==baseline+(sent?1:0)&&counter==rows,mode+": committed row count and epoch counter agree");
                    check(scalar(db,"SELECT count(*) FROM messages WHERE conversation_id=? AND (content IS NOT NULL OR ciphertext IS NULL)",conversation)==0,
                            mode+": no plaintext fallback or incomplete encrypted row");
                    check(scalar(db,"SELECT count(*) FROM group_key_epochs WHERE group_id=? AND state='ACTIVE'",id)==0,
                            mode+": membership/owner/mode mutation retires the active epoch");
                    var retry=chat.sendEncrypted(conversation,nonce,frame,prepared.keyVersion(),kb.identity().deviceId());
                    if((mode.equals("owner-lock")||mode.startsWith("mode-"))&&sent){
                        var original=await(send);var duplicate=await(retry);
                        check(duplicate.id()==original.id()&&duplicate.content()==null
                                &&Arrays.equals(duplicate.encryptedContent().ciphertext(),frame),
                                "Still-authorized sender receives exactly the committed result, not a new send");
                    }else check(!sendSucceeded(retry),mode+": removed actor or uncommitted retired-epoch retry is denied");
                    if(committed!=null){
                        check(scalar(db,"SELECT count(*) FROM group_members WHERE group_id=? AND user_id=? AND role='OWNER'",id,b)==1,
                                "Owner lock transfers the role to the still-authorized member");
                        var duplicate=await(member.request("MESSAGES.SEND",E2eeDeviceCheck.json(Map.of(
                                "conversationId",Long.toString(conversation),"clientMessageId",committedNonce,
                                "encryptedContent",Map.of("ciphertext",Base64.getEncoder().encodeToString(committedFrame),
                                        "keyVersion",prepared.keyVersion(),"senderDeviceId",kb.identity().deviceId())))));
                        var message=duplicate.getAsJsonObject("message");
                        check(duplicate.get("duplicate").getAsBoolean()&&message.get("messageId").getAsLong()==committed.id()
                                &&message.get("content").isJsonNull()
                                &&message.getAsJsonObject("encryptedContent").get("ciphertext").getAsString().equals(Base64.getEncoder().encodeToString(committedFrame)),
                                "Precommitted retry after owner lock returns duplicate=true with the original ID/ciphertext");
                    }
                    UUID freshNonce=UUID.randomUUID();
                    byte[] freshFrame=GroupMessageCipher.encrypt(key,
                            new GroupMessageCipher.Context(id,conversation,prepared.keyVersion(),b,kb.identity().deviceId(),freshNonce),
                            "fresh send after membership change".getBytes(StandardCharsets.UTF_8));
                    check(!sendSucceeded(chat.sendEncrypted(conversation,freshNonce,freshFrame,prepared.keyVersion(),kb.identity().deviceId())),
                            mode+": fresh send with the retired epoch is always denied");
                    check(scalar(db,"SELECT count(*) FROM messages WHERE conversation_id=?",conversation)==rows,
                            mode+": retries/fresh rejection insert no additional row");
                    check(scalar(db,"SELECT messages_sent FROM group_key_epochs WHERE group_id=? AND key_version=?",id,prepared.keyVersion())==counter,
                            mode+": retries/fresh rejection consume no additional quota");
                    System.out.println("PASS encrypted SEND/"+mode+" barrier: rows="+rows+", counter="+counter);
                }
            }
        }
        System.out.println("PASS E2eeMembershipRaceCheck: "+checks+" checks (five contention scenarios and two commit failures, TLS/PG16/client crypto)");
    }
}