package com.group14.user.services;

import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;

/** Only real DIRECT peer metadata is supplied by the chat owner; server authorizes the report. */
public final class SpamClient {
    private final AccountClient account;
    public SpamClient(AccountClient account){this.account=account;}
    public CompletableFuture<Integer> report(int peer,String reason,String detail){var p=new JsonObject();p.addProperty("targetUserId",peer);p.addProperty("reasonCode",reason);p.addProperty("reasonDetail",detail);return account.request("SPAM.SUBMIT",p).thenApply(r->r.get("reportId").getAsInt());}
}
