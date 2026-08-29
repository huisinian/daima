package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.dto.ReferralActionDTO;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReferralWorkflowService {
    private final ReferralOrderMapper referralMapper;
    private final ReferralStatusHistoryMapper historyMapper;
    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final OperationLogMapper operationLogMapper;

    private static final Map<String, Transition> TRANSITIONS = new HashMap<>();
    static {
        allow("HOSPITAL_APPROVE", "SUBMITTED", "HOSPITAL_APPROVED", "HOSPITAL_ADMIN");
        allow("DEPARTMENT_APPROVE", "HOSPITAL_APPROVED", "DEPARTMENT_APPROVED", "DEPARTMENT_ADMIN", "HOSPITAL_ADMIN");
        allow("ACCEPT", "DEPARTMENT_APPROVED", "ACCEPTED", "DOCTOR");
        allow("ACCEPT", "REASSIGNED", "ACCEPTED", "DOCTOR");
        allow("START", "ACCEPTED", "IN_EXECUTION", "DOCTOR");
        allow("COMPLETE", "IN_EXECUTION", "COMPLETED", "DOCTOR");
        allow("RETURN", "SUBMITTED", "RETURNED", "HOSPITAL_ADMIN");
        allow("RETURN", "HOSPITAL_APPROVED", "RETURNED", "DEPARTMENT_ADMIN", "HOSPITAL_ADMIN");
        allow("REQUEST_SUPPLEMENT", "SUBMITTED", "SUPPLEMENT_REQUIRED", "HOSPITAL_ADMIN");
        allow("REQUEST_SUPPLEMENT", "HOSPITAL_APPROVED", "SUPPLEMENT_REQUIRED", "DEPARTMENT_ADMIN", "HOSPITAL_ADMIN");
        allow("RESUBMIT", "RETURNED", "SUBMITTED", "DOCTOR");
        allow("RESUBMIT", "SUPPLEMENT_REQUIRED", "SUBMITTED", "DOCTOR");
        allow("REASSIGN", "DEPARTMENT_APPROVED", "REASSIGNED", "HOSPITAL_ADMIN", "DEPARTMENT_ADMIN");
        allow("REASSIGN", "ACCEPTED", "REASSIGNED", "HOSPITAL_ADMIN", "DEPARTMENT_ADMIN");
        allow("CANCEL", "SUBMITTED", "CANCELLED", "DOCTOR", "PATIENT");
        allow("CANCEL", "RETURNED", "CANCELLED", "DOCTOR", "PATIENT");
        allow("CANCEL", "SUPPLEMENT_REQUIRED", "CANCELLED", "DOCTOR", "PATIENT");
        allow("TIMEOUT", "SUBMITTED", "TIMED_OUT", "SUPERVISOR");
        allow("TIMEOUT", "HOSPITAL_APPROVED", "TIMED_OUT", "SUPERVISOR");
        allow("TIMEOUT", "DEPARTMENT_APPROVED", "TIMED_OUT", "SUPERVISOR");
    }

    private static void allow(String action, String from, String to, String... roles) {
        TRANSITIONS.put(action + ":" + from, new Transition(to, new HashSet<>(Arrays.asList(roles))));
    }

    @Transactional
    public ReferralOrder transition(Long actorId, String actorRole, Long orderId, ReferralActionDTO dto) {
        User actor = requireApprovedActor(actorId);
        ReferralOrder order = referralMapper.selectById(orderId);
        if (order == null) throw new BusinessException(404, "Referral not found");

        String action = dto.getAction().trim().toUpperCase(Locale.ROOT);
        Transition transition = TRANSITIONS.get(action + ":" + order.getStatus());
        if (transition == null) throw new BusinessException(409, "Invalid referral state transition");
        if (!transition.roles.contains(actorRole)) throw new BusinessException(403, "Role cannot perform this transition");
        assertDataScope(actor, actorRole, order, action);
        if ((action.equals("RETURN") || action.equals("REQUEST_SUPPLEMENT")) && isBlank(dto.getReason())) {
            throw new BusinessException(400, "Reason is required");
        }
        if (action.equals("REASSIGN") && dto.getToDoctorId() == null && dto.getToHospitalId() == null) {
            throw new BusinessException(400, "Reassignment target is required");
        }

        String oldStatus = order.getStatus();
        order.setStatus(transition.to);
        order.setReturnReason(dto.getReason());
        if (action.equals("ACCEPT")) { order.setToDoctorId(actorId); order.setAcceptedAt(LocalDateTime.now()); order.setQrUsed(1); }
        if (action.equals("COMPLETE")) order.setCompletedAt(LocalDateTime.now());
        if (action.equals("RESUBMIT")) order.setSubmittedAt(LocalDateTime.now());
        if (action.equals("REASSIGN")) {
            if (dto.getToHospitalId() != null) order.setToHospitalId(dto.getToHospitalId());
            order.setToDoctorId(dto.getToDoctorId());
        }
        if (referralMapper.updateById(order) != 1) throw new BusinessException(409, "Referral was changed by another user");
        saveHistory(order.getId(), oldStatus, transition.to, action, actorId, actorRole, dto.getReason());
        saveAudit(order.getId(), actorId, action, oldStatus, transition.to, dto.getReason());
        return order;
    }

    @Transactional
    public ReferralOrder transitionByOrderNo(Long actorId, String actorRole, String orderNo, ReferralActionDTO dto) {
        ReferralOrder order = referralMapper.selectOne(
                new LambdaQueryWrapper<ReferralOrder>().eq(ReferralOrder::getOrderNo, orderNo));
        if (order == null) throw new BusinessException(404, "Referral not found");
        return transition(actorId, actorRole, order.getId(), dto);
    }

    public List<ReferralStatusHistory> history(Long actorId, String role, Long orderId) {
        ReferralOrder order = referralMapper.selectById(orderId);
        if (order == null) throw new BusinessException(404, "Referral not found");
        assertDataScope(requireApprovedActor(actorId), role, order, "VIEW");
        return historyMapper.selectList(new LambdaQueryWrapper<ReferralStatusHistory>()
                .eq(ReferralStatusHistory::getReferralId, orderId)
                .orderByAsc(ReferralStatusHistory::getCreateTime));
    }

    public void recordCreated(ReferralOrder order, Long actorId, String actorRole) {
        saveHistory(order.getId(), null, order.getStatus(), "SUBMIT", actorId, actorRole, order.getReason());
    }

    @Transactional
    public int timeoutExpired(LocalDateTime now) {
        List<ReferralOrder> expired = referralMapper.selectList(new LambdaQueryWrapper<ReferralOrder>()
                .in(ReferralOrder::getStatus, "SUBMITTED", "HOSPITAL_APPROVED", "DEPARTMENT_APPROVED")
                .isNotNull(ReferralOrder::getDeadlineAt)
                .lt(ReferralOrder::getDeadlineAt, now));
        int count = 0;
        for (ReferralOrder order : expired) {
            String oldStatus = order.getStatus();
            order.setStatus("TIMED_OUT");
            if (referralMapper.updateById(order) == 1) {
                saveHistory(order.getId(), oldStatus, "TIMED_OUT", "TIMEOUT", 0L, "SYSTEM", "Processing deadline exceeded");
                count++;
            }
        }
        return count;
    }

    private User requireApprovedActor(Long actorId) {
        User user = userMapper.selectById(actorId);
        if (user == null || !Integer.valueOf(1).equals(user.getEnabled())) throw new BusinessException(401, "User is unavailable");
        if (!"APPROVED".equals(user.getApprovalStatus())) throw new BusinessException(403, "Organization membership is not approved");
        return user;
    }

    private void assertDataScope(User actor, String role, ReferralOrder order, String action) {
        if ("SUPERVISOR".equals(role)) return;
        if ("PATIENT".equals(role)) {
            Patient patient = patientMapper.selectOne(new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, actor.getId()));
            if (patient == null || !patient.getId().equals(order.getPatientId())) throw new BusinessException(403, "Referral is outside patient scope");
            return;
        }
        if ("DOCTOR".equals(role) && "VIEW".equals(action) && actor.getId().equals(order.getFromDoctorId())) return;
        if ("DOCTOR".equals(role) && ("RESUBMIT".equals(action) || "CANCEL".equals(action))) {
            if (!actor.getId().equals(order.getFromDoctorId())) throw new BusinessException(403, "Only the referring doctor may perform this action");
            return;
        }
        if (actor.getHospitalId() == null || !actor.getHospitalId().equals(order.getToHospitalId())) {
            throw new BusinessException(403, "Referral is outside hospital scope");
        }
        if ("DOCTOR".equals(role) && order.getToDoctorId() != null && !actor.getId().equals(order.getToDoctorId())) {
            throw new BusinessException(403, "Referral is assigned to another doctor");
        }
    }

    private void saveHistory(Long id, String from, String to, String action, Long actorId, String role, String reason) {
        ReferralStatusHistory h = new ReferralStatusHistory();
        h.setReferralId(id); h.setFromStatus(from); h.setToStatus(to); h.setAction(action);
        h.setOperatorId(actorId); h.setOperatorRole(role); h.setReason(reason); h.setCreateTime(LocalDateTime.now());
        historyMapper.insert(h);
    }

    private void saveAudit(Long id, Long actorId, String action, String from, String to, String reason) {
        OperationLog log = new OperationLog();
        log.setUserId(actorId); log.setOperationType("REFERRAL_" + action);
        log.setTargetType("REFERRAL_ORDER"); log.setTargetId(id);
        log.setDetail("state=" + from + "->" + to + (isBlank(reason) ? "" : "; reason=" + reason));
        operationLogMapper.insert(log);
    }

    private static boolean isBlank(String value) { return value == null || value.trim().isEmpty(); }
    private static final class Transition {
        private final String to; private final Set<String> roles;
        private Transition(String to, Set<String> roles) { this.to = to; this.roles = roles; }
    }
}
