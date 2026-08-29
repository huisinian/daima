package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.dto.FaceVerifyDTO;
import com.referral.dto.MedicalRecordDTO;
import com.referral.dto.ScanAuthDTO;
import com.referral.entity.MedicalRecord;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.entity.RecordAuthorization;
import com.referral.entity.ReferralOrder;
import com.referral.entity.Appointment;
import com.referral.exception.BusinessException;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import com.referral.mapper.RecordAuthorizationMapper;
import com.referral.mapper.ReferralOrderMapper;
import com.referral.mapper.AppointmentMapper;
import com.referral.util.RingSignatureUtil;
import com.referral.util.SM2Util;
import com.referral.util.SM3Util;
import com.referral.util.SM4Util;
import com.referral.util.KeyEncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MedicalRecordService {

    private final MedicalRecordMapper recordMapper;
    private final PatientMapper patientMapper;
    private final OperationLogMapper logMapper;
    private final UserMapper userMapper;
    private final RecordAuthorizationMapper authorizationMapper;
    private final ReferralOrderMapper referralMapper;
    private final AppointmentMapper appointmentMapper;
    private final BlockchainService blockchainService;
    private final FaceRecognitionService faceService;

    // 临时授权Token存储(实际项目用Redis)
    private final Map<String, AuthSession> tempAuthStore = new ConcurrentHashMap<>();

    @Transactional
    public Map<String, Object> uploadRecord(Long doctorId, MedicalRecordDTO dto) {
        ensurePatientAccess(doctorId, dto.getPatientId());
        Patient patient = patientMapper.selectById(dto.getPatientId());
        if (patient == null) {
            throw new BusinessException("患者不存在");
        }

        // SM4加密
        byte[] key = SM4Util.generateKey();
        byte[] iv = SM4Util.generateIV();
        String encryptedContent = SM4Util.encrypt(dto.getContent(), key, iv);
        String sm3Hash = SM3Util.hash(dto.getContent());

        // 加密SM4密钥后存储 (KEK加密保护工作密钥)
        String encryptedSm4Key = KeyEncryptionUtil.encryptKey(key);

        // 上链存证
        String txHash = blockchainService.uploadToChain(sm3Hash, "EHR");

        MedicalRecord record = new MedicalRecord();
        record.setPatientId(dto.getPatientId());
        record.setDoctorId(doctorId);
        record.setRecordType(dto.getRecordType());
        record.setEncryptedContent(encryptedContent);
        record.setIv(Hex.toHexString(iv));
        record.setSm4Key(encryptedSm4Key);
        record.setSm3Hash(sm3Hash);
        record.setChainTxHash(txHash);
        recordMapper.insert(record);

        // 病历保存自动生成 TLRS 溯源式可链接环签名(供监管溯源)
        String ringSig = generateDoctorRingSignature(doctorId, "EHR:" + record.getId() + ":" + sm3Hash);

        // 记录操作日志(带环签名)
        saveLog(doctorId, "UPLOAD_RECORD", "MEDICAL_RECORD", record.getId(), txHash, ringSig);

        Map<String, Object> result = new HashMap<>();
        result.put("recordId", record.getId());
        result.put("sm3Hash", sm3Hash);
        result.put("txHash", txHash);
        return result;
    }

    /** 使用医生 SM2 密钥在本院医生公钥环内生成 TLRS 环签名 */
    private String generateDoctorRingSignature(Long doctorId, String message) {
        try {
            List<String> ring = getDoctorPublicKeys();
            Patient docPatient = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, doctorId));
            if (docPatient == null || docPatient.getPrivateKey() == null || docPatient.getPublicKey() == null) {
                return null;
            }
            String privateKeyStr = KeyEncryptionUtil.decryptKeyString(docPatient.getPrivateKey());
            return RingSignatureUtil.tlrSign(message, privateKeyStr, docPatient.getPublicKey(), ring).getSerialized();
        } catch (Exception e) {
            log.warn("病历环签名生成失败: {}", e.getMessage());
            return null;
        }
    }

    private List<String> getDoctorPublicKeys() {
        List<User> doctors = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR"));
        return doctors.stream().map(d -> {
            Patient p = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, d.getId()));
            return p != null && p.getPublicKey() != null ? p.getPublicKey() : "PLACEHOLDER";
        }).collect(Collectors.toList());
    }

    /**
     * 申请查看病历 — 第一步：人脸识别
     */
    public Map<String, Object> requestViewRecord(Long doctorId, Long recordId) {
        MedicalRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("病历不存在");
        }
        ensureRecordAccess(doctorId, record);

        // 生成挑战码
        String challenge = UUID.randomUUID().toString().replace("-", "");
        AuthSession session = new AuthSession();
        session.recordId = recordId;
        session.doctorId = doctorId;
        session.patientId = record.getPatientId();
        session.challenge = challenge;
        session.facePassed = false;
        session.scanPassed = false;

        String sessionId = UUID.randomUUID().toString().replace("-", "");
        tempAuthStore.put(sessionId, session);

        Patient owner = patientMapper.selectById(record.getPatientId());
        String patientName = null;
        String patientUsername = null;
        Long patientUserId = null;
        if (owner != null) {
            patientUserId = owner.getUserId();
            User u = userMapper.selectById(owner.getUserId());
            if (u != null) {
                patientName = u.getRealName();
                patientUsername = u.getUsername();
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("sessionId", sessionId);
        result.put("challenge", challenge);
        result.put("patientId", record.getPatientId());
        result.put("patientUserId", patientUserId);
        result.put("patientName", patientName);
        result.put("patientUsername", patientUsername);
        result.put("status", "PENDING_FACE");
        return result;
    }

    /**
     * 第二步：人脸验证
     */
    public Map<String, Object> verifyFace(Long doctorId, String sessionId, FaceVerifyDTO dto) {
        AuthSession session = tempAuthStore.get(sessionId);
        if (session == null) {
            throw new BusinessException("授权会话已过期");
        }
        ensureSessionOwner(session, doctorId);

        // 人脸特征以 sys_user.id 为键存储, 而 session.patientId 是 patient 表主键,
        // 这里统一按会话中的患者解析出对应的 userId, 避免前端传错 id 导致比对失败
        Patient patient = patientMapper.selectById(session.patientId);
        Long faceUserId = (patient != null && patient.getUserId() != null)
                ? patient.getUserId() : dto.getUserId();

        FaceRecognitionService.FaceVerifyResult result = faceService.verifyFace(faceUserId, dto.getFaceImageBase64());
        if (!result.success) {
            saveLog(session.doctorId, "FACE_VERIFY_FAIL", "MEDICAL_RECORD", session.recordId, null);
            throw new BusinessException(403, result.message);
        }

        session.facePassed = true;
        saveLog(session.doctorId, "FACE_VERIFY_PASS", "MEDICAL_RECORD", session.recordId, null);

        Map<String, Object> resp = new HashMap<>();
        resp.put("sessionId", sessionId);
        resp.put("status", "PENDING_SCAN");
        resp.put("message", "人脸验证通过，请患者扫码授权");
        return resp;
    }

    /**
     * 第三步：扫码授权(SM2验签)
     */
    public Map<String, Object> scanAuthorize(Long doctorId, String sessionId, ScanAuthDTO dto) {
        AuthSession session = tempAuthStore.get(sessionId);
        if (session == null) {
            throw new BusinessException("授权会话已过期");
        }
        ensureSessionOwner(session, doctorId);
        if (!session.facePassed) {
            throw new BusinessException("请先完成人脸验证（步骤1），再提交签名");
        }

        Patient patient = patientMapper.selectById(session.patientId);
        if (patient == null) {
            throw new BusinessException("患者信息不存在");
        }

        String signature = dto.getSignature() != null ? dto.getSignature().replaceAll("\\s+", "") : "";
        if (signature.isEmpty()) {
            throw new BusinessException("签名数据不能为空");
        }

        String dtoChallenge = dto.getChallenge() != null ? dto.getChallenge().trim() : "";

        // 校验二维码/粘贴内容中携带的挑战码与本次会话一致
        if (!dtoChallenge.isEmpty() && !dtoChallenge.equals(session.challenge)) {
            saveLog(session.doctorId, "SCAN_VERIFY_FAIL", "MEDICAL_RECORD", session.recordId, null);
            throw new BusinessException(403,
                    "挑战码与本次申请不一致。请确认：①患者输入的是当前页面显示的挑战码；②未关闭对话框重新申请（重新申请会使旧签名失效）");
        }

        // SM2验签(会话挑战码 + 病历所属患者在库公钥)
        boolean verified;
        try {
            verified = SM2Util.verify(session.challenge, signature,
                    SM2Util.publicKeyFromString(patient.getPublicKey()));
        } catch (Exception ex) {
            log.warn("SM2验签异常 recordId={}: {}", session.recordId, ex.getMessage());
            verified = false;
        }
        if (!verified) {
            saveLog(session.doctorId, "SCAN_VERIFY_FAIL", "MEDICAL_RECORD", session.recordId, null);
            User owner = userMapper.selectById(patient.getUserId());
            String ownerHint = owner != null ? owner.getRealName() + "(" + owner.getUsername() + ")" : ("患者ID " + patient.getId());
            throw new BusinessException(403,
                    "签名验证不通过。请确认：①由病历所属患者 " + ownerHint + " 登录后在「授权二维码」页生成签名；②签名完整且无多余空格换行；③挑战码与当前会话一致");
        }

        session.scanPassed = true;

        // 解密返回明文
        MedicalRecord record = recordMapper.selectById(session.recordId);

        // 先解密工作密钥，再解密病历内容
        byte[] sm4Key = KeyEncryptionUtil.decryptKey(record.getSm4Key());
        byte[] iv = Hex.decode(record.getIv());
        String plaintext = SM4Util.decrypt(record.getEncryptedContent(), sm4Key, iv);

        // 解密后重算 SM3 摘要与入库摘要比对, 验证密文完整性未被篡改
        boolean integrity = SM3Util.hash(plaintext).equals(record.getSm3Hash());

        saveLog(session.doctorId, "SCAN_VERIFY_PASS", "MEDICAL_RECORD", session.recordId, record.getChainTxHash());

        // 授权一次性消费: 成功后立即销毁会话, 二维码/签名不可重放
        tempAuthStore.remove(sessionId);

        Map<String, Object> result = new HashMap<>();
        result.put("recordId", record.getId());
        result.put("content", plaintext);
        result.put("sm3Hash", record.getSm3Hash());
        result.put("chainTxHash", record.getChainTxHash());
        result.put("sm2Signature", signature);
        result.put("patientPublicKey", patient.getPublicKey());
        result.put("challenge", session.challenge);
        result.put("integrityVerified", integrity);
        result.put("status", "AUTHORIZED");
        return result;
    }

    /**
     * 获取病历上传时生成的 TLRS 溯源式可链接环签名(完整结构 + 验签结果)。
     * 出于匿名性, 仅返回环签名本身与验签结论, 不暴露真实签名者身份(需监管陷门溯源)。
     */
    public Map<String, Object> getRecordSignature(Long actorId, String role, Long recordId) {
        MedicalRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("病历不存在");
        }
        if (!"SUPERVISOR".equals(role)) ensureRecordAccess(actorId, record);

        Map<String, Object> result = new HashMap<>();
        result.put("recordId", recordId);
        result.put("sm3Hash", record.getSm3Hash());
        result.put("chainTxHash", record.getChainTxHash());

        OperationLog uploadLog = logMapper.selectList(
                new LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getTargetType, "MEDICAL_RECORD")
                        .eq(OperationLog::getTargetId, recordId)
                        .eq(OperationLog::getOperationType, "UPLOAD_RECORD")
                        .isNotNull(OperationLog::getRingSignature)
                        .orderByDesc(OperationLog::getCreateTime))
                .stream().findFirst().orElse(null);

        if (uploadLog == null || uploadLog.getRingSignature() == null) {
            result.put("hasRingSignature", false);
            return result;
        }

        String ringSig = uploadLog.getRingSignature();
        result.put("hasRingSignature", true);
        result.put("ringSignature", ringSig);
        result.put("linkableTag", uploadLog.getLinkableTag());
        result.put("verified", RingSignatureUtil.tlrVerify(ringSig));
        result.put("signTime", uploadLog.getCreateTime());
        return result;
    }

    public List<MedicalRecord> getPatientRecords(Long patientId) {
        return recordMapper.selectList(
                new LambdaQueryWrapper<MedicalRecord>().eq(MedicalRecord::getPatientId, patientId));
    }

    public List<MedicalRecord> getPatientRecordsByUserId(Long userId) {
        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        if (patient == null) {
            throw new BusinessException(404, "Patient profile not found");
        }
        return getPatientRecords(patient.getId());
    }

    /** 患者病历列表：不返回密钥与密文 */
    public List<Map<String, Object>> getPatientRecordSummaries(Long userId) {
        return getPatientRecordsByUserId(userId).stream().map(r -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("recordType", r.getRecordType());
            m.put("status", r.getStatus());
            m.put("sm3Hash", r.getSm3Hash());
            m.put("chainTxHash", r.getChainTxHash());
            m.put("createTime", r.getCreateTime());
            m.put("updateTime", r.getUpdateTime());
            m.put("encrypted", true);
            return m;
        }).collect(Collectors.toList());
    }

    /** 患者查看本人病历明文（无需人脸/扫码流程） */
    public Map<String, Object> viewOwnRecord(Long userId, Long recordId) {
        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        if (patient == null) {
            throw new BusinessException(404, "Patient profile not found");
        }
        MedicalRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "病历不存在");
        }
        if (!patient.getId().equals(record.getPatientId())) {
            throw new BusinessException(403, "无权查看他人病历");
        }

        byte[] sm4Key = KeyEncryptionUtil.decryptKey(record.getSm4Key());
        byte[] iv = Hex.decode(record.getIv());
        String plaintext = SM4Util.decrypt(record.getEncryptedContent(), sm4Key, iv);
        boolean integrity = SM3Util.hash(plaintext).equals(record.getSm3Hash());

        saveLog(userId, "VIEW_OWN_RECORD", "MEDICAL_RECORD", record.getId(), record.getChainTxHash());

        Map<String, Object> result = new HashMap<>();
        result.put("recordId", record.getId());
        result.put("recordType", record.getRecordType());
        result.put("status", record.getStatus());
        result.put("content", plaintext);
        result.put("sm3Hash", record.getSm3Hash());
        result.put("chainTxHash", record.getChainTxHash());
        result.put("integrityVerified", integrity);
        result.put("createTime", record.getCreateTime());
        return result;
    }

    /**
     * 获取病历列表(加密状态，不返回明文)
     */
    public List<Map<String, Object>> getRecordsForDoctor(Long doctorId) {
        List<MedicalRecord> records = recordMapper.selectList(null);
        return records.stream().filter(r -> canAccessRecord(doctorId, r)).map(r -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("patientId", r.getPatientId());
            m.put("recordType", r.getRecordType());
            m.put("sm3Hash", r.getSm3Hash());
            m.put("chainTxHash", r.getChainTxHash());
            m.put("status", r.getStatus());
            m.put("createTime", r.getCreateTime());
            m.put("encrypted", true);
            Patient owner = patientMapper.selectById(r.getPatientId());
            if (owner != null) {
                User u = userMapper.selectById(owner.getUserId());
                if (u != null) {
                    m.put("patientName", u.getRealName());
                    m.put("patientUsername", u.getUsername());
                }
            }
            return m;
        }).collect(java.util.stream.Collectors.toList());
    }

    private void ensureRecordAccess(Long doctorId, MedicalRecord record) {
        if (!canAccessRecord(doctorId, record)) {
            throw new BusinessException(403, "No access to this medical record");
        }
    }

    private boolean canAccessRecord(Long doctorId, MedicalRecord record) {
        if (doctorId.equals(record.getDoctorId())) return true;
        User doctor = approvedDoctor(doctorId);
        if (doctor == null) return false;
        return authorizationMapper.selectCount(new LambdaQueryWrapper<RecordAuthorization>()
                .eq(RecordAuthorization::getPatientId, record.getPatientId())
                .eq(RecordAuthorization::getHospitalId, doctor.getHospitalId())
                .eq(RecordAuthorization::getStatus, "ACTIVE")
                .and(q -> q.isNull(RecordAuthorization::getRecordId)
                        .or().eq(RecordAuthorization::getRecordId, record.getId()))) > 0;
    }

    private void ensurePatientAccess(Long doctorId, Long patientId) {
        User doctor = approvedDoctor(doctorId);
        if (doctor == null) throw new BusinessException(403, "Doctor organization membership is not approved");
        boolean authorized = authorizationMapper.selectCount(new LambdaQueryWrapper<RecordAuthorization>()
                .eq(RecordAuthorization::getPatientId, patientId)
                .eq(RecordAuthorization::getHospitalId, doctor.getHospitalId())
                .eq(RecordAuthorization::getStatus, "ACTIVE")) > 0;
        boolean referred = referralMapper.selectCount(new LambdaQueryWrapper<ReferralOrder>()
                .eq(ReferralOrder::getPatientId, patientId)
                .and(q -> q.eq(ReferralOrder::getFromHospitalId, doctor.getHospitalId())
                        .or().eq(ReferralOrder::getToHospitalId, doctor.getHospitalId()))) > 0;
        boolean appointed = appointmentMapper.selectCount(new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getPatientId, patientId)
                .eq(Appointment::getDoctorId, doctorId)) > 0;
        if (!authorized && !referred && !appointed) {
            throw new BusinessException(403, "No active treatment relationship with this patient");
        }
    }

    private User approvedDoctor(Long doctorId) {
        User doctor = userMapper.selectById(doctorId);
        return doctor != null && "DOCTOR".equals(doctor.getRole())
                && "APPROVED".equals(doctor.getApprovalStatus()) && doctor.getHospitalId() != null ? doctor : null;
    }

    private void ensureSessionOwner(AuthSession session, Long doctorId) {
        if (!session.doctorId.equals(doctorId)) {
            throw new BusinessException(403, "Authorization session belongs to another doctor");
        }
    }

    private void saveLog(Long userId, String opType, String targetType, Long targetId, String txHash) {
        saveLog(userId, opType, targetType, targetId, txHash, null);
    }

    private void saveLog(Long userId, String opType, String targetType, Long targetId, String txHash, String ringSig) {
        OperationLog logEntry = new OperationLog();
        logEntry.setUserId(userId);
        logEntry.setOperationType(opType);
        logEntry.setTargetType(targetType);
        logEntry.setTargetId(targetId);
        logEntry.setChainTxHash(txHash);
        if (ringSig != null) {
            logEntry.setRingSignature(ringSig);
            logEntry.setLinkableTag(RingSignatureUtil.extractLinkableTag(ringSig));
        }
        logMapper.insert(logEntry);
    }

    private static class AuthSession {
        Long recordId;
        Long doctorId;
        Long patientId;
        String challenge;
        boolean facePassed;
        boolean scanPassed;
    }
}
