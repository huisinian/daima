package com.referral.storage;

import com.referral.util.KeyEncryptionUtil;
import com.referral.util.SM3Util;
import com.referral.util.SM4Util;
import lombok.RequiredArgsConstructor;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.Security;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EncryptedObjectStorageService {
    static { Security.addProvider(new BouncyCastleProvider()); }
    private final ObjectStorageAdapter adapter;

    public StoredObjectReference store(byte[] plainContent, String contentType) {
        if (plainContent == null || plainContent.length == 0) throw new IllegalArgumentException("Empty files are not allowed");
        try {
            byte[] key = SM4Util.generateKey();
            byte[] iv = SM4Util.generateIV();
            Cipher cipher = Cipher.getInstance("SM4/CBC/PKCS7Padding", "BC");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "SM4"), new IvParameterSpec(iv));
            byte[] encrypted = cipher.doFinal(plainContent);
            String objectKey = "medical/" + UUID.randomUUID() + ".bin";
            adapter.put(objectKey, encrypted, "application/octet-stream");
            return new StoredObjectReference(objectKey, KeyEncryptionUtil.encryptKey(key),
                    Base64.getEncoder().encodeToString(iv), SM3Util.hash(plainContent),
                    plainContent.length, contentType == null ? "application/octet-stream" : contentType);
        } catch (Exception e) {
            throw new IllegalStateException("Encrypted object storage failed", e);
        }
    }

    public byte[] read(StoredObjectReference reference) {
        try {
            byte[] encrypted = adapter.get(reference.getObjectKey());
            Cipher cipher = Cipher.getInstance("SM4/CBC/PKCS7Padding", "BC");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(
                    KeyEncryptionUtil.decryptKey(reference.getEncryptedDataKey()), "SM4"),
                    new IvParameterSpec(Base64.getDecoder().decode(reference.getIv())));
            byte[] plain = cipher.doFinal(encrypted);
            if (!reference.getSm3Hash().equals(SM3Util.hash(plain))) {
                throw new SecurityException("Stored object integrity verification failed");
            }
            return plain;
        } catch (SecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Encrypted object read failed", e);
        }
    }

    public void delete(StoredObjectReference reference) {
        adapter.delete(reference.getObjectKey());
    }
}
