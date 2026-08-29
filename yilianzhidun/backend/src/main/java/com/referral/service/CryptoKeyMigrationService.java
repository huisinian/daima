package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.MedicalRecord;
import com.referral.entity.MedicalAttachment;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.MedicalAttachmentMapper;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import com.referral.util.KeyEncryptionUtil;
import com.referral.util.RingSignatureUtil;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CryptoKeyMigrationService {
    private final PatientMapper patientMapper;
    private final MedicalRecordMapper recordMapper;
    private final MedicalAttachmentMapper attachmentMapper;
    private final OperationLogMapper logMapper;
    private final UserMapper userMapper;

    @Transactional
    public MigrationReport migrate() {
        if (!KeyEncryptionUtil.hasLegacyMasterKey()) {
            throw new IllegalStateException("MEDICAL_LEGACY_MASTER_KEY must be configured for crypto migration");
        }

        int rewrappedProfiles = 0;
        int rewrappedRecordKeys = 0;
        int rewrappedAttachmentKeys = 0;
        int backfilledSignatures = 0;

        List<Patient> profiles = safe(patientMapper.selectList(null));
        Map<Long, Patient> profileByUserId = new HashMap<>();
        for (Patient profile : profiles) {
            if (profile.getUserId() != null) profileByUserId.put(profile.getUserId(), profile);
            if (hasText(profile.getPrivateKey())) {
                String rewrapped = KeyEncryptionUtil.rewrapToCurrent(profile.getPrivateKey());
                if (!rewrapped.equals(profile.getPrivateKey())) {
                    profile.setPrivateKey(rewrapped);
                    patientMapper.updateById(profile);
                    rewrappedProfiles++;
                }
            }
        }

        List<MedicalRecord> records = safe(recordMapper.selectList(null));
        for (MedicalRecord record : records) {
            if (hasText(record.getSm4Key())) {
                String rewrapped = KeyEncryptionUtil.rewrapToCurrent(record.getSm4Key());
                if (!rewrapped.equals(record.getSm4Key())) {
                    record.setSm4Key(rewrapped);
                    recordMapper.updateById(record);
                    rewrappedRecordKeys++;
                }
            }
        }

        for (MedicalAttachment attachment : safe(attachmentMapper.selectList(null))) {
            if (hasText(attachment.getEncryptedDataKey())) {
                String rewrapped = KeyEncryptionUtil.rewrapToCurrent(attachment.getEncryptedDataKey());
                if (!rewrapped.equals(attachment.getEncryptedDataKey())) {
                    attachment.setEncryptedDataKey(rewrapped);
                    attachmentMapper.updateById(attachment);
                    rewrappedAttachmentKeys++;
                }
            }
        }

        List<User> doctors = safe(userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR")));
        List<String> ring = new ArrayList<>();
        for (User doctor : doctors) {
            Patient profile = profileByUserId.get(doctor.getId());
            if (profile != null && hasText(profile.getPublicKey())) ring.add(profile.getPublicKey());
        }

        Map<Long, OperationLog> uploadLogByRecordId = new HashMap<>();
        for (OperationLog operationLog : safe(logMapper.selectList(null))) {
            if ("UPLOAD_RECORD".equals(operationLog.getOperationType())
                    && "MEDICAL_RECORD".equals(operationLog.getTargetType())
                    && operationLog.getTargetId() != null) {
                uploadLogByRecordId.put(operationLog.getTargetId(), operationLog);
            }
        }

        for (MedicalRecord record : records) {
            OperationLog uploadLog = uploadLogByRecordId.get(record.getId());
            if (uploadLog != null && hasText(uploadLog.getRingSignature())) continue;
            Patient signer = profileByUserId.get(record.getDoctorId());
            if (signer == null || !hasText(signer.getPrivateKey()) || !hasText(signer.getPublicKey())) {
                log.warn("病历 {} 缺少医生密钥资料，跳过 TLRS 补签", record.getId());
                continue;
            }
            List<String> signingRing = new ArrayList<>(ring);
            if (!signingRing.contains(signer.getPublicKey())) signingRing.add(signer.getPublicKey());
            String message = "EHR:" + record.getId() + ":" + record.getSm3Hash();
            String privateKey = KeyEncryptionUtil.decryptKeyString(signer.getPrivateKey());
            RingSignatureUtil.RingSignature signature = RingSignatureUtil.tlrSign(
                    message, privateKey, signer.getPublicKey(), signingRing);

            if (uploadLog == null) {
                uploadLog = new OperationLog();
                uploadLog.setUserId(record.getDoctorId());
                uploadLog.setOperationType("UPLOAD_RECORD");
                uploadLog.setTargetType("MEDICAL_RECORD");
                uploadLog.setTargetId(record.getId());
                uploadLog.setDetail("历史病历 TLRS 签名迁移回填");
                uploadLog.setChainTxHash(record.getChainTxHash());
                uploadLog.setRingSignature(signature.getSerialized());
                uploadLog.setLinkableTag(signature.linkableTag);
                logMapper.insert(uploadLog);
            } else {
                uploadLog.setRingSignature(signature.getSerialized());
                uploadLog.setLinkableTag(signature.linkableTag);
                logMapper.updateById(uploadLog);
            }
            backfilledSignatures++;
        }

        log.info("密钥迁移完成: profiles={}, records={}, attachments={}, signatures={}",
                rewrappedProfiles, rewrappedRecordKeys, rewrappedAttachmentKeys, backfilledSignatures);
        return new MigrationReport(rewrappedProfiles, rewrappedRecordKeys,
                rewrappedAttachmentKeys, backfilledSignatures);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? Collections.emptyList() : values;
    }

    @Getter
    @RequiredArgsConstructor
    public static class MigrationReport {
        private final int rewrappedProfiles;
        private final int rewrappedRecordKeys;
        private final int rewrappedAttachmentKeys;
        private final int backfilledSignatures;
    }
}
