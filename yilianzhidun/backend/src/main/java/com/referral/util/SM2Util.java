package com.referral.util;

import org.bouncycastle.asn1.gm.GMObjectIdentifiers;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.jce.spec.ECParameterSpec;
import org.bouncycastle.math.ec.ECConstants;
import org.bouncycastle.math.ec.ECCurve;
import org.bouncycastle.util.encoders.Base64;
import org.bouncycastle.util.encoders.Hex;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

public class SM2Util {

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    private static final String SIGN_ALGORITHM = "SM3withSM2";
    private static final String CURVE_NAME = "sm2p256v1";

    // SM2国密标准曲线参数 (GB/T 32918.5)
    public static final ECParameterSpec SM2_CURVE_SPEC;

    static {
        BigInteger p = new BigInteger("FFFFFFFEFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF00000000FFFFFFFFFFFFFFFF", 16);
        BigInteger a = new BigInteger("FFFFFFFEFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF00000000FFFFFFFFFFFFFFFC", 16);
        BigInteger b = new BigInteger("28E9FA9E9D9F5E344D5A9E4BCF6509A7F39789F515AB8F92DDBCBD414D940E93", 16);
        BigInteger n = new BigInteger("FFFFFFFEFFFFFFFFFFFFFFFFFFFFFFFF7203DF6B21C6052B53BBF40939D54123", 16);
        BigInteger gx = new BigInteger("32C4AE2C1F1981195F9904466A39C9948FE30BBFF2660BE1715A4589334C74C7", 16);
        BigInteger gy = new BigInteger("BC3736A2F4F6779C59BDCEE36B692153D0A9877CC62A474002DF32E52139F0A0", 16);

        ECCurve curve = new ECCurve.Fp(p, a, b);
        SM2_CURVE_SPEC = new ECParameterSpec(
            curve,
            curve.createPoint(gx, gy),
            n,
            ECConstants.ONE
        );
    }

    public static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC", "BC");
            generator.initialize(new ECGenParameterSpec(CURVE_NAME), new SecureRandom());
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new RuntimeException("SM2密钥对生成失败", e);
        }
    }

    public static String publicKeyToString(PublicKey publicKey) {
        return Base64.toBase64String(publicKey.getEncoded());
    }

    public static String privateKeyToString(PrivateKey privateKey) {
        return Base64.toBase64String(privateKey.getEncoded());
    }

    public static PublicKey publicKeyFromString(String keyStr) {
        try {
            byte[] keyBytes = Base64.decode(keyStr);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
            KeyFactory factory = KeyFactory.getInstance("EC", "BC");
            return factory.generatePublic(spec);
        } catch (Exception e) {
            throw new RuntimeException("SM2公钥解析失败", e);
        }
    }

    public static PrivateKey privateKeyFromString(String keyStr) {
        try {
            byte[] keyBytes = Base64.decode(keyStr);
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            KeyFactory factory = KeyFactory.getInstance("EC", "BC");
            return factory.generatePrivate(spec);
        } catch (Exception e) {
            throw new RuntimeException("SM2私钥解析失败", e);
        }
    }

    public static String sign(String data, PrivateKey privateKey) {
        try {
            Signature signature = Signature.getInstance(SIGN_ALGORITHM, "BC");
            signature.initSign(privateKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            return Base64.toBase64String(signature.sign());
        } catch (Exception e) {
            throw new RuntimeException("SM2签名失败", e);
        }
    }

    public static boolean verify(String data, String signStr, PublicKey publicKey) {
        try {
            Signature signature = Signature.getInstance(SIGN_ALGORITHM, "BC");
            signature.initVerify(publicKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.decode(signStr));
        } catch (Exception e) {
            return false;
        }
    }

    public static String getPublicKeyFingerprint(PublicKey publicKey) {
        return SM3Util.hash(publicKeyToString(publicKey)).substring(0, 16);
    }
}
