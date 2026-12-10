package com.group14.server.network;

import static com.group14.server.network.GroupHandlers.id;
import static com.group14.server.network.GroupHandlers.on;

import com.google.gson.JsonObject;
import com.group14.common.protocol.KeyProtocol.Published;
import com.group14.common.protocol.Protocol;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupEpochService;
import com.group14.server.services.group.GroupEpochService.Envelope;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class GroupKeyHandlers {
    private static final Set<String> ENVELOPE_FIELDS = Set.of("deviceId", "encapsulatedKey", "wrappedKey", "signature");

    private GroupKeyHandlers() {}

    public static void install(Dispatcher dispatcher, JdbcDatabase database) {
        var service = new GroupEpochService(database);
        var events = new GroupEvents(dispatcher, database);
        on(dispatcher, "GROUPS.SET_ENCRYPTION", Set.of("groupId", "encrypted"), (actor, payload) -> {
            var encrypted = payload.get("encrypted");
            if (encrypted == null || !encrypted.isJsonPrimitive() || !encrypted.getAsJsonPrimitive().isBoolean()) {
                throw KeyFields.invalid("encrypted", "Cần giá trị true hoặc false.");
            }
            int groupId = id(payload.get("groupId"));
            var change = service.setEncryptionGroup(actor, groupId, encrypted.getAsBoolean());
            if (change.changed()) {
                events.publish(groupId, "MODE_CHANGED", null);
            }
            return json(Map.of("group", change.group()));
        });
        on(dispatcher, "GROUP_KEYS.PREPARE", Set.of("groupId", "creatorDeviceId"), (actor, payload) ->
                json(service.prepareDevices(actor, id(payload.get("groupId")),
                        KeyFields.uuid(payload, "creatorDeviceId"))));
        on(dispatcher, "GROUP_KEYS.PUBLISH", Set.of("groupId", "keyVersion", "creatorDeviceId", "envelopes"),
                (actor, payload) -> {
                    int groupId = id(payload.get("groupId"));
                    int version = id(payload.get("keyVersion"));
                    var creator = KeyFields.uuid(payload, "creatorDeviceId");
                    if (service.publish(actor, groupId, version, creator, envelopes(payload))) {
                        events.keysChanged(groupId, version);
                    }
                    return json(new Published(version, "ACTIVE"));
                });
        on(dispatcher, "GROUP_KEYS.MINE", Set.of("groupId"), (actor, payload) ->
                json(Map.of("envelopes", service.mine(actor, id(payload.get("groupId"))))));
    }

    private static Map<UUID, Envelope> envelopes(JsonObject payload) throws ProtocolException {
        var envelopes = new HashMap<UUID, Envelope>();
        for (var value : KeyFields.array(payload, "envelopes", 0)) {
            if (!value.isJsonObject() || !ENVELOPE_FIELDS.containsAll(value.getAsJsonObject().keySet())) {
                throw KeyFields.invalid("envelopes", "Gói khóa nhóm không hợp lệ.");
            }
            var item = value.getAsJsonObject();
            var id = KeyFields.uuid(item, "deviceId");
            var envelope = new Envelope(KeyFields.binary(item, "encapsulatedKey", 32),
                    KeyFields.binary(item, "wrappedKey", 48), KeyFields.binary(item, "signature", 64));
            if (envelopes.putIfAbsent(id, envelope) != null) {
                throw KeyFields.invalid("envelopes", "Thiết bị nhận khóa bị trùng.");
            }
        }
        return envelopes;
    }

    private static JsonObject json(Object value) {
        return Protocol.GSON.toJsonTree(value).getAsJsonObject();
    }
}
