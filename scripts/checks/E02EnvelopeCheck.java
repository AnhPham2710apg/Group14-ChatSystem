import com.google.crypto.tink.util.Bytes;
import com.group14.user.crypto.DeviceKeyStore;
import com.group14.user.crypto.DeviceKeys;
import com.group14.user.crypto.GroupKeyEnvelope;
import com.group14.user.crypto.GroupMessageCipher;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.crypto.spec.SecretKeySpec;

/** Exercises the E02 client crypto without involving a live account or the chat server. */
public final class E02EnvelopeCheck {
    private static final int GROUP = 18;
    private static final int EPOCH = 2;
    private static int checks;

    public static void main(String[] args) throws Exception {
        var owner = DeviceKeys.generate(10);
        var recipient = DeviceKeys.generate(20);
        var other = DeviceKeys.generate(30);
        var ownerVerified = verified(owner);
        var recipientVerified = verified(recipient);
        var groupKey = GroupMessageCipher.generateGroupKey();
        var envelope = GroupKeyEnvelope.wrap(GROUP, EPOCH, owner, recipientVerified, groupKey);
        var opened = envelope.unwrap(GROUP, EPOCH, ownerVerified, recipient);
        require(Arrays.equals(groupKey.getEncoded(), opened.getEncoded()), "recipient unwraps the same group key");
        require(recipient.identity().fingerprint().length == 32, "E01 fingerprint length");
        require(envelope.suiteVersion() == 1 && envelope.encapsulatedKey().size() == 32
                && envelope.wrappedKey().size() == 48 && envelope.signature().size() == 64, "E01 envelope sizes");
        var second = GroupKeyEnvelope.wrap(GROUP, EPOCH, owner, recipientVerified, groupKey);
        require(!envelope.encapsulatedKey().equals(second.encapsulatedKey()), "fresh HPKE encapsulation on wrapping");

        reject("fingerprint substituted", GeneralSecurityException.class,
                () -> recipient.identity().verifyFingerprint(other.identity().fingerprint()));
        reject("unverified fingerprint", GeneralSecurityException.class,
                () -> recipient.identity().verifyFingerprint(null));
        reject("wrong group", GeneralSecurityException.class,
                () -> envelope.unwrap(GROUP + 1, EPOCH, ownerVerified, recipient));
        reject("wrong epoch", GeneralSecurityException.class,
                () -> envelope.unwrap(GROUP, EPOCH + 1, ownerVerified, recipient));
        reject("wrong sender", GeneralSecurityException.class,
                () -> envelope.unwrap(GROUP, EPOCH, verified(other), recipient));
        reject("wrong recipient", GeneralSecurityException.class,
                () -> envelope.unwrap(GROUP, EPOCH, ownerVerified, other));
        var relabeled = new DeviceKeys.Identity(owner.identity().userId(), UUID.randomUUID(),
                owner.identity().identityPublicKey(), owner.identity().signingPublicKey());
        reject("same public keys under a different device ID", GeneralSecurityException.class,
                () -> envelope.unwrap(GROUP, EPOCH, relabeled.verifyFingerprint(owner.identity().fingerprint()), recipient));
        reject("modified encapsulated key", GeneralSecurityException.class,
                () -> new GroupKeyEnvelope(1, flip(envelope.encapsulatedKey()), envelope.wrappedKey(), envelope.signature())
                        .unwrap(GROUP, EPOCH, ownerVerified, recipient));
        reject("modified wrapped key", GeneralSecurityException.class,
                () -> new GroupKeyEnvelope(1, envelope.encapsulatedKey(), flip(envelope.wrappedKey()), envelope.signature())
                        .unwrap(GROUP, EPOCH, ownerVerified, recipient));
        reject("modified signature", GeneralSecurityException.class,
                () -> new GroupKeyEnvelope(1, envelope.encapsulatedKey(), envelope.wrappedKey(), flip(envelope.signature()))
                        .unwrap(GROUP, EPOCH, ownerVerified, recipient));
        reject("unknown suite", IllegalArgumentException.class,
                () -> new GroupKeyEnvelope(2, envelope.encapsulatedKey(), envelope.wrappedKey(), envelope.signature()));
        reject("invalid envelope length", IllegalArgumentException.class,
                () -> new GroupKeyEnvelope(1, envelope.encapsulatedKey(), Bytes.copyFrom(new byte[47]), envelope.signature()));
        reject("wrong key size", GeneralSecurityException.class,
                () -> GroupKeyEnvelope.wrap(GROUP, EPOCH, owner, recipientVerified, new SecretKeySpec(new byte[16], "AES")));

        var directory = Files.createTempDirectory("group14-e02-check-");
        var path = directory.resolve("device.p12");
        var racePath = directory.resolve("race.p12");
        char[] passphrase = "local-check-passphrase".toCharArray();
        try {
            DeviceKeyStore.saveNew(path, passphrase, recipient);
            var reopened = DeviceKeyStore.load(path, passphrase, recipient.identity().userId(),
                    recipient.identity().deviceId());
            require(reopened.identity().equals(recipient.identity()), "local keystore preserves identity");
            reject("wrong password", IOException.class,
                    () -> DeviceKeyStore.load(path, "wrong-test-passphrase".toCharArray(), 20, recipient.identity().deviceId()));
            reject("wrong account", GeneralSecurityException.class,
                    () -> DeviceKeyStore.load(path, passphrase, 10, recipient.identity().deviceId()));
            reject("wrong device", GeneralSecurityException.class,
                    () -> DeviceKeyStore.load(path, passphrase, 20, UUID.randomUUID()));
            reject("overwriting a registered device", FileAlreadyExistsException.class,
                    () -> DeviceKeyStore.saveNew(path, passphrase, other));
            var context = new GroupMessageCipher.Context(GROUP, 50, EPOCH, owner.identity().userId(),
                    owner.identity().deviceId(), UUID.randomUUID());
            byte[] plaintext = "Tin nhắn nhóm kiểm thử".getBytes(StandardCharsets.UTF_8);
            byte[] message = GroupMessageCipher.encrypt(groupKey, context, plaintext);
            var reopenedKey = envelope.unwrap(GROUP, EPOCH, ownerVerified, reopened);
            require(Arrays.equals(plaintext, GroupMessageCipher.decrypt(reopenedKey, context, message)),
                    "reopened device unwraps and decrypts a group message");
            var reply = GroupKeyEnvelope.wrap(GROUP, EPOCH, reopened, ownerVerified, groupKey);
            require(Arrays.equals(groupKey.getEncoded(), reply.unwrap(GROUP, EPOCH, recipientVerified, owner).getEncoded()),
                    "reopened device signs a valid envelope");
            checkConcurrentRegistration(racePath, passphrase, owner, other);
        } finally {
            Arrays.fill(passphrase, '\0');
            Files.deleteIfExists(racePath);
            Files.deleteIfExists(path);
            Files.deleteIfExists(directory);
        }
        System.out.println("PASS E02 envelopes and local device keystore: " + checks + " checks");
    }

    private static void checkConcurrentRegistration(Path path, char[] passphrase, DeviceKeys first, DeviceKeys second)
            throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var left = pool.submit(() -> saveOnce(path, passphrase, first, start));
            var right = pool.submit(() -> saveOnce(path, passphrase, second, start));
            start.countDown();
            boolean firstWon = left.get(15, TimeUnit.SECONDS);
            boolean secondWon = right.get(15, TimeUnit.SECONDS);
            require(firstWon != secondWon, "only one concurrent registration succeeds");
            var winner = (firstWon ? first : second).identity();
            require(DeviceKeyStore.load(path, passphrase, winner.userId(), winner.deviceId()).identity().equals(winner),
                    "concurrent registration preserves the winning device file");
        }
    }

    private static boolean saveOnce(Path path, char[] passphrase, DeviceKeys device, CountDownLatch start)
            throws Exception {
        start.await();
        try {
            DeviceKeyStore.saveNew(path, passphrase, device);
            return true;
        } catch (FileAlreadyExistsException existingDevice) {
            return false;
        }
    }

    private static DeviceKeys.VerifiedIdentity verified(DeviceKeys device) throws GeneralSecurityException {
        // The test owns both simulated devices, so it can compare their fingerprints directly.
        return device.identity().verifyFingerprint(device.identity().fingerprint());
    }

    private static Bytes flip(Bytes value) {
        byte[] bytes = value.toByteArray();
        bytes[0] ^= 1;
        return Bytes.copyFrom(bytes);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static void reject(String message, Class<? extends Exception> expected, CheckedAction action) throws Exception {
        try {
            action.run();
        } catch (Exception failure) {
            if (expected.isInstance(failure)) {
                checks++;
                return;
            }
            throw failure;
        }
        throw new AssertionError("Unexpected success: " + message);
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}
