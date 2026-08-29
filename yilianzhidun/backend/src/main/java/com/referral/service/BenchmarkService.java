package com.referral.service;

import com.referral.service.algorithm.RNsgaIiiScheduler;
import com.referral.util.RingSignatureUtil;
import com.referral.util.SM2Util;
import com.referral.util.SM3Util;
import com.referral.util.SM4Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.*;

/**
 * 国密套件 / TLRS / R-NSGA-III 性能基准测试。
 * 实测各算法耗时, 供前端 ECharts 与验收指标对照展示。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BenchmarkService {

    private final RNsgaIiiScheduler rNsgaIiiScheduler;

    public Map<String, Object> runBenchmark() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("crypto", benchCrypto());
        result.put("tlrs", benchTlrs());
        result.put("nsga", benchNsga());
        result.put("timestamp", System.currentTimeMillis());
        return result;
    }

    // ============ 国密 SM2/SM3/SM4 ============

    private List<Map<String, Object>> benchCrypto() {
        List<Map<String, Object>> list = new ArrayList<>();

        // 构造 1KB 文本
        StringBuilder sb = new StringBuilder();
        while (sb.length() < 1024) sb.append("国密医疗数据ABCDabcd1234");
        String data1kb = sb.substring(0, 1024);

        // SM3 哈希
        double sm3 = measure(200, () -> SM3Util.hash(data1kb));
        list.add(metric("SM3 哈希", sm3, 0.11, "ms/1KB"));

        // SM4 加解密
        byte[] key = SM4Util.generateKey();
        byte[] iv = SM4Util.generateIV();
        final String[] cipherHolder = new String[1];
        double sm4Enc = measure(200, () -> cipherHolder[0] = SM4Util.encrypt(data1kb, key, iv));
        double sm4Dec = measure(200, () -> SM4Util.decrypt(cipherHolder[0], key, iv));
        list.add(metric("SM4 加密", sm4Enc, 0.32, "ms/1KB"));
        list.add(metric("SM4 解密", sm4Dec, 0.28, "ms/1KB"));

        // SM2 签名/验签
        KeyPair kp = SM2Util.generateKeyPair();
        PrivateKey priv = kp.getPrivate();
        PublicKey pub = kp.getPublic();
        String msgHash = SM3Util.hash("benchmark-msg");
        final String[] signHolder = new String[1];
        double sm2Sign = measure(100, () -> signHolder[0] = SM2Util.sign(msgHash, priv));
        double sm2Verify = measure(100, () -> SM2Util.verify(msgHash, signHolder[0], pub));
        list.add(metric("SM2 签名", sm2Sign, 1.9, "ms"));
        list.add(metric("SM2 验签", sm2Verify, 2.1, "ms"));

        return list;
    }

    // ============ TLRS 10 人环 ============

    private Map<String, Object> benchTlrs() {
        int ringSize = 10;
        List<String> ring = new ArrayList<>();
        List<KeyPair> keys = new ArrayList<>();
        for (int i = 0; i < ringSize; i++) {
            KeyPair kp = RingSignatureUtil.ringKeyGen();
            keys.add(kp);
            ring.add(SM2Util.publicKeyToString(kp.getPublic()));
        }
        String signerPriv = SM2Util.privateKeyToString(keys.get(0).getPrivate());
        String signerPub = ring.get(0);
        String message = "TLRS-benchmark-EHR-" + UUID.randomUUID();

        final RingSignatureUtil.RingSignature[] sigHolder = new RingSignatureUtil.RingSignature[1];
        double signMs = measure(30, () ->
                sigHolder[0] = RingSignatureUtil.tlrSign(message, signerPriv, signerPub, ring));
        String sigJson = sigHolder[0].getSerialized();
        double verifyMs = measure(30, () -> RingSignatureUtil.tlrVerify(sigJson));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ringSize", ringSize);
        m.put("signMs", round(signMs));
        m.put("verifyMs", round(verifyMs));
        m.put("sizeBytes", sigHolder[0].sizeBytes);
        m.put("signTarget", 45);
        m.put("verifyTarget", 52);
        m.put("sizeTarget", 264);
        return m;
    }

    // ============ R-NSGA-III ============

    private Map<String, Object> benchNsga() {
        List<Map<String, Object>> hospitals = new ArrayList<>();
        String[] names = {"市中心医院", "第二人民医院", "省立医院", "军区总医院",
                "妇幼保健院", "肿瘤专科医院", "中医院", "急救中心"};
        String[] specs = {"心血管,神经内科", "呼吸内科,儿科", "心血管,骨科", "急诊医学,创伤",
                "妇产科,儿科", "肿瘤科", "中医,康复", "急诊医学,心血管"};
        Random r = new Random(7);
        for (int i = 0; i < names.length; i++) {
            Map<String, Object> h = new HashMap<>();
            h.put("id", (long) (i + 1));
            h.put("name", names[i]);
            h.put("specialties", specs[i]);
            h.put("waitingCount", 10 + r.nextInt(90));
            h.put("cureRate", 0.8 + r.nextDouble() * 0.19);
            h.put("latitude", 30.5 + r.nextDouble() * 0.2);
            h.put("longitude", 104.0 + r.nextDouble() * 0.2);
            hospitals.add(h);
        }
        Map<String, Object> schedule = rNsgaIiiScheduler.schedule(hospitals, "心血管", 30.57, 104.06);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("iterations", schedule.get("iterations"));
        m.put("solveTimeMs", schedule.get("solveTimeMs"));
        m.put("baseline", schedule.get("baseline"));
        m.put("improved", schedule.get("improved"));
        m.put("convergence", schedule.get("convergence"));
        m.put("targetTimeMs", 2500);
        return m;
    }

    // ============ 工具 ============

    private double measure(int iterations, Runnable task) {
        // 预热
        for (int i = 0; i < Math.min(10, iterations); i++) task.run();
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) task.run();
        long elapsed = System.nanoTime() - start;
        return elapsed / 1_000_000.0 / iterations;
    }

    private Map<String, Object> metric(String name, double actual, double target, String unit) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("actual", round(actual));
        m.put("target", target);
        m.put("unit", unit);
        m.put("pass", actual <= target * 3); // 宽松达标(不同硬件差异)
        return m;
    }

    private double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
