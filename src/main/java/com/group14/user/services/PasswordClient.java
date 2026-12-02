package com.group14.user.services;

import com.google.gson.JsonObject;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Passwords go only to the authenticated TLS account adapter; never logged or persisted here. */
public final class PasswordClient {
    private final AccountClient account;
    public PasswordClient(AccountClient account) { this.account = Objects.requireNonNull(account); }
    public CompletableFuture<Void> change(String currentPassword, String newPassword) {
        var payload = new JsonObject();
        payload.addProperty("currentPassword", currentPassword); payload.addProperty("newPassword", newPassword);
        return account.request("ACCOUNT.CHANGE_PASSWORD", payload).thenAccept(result -> {
            if (!result.has("changed") || !result.get("changed").getAsBoolean())
                throw new IllegalStateException("Máy chủ không xác nhận đổi mật khẩu.");
        });
    }
}
