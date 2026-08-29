package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.Appointment;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.exception.BusinessException;
import com.referral.mapper.AppointmentMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentMapper appointmentMapper;
    private final PatientMapper patientMapper;
    private final UserMapper userMapper;

    public List<Map<String, Object>> getTodayAppointments(Long doctorId) {
        List<Appointment> list = appointmentMapper.selectList(
                new LambdaQueryWrapper<Appointment>()
                        .eq(Appointment::getDoctorId, doctorId)
                        .orderByAsc(Appointment::getQueueNo));
        return list.stream().map(this::toMap).collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> call(Long doctorId, Long appointmentId) {
        Appointment a = appointmentMapper.selectById(appointmentId);
        if (a == null || !a.getDoctorId().equals(doctorId)) {
            throw new BusinessException("预约不存在");
        }
        if ("DONE".equals(a.getStatus())) {
            throw new BusinessException("该患者已就诊完成");
        }
        // 将其他 CALLED 状态复位为 WAITING(同一时间仅一个叫号)
        List<Appointment> called = appointmentMapper.selectList(
                new LambdaQueryWrapper<Appointment>()
                        .eq(Appointment::getDoctorId, doctorId)
                        .eq(Appointment::getStatus, "CALLED"));
        for (Appointment c : called) {
            c.setStatus("WAITING");
            appointmentMapper.updateById(c);
        }
        a.setStatus("CALLED");
        appointmentMapper.updateById(a);
        return toMap(a);
    }

    @Transactional
    public Map<String, Object> finish(Long doctorId, Long appointmentId) {
        Appointment a = appointmentMapper.selectById(appointmentId);
        if (a == null || !a.getDoctorId().equals(doctorId)) {
            throw new BusinessException("预约不存在");
        }
        a.setStatus("DONE");
        appointmentMapper.updateById(a);
        return toMap(a);
    }

    private Map<String, Object> toMap(Appointment a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("patientId", a.getPatientId());
        m.put("patientName", patientName(a.getPatientId()));
        m.put("dept", a.getDept());
        m.put("appointDate", a.getAppointDate());
        m.put("timeSlot", a.getTimeSlot());
        m.put("queueNo", a.getQueueNo());
        m.put("status", a.getStatus());
        return m;
    }

    private String patientName(Long patientId) {
        Patient p = patientMapper.selectById(patientId);
        if (p == null) return "未知患者";
        User u = userMapper.selectById(p.getUserId());
        return u != null ? u.getRealName() : "未知患者";
    }
}
