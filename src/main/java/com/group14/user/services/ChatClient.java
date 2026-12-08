package com.group14.user.services;

import com.google.gson.*;
import com.group14.common.protocol.EncryptedContent;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Typed chat boundary, sharing the authenticated AccountClient and its generation. */
public final class ChatClient {
    public record Conversation(long id,String type,String title,int unread,Integer peerUserId,Integer groupId) {
        public Conversation(long id,String type,String title,int unread,Integer peerUserId){this(id,type,title,unread,peerUserId,null);}
        public Conversation(long id,String type,String title,int unread){this(id,type,title,unread,null,null);}
        @Override public String toString(){return title+(unread>0?" · "+unread:"");}
    }
    public record Message(long id, long conversation, int sender, String clientId, String content, boolean encrypted,
                          EncryptedContent encryptedContent) {}
    public record Hit(long conversation,long message,String snippet) {
        @Override public String toString(){return snippet;}
    }
    public record Delivery(long conversation,int user,long delivered,long read) {}
    public record Page<T>(List<T> items,String cursor) { public Page{items=List.copyOf(items);} }
    private final AccountClient account;
    public ChatClient(AccountClient account){this.account=account;}
    private static JsonObject p(Object... pairs){var o=new JsonObject();for(int i=0;i<pairs.length;i+=2){Object v=pairs[i+1];if(v!=null){if(v instanceof Number n)o.addProperty((String)pairs[i],n);else o.addProperty((String)pairs[i],v.toString());}}return o;}
    private static String text(JsonObject o,String key){return o.has(key)&&!o.get(key).isJsonNull()?o.get(key).getAsString():null;}
    private static Message message(JsonObject o) {
        EncryptedContent encrypted = null;
        if (o.has("encryptedContent") && !o.get("encryptedContent").isJsonNull()) {
            var frame = o.getAsJsonObject("encryptedContent");
            String device = text(frame, "senderDeviceId");
            encrypted = new EncryptedContent(Base64.getDecoder().decode(frame.get("ciphertext").getAsString()),
                    frame.get("keyVersion").getAsInt(), device == null ? null : UUID.fromString(device));
        }
        return new Message(o.get("messageId").getAsLong(), o.get("conversationId").getAsLong(),
                o.get("senderUserId").getAsInt(), text(o, "clientMessageId"), text(o, "content"),
                o.get("encrypted").getAsBoolean(), encrypted);
    }
    private static List<Message> messages(JsonObject o){var out=new ArrayList<Message>();for(var e:o.getAsJsonArray("items"))out.add(message(e.getAsJsonObject()));return out;}
    public CompletableFuture<Page<Conversation>> conversations(String cursor){
        return account.request("CONVERSATIONS.LIST",p("cursor",cursor,"pageSize",50)).thenApply(o->{var out=new ArrayList<Conversation>();for(var e:o.getAsJsonArray("items")){var c=e.getAsJsonObject();out.add(new Conversation(c.get("conversationId").getAsLong(),text(c,"type"),text(c,"title"),c.get("unreadCount").getAsInt(),c.has("peer")&&!c.get("peer").isJsonNull()?c.getAsJsonObject("peer").get("userId").getAsInt():null,c.has("groupId")&&!c.get("groupId").isJsonNull()?c.get("groupId").getAsInt():null));}return new Page<>(out,text(o,"nextCursor"));});
    }
    public CompletableFuture<Long> openDirect(int peer){return account.request("CONVERSATIONS.OPEN_DIRECT",p("targetUserId",peer)).thenApply(o->o.get("conversationId").getAsLong());}
    public CompletableFuture<Page<Message>> history(long id,String before){return account.request("MESSAGES.LIST",p("conversationId",Long.toString(id),"beforeMessageId",before,"pageSize",50)).thenApply(o->new Page<>(messages(o),text(o,"nextCursor")));}
    public CompletableFuture<Message> send(long id,UUID nonce,String content){return account.request("MESSAGES.SEND",p("conversationId",Long.toString(id),"clientMessageId",nonce,"content",content)).thenApply(o->message(o.getAsJsonObject("message")));}
    public CompletableFuture<Message> sendEncrypted(long conversationId, UUID clientMessageId, byte[] ciphertext,
                                                     int keyVersion, UUID senderDeviceId) {
        var payload = p("conversationId", Long.toString(conversationId), "clientMessageId", clientMessageId);
        payload.add("encryptedContent", p("ciphertext", Base64.getEncoder().encodeToString(ciphertext),
                "keyVersion", keyVersion, "senderDeviceId", senderDeviceId));
        return account.request("MESSAGES.SEND", payload).thenApply(o -> message(o.getAsJsonObject("message")));
    }
    public CompletableFuture<Void> ack(long id,long message,boolean read){return account.request(read?"MESSAGES.ACK_READ":"MESSAGES.ACK_DELIVERED",p("conversationId",Long.toString(id),"messageId",Long.toString(message))).thenApply(o->null);}
    public CompletableFuture<Void> hide(long id,long message){return hide(id,List.of(message));}
    public CompletableFuture<Void> hide(long id,List<Long> messages){var o=p("conversationId",Long.toString(id));var ids=new JsonArray();List.copyOf(messages).forEach(message->ids.add(Long.toString(message)));o.add("messageIds",ids);return account.request("MESSAGES.HIDE",o).thenApply(r->null);}
    public CompletableFuture<Void> clear(long id,long through){return account.request("MESSAGES.CLEAR",p("conversationId",Long.toString(id),"throughMessageId",Long.toString(through))).thenApply(o->null);}
    public CompletableFuture<Void> clear(long id){return account.request("MESSAGES.CLEAR",p("conversationId",Long.toString(id))).thenApply(o->null);}
    public CompletableFuture<Page<Hit>> search(String query,Long id,String cursor){return account.request("MESSAGES.SEARCH",p("query",query,"conversationId",id==null?null:id.toString(),"cursor",cursor,"pageSize",50)).thenApply(o->{var out=new ArrayList<Hit>();for(var e:o.getAsJsonArray("items")){var h=e.getAsJsonObject();out.add(new Hit(h.get("conversationId").getAsLong(),h.get("messageId").getAsLong(),text(h,"snippet")));}return new Page<>(out,text(o,"nextCursor"));});}
    public CompletableFuture<List<Message>> around(long id,long message){return account.request("MESSAGES.AROUND",p("conversationId",Long.toString(id),"messageId",Long.toString(message),"pageSize",50)).thenApply(ChatClient::messages);}
    public AutoCloseable subscribeGroups(java.util.function.Consumer<Integer> changed){return account.subscribe("GROUP.CHANGED",p->changed.accept(p.get("groupId").getAsInt()));}
    public AutoCloseable subscribe(Consumer<Message> created,Runnable changed){
        return subscribe(created,delivery->changed.run());
    }
    public AutoCloseable subscribe(Consumer<Message> created,Consumer<Delivery> changed){
        var a=account.subscribe("MESSAGE.CREATED",o->created.accept(message(o.getAsJsonObject("message"))));
        var b=account.subscribe("MESSAGE.DELIVERY_CHANGED",o->changed.accept(new Delivery(o.get("conversationId").getAsLong(),o.get("userId").getAsInt(),text(o,"lastDeliveredMessageId")==null?0:o.get("lastDeliveredMessageId").getAsLong(),text(o,"lastReadMessageId")==null?0:o.get("lastReadMessageId").getAsLong())));
        return ()->{a.close();b.close();};
    }
}
