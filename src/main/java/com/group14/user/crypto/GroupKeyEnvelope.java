package com.group14.user.crypto;

import com.google.crypto.tink.HybridDecrypt;
import com.google.crypto.tink.HybridEncrypt;
import com.google.crypto.tink.PublicKeySign;
import com.google.crypto.tink.PublicKeyVerify;
import com.google.crypto.tink.util.Bytes;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.util.Arrays;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/** Client-side HPKE wrapping and Ed25519 authentication for one recipient and epoch. */
public record GroupKeyEnvelope(int suiteVersion, Bytes encapsulatedKey, Bytes wrappedKey, Bytes signature) {
    private static final byte[] DOMAIN = "group14-key-envelope".getBytes(StandardCharsets.US_ASCII);
    private static final int VERSION = 1;
    private static final int GROUP_KEY_BYTES = 32;
    private static final int ENCAPSULATED_BYTES = 32;
    private static final int WRAPPED_BYTES = GROUP_KEY_BYTES + 16;
    private static final int SIGNATURE_BYTES = 64;
    private static final int DEVICE_CONTEXT_BYTES = Integer.BYTES + 2 * Long.BYTES + 32;

    public GroupKeyEnvelope {
        if (suiteVersion != VERSION || encapsulatedKey.size() != ENCAPSULATED_BYTES
                || wrappedKey.size() != WRAPPED_BYTES || signature.size() != SIGNATURE_BYTES) {
            throw new IllegalArgumentException("Invalid group key envelope format.");
        }
    }

    public static GroupKeyEnvelope wrap(int groupId, int keyVersion, DeviceKeys sender,
                                        DeviceKeys.VerifiedIdentity recipient, SecretKey groupKey)
            throws GeneralSecurityException {
        var recipientIdentity = recipient.identity();
        byte[] context = encodeContext(groupId, keyVersion, sender.identity(), recipientIdentity);
        if (!"AES".equalsIgnoreCase(groupKey.getAlgorithm())) {
            throw new InvalidKeyException("The group key must be a 256-bit AES key.");
        }

        byte[] rawKey = groupKey.getEncoded();
        if (rawKey == null) {
            throw new InvalidKeyException("The group key must be exportable for wrapping.");
        }
        try {
            if (rawKey.length != GROUP_KEY_BYTES) {
                throw new InvalidKeyException("The group key must be a 256-bit AES key.");
            }
            var encryptor = DeviceKeys.primitive(recipientIdentity.hpkeKey(), HybridEncrypt.class);
            byte[] ciphertext = encryptor.encrypt(rawKey, context);
            if (ciphertext.length != ENCAPSULATED_BYTES + WRAPPED_BYTES) {
                throw new GeneralSecurityException("Unexpected HPKE output length.");
            }
            var signer = DeviceKeys.primitive(sender.signingKey(), PublicKeySign.class);
            byte[] signature = signer.sign(signedPayload(context, ciphertext));
            return new GroupKeyEnvelope(VERSION, Bytes.copyFrom(ciphertext, 0, ENCAPSULATED_BYTES),
                    Bytes.copyFrom(ciphertext, ENCAPSULATED_BYTES, WRAPPED_BYTES), Bytes.copyFrom(signature));
        } finally {
            Arrays.fill(rawKey, (byte) 0);
        }
    }

    /** The expected group, epoch and sender come from the authorized epoch record. */
    public SecretKey unwrap(int groupId, int keyVersion, DeviceKeys.VerifiedIdentity sender, DeviceKeys recipient)
            throws GeneralSecurityException {
        var senderIdentity = sender.identity();
        byte[] context = encodeContext(groupId, keyVersion, senderIdentity, recipient.identity());
        byte[] ciphertext = ByteBuffer.allocate(ENCAPSULATED_BYTES + WRAPPED_BYTES)
                .put(encapsulatedKey.toByteArray()).put(wrappedKey.toByteArray()).array();
        var verifier = DeviceKeys.primitive(senderIdentity.signingKey(), PublicKeyVerify.class);
        verifier.verify(signature.toByteArray(), signedPayload(context, ciphertext));

        var decryptor = DeviceKeys.primitive(recipient.hpkeKey(), HybridDecrypt.class);
        byte[] rawKey = decryptor.decrypt(ciphertext, context);
        try {
            if (rawKey.length != GROUP_KEY_BYTES) {
                throw new GeneralSecurityException("Invalid wrapped group key length.");
            }
            return new SecretKeySpec(rawKey, "AES");
        } finally {
            Arrays.fill(rawKey, (byte) 0);
        }
    }

    private static byte[] encodeContext(int groupId, int keyVersion, DeviceKeys.Identity sender,
                                        DeviceKeys.Identity recipient) throws GeneralSecurityException {
        if (groupId <= 0 || keyVersion <= 0) {
            throw new IllegalArgumentException("Invalid group or key version.");
        }
        var context = ByteBuffer.allocate(DOMAIN.length + 1 + 2 * Integer.BYTES + 2 * DEVICE_CONTEXT_BYTES)
                .put(DOMAIN).put((byte) VERSION).putInt(groupId).putInt(keyVersion);
        putIdentity(context, sender);
        putIdentity(context, recipient);
        return context.array();
    }

    private static void putIdentity(ByteBuffer context, DeviceKeys.Identity identity) throws GeneralSecurityException {
        context.putInt(identity.userId()).putLong(identity.deviceId().getMostSignificantBits())
                .putLong(identity.deviceId().getLeastSignificantBits()).put(identity.fingerprint());
    }

    private static byte[] signedPayload(byte[] context, byte[] ciphertext) {
        return ByteBuffer.allocate(context.length + ciphertext.length).put(context).put(ciphertext).array();
    }
}
