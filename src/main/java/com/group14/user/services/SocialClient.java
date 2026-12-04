package com.group14.user.services;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Typed adapter for the existing social protocol. No server models cross the client boundary. */
public final class SocialClient {
    public enum Directory {
        FRIENDS("FRIENDS.LIST"), REQUESTS("FRIEND_REQUESTS.LIST"), SEARCH("USERS.SEARCH"), BLOCKS("BLOCKS.LIST");
        final String action;
        Directory(String action) { this.action = action; }
    }
    public record Person(int userId, String username, String fullName, Integer friendshipId,
                         String relationship, boolean online) {}
    public record Page(List<Person> items, String nextCursor) { public Page { items = List.copyOf(items); } }
    private final AccountClient account;
    public SocialClient(AccountClient account) { this.account = account; }
    public CompletableFuture<Page> list(Directory directory, String query, boolean onlineOnly, String cursor) {
        var p = new JsonObject(); p.addProperty("query", query); p.addProperty("pageSize", 50);
        if (cursor != null) p.addProperty("cursor", cursor);
        if (directory == Directory.FRIENDS) p.addProperty("onlineOnly", onlineOnly);
        return account.request(directory.action, p).thenApply(r -> {
            var items = new java.util.ArrayList<Person>();
            for (var element : r.getAsJsonArray("items")) {
                var o = element.getAsJsonObject();
                String relation = o.has("relationship") ? o.get("relationship").getAsString() : "BLOCKED";
                items.add(new Person(o.get("userId").getAsInt(), o.get("username").getAsString(),
                    o.get("fullName").getAsString(), o.has("friendshipId") && !o.get("friendshipId").isJsonNull()
                    ? o.get("friendshipId").getAsInt() : null, relation,
                    "FRIEND".equals(relation) && o.has("online") && o.get("online").getAsBoolean()));
            }
            return new Page(items, r.has("nextCursor") && !r.get("nextCursor").isJsonNull() ? r.get("nextCursor").getAsString() : null);
        });
    }
    public CompletableFuture<Void> change(String action, int id) {
        if (!java.util.Set.of("FRIEND_REQUESTS.SEND", "FRIEND_REQUESTS.ACCEPT", "FRIEND_REQUESTS.REJECT",
            "FRIENDS.REMOVE", "BLOCKS.ADD", "BLOCKS.REMOVE").contains(action)) throw new IllegalArgumentException("Unsupported social mutation");
        var p = new JsonObject();
        p.addProperty(action.endsWith(".ACCEPT") || action.endsWith(".REJECT") ? "friendshipId" : "targetUserId", id);
        return account.request(action, p).thenApply(ignored -> null);
    }
    public AutoCloseable subscribe(Runnable refresh) {
        var friends = account.subscribe("FRIENDS.CHANGED", ignored -> refresh.run());
        var presence = account.subscribe("PRESENCE.CHANGED", ignored -> refresh.run());
        return () -> { friends.close(); presence.close(); };
    }
}
