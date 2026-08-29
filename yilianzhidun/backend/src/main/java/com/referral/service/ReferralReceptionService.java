package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.dto.ReferralActionDTO;
import com.referral.dto.ReferralReceptionDTO;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReferralReceptionService {
    private final ReferralOrderMapper referralMapper;
    private final ReferralReceptionMapper receptionMapper;
    private final AppointmentMapper appointmentMapper;
    private final InpatientOrderMapper inpatientOrderMapper;
    private final UserMapper userMapper;
    private final ReferralWorkflowService workflowService;

    @Transactional
    public ReferralReception confirm(Long doctorId, Long referralId, ReferralReceptionDTO dto) {
        User doctor = userMapper.selectById(doctorId);
        ReferralOrder referral = referralMapper.selectById(referralId);
        if (doctor == null || !"DOCTOR".equals(doctor.getRole()) || !"APPROVED".equals(doctor.getApprovalStatus())) {
            throw new BusinessException(403, "Approved doctor required");
        }
        if (referral == null) throw new BusinessException(404, "Referral not found");
        if (!"ACCEPTED".equals(referral.getStatus())) throw new BusinessException(409, "Referral must be accepted first");
        if (!doctor.getHospitalId().equals(referral.getToHospitalId())
                || (referral.getToDoctorId() != null && !doctorId.equals(referral.getToDoctorId()))) {
            throw new BusinessException(403, "Referral is outside doctor scope");
        }
        if (receptionMapper.selectCount(new LambdaQueryWrapper<ReferralReception>()
                .eq(ReferralReception::getReferralId, referralId)) > 0) {
            throw new BusinessException(409, "Referral reception already confirmed");
        }

        String type = dto.getReceptionType().toUpperCase(Locale.ROOT);
        ReferralReception reception = new ReferralReception();
        reception.setReferralId(referralId); reception.setReceptionType(type);
        reception.setConfirmedBy(doctorId); reception.setConfirmedAt(LocalDateTime.now());
        reception.setStatus("CONFIRMED"); reception.setCreateTime(LocalDateTime.now());

        if ("OUTPATIENT".equals(type)) {
            Appointment appointment = new Appointment();
            appointment.setPatientId(referral.getPatientId()); appointment.setDoctorId(doctorId);
            appointment.setHospitalId(referral.getToHospitalId()); appointment.setDept(dto.getDepartment());
            appointment.setAppointDate(dto.getAppointmentDate() == null ? LocalDate.now() : dto.getAppointmentDate());
            appointment.setTimeSlot(dto.getTimeSlot()); appointment.setQueueNo(0); appointment.setStatus("WAITING");
            appointmentMapper.insert(appointment); reception.setAppointmentId(appointment.getId());
        } else if ("INPATIENT".equals(type)) {
            if (dto.getBedNo() == null || dto.getBedNo().trim().isEmpty()) throw new BusinessException(400, "bedNo is required");
            InpatientOrder order = new InpatientOrder();
            order.setPatientId(referral.getPatientId()); order.setDoctorId(doctorId); order.setBedNo(dto.getBedNo());
            order.setOrderContent(dto.getInitialOrder() == null ? "Referral admission pending medical orders" : dto.getInitialOrder());
            order.setOrderDate(LocalDate.now()); order.setStatus("PENDING");
            inpatientOrderMapper.insert(order); reception.setInpatientOrderId(order.getId());
        } else {
            throw new BusinessException(400, "receptionType must be OUTPATIENT or INPATIENT");
        }
        receptionMapper.insert(reception);
        ReferralActionDTO action = new ReferralActionDTO(); action.setAction("START");
        workflowService.transition(doctorId, "DOCTOR", referralId, action);
        return reception;
    }
}
