package com.group14.user.services;

import com.google.gson.JsonObject;
import com.group14.common.protocol.KeyProtocol.Changed;
import com.group14.common.protocol.KeyProtocol.Device;
import com.group14.common.protocol.KeyProtocol.MineEnvelope;
import com.group14.common.protocol.KeyProtocol.Prepared;
import com.group14.common.protocol.KeyProtocol.PublishEnvelope;
import com.group14.common.protocol.KeyProtocol.Published;
import com.group14.common.protocol.Protocol;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Device and group key distribution through the current account connection. */
public final class KeyClient {
    private record Devices(List<Device> devices) {}
    private record Mine(List<MineEnvelope> envelopes) {}

    private final AccountClient account;

    public KeyClient(AccountClient account) {
        this.account = account;
    }

    public CompletableFuture<Device> register(UUID deviceId, byte[] identityPublicKey, byte[] signingPublicKey) {
        var base64 = Base64.getEncoder();
        return account.request("DEVICES.REGISTER", payload(Map.of("deviceId", deviceId,
                "identityPublicKey", base64.encodeToString(identityPublicKey),
                "signingPublicKey", base64.encodeToString(signingPublicKey))))
                .thenApply(response -> Protocol.GSON.fromJson(response.get("device"), Device.class));
    }

    public CompletableFuture<Device> revoke(UUID deviceId) {
        return account.request("DEVICES.REVOKE", payload(Map.of("deviceId", deviceId)))
                .thenApply(response -> Protocol.GSON.fromJson(response.get("device"), Device.class));
    }

    public CompletableFuture<List<Device>> list(List<Integer> userIds) {
        return account.request("DEVICES.LIST", payload(Map.of("userIds", userIds)))
                .thenApply(response -> List.copyOf(Protocol.GSON.fromJson(response, Devices.class).devices()));
    }

    public CompletableFuture<GroupClient.Group> setEncryption(int groupId, boolean encrypted) {
        return account.request("GROUPS.SET_ENCRYPTION", payload(Map.of("groupId", groupId, "encrypted", encrypted)))
                .thenApply(response -> Protocol.GSON.fromJson(response.get("group"), GroupClient.Group.class));
    }

    public CompletableFuture<Prepared> prepare(int groupId, UUID creatorDeviceId) {
        return account.request("GROUP_KEYS.PREPARE", payload(Map.of("groupId", groupId,
                "creatorDeviceId", creatorDeviceId))).thenApply(response -> Protocol.GSON.fromJson(response, Prepared.class));
    }

    public CompletableFuture<Published> publish(int groupId, int keyVersion, UUID creatorDeviceId,
                                                List<PublishEnvelope> envelopes) {
        return account.request("GROUP_KEYS.PUBLISH", payload(Map.of("groupId", groupId, "keyVersion", keyVersion,
                "creatorDeviceId", creatorDeviceId, "envelopes", envelopes)))
                .thenApply(response -> Protocol.GSON.fromJson(response, Published.class));
    }

    public CompletableFuture<List<MineEnvelope>> mine(int groupId) {
        return account.request("GROUP_KEYS.MINE", payload(Map.of("groupId", groupId)))
                .thenApply(response -> List.copyOf(Protocol.GSON.fromJson(response, Mine.class).envelopes()));
    }

    public AutoCloseable onChanged(Consumer<Changed> listener) {
        return account.subscribe("GROUP_KEYS.CHANGED",
                payload -> listener.accept(Protocol.GSON.fromJson(payload, Changed.class)));
    }

    private static JsonObject payload(Map<String, ?> fields) {
        return Protocol.GSON.toJsonTree(fields).getAsJsonObject();
    }
}
