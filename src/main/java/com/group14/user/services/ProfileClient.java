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
    public ProfileClient(AccountClient account) { this.account=Objects.requireNonNull(account); }
    public CompletableFuture<Profile> get() {
        return account.request("ACCOUNT.GET",null).thenApply(r -> Protocol.GSON.fromJson(r.get("user"),Profile.class));
    }
    public CompletableFuture<Profile> update(Update request) {
        return account.request("ACCOUNT.UPDATE",Protocol.GSON.toJsonTree(request).getAsJsonObject())
                .thenApply(r -> Protocol.GSON.fromJson(r.get("user"),Profile.class));
    }
}
