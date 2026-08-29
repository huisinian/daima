package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.referral.dto.ReferralDTO;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import com.referral.service.algorithm.RNsgaIiiScheduler;
import com.referral.util.QRCodeUtil;
import com.referral.util.RingSignatureUtil;
import com.referral.util.SM2Util;
import com.referral.util.SM3Util;
import com.referral.util.KeyEncryptionUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.PublicKey;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReferralService {

    private final ReferralOrderMapper referralMapper;
    private final PatientMapper patientMapper;
    private final HospitalMapper hospitalMapper;
    private final MedicalRecordMapper recordMapper;
    private final RecordAuthorizationMapper authorizationMapper;
    private final UserMapper userMapper;
    private final OperationLogMapper logMapper;
    private final BlockchainService blockchainService;
    private final AiServiceClient aiServiceClient;
    private final RNsgaIiiScheduler rNsgaIiiScheduler;
    private final ReferralWorkflowService workflowService;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Transactional
    public Map<String, Object> createReferral(Long doctorId, ReferralDTO dto) {
        User doctor = userMapper.selectById(doctorId);
        if (doctor == null || !"DOCTOR".equals(doctor.getRole()) || !"APPROVED".equals(doctor.getApprovalStatus())) {
            throw new BusinessException(403, "Doctor organization membership is not approved");
        }
        if (doctor.getHospitalId() == null) {
            throw new BusinessException(403, "Doctor is not assigned to a hospital");
        }
        Patient patient = patientMapper.selectById(dto.getPatientId());
        if (patient == null) {
            throw new BusinessException("患者不存在");
        }

        Hospital targetHospital = hospitalMapper.selectById(dto.getToHospitalId());
        if (targetHospital == null || !"APPROVED".equals(targetHospital.getStatus())) {
            throw new BusinessException(400, "Target hospital is not approved");
        }
        MedicalRecord selectedRecord = recordMapper.selectById(dto.getRecordId());
        if (selectedRecord == null || !patient.getId().equals(selectedRecord.getPatientId())) {
            throw new BusinessException(403, "Medical record does not belong to the selected patient");
        }
        boolean authoredByDoctor = doctorId.equals(selectedRecord.getDoctorId());
        Long activeAuthorization = authorizationMapper.selectCount(new LambdaQueryWrapper<RecordAuthorization>()
                .eq(RecordAuthorization::getPatientId, patient.getId())
                .eq(RecordAuthorization::getHospitalId, doctor.getHospitalId())
                .eq(RecordAuthorization::getStatus, "ACTIVE")
                .and(q -> q.isNull(RecordAuthorization::getRecordId)
                        .or().eq(RecordAuthorization::getRecordId, selectedRecord.getId())));
        if (!authoredByDoctor && activeAuthorization == 0) {
            throw new BusinessException(403, "No active authorization for this patient's medical record");
        }
        if (dto.getToDoctorId() != null) {
            User targetDoctor = userMapper.selectById(dto.getToDoctorId());
            if (targetDoctor == null || !"DOCTOR".equals(targetDoctor.getRole())
                    || !dto.getToHospitalId().equals(targetDoctor.getHospitalId())
                    || !"APPROVED".equals(targetDoctor.getApprovalStatus())) {
                throw new BusinessException(400, "Target doctor is not approved for the target hospital");
            }
        }

        String orderNo = "REF" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 6);

        ReferralOrder order = new ReferralOrder();
        order.setOrderNo(orderNo);
        order.setFromDoctorId(doctorId);
        order.setFromHospitalId(doctor.getHospitalId());
        order.setPatientId(dto.getPatientId());
        order.setRecordId(dto.getRecordId());
        order.setToHospitalId(dto.getToHospitalId());
        order.setToDoctorId(dto.getToDoctorId());
        order.setReferralType(dto.getReferralType());
        order.setStatus("SUBMITTED");
        order.setSubmittedAt(LocalDateTime.now());
        order.setDeadlineAt(LocalDateTime.now().plusHours(24));
        order.setVersion(0L);
        order.setReason(dto.getReason());
        order.setDiagnosis(dto.getDiagnosis());

        // 紧急转诊：调用改进 R-NSGA-III 多目标调度算法
        Map<String, Object> scheduleResult = null;
        if ("EMERGENCY".equals(dto.getReferralType())) {
            order.setGpsLatitude(dto.getGpsLatitude());
            order.setGpsLongitude(dto.getGpsLongitude());
            order.setEmergencyCategory(dto.getEmergencyCategory());

            List<Hospital> allHospitals = hospitalMapper.selectList(null);
            List<Map<String, Object>> hospitalMaps = allHospitals.stream().map(h -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", h.getId());
                m.put("name", h.getName());
                m.put("specialties", h.getSpecialties());
                m.put("waitingCount", h.getWaitingCount());
                m.put("cureRate", h.getCureRate());
                m.put("latitude", h.getLatitude());
                m.put("longitude", h.getLongitude());
                return m;
            }).collect(Collectors.toList());

            scheduleResult = rNsgaIiiScheduler.schedule(
                    hospitalMaps, dto.getEmergencyCategory(),
                    dto.getGpsLatitude() != null ? dto.getGpsLatitude() : 0,
                    dto.getGpsLongitude() != null ? dto.getGpsLongitude() : 0);

            // 目标医院取算法输出的 Top1(若医生未手动指定)
            List<Map<String, Object>> recommended = (List<Map<String, Object>>) scheduleResult.get("recommended");
            if (order.getToHospitalId() == null && recommended != null && !recommended.isEmpty()) {
                Object hid = recommended.get(0).get("id");
                if (hid != null) order.setToHospitalId(Long.valueOf(hid.toString()));
            }

            try {
                order.setRecommendHospitals(OBJECT_MAPPER.writeValueAsString(scheduleResult));
            } catch (Exception e) {
                order.setRecommendHospitals(String.valueOf(scheduleResult));
            }
        }

        // 生成二维码凭证
        String qrContent = "REFERRAL:" + orderNo + ":" + patient.getId();
        order.setQrCode(QRCodeUtil.generateBase64(qrContent));

        // 上链
        String hashData = orderNo + dto.getPatientId() + dto.getToHospitalId();
        String txHash = blockchainService.uploadToChain(SM3Util.hash(hashData), "REFERRAL");
        order.setChainTxHash(txHash);

        referralMapper.insert(order);
        workflowService.recordCreated(order, doctorId, "DOCTOR");

        // 生成环签名
        List<String> ring = getDoctorPublicKeys();
        Patient docPatient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, doctorId));
        String ringSig = null;
        if (docPatient != null && docPatient.getPrivateKey() != null) {
            // 先解密加密的私钥
            String privateKeyStr = KeyEncryptionUtil.decryptKeyString(docPatient.getPrivateKey());
            String publicKeyStr = docPatient.getPublicKey();
            if (publicKeyStr != null) {
                ringSig = RingSignatureUtil.generateRingSignature(
                        orderNo, privateKeyStr, publicKeyStr, ring);
            }
        }

        saveLog(doctorId, "CREATE_REFERRAL", "REFERRAL_ORDER", order.getId(), txHash, ringSig);

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", orderNo);
        result.put("qrCode", order.getQrCode());
        result.put("txHash", txHash);
        if ("EMERGENCY".equals(dto.getReferralType()) && scheduleResult != null) {
            result.put("schedule", scheduleResult);
        }
        return result;
    }

    @Transactional
    public Map<String, Object> acceptReferral(Long doctorId, String orderNo) {
        ReferralOrder order = referralMapper.selectOne(
                new LambdaQueryWrapper<ReferralOrder>().eq(ReferralOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BusinessException("转诊单不存在");
        }
        if (order.getQrUsed() == 1) {
            throw new BusinessException("该二维码已失效，请勿重复使用");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new BusinessException("该转诊单状态为" + order.getStatus() + "，无法接收");
        }

        order.setToDoctorId(doctorId);
        order.setStatus("ACCEPTED");
        order.setQrUsed(1);
        referralMapper.updateById(order);

        String txHash = blockchainService.uploadToChain(SM3Util.hash(orderNo + "ACCEPTED"), "REFERRAL_ACCEPT");

        List<String> ring = getDoctorPublicKeys();
        Patient docPatient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, doctorId));
        String ringSig = null;
        if (docPatient != null && docPatient.getPrivateKey() != null) {
            // 先解密加密的私钥
            String privateKeyStr = KeyEncryptionUtil.decryptKeyString(docPatient.getPrivateKey());
            String publicKeyStr = docPatient.getPublicKey();
            if (publicKeyStr != null) {
                ringSig = RingSignatureUtil.generateRingSignature(
                        orderNo + "_ACCEPT", privateKeyStr, publicKeyStr, ring);
            }
        }

        saveLog(doctorId, "ACCEPT_REFERRAL", "REFERRAL_ORDER", order.getId(), txHash, ringSig);

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", orderNo);
        result.put("status", "ACCEPTED");
        result.put("txHash", txHash);
        return result;
    }

    /**
     * 急诊智能推荐预览: 运行 R-NSGA-III 但不创建转诊单, 供前端展示 Top3 与帕累托解集。
     */
    public Map<String, Object> previewRecommend(ReferralDTO dto) {
        List<Hospital> allHospitals = hospitalMapper.selectList(null);
        List<Map<String, Object>> hospitalMaps = allHospitals.stream().map(h -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", h.getId());
            m.put("name", h.getName());
            m.put("specialties", h.getSpecialties());
            m.put("waitingCount", h.getWaitingCount());
            m.put("cureRate", h.getCureRate());
            m.put("latitude", h.getLatitude());
            m.put("longitude", h.getLongitude());
            return m;
        }).collect(Collectors.toList());

        return rNsgaIiiScheduler.schedule(
                hospitalMaps, dto.getEmergencyCategory(),
                dto.getGpsLatitude() != null ? dto.getGpsLatitude() : 0,
                dto.getGpsLongitude() != null ? dto.getGpsLongitude() : 0);
    }

    public List<ReferralOrder> getMyReferrals(Long patientId) {
        return referralMapper.selectList(
                new LambdaQueryWrapper<ReferralOrder>().eq(ReferralOrder::getPatientId, patientId));
    }

    public List<ReferralOrder> getMyReferralsByUserId(Long userId) {
        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        if (patient == null) {
            throw new BusinessException(404, "Patient profile not found");
        }
        return getMyReferrals(patient.getId());
    }

    public List<ReferralOrder> getPendingReferrals(Long actorId) {
        User actor = userMapper.selectById(actorId);
        if (actor == null || actor.getHospitalId() == null) {
            throw new BusinessException(403, "User is not assigned to a hospital");
        }
        return referralMapper.selectList(
                new LambdaQueryWrapper<ReferralOrder>()
                        .eq(ReferralOrder::getToHospitalId, actor.getHospitalId())
                        .in(ReferralOrder::getStatus, "SUBMITTED", "HOSPITAL_APPROVED", "DEPARTMENT_APPROVED",
                                "REASSIGNED", "ACCEPTED", "IN_EXECUTION"));
    }

    private List<String> getDoctorPublicKeys() {
        List<User> doctors = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR"));
        return doctors.stream().map(d -> {
            Patient p = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, d.getId()));
            return p != null ? p.getPublicKey() : "PLACEHOLDER";
        }).collect(Collectors.toList());
    }

    private void saveLog(Long userId, String opType, String targetType, Long targetId, String txHash, String ringSig) {
        OperationLog logEntry = new OperationLog();
        logEntry.setUserId(userId);
        logEntry.setOperationType(opType);
        logEntry.setTargetType(targetType);
        logEntry.setTargetId(targetId);
        logEntry.setChainTxHash(txHash);
        logEntry.setRingSignature(ringSig);
        if (ringSig != null) {
            logEntry.setLinkableTag(RingSignatureUtil.extractLinkableTag(ringSig));
        }
        logMapper.insert(logEntry);
    }
}
