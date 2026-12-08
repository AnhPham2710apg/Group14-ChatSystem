import com.group14.user.crypto.GroupMessageCipher;
import com.group14.user.crypto.GroupMessageCipher.Context;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.AEADBadTagException;
import javax.crypto.spec.SecretKeySpec;

public final class E02CipherCheck {
    private static int checks;

    public static void main(String[] args) throws Exception {
        UUID device = UUID.fromString("00112233-4455-6677-8899-aabbccddeeff");
        UUID request = UUID.fromString("12345678-90ab-4def-9234-567890abcdef");
        var context = new Context(11, 29, 3, 7, device, request);
        var key = GroupMessageCipher.generateGroupKey();
        byte[] message = "Tin nhắn kiểm thử 🚀".getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = GroupMessageCipher.encrypt(key, context, message);
        check(Arrays.equals(GroupMessageCipher.decrypt(key, context, encrypted), message), "UTF-8 round trip");
        check(!Arrays.equals(encrypted, GroupMessageCipher.encrypt(key, context, message)),
                "fresh ciphertext on a new encryption");

        // Produced independently with Node/OpenSSL AES-256-GCM, the draft AAD and a fixed test nonce.
        byte[] vector = HexFormat.of().parseHex(
                "01000102030405060708090a0befb95c2770ccbbd9a74860c58b66bd783b1e400661cc6e810ebf22508b1e9f994322");
        byte[] vectorText = GroupMessageCipher.decrypt(new SecretKeySpec(new byte[32], "AES"), context, vector);
        check("group14 e02 vector".equals(new String(vectorText, StandardCharsets.UTF_8)), "independent test vector");

        rejects(AEADBadTagException.class, () -> GroupMessageCipher.decrypt(GroupMessageCipher.generateGroupKey(), context, encrypted));
        for (int offset : new int[]{1, 13, encrypted.length - 1}) {
            byte[] tampered = encrypted.clone();
            tampered[offset] ^= 1;
            rejects(AEADBadTagException.class, () -> GroupMessageCipher.decrypt(key, context, tampered));
        }
        for (Context tampered : new Context[]{
                new Context(12, 29, 3, 7, device, request),
                new Context(11, 28, 3, 7, device, request),
                new Context(11, 29, 4, 7, device, request),
                new Context(11, 29, 3, 8, device, request),
                new Context(11, 29, 3, 7, UUID.randomUUID(), request),
                new Context(11, 29, 3, 7, device, UUID.randomUUID())}) {
            rejects(AEADBadTagException.class, () -> GroupMessageCipher.decrypt(key, tampered, encrypted));
        }
        byte[] truncated = Arrays.copyOf(encrypted, 12);
        rejects(GeneralSecurityException.class, () -> GroupMessageCipher.decrypt(key, context, truncated));
        byte[] wrongVersion = encrypted.clone();
        wrongVersion[0] = 9;
        rejects(GeneralSecurityException.class, () -> GroupMessageCipher.decrypt(key, context, wrongVersion));
        rejects(InvalidKeyException.class,
                () -> GroupMessageCipher.encrypt(new SecretKeySpec(new byte[16], "AES"), context, message));
        var sampleNonces = new HashSet<String>();
        for (int i = 0; i < 128; i++) {
            byte[] frame = GroupMessageCipher.encrypt(key, context, message);
            sampleNonces.add(HexFormat.of().formatHex(frame, 1, 13));
        }
        check(sampleNonces.size() == 128, "no duplicate nonce in the test sample");
        System.out.println("PASS E02CipherCheck: " + checks + " checks");
    }

    @FunctionalInterface
    private interface ProtectedOperation {
        void run() throws GeneralSecurityException;
    }

    private static void rejects(Class<? extends GeneralSecurityException> type, ProtectedOperation operation)
            throws GeneralSecurityException {
        try {
            operation.run();
            throw new AssertionError("tampering or invalid input unexpectedly accepted");
        } catch (GeneralSecurityException failure) {
            if (!type.isInstance(failure)) { throw failure; }
            checks++;
        }
    }

    private static void check(boolean value, String reason) {
        if (!value) { throw new AssertionError(reason); }
        checks++;
    }
}
