package com.group14.common.protocol;

import java.util.UUID;

/** Binary message frame and the metadata needed to reconstruct its AAD. */
public record EncryptedContent(byte[] ciphertext, int keyVersion, UUID senderDeviceId) {}
