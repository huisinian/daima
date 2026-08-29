package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InpatientService {

    private final InpatientOrderMapper orderMapper;
    private final NursingRecordMapper nursingMapper;
    private final PatientMapper patientMapper;
    private final UserMapper userMapper;
    private final ReferralOrderMapper referralMapper;
    private final RecordAuthorizationMapper authorizationMapper;

    /** 住院患者列表(拥有住院医嘱或护理记录的患者) */
    public List<Map<String, Object>> getInpatients(Long actorId) {
        Set<Long> patientIds = new LinkedHashSet<>();
        orderMapper.selectList(null).forEach(o -> patientIds.add(o.getPatientId()));
        nursingMapper.selectList(null).forEach(n -> patientIds.add(n.getPatientId()));

        List<Map<String, Object>> list = new ArrayList<>();
        for (Long pid : patientIds) {
            if (!hasPatientAccess(actorId, pid)) continue;
            Patient p = patientMapper.selectById(pid);
            if (p == null) continue;
            User u = userMapper.selectById(p.getUserId());
            if (u == null || !"PATIENT".equals(u.getRole())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("patientId", pid);
            m.put("patientName", u.getRealName());
            m.put("gender", p.getGender());
            long orderCount = orderMapper.selectCount(
                    new LambdaQueryWrapper<InpatientOrder>().eq(InpatientOrder::getPatientId, pid));
            long nursingCount = nursingMapper.selectCount(
                    new LambdaQueryWrapper<NursingRecord>().eq(NursingRecord::getPatientId, pid));
            m.put("orderCount", orderCount);
            m.put("nursingCount", nursingCount);
            list.add(m);
        }
        return list;
    }

    @Transactional
    public Map<String, Object> createOrder(Long doctorId, Long patientId, String bedNo, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException("医嘱内容不能为空");
        }
        ensurePatientAccess(doctorId, patientId);
        InpatientOrder order = new InpatientOrder();
        order.setPatientId(patientId);
        order.setDoctorId(doctorId);
        order.setBedNo(bedNo);
        order.setOrderContent(content);
        order.setOrderDate(LocalDate.now());
        order.setStatus("PENDING");
        orderMapper.insert(order);
        Map<String, Object> m = new HashMap<>();
        m.put("id", order.getId());
        return m;
    }

    public List<Map<String, Object>> getOrders(Long actorId, Long patientId) {
        ensurePatientAccess(actorId, patientId);
        List<InpatientOrder> list = orderMapper.selectList(
                new LambdaQueryWrapper<InpatientOrder>()
                        .eq(InpatientOrder::getPatientId, patientId)
                        .orderByDesc(InpatientOrder::getCreateTime));
        return list.stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("bedNo", o.getBedNo());
            m.put("orderContent", o.getOrderContent());
            m.put("orderDate", o.getOrderDate());
            m.put("status", normalizeOrderStatus(o.getStatus()));
            m.put("doctorName", userName(o.getDoctorId()));
            m.put("executorName", userName(o.getExecutorId()));
            m.put("executeTime", o.getExecuteTime());
            m.put("createTime", o.getCreateTime());
            return m;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getNursingRecords(Long actorId, Long patientId) {
        ensurePatientAccess(actorId, patientId);
        List<NursingRecord> list = nursingMapper.selectList(
                new LambdaQueryWrapper<NursingRecord>()
                        .eq(NursingRecord::getPatientId, patientId)
                        .orderByDesc(NursingRecord::getRecordTime));
        return list.stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("bedNo", n.getBedNo());
            m.put("content", n.getContent());
            m.put("temperature", n.getTemperature());
            m.put("bloodPressure", n.getBloodPressure());
            m.put("heartRate", n.getHeartRate());
            m.put("nurseName", userName(n.getNurseId()));
            m.put("recordTime", n.getRecordTime());
            return m;
        }).collect(Collectors.toList());
    }

    private String userName(Long userId) {
        if (userId == null) return "-";
        User u = userMapper.selectById(userId);
        return u != null ? u.getRealName() : "-";
    }

    public void ensurePatientAccess(Long actorId, Long patientId) {
        if (!hasPatientAccess(actorId, patientId)) {
            throw new BusinessException(403, "No access to this patient's inpatient data");
        }
    }

    public void ensurePatientUserAccess(Long actorId, Long patientUserId) {
        Patient patient = patientMapper.selectOne(new LambdaQueryWrapper<Patient>()
                .eq(Patient::getUserId, patientUserId));
        if (patient == null) throw new BusinessException(404, "Patient not found");
        ensurePatientAccess(actorId, patient.getId());
    }

    public void ensureOrderAccess(Long actorId, Long orderId) {
        InpatientOrder order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(404, "Order not found");
        ensurePatientAccess(actorId, order.getPatientId());
    }

    private boolean hasPatientAccess(Long actorId, Long patientId) {
        User actor = userMapper.selectById(actorId);
        if (actor == null || actor.getHospitalId() == null) return false;
        Long hospitalId = actor.getHospitalId();
        long referrals = referralMapper.selectCount(new LambdaQueryWrapper<ReferralOrder>()
                .eq(ReferralOrder::getPatientId, patientId)
                .and(q -> q.eq(ReferralOrder::getFromHospitalId, hospitalId)
                        .or().eq(ReferralOrder::getToHospitalId, hospitalId)));
        if (referrals > 0) return true;
        long authorizations = authorizationMapper.selectCount(new LambdaQueryWrapper<RecordAuthorization>()
                .eq(RecordAuthorization::getPatientId, patientId)
                .eq(RecordAuthorization::getHospitalId, hospitalId)
                .eq(RecordAuthorization::getStatus, "ACTIVE"));
        if (authorizations > 0) return true;
        List<InpatientOrder> patientOrders = orderMapper.selectList(new LambdaQueryWrapper<InpatientOrder>()
                .eq(InpatientOrder::getPatientId, patientId));
        for (InpatientOrder order : patientOrders) {
            User doctor = userMapper.selectById(order.getDoctorId());
            if (doctor != null && hospitalId.equals(doctor.getHospitalId())) return true;
        }
        return false;
    }

    /** ACTIVE 为历史数据兼容，统一视为待执行 */
    private String normalizeOrderStatus(String status) {
        if ("ACTIVE".equals(status)) return "PENDING";
        return status != null ? status : "PENDING";
    }
}
