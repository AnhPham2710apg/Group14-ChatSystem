package com.group14.server.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.group14.common.protocol.Protocol;
import com.group14.server.dao.GroupDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupMembershipService;
import com.group14.server.services.group.GroupMembershipService.Actor;
import com.group14.server.services.group.GroupService;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class GroupHandlers {
    private GroupHandlers() {}

    public static Dispatcher install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new GroupService(database);
        var membership = new GroupMembershipService(database);
        var events = new GroupEvents(dispatcher, database);

        on(dispatcher, "GROUPS.CREATE", Set.of("name", "memberUserIds", "encrypted"), (actor, payload) -> {
            var encrypted = payload.get("encrypted");
            if (encrypted != null && (!encrypted.isJsonPrimitive() || !encrypted.getAsJsonPrimitive().isBoolean())) {
                throw new IllegalArgumentException("Chế độ mã hóa không hợp lệ.");
            }
            var group = service.create(actor.userId(), actor.version(), text(payload, "name"), members(payload),
                    encrypted != null && encrypted.getAsBoolean());
            events.publish(group.groupId(), "CREATED", null);
            return group(group);
        });
        on(dispatcher, "GROUPS.RENAME", Set.of("groupId", "name"), (actor, payload) -> {
            var group = service.rename(actor.userId(), actor.version(), id(payload.get("groupId")), text(payload, "name"));
            events.publish(group.groupId(), "RENAMED", null);
            return group(group);
        });
        on(dispatcher, "GROUPS.ADD_MEMBERS", Set.of("groupId", "memberUserIds"), (actor, payload) ->
                changed(events, membership.add(actor, id(payload.get("groupId")), members(payload))));
        on(dispatcher, "GROUPS.REMOVE_MEMBER", Set.of("groupId", "targetUserId"), (actor, payload) ->
                changed(events, membership.remove(actor, id(payload.get("groupId")), id(payload.get("targetUserId")))));
        on(dispatcher, "GROUPS.SET_ROLE", Set.of("groupId", "targetUserId", "role"), (actor, payload) ->
                changed(events, membership.setRole(actor, id(payload.get("groupId")), id(payload.get("targetUserId")),
                        text(payload, "role"))));
        on(dispatcher, "GROUPS.LEAVE", Set.of("groupId", "successorUserId"), (actor, payload) -> {
            int groupId = id(payload.get("groupId"));
            var successor = payload.get("successorUserId");
            var result = membership.leave(actor, groupId, successor == null || successor.isJsonNull() ? null : id(successor));
            if (result.changed()) {
                events.publish(groupId, "MEMBERS_CHANGED", actor.userId());
            }
            var response = new JsonObject();
            response.addProperty("left", true);
            response.addProperty("ownerId", result.ownerId());
            response.add("closedAt", Protocol.GSON.toJsonTree(result.closedAt()));
            return response;
        });
        for (boolean admin : new boolean[]{false, true}) {
            String prefix = admin ? "ADMIN.GROUPS." : "GROUPS.";
            on(dispatcher, prefix + "GET", Set.of("groupId"),
                    (actor, payload) -> json(service.detail(actor.userId(), actor.version(), id(payload.get("groupId")), admin)));
            on(dispatcher, prefix + "LIST", Set.of("query", "sort", "cursor", "pageSize"),
                    (actor, payload) -> json(service.list(actor.userId(), actor.version(), admin, text(payload, "query"),
                            text(payload, "sort"), text(payload, "cursor"),
                            payload.has("pageSize") ? id(payload.get("pageSize")) : 50)));
        }
        return dispatcher;
    }

    @FunctionalInterface
    private interface Work {
        JsonObject apply(Actor actor, JsonObject payload) throws SQLException;
    }

    private static void on(Dispatcher dispatcher, String action, Set<String> keys, Work work) {
        dispatcher.on(action, (connection, payload) -> {
            Integer userId = connection.userId();
            if (userId == null) {
                throw new ProtocolException("UNAUTHENTICATED", "Vui lòng đăng nhập.");
            }
            if (!keys.containsAll(payload.keySet())) {
                throw new ProtocolException("VALIDATION_ERROR", "Trường không hợp lệ.");
            }
            try {
                return work.apply(new Actor(userId, connection.authVersion()), payload);
            } catch (GroupService.Failure failure) {
                throw new ProtocolException(failure.code(), failure.getMessage());
            } catch (IllegalArgumentException invalid) {
                throw new ProtocolException("VALIDATION_ERROR", "Dữ liệu nhóm không hợp lệ.");
            }
        });
    }

    private static List<Integer> members(JsonObject payload) {
        var value = payload.get("memberUserIds");
        if (value == null || !value.isJsonArray() || value.getAsJsonArray().size() > 100) {
            throw new IllegalArgumentException("Danh sách thành viên không hợp lệ.");
        }
        var ids = new ArrayList<Integer>();
        for (var element : value.getAsJsonArray()) {
            ids.add(id(element));
        }
        return ids;
    }

    private static String text(JsonObject payload, String key) {
        var value = payload.get(key);
        if (value == null || value.isJsonNull()) {
            return null;
        }
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Giá trị không hợp lệ.");
        }
        return value.getAsString();
    }

    private static int id(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("ID không hợp lệ.");
        }
        try {
            int id = value.getAsBigDecimal().intValueExact();
            if (id > 0) {
                return id;
            }
        } catch (ArithmeticException invalid) {
            throw new IllegalArgumentException("ID không hợp lệ.", invalid);
        }
        throw new IllegalArgumentException("ID không hợp lệ.");
    }

    private static JsonObject json(Object value) {
        return Protocol.GSON.toJsonTree(value).getAsJsonObject();
    }

    private static JsonObject group(GroupDao.Group group) {
        var result = new JsonObject();
        result.add("group", json(group));
        result.addProperty("conversationId", group.conversationId());
        return result;
    }

    private static JsonObject changed(GroupEvents events, GroupMembershipService.Change change) {
        events.publish(change.detail().group().groupId(), change.type(), change.departed());
        return json(change.detail());
    }
}
