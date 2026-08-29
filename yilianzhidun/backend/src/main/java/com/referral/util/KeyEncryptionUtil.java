package com.referral.util;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Base64;

/**
 * 密钥加密密钥(KEK)工具类
 * 使用AES-256-GCM加密保护存储在数据库的密钥（SM4密钥、SM2私钥等）
 *
 * 密钥分层架构:
 * ┌─────────────────────────────────────────┐
 * │  主密钥 (Master Key) - 配置/环境变量     │
 * │    用于加密工作密钥                       │
 * └──────────────────┬──────────────────────┘
 *                    │
 * ┌──────────────────▼──────────────────────┐
 * │  工作密钥 (SM4/SM2私钥) - 加密存储       │
 * │    用于加密病历数据                       │
 * └──────────────────┬──────────────────────┘
 *                    │
 * ┌──────────────────▼──────────────────────┐
 * │      业务数据 (病历内容等)                │
 * └─────────────────────────────────────────┘
 */
public class KeyEncryptionUtil {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 16;

    // 主密钥: 生产环境应从环境变量或密钥管理服务获取
    private static final String MASTER_KEY_ENV;
    private static final String LEGACY_MASTER_KEY_ENV;
    static {
        String envKey = System.getenv("MEDICAL_MASTER_KEY");
        if (envKey == null || envKey.trim().isEmpty()) {
            throw new IllegalStateException("MEDICAL_MASTER_KEY must be configured; no default encryption key is allowed");
        }
        MASTER_KEY_ENV = envKey;
        String legacyKey = System.getenv("MEDICAL_LEGACY_MASTER_KEY");
        LEGACY_MASTER_KEY_ENV = legacyKey == null || legacyKey.trim().isEmpty() ? null : legacyKey;
    }

    private static SecretKey getMasterKey() {
        // 使用SM3派生主密钥，确保密钥长度符合AES-256要求
        String keyMaterial = SM3Util.hash(MASTER_KEY_ENV) + SM3Util.hash(MASTER_KEY_ENV + "salt");
        byte[] keyBytes = org.bouncycastle.util.encoders.Hex.decode(keyMaterial.substring(0, 64));
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }

    /**
     * 加密工作密钥
     * @param plainKey 明文密钥字节数组
     * @return 加密后的密钥字符串 (Base64编码)
     */
    public static String encryptKey(byte[] plainKey) {
        try {
            return KeyEnvelopeCodec.encrypt(plainKey, MASTER_KEY_ENV);
        } catch (Exception e) {
            throw new RuntimeException("工作密钥加密失败", e);
        }
    }

    /**
     * 解密工作密钥
     * @param encryptedKeyStr Base64编码的加密密钥字符串
     * @return 明文密钥字节数组
     */
    public static byte[] decryptKey(String encryptedKeyStr) {
        try {
            return KeyEnvelopeCodec.decrypt(encryptedKeyStr, MASTER_KEY_ENV);
        } catch (Exception currentFailure) {
            if (LEGACY_MASTER_KEY_ENV != null) {
                try {
                    return KeyEnvelopeCodec.decrypt(encryptedKeyStr, LEGACY_MASTER_KEY_ENV);
                } catch (Exception legacyFailure) {
                    currentFailure.addSuppressed(legacyFailure);
                }
            }
            throw new RuntimeException("工作密钥解密失败", currentFailure);
        }
    }

    /** 将旧主密钥保护的数据一次性换封为当前主密钥；当前密文保持不变。 */
    public static String rewrapToCurrent(String encryptedKeyStr) {
        try {
            KeyEnvelopeCodec.decrypt(encryptedKeyStr, MASTER_KEY_ENV);
            return encryptedKeyStr;
        } catch (Exception currentFailure) {
            if (LEGACY_MASTER_KEY_ENV == null) {
                throw new RuntimeException("工作密钥解密失败", currentFailure);
            }
            byte[] plaintext = KeyEnvelopeCodec.decrypt(encryptedKeyStr, LEGACY_MASTER_KEY_ENV);
            return KeyEnvelopeCodec.encrypt(plaintext, MASTER_KEY_ENV);
        }
    }

    public static boolean hasLegacyMasterKey() {
        return LEGACY_MASTER_KEY_ENV != null;
    }

    /**
     * 加密字符串格式的密钥
     */
    public static String encryptKeyString(String plainKey) {
        return encryptKey(plainKey.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 解密字符串格式的密钥
     */
    public static String decryptKeyString(String encryptedKeyStr) {
        return new String(decryptKey(encryptedKeyStr), StandardCharsets.UTF_8);
    }

    /**
     * 生成新的随机密钥
     */
    public static byte[] generateRandomKey(int keySizeBits) {
        try {
            KeyGenerator kg = KeyGenerator.getInstance(ALGORITHM, "BC");
            kg.init(keySizeBits, new SecureRandom());
            return kg.generateKey().getEncoded();
        } catch (Exception e) {
            throw new RuntimeException("随机密钥生成失败", e);
        }
    }
}
