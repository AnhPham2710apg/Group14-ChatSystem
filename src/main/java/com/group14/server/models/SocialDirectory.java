package com.group14.server.models;

import java.util.List;

/** Public directory fields only; no email, credentials or internal authentication proof. */
public final class SocialDirectory {
    private SocialDirectory() {}
    public enum Kind { USERS, FRIENDS, REQUESTS }
    public record User(int userId, String username, String fullName, Integer friendshipId,
                       String relationship, boolean online) {}
    public record Page(List<User> items, boolean hasMore, String nextCursor) {
        public Page { items = List.copyOf(items); }
    }
}
