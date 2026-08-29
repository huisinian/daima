package com.referral.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class KeyEncryptionCompatibilityTest {
    @Test
    void decryptsLegacyEnvelopeAndRewrapsItWithCurrentMasterKey() {
        byte[] plaintext = "legacy-sm2-private-key".getBytes(StandardCharsets.UTF_8);
        String legacyCiphertext = KeyEnvelopeCodec.encrypt(plaintext, System.getenv("MEDICAL_LEGACY_MASTER_KEY"));
        assertArrayEquals(plaintext, KeyEncryptionUtil.decryptKey(legacyCiphertext));
        String rewrapped = KeyEncryptionUtil.rewrapToCurrent(legacyCiphertext);
        assertArrayEquals(plaintext, KeyEnvelopeCodec.decrypt(rewrapped, System.getenv("MEDICAL_MASTER_KEY")));
    }

    @Test
    void leavesCurrentEnvelopeUnchangedWhenRewrapIsRepeated() {
        String currentCiphertext = KeyEncryptionUtil.encryptKey("current-sm4-key".getBytes(StandardCharsets.UTF_8));
        assertEquals(currentCiphertext, KeyEncryptionUtil.rewrapToCurrent(currentCiphertext));
    }
}
