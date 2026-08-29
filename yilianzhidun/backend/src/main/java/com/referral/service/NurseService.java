package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NurseService {

    private final PatientMapper patientMapper;
    private final UserMapper userMapper;
    private final InpatientOrderMapper orderMapper;
    private final NursingRecordMapper nursingMapper;
    private final ReferralOrderMapper referralMapper;
    private final RecordAuthorizationMapper authMapper;
    private final HospitalMapper hospitalMapper;
    private final OperationLogMapper logMapper;
    private final FaceRecognitionService faceService;
    private final InpatientService inpatientService;

    /** 患者身份查询：身份证号或 patientId */
    public Map<String, Object> lookupPatient(String idCard, Long patientId) {
        Patient patient;
        if (patientId != null) {
            patient = patientMapper.selectById(patientId);
        } else if (idCard != null && !idCard.trim().isEmpty()) {
            patient = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getIdCard, idCard.trim()));
        } else {
            throw new BusinessException("请提供身份证号或患者ID");
        }
        if (patient == null) {
            throw new BusinessException("未找到匹配患者");
        }
        User user = userMapper.selectById(patient.getUserId());
        if (user == null || !"PATIENT".equals(user.getRole())) {
            throw new BusinessException("患者账号不存在");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("patientId", patient.getId());
        m.put("userId", patient.getUserId());
        m.put("patientName", user.getRealName());
        m.put("username", user.getUsername());
        m.put("gender", patient.getGender());
        m.put("idCard", maskIdCard(patient.getIdCard()));
        m.put("birthDate", patient.getBirthDate());
        m.put("faceRegistered", patient.getFaceFeature() != null && !patient.getFaceFeature().isEmpty());
        return m;
    }

    /** 护士协助患者人脸核验 */
    @Transactional
    public Map<String, Object> verifyPatientFace(Long nurseId, Long patientUserId, String faceImage) {
        User patientUser = userMapper.selectById(patientUserId);
        if (patientUser == null || !"PATIENT".equals(patientUser.getRole())) {
            throw new BusinessException("目标用户不是患者");
        }
        FaceRecognitionService.FaceVerifyResult result = faceService.verifyFace(patientUserId, faceImage);
        saveLog(nurseId, "NURSE_FACE_VERIFY", "PATIENT", patientUserId,
                result.success ? "协助人脸核验通过: " + patientUser.getRealName() : "协助人脸核验失败");
        if (!result.success) {
            throw new BusinessException(result.message);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("success", true);
        m.put("message", result.message);
        m.put("patientName", patientUser.getRealName());
        return m;
    }

    /** 录入护理记录 */
    @Transactional
    public Map<String, Object> createNursingRecord(Long nurseId, Long patientId, String bedNo,
                                                     String content, String temperature,
                                                     String bloodPressure, String heartRate) {
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("护理内容不能为空");
        }
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BusinessException("患者不存在");
        }
        NursingRecord record = new NursingRecord();
        record.setPatientId(patientId);
        record.setNurseId(nurseId);
        record.setBedNo(bedNo);
        record.setContent(content.trim());
        record.setTemperature(temperature);
        record.setBloodPressure(bloodPressure);
        record.setHeartRate(heartRate);
        record.setRecordTime(LocalDateTime.now());
        nursingMapper.insert(record);

        User nurse = userMapper.selectById(nurseId);
        saveLog(nurseId, "NURSING_RECORD", "NURSING_RECORD", record.getId(),
                "录入护理记录: 患者" + patientId + ", 护士" + (nurse != null ? nurse.getRealName() : nurseId));

        Map<String, Object> m = new HashMap<>();
        m.put("id", record.getId());
        return m;
    }

    /** 执行医嘱 */
    @Transactional
    public Map<String, Object> executeOrder(Long nurseId, Long orderId) {
        InpatientOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("医嘱不存在");
        }
        String status = normalizeStatus(order.getStatus());
        if (!"PENDING".equals(status)) {
            throw new BusinessException("该医嘱当前状态不可执行: " + status);
        }
        order.setStatus("EXECUTED");
        order.setExecutorId(nurseId);
        order.setExecuteTime(LocalDateTime.now());
        orderMapper.updateById(order);

        saveLog(nurseId, "EXECUTE_ORDER", "INPATIENT_ORDER", orderId,
                "执行医嘱 #" + orderId + ", 患者" + order.getPatientId());
        return Map.of("id", orderId, "status", "EXECUTED");
    }

    /** 完成医嘱 */
    @Transactional
    public Map<String, Object> completeOrder(Long nurseId, Long orderId) {
        InpatientOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("医嘱不存在");
        }
        if (!"EXECUTED".equals(normalizeStatus(order.getStatus()))) {
            throw new BusinessException("请先执行医嘱后再标记完成");
        }
        order.setStatus("COMPLETED");
        orderMapper.updateById(order);

        saveLog(nurseId, "COMPLETE_ORDER", "INPATIENT_ORDER", orderId,
                "完成医嘱 #" + orderId);
        return Map.of("id", orderId, "status", "COMPLETED");
    }

    /** 护士任务清单：待执行医嘱 + 今日护理提醒 */
    public List<Map<String, Object>> getTasks(Long nurseId) {
        List<Map<String, Object>> tasks = new ArrayList<>();
        LocalDate today = LocalDate.now();

        List<InpatientOrder> pendingOrders = orderMapper.selectList(
                new LambdaQueryWrapper<InpatientOrder>()
                        .in(InpatientOrder::getStatus, "PENDING", "ACTIVE")
                        .orderByAsc(InpatientOrder::getCreateTime));
        for (InpatientOrder o : pendingOrders) {
            if (!canAccess(nurseId, o.getPatientId())) continue;
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("taskType", "ORDER");
            t.put("taskId", o.getId());
            t.put("patientId", o.getPatientId());
            t.put("patientName", patientName(o.getPatientId()));
            t.put("bedNo", o.getBedNo());
            t.put("title", "待执行医嘱");
            t.put("content", o.getOrderContent());
            t.put("orderDate", o.getOrderDate());
            t.put("priority", today.equals(o.getOrderDate()) ? "HIGH" : "NORMAL");
            tasks.add(t);
        }

        List<InpatientOrder> executedOrders = orderMapper.selectList(
                new LambdaQueryWrapper<InpatientOrder>()
                        .eq(InpatientOrder::getStatus, "EXECUTED")
                        .orderByDesc(InpatientOrder::getExecuteTime));
        for (InpatientOrder o : executedOrders) {
            if (!canAccess(nurseId, o.getPatientId())) continue;
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("taskType", "ORDER_COMPLETE");
            t.put("taskId", o.getId());
            t.put("patientId", o.getPatientId());
            t.put("patientName", patientName(o.getPatientId()));
            t.put("bedNo", o.getBedNo());
            t.put("title", "待确认完成医嘱");
            t.put("content", o.getOrderContent());
            t.put("executeTime", o.getExecuteTime());
            t.put("priority", "NORMAL");
            tasks.add(t);
        }

        return tasks;
    }

    /** 护士仪表盘统计 */
    public Map<String, Object> getStats(Long nurseId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        List<Map<String, Object>> scopedTasks = getTasks(nurseId);
        long pending = scopedTasks.stream().filter(t -> "ORDER".equals(t.get("taskType"))).count();
        long executed = scopedTasks.stream().filter(t -> "ORDER_COMPLETE".equals(t.get("taskType"))).count();
        Set<Long> patientIds = scopedTasks.stream().map(t -> Long.valueOf(t.get("patientId").toString()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        long todayNursing = nursingMapper.selectList(new LambdaQueryWrapper<NursingRecord>()
                .ge(NursingRecord::getRecordTime, LocalDate.now().atStartOfDay())).stream()
                .filter(n -> canAccess(nurseId, n.getPatientId())).count();

        stats.put("pendingOrders", pending);
        stats.put("executedOrders", executed);
        stats.put("todayNursing", todayNursing);
        stats.put("inpatients", patientIds.size());
        stats.put("tasks", pending + executed);
        return stats;
    }

    private boolean canAccess(Long actorId, Long patientId) {
        try { inpatientService.ensurePatientAccess(actorId, patientId); return true; }
        catch (BusinessException ex) { return false; }
    }

    /** 患者转诊记录（只读） */
    public List<Map<String, Object>> getReferrals(Long patientId) {
        List<ReferralOrder> list = referralMapper.selectList(
                new LambdaQueryWrapper<ReferralOrder>()
                        .eq(ReferralOrder::getPatientId, patientId)
                        .orderByDesc(ReferralOrder::getCreateTime));
        return list.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("orderNo", r.getOrderNo());
            m.put("referralType", r.getReferralType());
            m.put("status", r.getStatus());
            m.put("reason", r.getReason());
            m.put("diagnosis", r.getDiagnosis());
            m.put("fromDoctorName", userName(r.getFromDoctorId()));
            m.put("toHospitalName", hospitalName(r.getToHospitalId()));
            m.put("createTime", r.getCreateTime());
            return m;
        }).collect(Collectors.toList());
    }

    /** 患者病历授权（只读） */
    public List<Map<String, Object>> getAuthorizations(Long patientId) {
        List<RecordAuthorization> list = authMapper.selectList(
                new LambdaQueryWrapper<RecordAuthorization>()
                        .eq(RecordAuthorization::getPatientId, patientId)
                        .orderByDesc(RecordAuthorization::getCreateTime));
        return list.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("hospitalName", hospitalName(a.getHospitalId()));
            m.put("recordId", a.getRecordId());
            m.put("status", a.getStatus());
            m.put("chainTxHash", a.getChainTxHash());
            m.put("createTime", a.getCreateTime());
            return m;
        }).collect(Collectors.toList());
    }

    private void saveLog(Long userId, String opType, String targetType, Long targetId, String detail) {
        OperationLog log = new OperationLog();
        log.setUserId(userId);
        log.setOperationType(opType);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        logMapper.insert(log);
    }

    private String patientName(Long patientId) {
        Patient p = patientMapper.selectById(patientId);
        if (p == null) return "-";
        User u = userMapper.selectById(p.getUserId());
        return u != null ? u.getRealName() : "-";
    }

    private String userName(Long userId) {
        if (userId == null) return "-";
        User u = userMapper.selectById(userId);
        return u != null ? u.getRealName() : "-";
    }

    private String hospitalName(Long hospitalId) {
        if (hospitalId == null) return "-";
        Hospital h = hospitalMapper.selectById(hospitalId);
        return h != null ? h.getName() : "-";
    }

    private String normalizeStatus(String status) {
        if ("ACTIVE".equals(status)) return "PENDING";
        return status != null ? status : "PENDING";
    }

    private String maskIdCard(String idCard) {
        if (idCard == null || idCard.length() < 8) return idCard;
        return idCard.substring(0, 4) + "**********" + idCard.substring(idCard.length() - 4);
    }
}
