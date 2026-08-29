package com.referral.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.NursingRecord;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.InpatientOrderMapper;
import com.referral.mapper.NursingRecordMapper;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DemoNurseAuditSeeder {
    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final NursingRecordMapper nursingRecordMapper;
    private final InpatientOrderMapper inpatientOrderMapper;
    private final OperationLogMapper operationLogMapper;

    public void seed() {
        User nurse = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "nurse1"));
        if (nurse == null) {
            log.info("Demo nurse audit skipped because nurse1 is unavailable");
            return;
        }

        List<OperationLog> existing = operationLogMapper.selectList(
                new LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getUserId, nurse.getId())
                        .last("LIMIT 1"));
        if (!existing.isEmpty()) return;

        User patientUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, "patient1"));
        if (patientUser == null) return;
        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, patientUser.getId()));
        if (patient == null) return;

        LocalDateTime now = LocalDateTime.now();
        insert(nurse.getId(), "NURSE_FACE_VERIFY", "PATIENT", patientUser.getId(),
                "协助患者" + displayName(patientUser) + "完成身份核验", now.minusHours(1));

        List<NursingRecord> records = nursingRecordMapper.selectList(
                new LambdaQueryWrapper<NursingRecord>()
                        .eq(NursingRecord::getPatientId, patient.getId())
                        .orderByDesc(NursingRecord::getRecordTime)
                        .last("LIMIT 1"));
        if (!records.isEmpty()) {
            NursingRecord record = records.get(0);
            String bed = record.getBedNo() == null ? "住院患者" : "病床 " + record.getBedNo();
            insert(nurse.getId(), "NURSING_RECORD", "NURSING_RECORD", record.getId(),
                    "记录" + bed + "生命体征与护理情况", now.minusMinutes(35));
        }
        log.info("Seeded traceable nurse1 demo audit records");
    }

    private void insert(Long userId, String operationType, String targetType,
                        Long targetId, String detail, LocalDateTime createTime) {
        OperationLog operationLog = new OperationLog();
        operationLog.setUserId(userId);
        operationLog.setOperationType(operationType);
        operationLog.setTargetType(targetType);
        operationLog.setTargetId(targetId);
        operationLog.setDetail(detail);
        operationLog.setIpAddress("127.0.0.1");
        operationLog.setCreateTime(createTime);
        operationLogMapper.insert(operationLog);
    }

    private String displayName(User user) {
        return user.getRealName() == null || user.getRealName().isBlank()
                ? user.getUsername() : user.getRealName();
    }
}