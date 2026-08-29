package com.referral.config;

import com.referral.entity.Hospital;
import com.referral.entity.MedicalRecord;
import com.referral.entity.Patient;
import com.referral.entity.RecordAuthorization;
import com.referral.entity.ReferralOrder;
import com.referral.entity.User;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.RecordAuthorizationMapper;
import com.referral.mapper.ReferralOrderMapper;
import com.referral.mapper.ReferralStatusHistoryMapper;
import com.referral.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DemoPatientDataSeederTest {
    private UserMapper userMapper;
    private PatientMapper patientMapper;
    private HospitalMapper hospitalMapper;
    private MedicalRecordMapper recordMapper;
    private ReferralOrderMapper referralMapper;
    private ReferralStatusHistoryMapper historyMapper;
    private RecordAuthorizationMapper authorizationMapper;
    private DemoPatientDataSeeder seeder;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        patientMapper = mock(PatientMapper.class);
        hospitalMapper = mock(HospitalMapper.class);
        recordMapper = mock(MedicalRecordMapper.class);
        referralMapper = mock(ReferralOrderMapper.class);
        historyMapper = mock(ReferralStatusHistoryMapper.class);
        authorizationMapper = mock(RecordAuthorizationMapper.class);
        seeder = new DemoPatientDataSeeder(
                userMapper,
                patientMapper,
                hospitalMapper,
                recordMapper,
                referralMapper,
                historyMapper,
                authorizationMapper);
    }

    @Test
    void seedsPatientOneWithReferralHistoryAndAuthorizationWhenMissing() {
        User patientUser = user(1L, "patient1", "PATIENT", null);
        User doctor = user(4L, "doctor1", "DOCTOR", 10L);
        Patient patient = new Patient();
        patient.setId(101L);
        patient.setUserId(patientUser.getId());

        Hospital source = hospital(10L);
        Hospital target = hospital(20L);
        MedicalRecord record = new MedicalRecord();
        record.setId(1001L);
        record.setPatientId(patient.getId());

        when(userMapper.selectOne(any())).thenReturn(patientUser, doctor);
        when(patientMapper.selectOne(any())).thenReturn(patient);
        when(hospitalMapper.selectList(any())).thenReturn(Arrays.asList(source, target));
        when(recordMapper.selectList(any())).thenReturn(Collections.singletonList(record));
        when(referralMapper.selectCount(any())).thenReturn(0L);
        when(authorizationMapper.selectCount(any())).thenReturn(0L);
        doAnswer(invocation -> {
            ReferralOrder order = invocation.getArgument(0);
            order.setId(order.getOrderNo().endsWith("001") ? 501L : 502L);
            return 1;
        }).when(referralMapper).insert(any(ReferralOrder.class));

        seeder.seed();

        verify(referralMapper, times(2)).insert(any(ReferralOrder.class));
        verify(historyMapper, atLeast(2)).insert(any());
        verify(authorizationMapper).insert(any(RecordAuthorization.class));
    }

    @Test
    void doesNotDuplicateExistingPatientDemoData() {
        User patientUser = user(1L, "patient1", "PATIENT", null);
        User doctor = user(4L, "doctor1", "DOCTOR", 10L);
        Patient patient = new Patient();
        patient.setId(101L);
        patient.setUserId(patientUser.getId());

        when(userMapper.selectOne(any())).thenReturn(patientUser, doctor);
        when(patientMapper.selectOne(any())).thenReturn(patient);
        when(hospitalMapper.selectList(any())).thenReturn(Arrays.asList(hospital(10L), hospital(20L)));
        when(recordMapper.selectList(any())).thenReturn(Collections.singletonList(new MedicalRecord()));
        when(referralMapper.selectCount(any())).thenReturn(1L);
        when(authorizationMapper.selectCount(any())).thenReturn(1L);

        seeder.seed();

        verify(referralMapper, never()).insert(any());
        verify(historyMapper, never()).insert(any());
        verify(authorizationMapper, never()).insert(any());
    }

    private static User user(Long id, String username, String role, Long hospitalId) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(role);
        user.setHospitalId(hospitalId);
        user.setEnabled(1);
        user.setApprovalStatus("APPROVED");
        return user;
    }

    private static Hospital hospital(Long id) {
        Hospital hospital = new Hospital();
        hospital.setId(id);
        hospital.setName("Hospital " + id);
        hospital.setStatus("APPROVED");
        return hospital;
    }
}
