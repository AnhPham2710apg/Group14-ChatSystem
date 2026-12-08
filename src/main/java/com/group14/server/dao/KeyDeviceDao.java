package com.group14.server.dao;

import com.group14.common.protocol.KeyProtocol.Device;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public final class KeyDeviceDao {
    private static final byte[] FINGERPRINT_DOMAIN =
            "group14-device-fingerprint".getBytes(StandardCharsets.US_ASCII);

    /** The caller holds the user row lock. A null result means that a uniqueness rule rejected registration. */
    public Device register(Connection connection, int userId, UUID deviceId, byte[] identity, byte[] signing)
            throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO public.key_devices(device_id,user_id,identity_public_key,signing_public_key,fingerprint)
                VALUES (?,?,?,?,?) ON CONFLICT DO NOTHING RETURNING *
                """)) {
            statement.setObject(1, deviceId);
            statement.setInt(2, userId);
            statement.setBytes(3, identity);
            statement.setBytes(4, signing);
            statement.setBytes(5, fingerprint(identity, signing));
            try (var rows = statement.executeQuery()) {
                if (rows.next()) {
                    return device(rows);
                }
            }
        }
        var existing = find(connection, userId, deviceId);
        return existing != null && existing.revokedAt() == null
                && existing.identityPublicKey().equals(encode(identity))
                && existing.signingPublicKey().equals(encode(signing)) ? existing : null;
    }

    public Device revoke(Connection connection, int userId, UUID deviceId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE public.key_devices SET revoked_at=clock_timestamp()
                WHERE user_id=? AND device_id=? AND revoked_at IS NULL RETURNING *
                """)) {
            statement.setInt(1, userId);
            statement.setObject(2, deviceId);
            try (var rows = statement.executeQuery()) {
                if (rows.next()) {
                    return device(rows);
                }
            }
        }
        return find(connection, userId, deviceId);
    }

    public List<Device> listVisible(Connection connection, int actor, List<Integer> userIds) throws SQLException {
        var ids = connection.createArrayOf("integer", userIds.toArray());
        try (var statement = connection.prepareStatement("""
                SELECT d.* FROM public.key_devices d
                WHERE d.user_id=ANY(?) AND d.revoked_at IS NULL AND (d.user_id=? OR EXISTS (
                    SELECT 1 FROM public.group_members caller
                    JOIN public.group_members target USING (group_id)
                    WHERE caller.user_id=? AND target.user_id=d.user_id
                )) ORDER BY d.user_id
                """)) {
            statement.setArray(1, ids);
            statement.setInt(2, actor);
            statement.setInt(3, actor);
            try (var rows = statement.executeQuery()) {
                var devices = new ArrayList<Device>();
                while (rows.next()) {
                    devices.add(device(rows));
                }
                return List.copyOf(devices);
            }
        } finally {
            ids.free();
        }
    }

    private Device find(Connection connection, int userId, UUID deviceId) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT * FROM public.key_devices WHERE user_id=? AND device_id=?")) {
            statement.setInt(1, userId);
            statement.setObject(2, deviceId);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? device(rows) : null;
            }
        }
    }

    static Device device(ResultSet row) throws SQLException {
        return new Device(row.getInt("user_id"), row.getObject("device_id", UUID.class),
                encode(row.getBytes("identity_public_key")), encode(row.getBytes("signing_public_key")),
                encode(row.getBytes("fingerprint")), row.getObject("created_at", OffsetDateTime.class),
                row.getObject("revoked_at", OffsetDateTime.class));
    }

    static String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static byte[] fingerprint(byte[] identity, byte[] signing) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(FINGERPRINT_DOMAIN);
            digest.update((byte) 1);
            digest.update(identity);
            return digest.digest(signing);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
