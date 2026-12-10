package com.group14.server.network;

import static com.group14.server.network.GroupHandlers.on;

import com.group14.common.protocol.Protocol;
import com.group14.server.dao.GroupMembershipDao;
import com.group14.server.dao.KeyDeviceDao;
import com.group14.server.persistence.JdbcDatabase;
import com.group14.server.services.group.GroupMembershipService.Actor;
import com.group14.server.services.group.GroupService.Failure;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DeviceHandlers {
    private DeviceHandlers() {}

    public static void install(Dispatcher dispatcher, JdbcDatabase database) {
        var devices = new KeyDeviceDao();
        var accounts = new GroupMembershipDao();
        on(dispatcher, "DEVICES.REGISTER", Set.of("deviceId", "identityPublicKey", "signingPublicKey"),
                (actor, payload) -> {
                    var id = KeyFields.uuid(payload, "deviceId");
                    var identity = KeyFields.binary(payload, "identityPublicKey", 32);
                    var signing = KeyFields.binary(payload, "signingPublicKey", 32);
                    var device = database.inTransaction(connection -> {
                        lockActor(accounts, connection, actor);
                        return devices.register(connection, actor.userId(), id, identity, signing);
                    });
                    if (device == null) {
                        throw new Failure("CONFLICT", "Thiết bị hoặc cặp khóa đã được đăng ký.");
                    }
                    return Protocol.GSON.toJsonTree(Map.of("device", device)).getAsJsonObject();
                });
        on(dispatcher, "DEVICES.REVOKE", Set.of("deviceId"), (actor, payload) -> {
            var id = KeyFields.uuid(payload, "deviceId");
            var device = database.inTransaction(connection -> {
                lockActor(accounts, connection, actor);
                return devices.revoke(connection, actor.userId(), id);
            });
            if (device == null) {
                throw new Failure("NOT_FOUND", "Không tìm thấy thiết bị.");
            }
            return Protocol.GSON.toJsonTree(Map.of("device", device)).getAsJsonObject();
        });
        on(dispatcher, "DEVICES.LIST", Set.of("userIds"), (actor, payload) -> {
            var ids = new ArrayList<Integer>();
            for (var value : KeyFields.array(payload, "userIds", 1)) {
                ids.add(GroupHandlers.id(value));
            }
            var visible = database.inTransaction(connection -> {
                lockActor(accounts, connection, actor);
                return devices.listVisible(connection, actor.userId(), ids);
            });
            return Protocol.GSON.toJsonTree(Map.of("devices", visible)).getAsJsonObject();
        });
    }

    private static void lockActor(GroupMembershipDao accounts, Connection connection, Actor actor)
            throws SQLException {
        var account = accounts.lockUsers(connection, List.of(actor.userId())).get(actor.userId());
        if (account == null || !account.active() || account.version() != actor.version()) {
            throw new Failure("SESSION_REVOKED", "Phiên đăng nhập đã kết thúc.");
        }
    }
}
