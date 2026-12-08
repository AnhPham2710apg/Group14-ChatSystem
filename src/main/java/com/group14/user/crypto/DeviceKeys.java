package com.group14.user.crypto;

import com.google.crypto.tink.Key;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.config.TinkConfig2026;
import com.google.crypto.tink.hybrid.HpkeParameters;
import com.google.crypto.tink.hybrid.HpkePrivateKey;
import com.google.crypto.tink.hybrid.HpkePublicKey;
import com.google.crypto.tink.signature.Ed25519Parameters;
import com.google.crypto.tink.signature.Ed25519PrivateKey;
import com.google.crypto.tink.signature.Ed25519PublicKey;
import com.google.crypto.tink.util.Bytes;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.UUID;

/** The private keys of one local device and the public identity it may register. */
public final class DeviceKeys {
    private static final byte[] FINGERPRINT_DOMAIN =
            "group14-device-fingerprint".getBytes(StandardCharsets.US_ASCII);
    private static final byte FINGERPRINT_VERSION = 1;
    private static final int PUBLIC_KEY_BYTES = 32;

    private final Identity identity;
    private final HpkePrivateKey hpkeKey;
    private final Ed25519PrivateKey signingKey;

    DeviceKeys(int userId, UUID deviceId, HpkePrivateKey hpkeKey, Ed25519PrivateKey signingKey) {
        this.hpkeKey = hpkeKey;
        this.signingKey = signingKey;
        this.identity = new Identity(userId, deviceId, hpkeKey.getPublicKey().getPublicKeyBytes(),
                signingKey.getPublicKey().getPublicKeyBytes());
    }

    public static DeviceKeys generate(int userId) throws GeneralSecurityException {
        var config = TinkConfig2026.get();
        var hpke = KeysetHandle.generateNew(hpkeParameters(), config);
        var signing = KeysetHandle.generateNew(
                Ed25519Parameters.create(Ed25519Parameters.Variant.NO_PREFIX), config);
        return new DeviceKeys(userId, UUID.randomUUID(), (HpkePrivateKey) hpke.getPrimary().getKey(),
                (Ed25519PrivateKey) signing.getPrimary().getKey());
    }

    public Identity identity() {
        return identity;
    }

    HpkePrivateKey hpkeKey() {
        return hpkeKey;
    }

    Ed25519PrivateKey signingKey() {
        return signingKey;
    }

    static HpkeParameters hpkeParameters() throws GeneralSecurityException {
        return HpkeParameters.builder()
                .setKemId(HpkeParameters.KemId.DHKEM_X25519_HKDF_SHA256)
                .setKdfId(HpkeParameters.KdfId.HKDF_SHA256)
                .setAeadId(HpkeParameters.AeadId.AES_256_GCM)
                .setVariant(HpkeParameters.Variant.NO_PREFIX)
                .build();
    }

    static <P> P primitive(Key key, Class<P> type) throws GeneralSecurityException {
        return KeysetHandle.newBuilder().addEntry(KeysetHandle.importKey(key).withRandomId().makePrimary())
                .build().getPrimitive(TinkConfig2026.get(), type);
    }

    public record Identity(int userId, UUID deviceId, Bytes identityPublicKey, Bytes signingPublicKey) {
        public Identity {
            if (userId <= 0 || identityPublicKey.size() != PUBLIC_KEY_BYTES
                    || signingPublicKey.size() != PUBLIC_KEY_BYTES) {
                throw new IllegalArgumentException("Invalid device identity.");
            }
            Objects.requireNonNull(deviceId, "deviceId");
        }

        public byte[] fingerprint() throws GeneralSecurityException {
            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(FINGERPRINT_DOMAIN);
            digest.update(FINGERPRINT_VERSION);
            digest.update(identityPublicKey.toByteArray());
            return digest.digest(signingPublicKey.toByteArray());
        }

        /** The expected fingerprint must come from a trusted channel independent of the server. */
        public VerifiedIdentity verifyFingerprint(byte[] expected) throws GeneralSecurityException {
            if (!MessageDigest.isEqual(fingerprint(), expected)) {
                throw new GeneralSecurityException("Device fingerprint does not match.");
            }
            return new VerifiedIdentity(this);
        }

        HpkePublicKey hpkeKey() throws GeneralSecurityException {
            return HpkePublicKey.create(hpkeParameters(), identityPublicKey, null);
        }

        Ed25519PublicKey signingKey() throws GeneralSecurityException {
            return Ed25519PublicKey.create(signingPublicKey);
        }
    }

    public static final class VerifiedIdentity {
        private final Identity identity;

        private VerifiedIdentity(Identity identity) {
            this.identity = identity;
        }

        public Identity identity() {
            return identity;
        }
    }
}
