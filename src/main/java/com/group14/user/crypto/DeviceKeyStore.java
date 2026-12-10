package com.group14.user.crypto;

import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.hybrid.HpkePrivateKey;
import com.google.crypto.tink.signature.Ed25519PrivateKey;
import com.google.crypto.tink.util.Bytes;
import com.google.crypto.tink.util.SecretBytes;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.security.auth.DestroyFailedException;

/** Password-protected local storage for the device keys. The caller owns the passphrase. */
public final class DeviceKeyStore {
    private static final String ENTRY_ALGORITHM = "HmacSHA256";
    private static final int KEY_BYTES = 32;
    private static final int MIN_PASSPHRASE_LENGTH = 12;

    private DeviceKeyStore() {}

    public static void saveNew(Path path, char[] passphrase, DeviceKeys device)
            throws GeneralSecurityException, IOException {
        requirePassphrase(passphrase);
        var store = KeyStore.getInstance("PKCS12");
        store.load(null, passphrase);
        var identity = device.identity();
        String aliases = aliases(identity.userId(), identity.deviceId());
        var protection = new KeyStore.PasswordProtection(passphrase);
        try {
            put(store, aliases + "x25519-public", identity.identityPublicKey().toByteArray(), protection);
            put(store, aliases + "ed25519-public", identity.signingPublicKey().toByteArray(), protection);
            var access = InsecureSecretKeyAccess.get();
            put(store, aliases + "x25519-private", device.hpkeKey().getPrivateKeyBytes().toByteArray(access),
                    protection);
            put(store, aliases + "ed25519-private", device.signingKey().getPrivateKeyBytes().toByteArray(access),
                    protection);
        } finally {
            destroy(protection);
        }

        Path destination = path.toAbsolutePath();
        Path temp = Files.createTempFile(destination.getParent(), ".group14-device-", ".p12");
        try {
            try (var file = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                store.store(Channels.newOutputStream(file), passphrase);
                file.force(true);
            }
            // Publish the complete file atomically and fail if another process registered a device first.
            Files.createLink(destination, temp);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static DeviceKeys load(Path path, char[] passphrase, int userId, UUID deviceId)
            throws GeneralSecurityException, IOException {
        return load(readStore(path, passphrase), passphrase, userId, deviceId);
    }

    public static DeviceKeys load(Path path, char[] passphrase, int userId)
            throws GeneralSecurityException, IOException {
        var store = readStore(path, passphrase);
        String prefix = "group14-v1-" + userId + "-";
        String suffix = "-x25519-public";
        var identities = java.util.Collections.list(store.aliases()).stream()
                .filter(alias -> alias.startsWith(prefix) && alias.endsWith(suffix)).toList();
        if (identities.size() != 1) {
            throw new GeneralSecurityException("Expected one device identity for this account.");
        }
        String alias = identities.getFirst();
        try {
            return load(store, passphrase, userId, UUID.fromString(
                    alias.substring(prefix.length(), alias.length() - suffix.length())));
        } catch (IllegalArgumentException invalid) {
            throw new GeneralSecurityException("Invalid device identifier in the local store.", invalid);
        }
    }

    private static KeyStore readStore(Path path, char[] passphrase)
            throws GeneralSecurityException, IOException {
        requirePassphrase(passphrase);
        var store = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(path)) {
            store.load(input, passphrase);
        }
        return store;
    }

    private static DeviceKeys load(KeyStore store, char[] passphrase, int userId, UUID deviceId)
            throws GeneralSecurityException {
        String aliases = aliases(userId, deviceId);
        var protection = new KeyStore.PasswordProtection(passphrase);
        try {
            var identity = new DeviceKeys.Identity(userId, deviceId,
                    Bytes.copyFrom(read(store, aliases + "x25519-public", protection)),
                    Bytes.copyFrom(read(store, aliases + "ed25519-public", protection)));
            var hpke = HpkePrivateKey.create(identity.hpkeKey(),
                    readSecret(store, aliases + "x25519-private", protection));
            var signing = Ed25519PrivateKey.create(identity.signingKey(),
                    readSecret(store, aliases + "ed25519-private", protection));
            return new DeviceKeys(userId, deviceId, hpke, signing);
        } finally {
            destroy(protection);
        }
    }

    private static String aliases(int userId, UUID deviceId) {
        if (userId <= 0 || deviceId == null) {
            throw new IllegalArgumentException("Invalid device identity.");
        }
        return "group14-v1-" + userId + "-" + deviceId + "-";
    }

    private static void destroy(KeyStore.PasswordProtection protection) throws GeneralSecurityException {
        try {
            protection.destroy();
        } catch (DestroyFailedException failure) {
            throw new GeneralSecurityException("Could not clear the keystore passphrase copy.", failure);
        }
    }

    private static void requirePassphrase(char[] passphrase) {
        if (passphrase == null || passphrase.length < MIN_PASSPHRASE_LENGTH) {
            throw new IllegalArgumentException("Device keystore passphrase must have at least 12 characters.");
        }
        boolean hasNonSpace = false;
        for (char character : passphrase) {
            if (character < ' ' || character > '~') {
                throw new IllegalArgumentException("Device keystore passphrase must use printable ASCII.");
            }
            hasNonSpace |= character != ' ';
        }
        if (!hasNonSpace) {
            throw new IllegalArgumentException("Device keystore passphrase must not be blank.");
        }
    }

    private static void put(KeyStore store, String alias, byte[] bytes, KeyStore.PasswordProtection protection)
            throws GeneralSecurityException {
        try {
            // PKCS12 protects these opaque 32-byte entries. They are never used as HMAC keys.
            store.setEntry(alias, new KeyStore.SecretKeyEntry(new SecretKeySpec(bytes, ENTRY_ALGORITHM)), protection);
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    private static byte[] read(KeyStore store, String alias, KeyStore.PasswordProtection protection)
            throws GeneralSecurityException {
        if (!(store.getEntry(alias, protection) instanceof KeyStore.SecretKeyEntry entry)) {
            throw new GeneralSecurityException("Device keystore does not contain the expected device.");
        }
        SecretKey key = entry.getSecretKey();
        byte[] bytes = key.getEncoded();
        if (!ENTRY_ALGORITHM.equalsIgnoreCase(key.getAlgorithm()) || bytes == null || bytes.length != KEY_BYTES) {
            if (bytes != null) {
                Arrays.fill(bytes, (byte) 0);
            }
            throw new GeneralSecurityException("Invalid device keystore entry.");
        }
        return bytes;
    }

    private static SecretBytes readSecret(KeyStore store, String alias, KeyStore.PasswordProtection protection)
            throws GeneralSecurityException {
        byte[] bytes = read(store, alias, protection);
        try {
            return SecretBytes.copyFrom(bytes, InsecureSecretKeyAccess.get());
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }
    }
}
