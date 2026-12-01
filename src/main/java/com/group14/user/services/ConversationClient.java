package com.group14.user.services;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Live adapters used by the group and conversation views. */
public final class ConversationClient {
    public record Group(int groupId, String name, boolean encrypted, OffsetDateTime closedAt, String conversationId) {
        @Override public String toString() { return name; }
    }
    public record Member(int userId, String username, String fullName, String role, String status, boolean deleted) {
        @Override public String toString() { return fullName + " (@" + username + ") · " + role; }
        public boolean active() { return !deleted && "ACTIVE".equals(status); }
    }
    public record GroupDetail(Group group, List<Member> members) {}
    public record Peer(int userId, String username, String fullName) {}
    public record Conversation(String conversationId, String type, String title, Integer groupId, Peer peer) {
        @Override public String toString() { return title; }
    }
    public record Message(String messageId, int senderUserId, String content, boolean encrypted) {}
    public record Page<T>(List<T> items, String nextCursor) {}

    private final AccountClient account;

    public ConversationClient(AccountClient account) {
        this.account = account;
    }

    public CompletableFuture<Page<Group>> groups(String cursor) {
        return page("GROUPS.LIST", "cursor", cursor, Group.class);
    }

    public CompletableFuture<GroupDetail> group(int groupId) {
        return account.request("GROUPS.GET", groupPayload(groupId))
                .thenApply(value -> Protocol.GSON.fromJson(value, GroupDetail.class));
    }

    public CompletableFuture<Group> createGroup(String name, List<Integer> members) {
        var payload = new JsonObject();
        payload.addProperty("name", name);
        payload.add("memberUserIds", ids(members));
        return account.request("GROUPS.CREATE", payload)
                .thenApply(value -> Protocol.GSON.fromJson(value.get("group"), Group.class));
    }

    public CompletableFuture<JsonObject> renameGroup(int groupId, String name) {
        var payload = groupPayload(groupId);
        payload.addProperty("name", name);
        return account.request("GROUPS.RENAME", payload);
    }

    public CompletableFuture<JsonObject> addMembers(int groupId, List<Integer> members) {
        var payload = groupPayload(groupId);
        payload.add("memberUserIds", ids(members));
        return account.request("GROUPS.ADD_MEMBERS", payload);
    }

    public CompletableFuture<JsonObject> removeMember(int groupId, int userId) {
        return account.request("GROUPS.REMOVE_MEMBER", memberPayload(groupId, userId));
    }

    public CompletableFuture<JsonObject> setRole(int groupId, int userId, String role) {
        var payload = memberPayload(groupId, userId);
        payload.addProperty("role", role);
        return account.request("GROUPS.SET_ROLE", payload);
    }

    public CompletableFuture<JsonObject> leaveGroup(int groupId, Integer successor) {
        var payload = groupPayload(groupId);
        if (successor != null) {
            payload.addProperty("successorUserId", successor);
        }
        return account.request("GROUPS.LEAVE", payload);
    }

    public CompletableFuture<Page<Conversation>> conversations(String cursor) {
        return page("CONVERSATIONS.LIST", "cursor", cursor, Conversation.class);
    }

    public CompletableFuture<Page<Message>> messages(String conversationId, String before) {
        var payload = new JsonObject();
        payload.addProperty("conversationId", conversationId);
        if (before != null) {
            payload.addProperty("beforeMessageId", before);
        }
        return account.request("MESSAGES.LIST", payload).thenApply(decode(Message.class));
    }

    public CompletableFuture<Integer> reportSpam(int targetUserId, String reason, String detail) {
        var payload = new JsonObject();
        payload.addProperty("targetUserId", targetUserId);
        payload.addProperty("reasonCode", reason);
        payload.addProperty("reasonDetail", detail);
        return account.request("SPAM.SUBMIT", payload).thenApply(value -> value.get("reportId").getAsInt());
    }

    private <T> CompletableFuture<Page<T>> page(String action, String cursorKey, String cursor, Class<T> type) {
        var payload = new JsonObject();
        if (cursor != null) {
            payload.addProperty(cursorKey, cursor);
        }
        return account.request(action, payload).thenApply(decode(type));
    }

    private static <T> Function<JsonObject, Page<T>> decode(Class<T> type) {
        return payload -> {
            var items = new ArrayList<T>();
            for (var item : payload.getAsJsonArray("items")) {
                items.add(Protocol.GSON.fromJson(item, type));
            }
            var cursor = payload.get("nextCursor");
            return new Page<>(List.copyOf(items), cursor == null || cursor.isJsonNull() ? null : cursor.getAsString());
        };
    }

    private static JsonArray ids(List<Integer> members) {
        var array = new JsonArray();
        members.forEach(array::add);
        return array;
    }

    private static JsonObject groupPayload(int groupId) {
        var payload = new JsonObject();
        payload.addProperty("groupId", groupId);
        return payload;
    }

    private static JsonObject memberPayload(int groupId, int userId) {
        var payload = groupPayload(groupId);
        payload.addProperty("targetUserId", userId);
        return payload;
    }
}
