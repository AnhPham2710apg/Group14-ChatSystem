package com.group14.server.network;

import com.google.gson.JsonObject;
import com.group14.common.protocol.KeyProtocol.Changed;
import com.group14.common.protocol.Protocol;
import com.group14.server.dao.GroupMembershipDao;
import com.group14.server.dao.GroupMembershipDao.Recipient;
import com.group14.server.persistence.JdbcDatabase;
import java.sql.SQLException;
import java.util.List;

/** Emits refresh signals only after the caller's transaction commits. */
public final class GroupEvents {
    private final Dispatcher dispatcher;
    private final JdbcDatabase database;
    private final GroupMembershipDao groups = new GroupMembershipDao();

    public GroupEvents(Dispatcher dispatcher, JdbcDatabase database) {
        this.dispatcher = dispatcher;
        this.database = database;
    }

    public void publish(int groupId, String type, Integer departed) {
        if (type == null) {
            return;
        }
        try (var connection = database.openConnection()) {
            var recipients = groups.eventRecipients(connection, groupId, departed);
            send(recipients, groupId, type);
            if (departed != null && !groups.roles(connection, groupId).containsKey(departed)) {
                var recipient = groups.activeRecipient(connection, departed);
                if (recipient != null) {
                    send(List.of(recipient), groupId, "ACCESS_LOST");
                }
            }
        } catch (SQLException failure) {
            // The write already committed. Clients reload on the next refresh.
            System.err.println("Cannot notify group update, SQLState=" + failure.getSQLState());
        }
    }

    public void accountChanged(int userId) {
        List<Integer> affectedGroups;
        try (var connection = database.openConnection()) {
            affectedGroups = groups.groupsForAccount(connection, userId);
        } catch (SQLException failure) {
            System.err.println("Cannot notify account group changes, SQLState=" + failure.getSQLState());
            return;
        }
        for (int groupId : affectedGroups) {
            publish(groupId, "MEMBERS_CHANGED", null);
        }
    }

    public void keysChanged(int groupId, int keyVersion) {
        try (var connection = database.openConnection()) {
            var recipients = groups.keyEventRecipients(connection, groupId, keyVersion);
            var payload = Protocol.GSON.toJsonTree(new Changed(groupId, keyVersion, "ACTIVE")).getAsJsonObject();
            send(recipients, Protocol.event("GROUP_KEYS.CHANGED", payload));
        } catch (SQLException failure) {
            System.err.println("Cannot notify group key update, SQLState=" + failure.getSQLState());
        }
    }

    private void send(List<Recipient> recipients, int groupId, String type) {
        var payload = new JsonObject();
        payload.addProperty("groupId", groupId);
        payload.addProperty("changeType", type);
        send(recipients, Protocol.event("GROUP.CHANGED", payload));
    }

    private void send(List<Recipient> recipients, JsonObject event) {
        for (var recipient : recipients) {
            for (var connection : dispatcher.registry().connectionsOf(recipient.userId())) {
                if (Integer.valueOf(recipient.userId()).equals(connection.userId())
                        && recipient.version() == connection.authVersion()
                        && recipient.role().equals(connection.role())) {
                    connection.send(event);
                }
            }
        }
    }
}
