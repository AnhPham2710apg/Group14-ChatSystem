package com.group14.common.protocol;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Wire DTOs for device registration and group key distribution. Binary fields use padded Base64. */
public final class KeyProtocol {
    private KeyProtocol() {}

    public record Device(int userId, UUID deviceId, String identityPublicKey, String signingPublicKey,
                         String fingerprint, OffsetDateTime createdAt, OffsetDateTime revokedAt) {}

    public record Prepared(int keyVersion, List<Device> recipients) {
        public Prepared {
            recipients = List.copyOf(recipients);
        }
    }

    public record PublishEnvelope(UUID deviceId, String encapsulatedKey, String wrappedKey, String signature) {}

    public record MineEnvelope(int keyVersion, String state, Device sender, int suiteVersion,
                               String encapsulatedKey, String wrappedKey, String signature) {}

    public record Published(int keyVersion, String state) {}

    public record Changed(int groupId, int keyVersion, String state) {}
}
