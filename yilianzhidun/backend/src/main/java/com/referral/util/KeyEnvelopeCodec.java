package com.referral.util;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Base64;

public final class KeyEnvelopeCodec {
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 16;
    static { Security.addProvider(new BouncyCastleProvider()); }
    private KeyEnvelopeCodec() {}

    public static String encrypt(byte[] plaintext, String masterKeyMaterial) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding", "BC");
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(masterKeyMaterial), new GCMParameterSpec(TAG_LENGTH * 8, iv));
            byte[] encrypted = cipher.doFinal(plaintext);
            byte[] envelope = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, envelope, 0, iv.length);
            System.arraycopy(encrypted, 0, envelope, iv.length, encrypted.length);
            return Base64.getEncoder().encodeToString(envelope);
        } catch (Exception e) {
            throw new IllegalArgumentException("工作密钥加密失败", e);
        }
    }

    public static byte[] decrypt(String ciphertext, String masterKeyMaterial) {
        try {
            byte[] envelope = Base64.getDecoder().decode(ciphertext);
            if (envelope.length <= IV_LENGTH + TAG_LENGTH) throw new IllegalArgumentException("密钥信封长度无效");
            byte[] iv = new byte[IV_LENGTH];
            byte[] encrypted = new byte[envelope.length - IV_LENGTH];
            System.arraycopy(envelope, 0, iv, 0, iv.length);
            System.arraycopy(envelope, iv.length, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding", "BC");
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(masterKeyMaterial), new GCMParameterSpec(TAG_LENGTH * 8, iv));
            return cipher.doFinal(encrypted);
        } catch (Exception e) {
            throw new IllegalArgumentException("工作密钥解密失败", e);
        }
    }

    private static SecretKey deriveKey(String masterKeyMaterial) {
        if (masterKeyMaterial == null || masterKeyMaterial.trim().isEmpty()) throw new IllegalArgumentException("主密钥不能为空");
        String material = SM3Util.hash(masterKeyMaterial) + SM3Util.hash(masterKeyMaterial + "salt");
        return new SecretKeySpec(org.bouncycastle.util.encoders.Hex.decode(material.substring(0, 64)), "AES");
    }
}
