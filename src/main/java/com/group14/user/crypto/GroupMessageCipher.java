package com.group14.user.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Client-side AES-GCM primitive for the E01 draft ciphertext format. */
public final class GroupMessageCipher {
    private static final byte VERSION = 1;
    private static final int KEY_BITS = 256;
    private static final int TAG_BITS = 128;
    private static final int NONCE_BYTES = 12;
    private static final int HEADER_BYTES = 1 + NONCE_BYTES;
    private static final byte[] AAD_DOMAIN = "group14-group-message".getBytes(StandardCharsets.US_ASCII);
    private static final SecureRandom RANDOM = new SecureRandom();

    public record Context(long groupId, long conversationId, int keyVersion, int senderUserId,
                          UUID senderDeviceId, UUID clientMessageId) {
        public Context {
            if (groupId <= 0 || conversationId <= 0 || keyVersion <= 0 || senderUserId <= 0) {
                throw new IllegalArgumentException("Invalid encrypted message context.");
            }
            Objects.requireNonNull(senderDeviceId, "senderDeviceId");
            Objects.requireNonNull(clientMessageId, "clientMessageId");
        }
    }

    private GroupMessageCipher() {}

    public static SecretKey generateGroupKey() throws GeneralSecurityException {
        var generator = KeyGenerator.getInstance("AES");
        generator.init(KEY_BITS, RANDOM);
        return generator.generateKey();
    }

    public static byte[] encrypt(SecretKey key, Context context, byte[] plaintext) throws GeneralSecurityException {
        Objects.requireNonNull(plaintext, "plaintext");
        byte[] nonce = new byte[NONCE_BYTES];
        RANDOM.nextBytes(nonce);
        var cipher = initialize(Cipher.ENCRYPT_MODE, key, context, nonce);
        byte[] ciphertextAndTag = cipher.doFinal(plaintext);
        return ByteBuffer.allocate(HEADER_BYTES + ciphertextAndTag.length)
                .put(VERSION).put(nonce).put(ciphertextAndTag).array();
    }

    public static byte[] decrypt(SecretKey key, Context context, byte[] frame) throws GeneralSecurityException {
        Objects.requireNonNull(frame, "frame");
        if (frame.length < HEADER_BYTES + TAG_BITS / Byte.SIZE || frame[0] != VERSION) {
            throw new GeneralSecurityException("Invalid encrypted message format.");
        }
        byte[] nonce = Arrays.copyOfRange(frame, 1, HEADER_BYTES);
        var cipher = initialize(Cipher.DECRYPT_MODE, key, context, nonce);
        return cipher.doFinal(frame, HEADER_BYTES, frame.length - HEADER_BYTES);
    }

    private static Cipher initialize(int mode, SecretKey key, Context context, byte[] nonce)
            throws GeneralSecurityException {
        Objects.requireNonNull(context, "context");
        if (!"AES".equalsIgnoreCase(Objects.requireNonNull(key, "key").getAlgorithm())) {
            throw new InvalidKeyException("The group key must be a 256-bit AES key.");
        }
        byte[] encoded = key.getEncoded();
        if (encoded == null) {
            throw new InvalidKeyException("The group key must be a 256-bit AES key.");
        }
        boolean validLength = encoded.length == KEY_BITS / Byte.SIZE;
        Arrays.fill(encoded, (byte) 0);
        if (!validLength) {
            throw new InvalidKeyException("The group key must be a 256-bit AES key.");
        }
        var cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD(encodeContext(context));
        return cipher;
    }

    private static byte[] encodeContext(Context context) {
        return ByteBuffer.allocate(AAD_DOMAIN.length + 1 + 6 * Long.BYTES + 2 * Integer.BYTES)
                .put(AAD_DOMAIN).put(VERSION)
                .putLong(context.groupId()).putLong(context.conversationId())
                .putInt(context.keyVersion()).putInt(context.senderUserId())
                .putLong(context.senderDeviceId().getMostSignificantBits())
                .putLong(context.senderDeviceId().getLeastSignificantBits())
                .putLong(context.clientMessageId().getMostSignificantBits())
                .putLong(context.clientMessageId().getLeastSignificantBits())
                .array();
    }
}
