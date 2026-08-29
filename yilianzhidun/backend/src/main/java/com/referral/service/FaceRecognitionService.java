package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.Patient;
import com.referral.mapper.PatientMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class FaceRecognitionService {

    @Value("${arcface.mock-mode:true}")
    private boolean mockMode;

    private final PatientMapper patientMapper;

    private final Map<Long, String> faceFeatureCache = new ConcurrentHashMap<>();

    /**
     * 注册人脸特征 (持久化到数据库)
     */
    public boolean registerFace(Long userId, String faceImageBase64) {
        String feature = extractFeature(faceImageBase64);
        if (feature == null) {
            return false;
        }

        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        if (patient == null) {
            log.warn("未找到患者记录, userId={}", userId);
            return false;
        }
        patient.setFaceFeature(feature);
        patientMapper.updateById(patient);

        faceFeatureCache.put(userId, feature);
        log.info("人脸注册成功并持久化, userId={}", userId);
        return true;
    }

    /**
     * 活体检测 + 人脸比对
     */
    public FaceVerifyResult verifyFace(Long userId, String faceImageBase64) {
        boolean isLive = detectLiveness(faceImageBase64);
        if (!isLive) {
            return new FaceVerifyResult(false, "活体检测失败: 疑似照片/视频攻击", false);
        }

        String registeredFeature = faceFeatureCache.get(userId);
        if (registeredFeature == null) {
            Patient patient = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
            if (patient != null && patient.getFaceFeature() != null) {
                registeredFeature = patient.getFaceFeature();
                faceFeatureCache.put(userId, registeredFeature);
            }
        }
        if (registeredFeature == null) {
            if (mockMode) {
                log.info("[Mock] 演示模式：患者 userId={} 未注册人脸，自动通过活体检测", userId);
                return new FaceVerifyResult(true, "演示模式：人脸验证通过", true);
            }
            return new FaceVerifyResult(false, "未找到注册人脸信息,请先注册人脸", false);
        }

        boolean matched = compareFaces(registeredFeature, faceImageBase64);
        if (matched) {
            return new FaceVerifyResult(true, "人脸验证通过", true);
        } else {
            return new FaceVerifyResult(false, "人脸比对失败: 非本人操作", true);
        }
    }

    private String extractFeature(String faceImageBase64) {
        if (mockMode) {
            // Mock: 使用图片数据的哈希模拟特征提取
            String trimmed = faceImageBase64.length() > 200
                    ? faceImageBase64.substring(faceImageBase64.length() / 2, faceImageBase64.length() / 2 + 100)
                    : faceImageBase64;
            return "FEATURE_" + Integer.toHexString(trimmed.hashCode());
        }
        // TODO: 虹软SDK实际调用
        return null;
    }

    private boolean detectLiveness(String faceImageBase64) {
        if (mockMode) {
            // Mock模式: 输入中包含"photo"/"picture"/"fake"/"attack"标记视为攻击
            String lower = faceImageBase64.toLowerCase();
            if (lower.contains("photo") || lower.contains("picture")
                    || lower.contains("fake") || lower.contains("attack")) {
                log.warn("[Mock] 活体检测拦截! 检测到照片/视频攻击");
                return false;
            }
            return true;
        }
        // TODO: 虹软SDK活体检测
        return true;
    }

    private boolean compareFaces(String registeredFeature, String faceImageBase64) {
        if (mockMode) {
            String currentFeature = extractFeature(faceImageBase64);
            // Mock: 比较提取的特征是否匹配
            return registeredFeature.equals(currentFeature);
        }
        // TODO: 虹软SDK 1:1比对
        return false;
    }

    public static class FaceVerifyResult {
        public boolean success;
        public String message;
        public boolean isLive;
        public String token;

        public FaceVerifyResult(boolean success, String message, boolean isLive) {
            this.success = success;
            this.message = message;
            this.isLive = isLive;
        }
    }
}
