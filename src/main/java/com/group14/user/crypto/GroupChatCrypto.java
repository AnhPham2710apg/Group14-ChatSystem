package com.group14.user.crypto;

import com.google.crypto.tink.util.Bytes;
import com.group14.common.config.AppConfig;
import com.group14.common.protocol.EncryptedContent;
import com.group14.common.protocol.KeyProtocol.Device;
import com.group14.common.protocol.KeyProtocol.MineEnvelope;
import com.group14.common.protocol.KeyProtocol.Prepared;
import com.group14.common.protocol.KeyProtocol.PublishEnvelope;
import com.group14.user.services.ChatClient;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.SecretKey;

/** In-memory group keys and independently verified device fingerprints for one signed-in session. */
public final class GroupChatCrypto {
    private record Epoch(int group, int version) {}

    private final Map<Epoch, SecretKey> keys = new HashMap<>();
    private final Map<UUID, byte[]> trusted = new HashMap<>();
    private final DeviceKeys device;

    public GroupChatCrypto(DeviceKeys device) {
        this.device = device;
    }

    public static DeviceKeys openDevice(int actor, char[] password) throws IOException, GeneralSecurityException {
        try {
            String endpoint = AppConfig.getServerHost() + ":" + AppConfig.getServerPort();
            String profile = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(endpoint.getBytes(StandardCharsets.UTF_8));
            Path home = Path.of(System.getProperty("group14.device.home",
                    Path.of(System.getProperty("user.home"), ".group14", "devices").toString()));
            Path directory = Files.createDirectories(home.resolve(profile).resolve(Integer.toString(actor)));
            Path file = directory.resolve("device.p12");
            if (Files.exists(file)) {
                return DeviceKeyStore.load(file, password, actor);
            }
            var keys = DeviceKeys.generate(actor);
            DeviceKeyStore.saveNew(file, password, keys);
            return keys;
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public DeviceKeys.Identity identity() {
        return device.identity();
    }

    public boolean isLocal(Device remote) throws GeneralSecurityException {
        var local = identity();
        return identity(remote).equals(local)
                && MessageDigest.isEqual(local.fingerprint(), decode(remote.fingerprint()));
    }

    public void verify(Device remote, String independentFingerprint) throws GeneralSecurityException {
        var expected = decode(independentFingerprint.strip());
        var verified = identity(remote).verifyFingerprint(expected);
        trusted.put(verified.identity().deviceId(), expected);
    }

    public List<PublishEnvelope> prepare(int group, Prepared prepared) throws GeneralSecurityException {
        var recipients = new ArrayList<DeviceKeys.VerifiedIdentity>();
        for (Device recipient : prepared.recipients()) {
            recipients.add(verified(recipient));
        }
        SecretKey groupKey = GroupMessageCipher.generateGroupKey();
        var out = new ArrayList<PublishEnvelope>();
        for (var recipient : recipients) {
            var envelope = GroupKeyEnvelope.wrap(group, prepared.keyVersion(), device, recipient, groupKey);
            out.add(new PublishEnvelope(recipient.identity().deviceId(), encode(envelope.encapsulatedKey().toByteArray()),
                    encode(envelope.wrappedKey().toByteArray()), encode(envelope.signature().toByteArray())));
        }
        return List.copyOf(out);
    }

    public int accept(int group, List<MineEnvelope> envelopes) {
        int active = 0;
        for (MineEnvelope item : envelopes) {
            try {
                var sender = verified(item.sender());
                var envelope = new GroupKeyEnvelope(item.suiteVersion(), Bytes.copyFrom(decode(item.encapsulatedKey())),
                        Bytes.copyFrom(decode(item.wrappedKey())), Bytes.copyFrom(decode(item.signature())));
                var key = envelope.unwrap(group, item.keyVersion(), sender, device);
                keys.putIfAbsent(new Epoch(group, item.keyVersion()), key);
                if ("ACTIVE".equals(item.state())) {
                    active = item.keyVersion();
                }
            } catch (GeneralSecurityException | IllegalArgumentException invalid) {
                // Unverified devices and invalid envelopes never enable sending or replace an accepted key.
            }
        }
        return active;
    }

    public EncryptedContent seal(int group, long conversation, int version, UUID id, String content)
            throws GeneralSecurityException {
        var local = identity();
        var context = new GroupMessageCipher.Context(group, conversation, version, local.userId(), local.deviceId(), id);
        byte[] ciphertext = GroupMessageCipher.encrypt(keys.get(new Epoch(group, version)), context,
                content.getBytes(StandardCharsets.UTF_8));
        return new EncryptedContent(ciphertext, version, local.deviceId());
    }

    public String open(int group, ChatClient.Message message) {
        var frame = message.encryptedContent();
        if (frame == null || frame.senderDeviceId() == null || message.clientId() == null) {
            return null;
        }
        var key = keys.get(new Epoch(group, frame.keyVersion()));
        if (key == null) {
            return null;
        }
        try {
            var context = new GroupMessageCipher.Context(group, message.conversation(), frame.keyVersion(),
                    message.sender(), frame.senderDeviceId(), UUID.fromString(message.clientId()));
            return new String(GroupMessageCipher.decrypt(key, context, frame.ciphertext()), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException invalid) {
            return null;
        }
    }

    private DeviceKeys.VerifiedIdentity verified(Device remote) throws GeneralSecurityException {
        var candidate = identity(remote);
        byte[] expected = candidate.equals(identity()) ? identity().fingerprint() : trusted.get(candidate.deviceId());
        if (expected == null) {
            throw new GeneralSecurityException("Cần xác minh dấu vân tay của thiết bị #" + remote.userId() + ".");
        }
        return candidate.verifyFingerprint(expected);
    }

    private static DeviceKeys.Identity identity(Device remote) {
        return new DeviceKeys.Identity(remote.userId(), remote.deviceId(), Bytes.copyFrom(decode(remote.identityPublicKey())),
                Bytes.copyFrom(decode(remote.signingPublicKey())));
    }

    public static String encode(byte[] value) {
        return Base64.getEncoder().encodeToString(value);
    }

    private static byte[] decode(String value) {
        return Base64.getDecoder().decode(value);
    }
}
