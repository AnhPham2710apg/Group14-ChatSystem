package com.group14.user.services;

import com.group14.common.protocol.Protocol;
import java.time.LocalDate;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Typed client adapter. Has neither JavaFX nodes nor JDBC/server dependencies. */
public final class ProfileClient {
    public record Profile(int userId,String username,String fullName,String email,String address,LocalDate dob,String gender) {}
    public record Update(String fullName,String email,String address,LocalDate dob,String gender) {
        @Override public String toString() { return "ProfileUpdate[redacted]"; }
    }
    private final AccountClient account;
    private CompletableFuture<?> pending=CompletableFuture.completedFuture(null);
    public ProfileClient(AccountClient account) { this.account=Objects.requireNonNull(account); }
    public synchronized CompletableFuture<Profile> get() {
        return queue("ACCOUNT.GET",null);
    }
    public synchronized CompletableFuture<Profile> update(Update request) {
        return queue("ACCOUNT.UPDATE",Protocol.GSON.toJsonTree(request).getAsJsonObject());
    }
    private CompletableFuture<Profile> queue(String action,com.google.gson.JsonObject payload) {
        var result=account.requestAfter(action,payload,pending)
                .thenApply(r -> Protocol.GSON.fromJson(r.get("user"),Profile.class));
        pending=result.handle((v,e) -> null);
        return result;
    }
}
