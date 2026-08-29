package com.referral.service;

import com.referral.dto.ReferralReceptionDTO;
import com.referral.entity.ReferralOrder;
import com.referral.entity.User;
import com.referral.mapper.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReferralReceptionServiceTest {
    @Test
    void outpatientReceptionCreatesAppointmentAndStartsReferral() {
        ReferralOrderMapper referrals = mock(ReferralOrderMapper.class);
        ReferralReceptionMapper receptions = mock(ReferralReceptionMapper.class);
        AppointmentMapper appointments = mock(AppointmentMapper.class);
        UserMapper users = mock(UserMapper.class);
        ReferralWorkflowService workflow = mock(ReferralWorkflowService.class);
        ReferralReceptionService service = new ReferralReceptionService(referrals, receptions, appointments,
                mock(InpatientOrderMapper.class), users, workflow);

        User doctor = new User(); doctor.setId(9L); doctor.setRole("DOCTOR"); doctor.setHospitalId(2L);
        doctor.setApprovalStatus("APPROVED");
        ReferralOrder referral = new ReferralOrder(); referral.setId(5L); referral.setPatientId(3L);
        referral.setToHospitalId(2L); referral.setToDoctorId(9L); referral.setStatus("ACCEPTED");
        when(users.selectById(9L)).thenReturn(doctor);
        when(referrals.selectById(5L)).thenReturn(referral);
        when(receptions.selectCount(any())).thenReturn(0L);
        ReferralReceptionDTO dto = new ReferralReceptionDTO(); dto.setReceptionType("OUTPATIENT");
        dto.setDepartment("Cardiology"); dto.setTimeSlot("09:00");

        assertEquals("OUTPATIENT", service.confirm(9L, 5L, dto).getReceptionType());
        verify(appointments).insert(any());
        verify(workflow).transition(eq(9L), eq("DOCTOR"), eq(5L), any());
    }
}
