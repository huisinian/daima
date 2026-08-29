package com.referral.service;

import com.referral.dto.MedicalRecordDTO;
import com.referral.dto.FaceVerifyDTO;
import com.referral.entity.MedicalRecord;
import com.referral.entity.User;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MedicalRecordAccessControlTest {

    @Test
    void doctorOnlySeesRecordsWithinTreatmentRelationship() {
        MedicalRecordMapper records = mock(MedicalRecordMapper.class);
        UserMapper users = mock(UserMapper.class);
        RecordAuthorizationMapper authorizations = mock(RecordAuthorizationMapper.class);
        ReferralOrderMapper referrals = mock(ReferralOrderMapper.class);
        AppointmentMapper appointments = mock(AppointmentMapper.class);
        MedicalRecord own = record(1L, 10L, 7L);
        MedicalRecord foreign = record(2L, 20L, 8L);
        when(records.selectList(null)).thenReturn(List.of(own, foreign));
        when(users.selectById(7L)).thenReturn(approvedDoctor(7L, 3L));
        when(authorizations.selectCount(any())).thenReturn(0L);

        MedicalRecordService service = service(records, users, authorizations, referrals, appointments);

        List<java.util.Map<String, Object>> visible = service.getRecordsForDoctor(7L);
        assertEquals(1, visible.size());
        assertEquals(1L, visible.get(0).get("id"));
    }

    @Test
    void uploadForUnrelatedPatientIsRejected() {
        MedicalRecordMapper records = mock(MedicalRecordMapper.class);
        UserMapper users = mock(UserMapper.class);
        RecordAuthorizationMapper authorizations = mock(RecordAuthorizationMapper.class);
        ReferralOrderMapper referrals = mock(ReferralOrderMapper.class);
        AppointmentMapper appointments = mock(AppointmentMapper.class);
        when(users.selectById(7L)).thenReturn(approvedDoctor(7L, 3L));
        when(authorizations.selectCount(any())).thenReturn(0L);
        when(referrals.selectCount(any())).thenReturn(0L);
        when(appointments.selectCount(any())).thenReturn(0L);
        MedicalRecordDTO dto = new MedicalRecordDTO();
        dto.setPatientId(99L); dto.setRecordType("OUTPATIENT"); dto.setContent("test");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service(records, users, authorizations, referrals, appointments).uploadRecord(7L, dto));
        assertEquals(403, ex.getCode());
        verify(records, never()).insert(any());
    }

    @Test
    void authorizationSessionCannotBeUsedByAnotherDoctor() {
        MedicalRecordMapper records = mock(MedicalRecordMapper.class);
        UserMapper users = mock(UserMapper.class);
        MedicalRecord record = record(1L, 10L, 7L);
        when(records.selectById(1L)).thenReturn(record);
        MedicalRecordService service = service(records, users, mock(RecordAuthorizationMapper.class),
                mock(ReferralOrderMapper.class), mock(AppointmentMapper.class));
        String sessionId = service.requestViewRecord(7L, 1L).get("sessionId").toString();

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.verifyFace(8L, sessionId, new FaceVerifyDTO()));
        assertEquals(403, ex.getCode());
    }

    private MedicalRecordService service(MedicalRecordMapper records, UserMapper users,
                                         RecordAuthorizationMapper authorizations,
                                         ReferralOrderMapper referrals, AppointmentMapper appointments) {
        return new MedicalRecordService(records, mock(PatientMapper.class), mock(OperationLogMapper.class), users,
                authorizations, referrals, appointments, mock(BlockchainService.class), mock(FaceRecognitionService.class));
    }

    private MedicalRecord record(Long id, Long patientId, Long doctorId) {
        MedicalRecord r = new MedicalRecord(); r.setId(id); r.setPatientId(patientId); r.setDoctorId(doctorId);
        r.setRecordType("OUTPATIENT"); r.setStatus("ACTIVE"); return r;
    }

    private User approvedDoctor(Long id, Long hospitalId) {
        User u = new User(); u.setId(id); u.setRole("DOCTOR"); u.setHospitalId(hospitalId);
        u.setApprovalStatus("APPROVED"); return u;
    }
}
