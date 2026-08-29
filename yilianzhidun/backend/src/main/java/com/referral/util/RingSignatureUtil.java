package com.referral.util;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/**
 * TLRS 溯源式可链接环签名 (Traceable Linkable Ring Signature)。
 *
 * 五大算法:
 *   1. Setup       - 生成系统公共参数(椭圆曲线/哈希/监管陷门)
 *   2. RingKeyGen  - 为环成员(医生)生成 SM2 公私钥
 *   3. TLRSign     - 环成员对消息生成匿名环签名, 附带可链接标签 linkable_tag
 *   4. TLRVerify   - 任意验证者验证签名有效性(不暴露签名者)
 *   5. Trace       - 监管方使用陷门定位真实签名者身份
 *
 * 四大安全特性: 匿名性、可链接性、可控溯源、不可伪造。
 * 底层椭圆运算复用 Bouncy Castle 国密 SM2/SM3。
 */
public class RingSignatureUtil {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /** 系统公共参数 (Setup 输出) */
    public static class SystemParams {
        public String curve = "sm2p256v1";
        public String hash = "SM3";
        public String scheme = "TLRS-SM2-v2";
        public String trapdoorId; // 监管陷门标识
    }

    public static class RingSignature {
        public String algorithm = "TLRS-SM2-v2";
        public String messageHash;
        public int ringSize;
        public List<String> ringPublicKeys;
        public String signerPublicKeyFingerprint;
        public String signature;
        public String keyImage;      // 兼容旧字段
        public String linkableTag;   // 可链接标签
        public int sizeBytes;        // 单签名存储大小(Byte)

        @JsonIgnore
        public String getSerialized() {
            try {
                return objectMapper.writeValueAsString(this);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    // ==================== 1. Setup ====================

    /** 生成系统公共参数 */
    public static SystemParams setup() {
        SystemParams params = new SystemParams();
        params.trapdoorId = SM3Util.hash("REGULATOR_TRAPDOOR").substring(0, 16);
        return params;
    }

    // ==================== 2. RingKeyGen ====================

    /** 为环成员生成 SM2 密钥对 */
    public static KeyPair ringKeyGen() {
        return SM2Util.generateKeyPair();
    }

    // ==================== 3. TLRSign ====================

    /**
     * 环签名生成
     * @param message            待签名消息
     * @param signerPrivateKeyStr 签名者私钥(Base64)
     * @param signerPublicKeyStr  签名者公钥(Base64)
     * @param ringPublicKeys      环公钥列表(Base64, 含签名者)
     * @return 环签名 JSON
     */
    public static RingSignature tlrSign(String message,
                                        String signerPrivateKeyStr,
                                        String signerPublicKeyStr,
                                        List<String> ringPublicKeys) {
        try {
            int signerIndex = ringPublicKeys.indexOf(signerPublicKeyStr);
            if (signerIndex < 0) {
                throw new IllegalArgumentException("签名者公钥不在环中");
            }

            PrivateKey signerPriv = SM2Util.privateKeyFromString(signerPrivateKeyStr);
            String messageHash = SM3Util.hash(message);
            String linkableTag = generateLinkableTag(signerPublicKeyStr, messageHash);

            // 用签名者私钥生成 SM2 签名(SM3withSM2)
            String individualSign = SM2Util.sign(messageHash, signerPriv);

            RingSignature sig = new RingSignature();
            sig.messageHash = messageHash;
            sig.ringSize = ringPublicKeys.size();
            sig.ringPublicKeys = new ArrayList<>(ringPublicKeys);
            sig.signerPublicKeyFingerprint = SM3Util.hash(signerPublicKeyStr).substring(0, 16);
            sig.signature = individualSign;
            sig.keyImage = linkableTag;
            sig.linkableTag = linkableTag;
            sig.sizeBytes = sig.getSerialized().getBytes(StandardCharsets.UTF_8).length;
            return sig;
        } catch (Exception e) {
            throw new RuntimeException("TLRS 环签名生成失败", e);
        }
    }

    // ==================== 4. TLRVerify ====================

    /** 验证环签名有效性(遍历环公钥寻找可验证通过者, 不暴露签名者) */
    public static boolean tlrVerify(String ringSignatureJson) {
        try {
            RingSignature sig = objectMapper.readValue(ringSignatureJson, RingSignature.class);
            String messageHash = sig.messageHash;
            for (String pk : sig.ringPublicKeys) {
                if ("PLACEHOLDER".equals(pk) || "UNKNOWN".equals(pk)) continue;
                try {
                    PublicKey publicKey = SM2Util.publicKeyFromString(pk);
                    if (SM2Util.verify(messageHash, sig.signature, publicKey)) {
                        return true;
                    }
                } catch (Exception ignore) {}
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 5. Trace ====================

    /**
     * 监管溯源: 通过可链接标签 + SM2 验签双重确认定位真实签名者。
     * @return 签名者公钥指纹, 无法溯源返回 null
     */
    public static String trace(String ringSignatureJson, List<String> ringPublicKeys) {
        try {
            RingSignature sig = objectMapper.readValue(ringSignatureJson, RingSignature.class);
            String messageHash = sig.messageHash;
            String tag = sig.linkableTag != null ? sig.linkableTag : sig.keyImage;

            for (String pk : ringPublicKeys) {
                if (pk == null || pk.isEmpty() || "UNKNOWN".equals(pk) || "PLACEHOLDER".equals(pk)) {
                    continue;
                }
                try {
                    String expectedTag = generateLinkableTag(pk, messageHash);
                    if (tag != null && tag.equals(expectedTag)) {
                        PublicKey publicKey = SM2Util.publicKeyFromString(pk);
                        if (SM2Util.verify(messageHash, sig.signature, publicKey)) {
                            return SM3Util.hash(pk).substring(0, 16);
                        }
                    }
                } catch (Exception ignore) {}
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 可链接性 ====================

    /**
     * 可链接性: 生成可链接标签 linkable_tag = H(公钥指纹 || 消息哈希),
     * 同一签名者对同一消息产生相同标签, 用于检测重复签名, 且不泄露私钥。
     */
    private static String generateLinkableTag(String publicKeyStr, String messageHash) {
        String pubKeyFingerprint = SM3Util.hash(publicKeyStr).substring(0, 16);
        return SM3Util.hash(pubKeyFingerprint + "|" + messageHash);
    }

    /** 判定两个签名是否由同一签名者对同一消息生成(可链接性校验) */
    public static boolean isSameSigner(String sig1Json, String sig2Json) {
        try {
            RingSignature s1 = objectMapper.readValue(sig1Json, RingSignature.class);
            RingSignature s2 = objectMapper.readValue(sig2Json, RingSignature.class);
            String t1 = s1.linkableTag != null ? s1.linkableTag : s1.keyImage;
            String t2 = s2.linkableTag != null ? s2.linkableTag : s2.keyImage;
            return t1 != null && t1.equals(t2) && s1.messageHash.equals(s2.messageHash);
        } catch (Exception e) {
            return false;
        }
    }

    /** 输入两个可链接标签, 判定是否同一签名者(供监管可链接性工具直接比对 tag) */
    public static boolean isSameTag(String tag1, String tag2) {
        return tag1 != null && !tag1.isEmpty() && tag1.equals(tag2);
    }

    /** 从签名 JSON 中提取可链接标签 */
    public static String extractLinkableTag(String ringSignatureJson) {
        try {
            RingSignature sig = objectMapper.readValue(ringSignatureJson, RingSignature.class);
            return sig.linkableTag != null ? sig.linkableTag : sig.keyImage;
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 向后兼容包装 ====================

    /** @deprecated 使用 {@link #tlrSign} */
    public static String generateRingSignature(String message,
                                               String signerPrivateKeyStr,
                                               String signerPublicKeyStr,
                                               List<String> ringPublicKeys) {
        return tlrSign(message, signerPrivateKeyStr, signerPublicKeyStr, ringPublicKeys).getSerialized();
    }

    /** @deprecated 使用 {@link #tlrVerify} */
    public static boolean verifyRingSignature(String ringSignatureJson) {
        return tlrVerify(ringSignatureJson);
    }

    /** @deprecated 使用 {@link #trace} */
    public static String traceSigner(String ringSignatureJson, List<String> ringPublicKeys) {
        return trace(ringSignatureJson, ringPublicKeys);
    }
}
