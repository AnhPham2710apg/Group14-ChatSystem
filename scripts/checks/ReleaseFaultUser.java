import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.group14.common.protocol.KeyProtocol.PublishEnvelope;
import com.group14.common.protocol.Protocol;
import com.group14.common.security.TLSUtil;
import com.group14.user.crypto.DeviceKeys;
import com.group14.user.crypto.GroupKeyEnvelope;
import com.group14.user.crypto.GroupMessageCipher;
import com.group14.user.services.AccountClient;
import com.group14.user.services.ChatClient;
import com.group14.user.services.GroupClient;
import com.group14.user.services.KeyClient;
import com.group14.user.services.ProfileClient;
import com.group14.user.transport.ClientTransport;
import com.google.crypto.tink.util.Bytes;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToLongFunction;
import javax.crypto.SecretKey;

import com.group14.common.protocol.KeyProtocol.Device;
public final class ReleaseFaultUser implements AutoCloseable {
        private final String username;
        private final BlockingQueue<ChatClient.Message> messages = new LinkedBlockingQueue<>();
        private final BlockingQueue<ChatClient.Delivery> deliveries = new LinkedBlockingQueue<>();
        private final BlockingQueue<String> disconnects = new LinkedBlockingQueue<>();
        private AccountClient account;
        private ChatClient chat;
        private KeyClient keys;
        private DeviceKeys device;
        private int userId;

        ReleaseFaultUser(String username) { this.username = username; }

        void run() throws Exception {
            try (var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = input.readLine()) != null) {
                    var request = JsonParser.parseString(line).getAsJsonObject();
                    var action = request.get("action").getAsString();
                    var result = new JsonObject();
                    try {
                        Object value = execute(action, request.getAsJsonObject("payload"));
                        result.add("value", value == null ? JsonNull.INSTANCE : Protocol.GSON.toJsonTree(value));
                    } catch (ExecutionException failure) {
                        Throwable cause = failure.getCause();
                        if (cause instanceof ClientTransport.RemoteError remote) result.addProperty("error", remote.code());
                        else if (cause instanceof IOException) result.addProperty("error", "IO");
                        else throw failure;
                        result.addProperty("detail", cause.getMessage());
                    }
                    reply(result);
                }
            }
        }

        private Object execute(String action, JsonObject args) throws Exception {
            return switch (action) {
                case "login" -> login(args.get("port").getAsInt(), args.get("register").getAsBoolean());
                case "direct" -> ReleaseFaultUser.await(chat.openDirect(args.get("peer").getAsInt()));
                case "send" -> send(args);
                case "created" -> event(messages, ChatClient.Message::conversation, conversation(args), args.get("waitMs").getAsInt());
                case "delivery" -> event(deliveries, ChatClient.Delivery::conversation, conversation(args), 10_000);
                case "disconnected" -> disconnects.poll(8, TimeUnit.SECONDS) != null;
                case "history" -> ReleaseFaultUser.await(chat.history(conversation(args), null)).items();
                case "unread" -> ReleaseFaultUser.await(chat.conversations(null)).items().stream()
                        .filter(item -> item.id() == conversation(args)).findFirst().orElseThrow().unread();
                case "ack" -> ReleaseFaultUser.await(chat.ack(conversation(args), args.get("message").getAsLong(), args.get("read").getAsBoolean()));
                case "clear" -> ReleaseFaultUser.await(account.request("MESSAGES.CLEAR",
                        json(Map.of("conversationId", Long.toString(conversation(args)))))).get("clearedBeforeMessageId").getAsLong();
                case "group" -> ReleaseFaultUser.await(new GroupClient(account).createGroup(args.get("name").getAsString(),
                        Protocol.GSON.fromJson(args.get("members"), new TypeToken<List<Integer>>() {})));
                case "remove" -> ReleaseFaultUser.await(new GroupClient(account).removeMember(args.get("group").getAsInt(), args.get("member").getAsInt()));
                case "device" -> registerDevice();
                case "publish" -> publish(args.get("group").getAsInt(), args.getAsJsonObject("fingerprints"));
                case "seal" -> seal(args);
                default -> throw new IllegalArgumentException("Unknown User driver command " + action);
            };
        }

        private int login(int port, boolean register) throws Exception {
            close();
            messages.clear();
            deliveries.clear();
            disconnects.clear();
            account = new AccountClient(Runnable::run, disconnects::add, callbacks ->
                    new ClientTransport(TLSUtil.createSSLSocket("localhost", port), callbacks, 10_000, 30_000, 32, 64));
            if (register) userId = ReleaseFaultUser.registerAccount(account, username);
            else {
                ReleaseFaultUser.login(account, username);
                userId = ReleaseFaultUser.await(new ProfileClient(account).get()).userId();
            }
            chat = new ChatClient(account);
            keys = new KeyClient(account);
            chat.subscribe(messages::add, (ChatClient.Delivery delivery) -> deliveries.add(delivery));
            return userId;
        }

        private ChatClient.Message send(JsonObject args) throws Exception {
            if (args.has("cipher")) {
                var sealed = args.getAsJsonObject("cipher");
                return ReleaseFaultUser.await(chat.sendEncrypted(conversation(sealed), uuid(sealed, "nonce"),
                        Base64.getDecoder().decode(sealed.get("ciphertext").getAsString()), sealed.get("epoch").getAsInt(), uuid(sealed, "deviceId")));
            }
            return ReleaseFaultUser.await(chat.send(conversation(args), uuid(args, "nonce"), args.get("content").getAsString()));
        }

        private Object registerDevice() throws Exception {
            device = DeviceKeys.generate(userId);
            return ReleaseFaultUser.register(keys, device);
        }

        private int publish(int group, JsonObject fingerprints) throws Exception {
            ReleaseFaultUser.await(keys.setEncryption(group, true));
            var prepared = ReleaseFaultUser.await(keys.prepare(group, device.identity().deviceId()));
            SecretKey groupKey = GroupMessageCipher.generateGroupKey();
            var envelopes = new ArrayList<PublishEnvelope>();
            for (var recipient : prepared.recipients()) {
                byte[] fingerprint = Base64.getDecoder().decode(fingerprints.get(recipient.deviceId().toString()).getAsString());
                var verified = ReleaseFaultUser.identity(recipient).verifyFingerprint(fingerprint);
                var sealed = GroupKeyEnvelope.wrap(group, prepared.keyVersion(), device, verified, groupKey);
                envelopes.add(new PublishEnvelope(recipient.deviceId(),
                        encode(sealed.encapsulatedKey().toByteArray()), encode(sealed.wrappedKey().toByteArray()), encode(sealed.signature().toByteArray())));
            }
            return ReleaseFaultUser.await(keys.publish(group, prepared.keyVersion(), device.identity().deviceId(), envelopes)).keyVersion();
        }

        private Map<String, ?> seal(JsonObject args) throws Exception {
            int group = args.get("group").getAsInt();
            var mine = ReleaseFaultUser.await(keys.mine(group)).getFirst();
            byte[] fingerprint = Base64.getDecoder().decode(args.get("ownerFingerprint").getAsString());
            var sender = ReleaseFaultUser.identity(mine.sender()).verifyFingerprint(fingerprint);
            var envelope = new GroupKeyEnvelope(mine.suiteVersion(), decode(mine.encapsulatedKey()), decode(mine.wrappedKey()), decode(mine.signature()));
            var groupKey = envelope.unwrap(group, mine.keyVersion(), sender, device);
            var id = UUID.randomUUID();
            long conversation = conversation(args);
            UUID deviceId = device.identity().deviceId();
            var context = new GroupMessageCipher.Context(group, conversation, mine.keyVersion(), userId, deviceId, id);
            byte[] ciphertext = GroupMessageCipher.encrypt(groupKey, context, args.get("content").getAsString().getBytes(StandardCharsets.UTF_8));
            return Map.of("conversation", conversation, "nonce", id, "epoch", mine.keyVersion(), "deviceId", deviceId, "ciphertext", encode(ciphertext));
        }

        @Override public void close() { if (account != null) account.close(); }

        private static <T> T event(BlockingQueue<T> queue, ToLongFunction<T> conversationId, long conversation, int waitMs)
                throws InterruptedException {
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(waitMs);
            for (long left; (left = deadline - System.nanoTime()) > 0;) {
                var value = queue.poll(left, TimeUnit.NANOSECONDS);
                if (value == null || conversationId.applyAsLong(value) == conversation) return value;
            }
            return null;
        }

        private static long conversation(JsonObject args) { return args.get("conversation").getAsLong(); }
        private static UUID uuid(JsonObject args, String name) { return UUID.fromString(args.get(name).getAsString()); }
        private static String encode(byte[] bytes) { return Base64.getEncoder().encodeToString(bytes); }
        private static Bytes decode(String base64) { return Bytes.copyFrom(Base64.getDecoder().decode(base64)); }
    private static final String PASSWORD="E2eeCheck!2026";
    public static void main(String[]args)throws Exception{
        try{Class.forName("com.group14.server.ServerMain");throw new AssertionError("Server application in User process");}catch(ClassNotFoundException expected){}
        var src=Path.of(AccountClient.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        check(src.getFileName().toString().equals("ChatUser.jar"),"User service loaded from extracted role JAR");
        try(var driver=new ReleaseFaultUser(args[0])){driver.run();}
    }
    private static <T>T await(java.util.concurrent.CompletableFuture<T> f)throws Exception{return f.get(12,TimeUnit.SECONDS);}
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static JsonObject json(Map<String,?> p){return Protocol.GSON.toJsonTree(p).getAsJsonObject();}
    private static void reply(JsonObject p){System.out.println(Protocol.GSON.toJson(p));}
    private static int registerAccount(AccountClient c,String user)throws Exception{
        int id=await(c.request("AUTH.REGISTER",json(Map.of("username",user,"password",PASSWORD,"fullName","RC fault fixture","email",user+"@example.test","gender","OTHER")))).get("userId").getAsInt();login(c,user);return id;
    }
    private static void login(AccountClient c,String user)throws Exception{await(c.request("AUTH.LOGIN",json(Map.of("username",user,"password",PASSWORD))));}
    private static Device register(KeyClient c,DeviceKeys keys)throws Exception{
        var i=keys.identity();var d=await(c.register(i.deviceId(),i.identityPublicKey().toByteArray(),i.signingPublicKey().toByteArray()));
        check(identity(d).equals(i)&&d.fingerprint().equals(encode(i.fingerprint())),"Registered public identity/fingerprint must match generated device");return d;
    }
    private static DeviceKeys.Identity identity(Device d){return new DeviceKeys.Identity(d.userId(),d.deviceId(),decode(d.identityPublicKey()),decode(d.signingPublicKey()));}

}
