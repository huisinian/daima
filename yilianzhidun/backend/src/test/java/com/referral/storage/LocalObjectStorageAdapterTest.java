package com.referral.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalObjectStorageAdapterTest {
    @TempDir
    Path tempDir;

    @Test
    void storesReadsAndDeletesEncryptedPayload() {
        LocalObjectStorageAdapter adapter = new LocalObjectStorageAdapter(tempDir.toString());
        byte[] payload = new byte[]{1, 2, 3, 4};
        adapter.put("medical/test.bin", payload, "application/octet-stream");
        assertArrayEquals(payload, adapter.get("medical/test.bin"));
        adapter.delete("medical/test.bin");
        assertThrows(IllegalStateException.class, () -> adapter.get("medical/test.bin"));
    }

    @Test
    void blocksPathTraversal() {
        LocalObjectStorageAdapter adapter = new LocalObjectStorageAdapter(tempDir.toString());
        assertThrows(IllegalArgumentException.class,
                () -> adapter.put("../outside.bin", new byte[]{1}, "application/octet-stream"));
    }
}
