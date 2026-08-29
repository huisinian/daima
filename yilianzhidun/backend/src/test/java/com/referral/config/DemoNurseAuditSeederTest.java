package com.referral.config;

import com.referral.entity.InpatientOrder;
import com.referral.entity.NursingRecord;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.InpatientOrderMapper;
import com.referral.mapper.NursingRecordMapper;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DemoNurseAuditSeederTest {
    private UserMapper userMapper;
    private PatientMapper patientMapper;
    private NursingRecordMapper nursingRecordMapper;
    private InpatientOrderMapper inpatientOrderMapper;
    private OperationLogMapper operationLogMapper;
    private DemoNurseAuditSeeder seeder;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        patientMapper = mock(PatientMapper.class);
        nursingRecordMapper = mock(NursingRecordMapper.class);
        inpatientOrderMapper = mock(InpatientOrderMapper.class);
        operationLogMapper = mock(OperationLogMapper.class);
        seeder = new DemoNurseAuditSeeder(
                userMapper,
                patientMapper,
                nursingRecordMapper,
                inpatientOrderMapper,
                operationLogMapper);
    }

    @Test
    void seedsTraceableNurseOneAuditEntriesWhenTheDemoAccountHasNoLogs() {
        User nurse = user(9L, "nurse1", "NURSE");
        User patientUser = user(1L, "patient1", "PATIENT");
        Patient patient = new Patient();
        patient.setId(101L);
        patient.setUserId(patientUser.getId());
        NursingRecord nursingRecord = new NursingRecord();
        nursingRecord.setId(301L);
        nursingRecord.setPatientId(patient.getId());
        InpatientOrder order = new InpatientOrder();
        order.setId(401L);
        order.setPatientId(patient.getId());
        order.setStatus("PENDING");

        when(userMapper.selectOne(any())).thenReturn(nurse, patientUser);
        when(patientMapper.selectOne(any())).thenReturn(patient);
        when(nursingRecordMapper.selectList(any())).thenReturn(Collections.singletonList(nursingRecord));
        when(inpatientOrderMapper.selectList(any())).thenReturn(Collections.singletonList(order));
        when(operationLogMapper.selectList(any())).thenReturn(Collections.emptyList());

        seeder.seed();

        ArgumentCaptor<OperationLog> captor = ArgumentCaptor.forClass(OperationLog.class);
        verify(operationLogMapper, times(2)).insert(captor.capture());
        List<OperationLog> logs = captor.getAllValues();
        assertEquals(List.of("NURSE_FACE_VERIFY", "NURSING_RECORD"),
                logs.stream().map(OperationLog::getOperationType).collect(Collectors.toList()));
        assertTrue(logs.stream().allMatch(log -> nurse.getId().equals(log.getUserId())));
        assertEquals(patientUser.getId(), logs.get(0).getTargetId());
        assertEquals(nursingRecord.getId(), logs.get(1).getTargetId());
    }

    @Test
    void doesNotDuplicateExistingDemoNurseAuditEntries() {
        when(userMapper.selectOne(any())).thenReturn(user(9L, "nurse1", "NURSE"));
        when(operationLogMapper.selectList(any())).thenReturn(Collections.singletonList(new OperationLog()));

        seeder.seed();

        verify(operationLogMapper, never()).insert(any());
        verifyNoInteractions(patientMapper, nursingRecordMapper, inpatientOrderMapper);
    }

    private static User user(Long id, String username, String role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(role);
        return user;
    }
}
