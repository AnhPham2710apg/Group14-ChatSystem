package com.group14.user.services;

import com.google.gson.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class LlmClient {
    public record Context(long messageId,int senderId,String text) {}
    private final AccountClient account;
    public LlmClient(AccountClient account){this.account=account;}
    public CompletableFuture<List<Context>> context(long conversation){
        var p=new JsonObject();p.addProperty("conversationId",conversation);
        return account.request("LLM.CONTEXT",p).thenApply(r->{
            var rows=new ArrayList<Context>();
            for(var value:r.getAsJsonArray("messages")) {
                var o=value.getAsJsonObject();rows.add(new Context(o.get("messageId").getAsLong(),o.get("senderId").getAsInt(),o.get("text").getAsString()));
            }
            return List.copyOf(rows);
        });
    }
    public CompletableFuture<String> generate(long conversation,String draft,String style,List<Long> ids,boolean rewrite){
        var p=new JsonObject();p.addProperty("conversationId",conversation);p.addProperty("draft",draft);
        p.addProperty("style",style);p.addProperty("consent",true);p.add("contextMessageIds",new Gson().toJsonTree(ids));
        return account.request(rewrite?"LLM.REWRITE":"LLM.SUGGEST",p).thenApply(r->rewrite?r.get("rewrittenText").getAsString():r.getAsJsonArray("suggestions").get(0).getAsString());
    }
}
