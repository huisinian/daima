package com.referral.config;

import com.referral.entity.Hospital;
import com.referral.entity.MedicalRecord;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DemoCoreDataSeederTest {
    private UserMapper userMapper;
    private PatientMapper patientMapper;
    private HospitalMapper hospitalMapper;
    private MedicalRecordMapper recordMapper;
    private PasswordEncoder passwordEncoder;
    private DemoCoreDataSeeder seeder;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        patientMapper = mock(PatientMapper.class);
        hospitalMapper = mock(HospitalMapper.class);
        recordMapper = mock(MedicalRecordMapper.class);
        passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("123456")).thenReturn("encoded-password");
        seeder = new DemoCoreDataSeeder(
                userMapper, patientMapper, hospitalMapper, recordMapper, passwordEncoder);
    }

    @Test
    void repairsDatabaseWithElevenEncryptedDemoMedicalRecords() {
        User existingPatient = user(1L, "patient1", "PATIENT");
        when(userMapper.selectOne(any())).thenReturn(
                existingPatient, null, null, null, null, null);
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId((long) (10 + user.getUsername().hashCode() & 0x7fffffff));
            return 1;
        }).when(userMapper).insert(any(User.class));

        when(patientMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            Patient patient = invocation.getArgument(0);
            patient.setId(patient.getUserId() + 100L);
            return 1;
        }).when(patientMapper).insert(any(Patient.class));

        when(hospitalMapper.selectList(any())).thenReturn(Collections.emptyList());
        doAnswer(new org.mockito.stubbing.Answer<Integer>() {
            private long id = 201L;
            @Override
            public Integer answer(org.mockito.invocation.InvocationOnMock invocation) {
                Hospital hospital = invocation.getArgument(0);
                hospital.setId(id++);
                return 1;
            }
        }).when(hospitalMapper).insert(any(Hospital.class));

        when(recordMapper.selectCount(any())).thenReturn(0L);

        seeder.seed();

        verify(userMapper, times(5)).insert(any(User.class));
        verify(patientMapper, times(5)).insert(any(Patient.class));
        verify(hospitalMapper, times(2)).insert(any(Hospital.class));
        verify(recordMapper, times(11)).insert(any(MedicalRecord.class));
    }

    @Test
    void leavesCompleteCoreDataUntouched() {
        when(userMapper.selectOne(any())).thenReturn(
                user(1L, "patient1", "PATIENT"),
                user(2L, "patient2", "PATIENT"),
                user(3L, "patient3", "PATIENT"),
                user(4L, "doctor1", "DOCTOR"),
                user(5L, "doctor2", "DOCTOR"),
                user(6L, "supervisor1", "SUPERVISOR"));
        when(patientMapper.selectOne(any())).thenReturn(new Patient());
        when(hospitalMapper.selectList(any())).thenReturn(
                Arrays.asList(hospital(201L), hospital(202L)));
        when(recordMapper.selectCount(any())).thenReturn(5L, 3L, 3L);

        seeder.seed();

        verify(userMapper, never()).insert(any());
        verify(patientMapper, never()).insert(any());
        verify(hospitalMapper, never()).insert(any());
        verify(recordMapper, never()).insert(any());
    }

    private static User user(Long id, String username, String role) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRealName(username);
        user.setRole(role);
        user.setApprovalStatus("APPROVED");
        user.setEnabled(1);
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
