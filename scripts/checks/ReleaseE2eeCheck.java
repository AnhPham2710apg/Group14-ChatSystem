import com.google.gson.JsonObject;
import com.group14.common.protocol.KeyProtocol.Device;
import com.group14.user.crypto.*;
import com.group14.user.services.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Crypto runs only from the extracted User JAR/lib; Server is a separate packaged process. */
public final class ReleaseE2eeCheck {
    private static final char[] STORE_PASSWORD="Packaged-fixture-store!2026".toCharArray();
    private static final String NAME="Packaged E2EE restore";
    private static final String TEXT="Packaged encrypted tiếng Việt 🔑";
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static <T>T await(CompletableFuture<T> f)throws Exception{return f.get(20,TimeUnit.SECONDS);}
    private static int login(AccountClient c,String user,String pass)throws Exception{
        var p=new JsonObject();p.addProperty("username",user);p.addProperty("password",pass);
        return await(c.request("AUTH.LOGIN",p)).getAsJsonObject("user").get("userId").getAsInt();
    }
    private static DeviceKeys device(int user,Path file,boolean restored)throws Exception{
        if(!restored)DeviceKeyStore.saveNew(file,STORE_PASSWORD,DeviceKeys.generate(user));
        return DeviceKeyStore.load(file,STORE_PASSWORD,user);
    }
    public static void main(String[]args)throws Exception{
        boolean restored=args.length>0&&args[0].equals("restored");
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server class leaked");}
        catch(ClassNotFoundException expected){check(true,"Client-only role classpath");}
        try(var a=new AccountClient(Runnable::run,s->{});var b=new AccountClient(Runnable::run,s->{})){
            int aId=login(a,ReleaseApiCheck.USER,ReleaseApiCheck.PASSWORD);
            int bId=login(b,"package.friend","PackageOld!2026");
            var ka=device(aId,Path.of("preflight-e2ee-a.p12"),restored);
            var kb=device(bId,Path.of("preflight-e2ee-b.p12"),restored);
            var aKeys=new KeyClient(a);var bKeys=new KeyClient(b);
            Device da=await(aKeys.register(ka.identity().deviceId(),ka.identity().identityPublicKey().toByteArray(),ka.identity().signingPublicKey().toByteArray()));
            Device db=await(bKeys.register(kb.identity().deviceId(),kb.identity().identityPublicKey().toByteArray(),kb.identity().signingPublicKey().toByteArray()));
            check(da.fingerprint().equals(GroupChatCrypto.encode(ka.identity().fingerprint()))&&db.fingerprint().equals(GroupChatCrypto.encode(kb.identity().fingerprint())),
                    "Reopened fixture stores match both registered devices");
            var ac=new GroupChatCrypto(ka);var bc=new GroupChatCrypto(kb);
            // Fixture-known fingerprints stand for an independent trusted channel, never server auto-trust.
            ac.verify(db,GroupChatCrypto.encode(kb.identity().fingerprint()));bc.verify(da,GroupChatCrypto.encode(ka.identity().fingerprint()));
            var groups=new GroupClient(a);GroupClient.Group group;
            if(restored)group=await(groups.groups(null)).items().stream().filter(g->NAME.equals(g.name())).findFirst().orElseThrow();
            else group=await(groups.createGroup(NAME,List.of(bId)));
            int groupId=group.groupId();long conversation=Long.parseLong(group.conversationId());
            if(!restored){
                await(aKeys.setEncryption(groupId,true));var prepared=await(aKeys.prepare(groupId,ka.identity().deviceId()));
                await(aKeys.publish(groupId,prepared.keyVersion(),ka.identity().deviceId(),ac.prepare(groupId,prepared)));
                check(ac.accept(groupId,await(aKeys.mine(groupId)))==prepared.keyVersion(),"Owner unwraps active key");
                check(bc.accept(groupId,await(bKeys.mine(groupId)))==prepared.keyVersion(),"Recipient unwraps active key");
                UUID nonce=UUID.randomUUID();var encrypted=ac.seal(groupId,conversation,prepared.keyVersion(),nonce,TEXT);
                var chat=new ChatClient(a);var sent=await(chat.sendEncrypted(conversation,nonce,encrypted.ciphertext(),encrypted.keyVersion(),encrypted.senderDeviceId()));
                check(await(chat.sendEncrypted(conversation,nonce,encrypted.ciphertext(),encrypted.keyVersion(),encrypted.senderDeviceId())).id()==sent.id(),"Packaged encrypted retry keeps the same row");
            }else check(bc.accept(groupId,await(bKeys.mine(groupId)))>0,"Restored MINE unwraps the key with the same recipient store");
            var history=await(new ChatClient(b).history(conversation,null)).items();
            check(history.size()==1&&history.getFirst().encrypted()&&history.getFirst().content()==null,"Packaged history contains ciphertext and no plaintext");
            check(TEXT.equals(bc.open(groupId,history.getFirst())),"Client decrypts authenticated history before/after DB restore");
            check(await(new ChatClient(b).search(TEXT,conversation,null)).items().isEmpty(),"Server search does not expose encrypted plaintext");
        }
        System.out.println("PASS ReleaseE2eeCheck "+(restored?"restored":"full")+": "+checks+" (extracted User JAR crypto/two TLS sessions and separate Server JAR; not two UserApp JVMs)");
    }
}