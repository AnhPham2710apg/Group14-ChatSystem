package com.group14.server.dao;

import com.group14.common.protocol.KeyProtocol.Device;
import com.group14.common.protocol.KeyProtocol.MineEnvelope;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Epoch rows are accessed after the caller has locked the group. */
public final class GroupEpochDao {
    public record Recipient(int userId, UUID deviceId) {}
    public record Epoch(int version, String state, UUID creatorDeviceId) {}

    public List<Recipient> eligibleRecipients(Connection connection, int groupId) throws SQLException {
        return recipients(connection, """
                SELECT m.user_id,d.device_id FROM public.group_members m JOIN public.users u USING(user_id)
                LEFT JOIN public.key_devices d ON d.user_id=m.user_id AND d.revoked_at IS NULL
                WHERE m.group_id=? AND u.status='ACTIVE' AND u.deleted_at IS NULL ORDER BY m.user_id
                """, groupId, null);
    }

    public List<Recipient> snapshot(Connection connection, int groupId, int version) throws SQLException {
        return recipients(connection, """
                SELECT user_id,device_id FROM public.group_epoch_members
                WHERE group_id=? AND key_version=? ORDER BY user_id
                """, groupId, version);
    }

    public List<Device> snapshotDevices(Connection connection, int groupId, int version) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT d.* FROM public.group_epoch_members m JOIN public.key_devices d USING(device_id,user_id)
                WHERE m.group_id=? AND m.key_version=? ORDER BY m.user_id
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, version);
            try (var rows = statement.executeQuery()) {
                var devices = new ArrayList<Device>();
                while (rows.next()) {
                    devices.add(KeyDeviceDao.device(rows));
                }
                return List.copyOf(devices);
            }
        }
    }

    public List<MineEnvelope> mine(Connection connection, int groupId, int userId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT e.key_version,e.state,k.suite_version,k.encapsulated_key,k.wrapped_key,k.signature,sender.*
                FROM public.group_key_envelopes k
                JOIN public.group_key_epochs e USING(group_id,key_version)
                JOIN public.group_epoch_members snapshot USING(group_id,key_version,user_id,device_id)
                JOIN public.group_members current_member USING(group_id,user_id)
                JOIN public.key_devices recipient USING(device_id,user_id)
                JOIN public.key_devices sender ON sender.device_id=e.creator_device_id
                WHERE k.group_id=? AND k.user_id=? AND recipient.revoked_at IS NULL
                  AND e.state IN ('ACTIVE','RETIRED') AND e.created_at>=current_member.joined_at
                ORDER BY e.key_version
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, userId);
            try (var rows = statement.executeQuery()) {
                var envelopes = new ArrayList<MineEnvelope>();
                while (rows.next()) {
                    envelopes.add(new MineEnvelope(rows.getInt("key_version"), rows.getString("state"),
                            KeyDeviceDao.device(rows), rows.getInt("suite_version"),
                            KeyDeviceDao.encode(rows.getBytes("encapsulated_key")),
                            KeyDeviceDao.encode(rows.getBytes("wrapped_key")),
                            KeyDeviceDao.encode(rows.getBytes("signature"))));
                }
                return List.copyOf(envelopes);
            }
        }
    }

    private static List<Recipient> recipients(Connection connection, String sql, int groupId, Integer version)
            throws SQLException {
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, groupId);
            if (version != null) {
                statement.setInt(2, version);
            }
            try (var rows = statement.executeQuery()) {
                var recipients = new ArrayList<Recipient>();
                while (rows.next()) {
                    recipients.add(new Recipient(rows.getInt(1), rows.getObject(2, UUID.class)));
                }
                return List.copyOf(recipients);
            }
        }
    }

    public Epoch latest(Connection connection, int groupId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT key_version,state,creator_device_id FROM public.group_key_epochs
                WHERE group_id=? ORDER BY key_version DESC LIMIT 1
                """)) {
            statement.setInt(1, groupId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? new Epoch(rows.getInt(1), rows.getString(2), rows.getObject(3, UUID.class)) : null;
            }
        }
    }

    public void start(Connection connection, int groupId, int version, UUID creator, List<Recipient> recipients)
            throws SQLException {
        try (var retire = connection.prepareStatement("""
                UPDATE public.group_key_epochs SET state='RETIRED' WHERE group_id=? AND state IN ('ACTIVE','PENDING')
                """)) {
            retire.setInt(1, groupId);
            retire.executeUpdate();
        }
        try (var create = connection.prepareStatement("""
                INSERT INTO public.group_key_epochs(group_id,key_version,creator_device_id) VALUES (?,?,?)
                """)) {
            create.setInt(1, groupId);
            create.setInt(2, version);
            create.setObject(3, creator);
            create.executeUpdate();
        }
        try (var snapshot = connection.prepareStatement("""
                INSERT INTO public.group_epoch_members(group_id,key_version,user_id,device_id) VALUES (?,?,?,?)
                """)) {
            for (var recipient : recipients) {
                snapshot.setInt(1, groupId);
                snapshot.setInt(2, version);
                snapshot.setInt(3, recipient.userId());
                snapshot.setObject(4, recipient.deviceId());
                snapshot.addBatch();
            }
            snapshot.executeBatch();
        }
    }

    public void storeEnvelope(Connection connection, int groupId, int version, Recipient recipient,
                              byte[] encapsulatedKey, byte[] wrappedKey, byte[] signature) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO public.group_key_envelopes
                    (group_id,key_version,user_id,device_id,encapsulated_key,wrapped_key,signature)
                VALUES (?,?,?,?,?,?,?)
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, version);
            statement.setInt(3, recipient.userId());
            statement.setObject(4, recipient.deviceId());
            statement.setBytes(5, encapsulatedKey);
            statement.setBytes(6, wrappedKey);
            statement.setBytes(7, signature);
            statement.executeUpdate();
        }
    }

    public boolean matchesEnvelope(Connection connection, int groupId, int version, Recipient recipient,
                                   byte[] encapsulatedKey, byte[] wrappedKey, byte[] signature) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT 1 FROM public.group_key_envelopes WHERE group_id=? AND key_version=? AND user_id=?
                AND device_id=? AND encapsulated_key=? AND wrapped_key=? AND signature=?
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, version);
            statement.setInt(3, recipient.userId());
            statement.setObject(4, recipient.deviceId());
            statement.setBytes(5, encapsulatedKey);
            statement.setBytes(6, wrappedKey);
            statement.setBytes(7, signature);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public void activate(Connection connection, int groupId, int version) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE public.group_key_epochs SET state='ACTIVE' WHERE group_id=? AND key_version=? AND state='PENDING'
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, version);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Group key epoch changed before activation.");
            }
        }
    }

    public boolean canSend(Connection connection, int groupId, int version, Recipient sender) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT 1 FROM public.group_key_epochs e JOIN public.group_epoch_members m USING(group_id,key_version)
                JOIN public.key_devices d USING(device_id,user_id)
                WHERE e.group_id=? AND e.key_version=? AND e.state='ACTIVE'
                AND m.user_id=? AND m.device_id=? AND d.revoked_at IS NULL
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, version);
            statement.setInt(3, sender.userId());
            statement.setObject(4, sender.deviceId());
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public boolean countMessage(Connection connection, int groupId, int keyVersion) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE public.group_key_epochs SET messages_sent=messages_sent+1
                WHERE group_id=? AND key_version=? AND state='ACTIVE' AND messages_sent<4294967296
                """)) {
            statement.setInt(1, groupId);
            statement.setInt(2, keyVersion);
            return statement.executeUpdate() == 1;
        }
    }
}
