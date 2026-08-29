package com.referral.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.Hospital;
import com.referral.entity.MedicalRecord;
import com.referral.entity.Patient;
import com.referral.entity.RecordAuthorization;
import com.referral.entity.ReferralOrder;
import com.referral.entity.ReferralStatusHistory;
import com.referral.entity.User;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.RecordAuthorizationMapper;
import com.referral.mapper.ReferralOrderMapper;
import com.referral.mapper.ReferralStatusHistoryMapper;
import com.referral.mapper.UserMapper;
import com.referral.util.QRCodeUtil;
import com.referral.util.SM3Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DemoPatientDataSeeder {
    private static final String CURRENT_ORDER_NO = "DEMO-PATIENT1-REF-001";
    private static final String HISTORY_ORDER_NO = "DEMO-PATIENT1-REF-002";

    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final HospitalMapper hospitalMapper;
    private final MedicalRecordMapper recordMapper;
    private final ReferralOrderMapper referralMapper;
    private final ReferralStatusHistoryMapper historyMapper;
    private final RecordAuthorizationMapper authorizationMapper;

    public void seed() {
        User patientUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "patient1"));
        User doctor = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "doctor1"));
        if (patientUser == null || doctor == null) {
            log.info("Demo patient workflow skipped because patient1 or doctor1 is unavailable");
            return;
        }

        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, patientUser.getId()));
        List<Hospital> hospitals = hospitalMapper.selectList(
                new LambdaQueryWrapper<Hospital>()
                        .eq(Hospital::getStatus, "APPROVED")
                        .orderByAsc(Hospital::getId));
        if (patient == null || hospitals.isEmpty()) {
            log.info("Demo patient workflow skipped because patient profile or hospitals are unavailable");
            return;
        }

        List<MedicalRecord> records = recordMapper.selectList(
                new LambdaQueryWrapper<MedicalRecord>()
                        .eq(MedicalRecord::getPatientId, patient.getId())
                        .eq(MedicalRecord::getStatus, "ACTIVE")
                        .orderByAsc(MedicalRecord::getId));
        if (records.isEmpty()) {
            log.info("Demo patient workflow skipped because patient1 has no medical records");
            return;
        }

        Hospital sourceHospital = hospitalById(hospitals, doctor.getHospitalId(), hospitals.get(0));
        Hospital targetHospital = hospitals.stream()
                .filter(h -> !h.getId().equals(sourceHospital.getId()))
                .findFirst()
                .orElse(sourceHospital);

        seedReferrals(patient, doctor, sourceHospital, targetHospital, records);
        seedAuthorization(patient, sourceHospital);
    }

    private void seedReferrals(Patient patient, User doctor, Hospital sourceHospital,
                               Hospital targetHospital, List<MedicalRecord> records) {
        long existing = referralMapper.selectCount(
                new LambdaQueryWrapper<ReferralOrder>().eq(ReferralOrder::getPatientId, patient.getId()));
        if (existing > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        ReferralOrder current = referral(
                CURRENT_ORDER_NO,
                patient.getId(),
                doctor.getId(),
                sourceHospital.getId(),
                targetHospital.getId(),
                records.get(0).getId(),
                "EMERGENCY",
                "ACCEPTED",
                "持续胸闷并伴活动后气促，需要心血管专科进一步评估",
                "高血压病史，近期出现胸闷与心电图异常",
                now.minusDays(2),
                now.minusDays(1),
                null);
        current.setToDoctorId(doctor.getId());
        current.setQrUsed(1);
        referralMapper.insert(current);
        history(current.getId(), null, "SUBMITTED", "SUBMIT", doctor.getId(), now.minusDays(2));
        history(current.getId(), "SUBMITTED", "ACCEPTED", "ACCEPT", doctor.getId(), now.minusDays(1));

        MedicalRecord historicalRecord = records.size() > 1 ? records.get(1) : records.get(0);
        ReferralOrder completed = referral(
                HISTORY_ORDER_NO,
                patient.getId(),
                doctor.getId(),
                sourceHospital.getId(),
                targetHospital.getId(),
                historicalRecord.getId(),
                "NORMAL",
                "COMPLETED",
                "既往急诊治疗后进行专科复诊与康复评估",
                "急性期治疗后病情稳定，按计划完成专科复诊",
                now.minusDays(32),
                now.minusDays(31),
                now.minusDays(28));
        completed.setToDoctorId(doctor.getId());
        completed.setQrUsed(1);
        referralMapper.insert(completed);
        history(completed.getId(), null, "SUBMITTED", "SUBMIT", doctor.getId(), now.minusDays(32));
        history(completed.getId(), "SUBMITTED", "ACCEPTED", "ACCEPT", doctor.getId(), now.minusDays(31));
        history(completed.getId(), "ACCEPTED", "COMPLETED", "COMPLETE", doctor.getId(), now.minusDays(28));

        log.info("Seeded patient1 demo referrals and workflow history");
    }

    private ReferralOrder referral(String orderNo, Long patientId, Long doctorId,
                                   Long sourceHospitalId, Long targetHospitalId, Long recordId,
                                   String type, String status, String reason, String diagnosis,
                                   LocalDateTime submittedAt, LocalDateTime acceptedAt,
                                   LocalDateTime completedAt) {
        ReferralOrder order = new ReferralOrder();
        order.setOrderNo(orderNo);
        order.setFromDoctorId(doctorId);
        order.setFromHospitalId(sourceHospitalId);
        order.setToHospitalId(targetHospitalId);
        order.setPatientId(patientId);
        order.setRecordId(recordId);
        order.setReferralType(type);
        order.setStatus(status);
        order.setReason(reason);
        order.setDiagnosis(diagnosis);
        order.setSubmittedAt(submittedAt);
        order.setAcceptedAt(acceptedAt);
        order.setCompletedAt(completedAt);
        order.setDeadlineAt(submittedAt.plusHours(24));
        order.setVersion(0L);
        order.setQrCode(QRCodeUtil.generateBase64("REFERRAL:" + orderNo + ":" + patientId));
        order.setChainTxHash("0x" + SM3Util.hash(orderNo + ":" + patientId).substring(0, 40));
        return order;
    }

    private void history(Long referralId, String from, String to, String action,
                         Long operatorId, LocalDateTime time) {
        ReferralStatusHistory history = new ReferralStatusHistory();
        history.setReferralId(referralId);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setAction(action);
        history.setOperatorId(operatorId);
        history.setOperatorRole("DOCTOR");
        history.setReason("演示流程初始化");
        history.setCreateTime(time);
        historyMapper.insert(history);
    }

    private void seedAuthorization(Patient patient, Hospital hospital) {
        long existing = authorizationMapper.selectCount(
                new LambdaQueryWrapper<RecordAuthorization>()
                        .eq(RecordAuthorization::getPatientId, patient.getId()));
        if (existing > 0) {
            return;
        }

        RecordAuthorization authorization = new RecordAuthorization();
        authorization.setPatientId(patient.getId());
        authorization.setHospitalId(hospital.getId());
        authorization.setRecordId(null);
        authorization.setStatus("ACTIVE");
        authorization.setChainTxHash("0x" + SM3Util.hash(
                "DEMO-AUTH:" + patient.getId() + ":" + hospital.getId()).substring(0, 40));
        authorizationMapper.insert(authorization);
        log.info("Seeded patient1 demo medical-record authorization");
    }

    private Hospital hospitalById(List<Hospital> hospitals, Long id, Hospital fallback) {
        if (id == null) {
            return fallback;
        }
        return hospitals.stream()
                .filter(h -> id.equals(h.getId()))
                .findFirst()
                .orElse(fallback);
    }
}
