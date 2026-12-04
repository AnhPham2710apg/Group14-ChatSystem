package com.group14.server.models;

import java.util.List;

public final class BlockDirectory {
    private BlockDirectory() {}
    public record Entry(int userId,String username,String fullName) {}
    public record Page(List<Entry> items,boolean hasMore,String nextCursor) {
        public Page { items=List.copyOf(items); }
    }
    public record Change(int peerUserId,boolean blocked,boolean changed) {}
}
