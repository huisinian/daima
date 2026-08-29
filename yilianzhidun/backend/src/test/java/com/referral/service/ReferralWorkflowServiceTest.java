package com.referral.service;

import com.referral.dto.ReferralActionDTO;
import com.referral.entity.ReferralOrder;
import com.referral.entity.User;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.time.LocalDateTime;
import java.util.Collections;

class ReferralWorkflowServiceTest {
    private ReferralOrderMapper referralMapper;
    private ReferralStatusHistoryMapper historyMapper;
    private UserMapper userMapper;
    private ReferralWorkflowService service;

    @BeforeEach
    void setUp() {
        referralMapper = mock(ReferralOrderMapper.class);
        historyMapper = mock(ReferralStatusHistoryMapper.class);
        userMapper = mock(UserMapper.class);
        service = new ReferralWorkflowService(referralMapper, historyMapper, userMapper,
                mock(PatientMapper.class), mock(OperationLogMapper.class));
    }

    @Test
    void hospitalAdminCanApproveOnlyOwnHospitalReferral() {
        when(userMapper.selectById(10L)).thenReturn(approvedUser(10L, "HOSPITAL_ADMIN", 100L));
        when(referralMapper.selectById(1L)).thenReturn(order(1L, 100L, "SUBMITTED"));
        when(referralMapper.updateById(any())).thenReturn(1);
        ReferralOrder result = service.transition(10L, "HOSPITAL_ADMIN", 1L, action("HOSPITAL_APPROVE"));
        assertEquals("HOSPITAL_APPROVED", result.getStatus());
        verify(historyMapper).insert(any());
    }

    @Test
    void crossHospitalApprovalIsRejected() {
        when(userMapper.selectById(10L)).thenReturn(approvedUser(10L, "HOSPITAL_ADMIN", 200L));
        when(referralMapper.selectById(1L)).thenReturn(order(1L, 100L, "SUBMITTED"));
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.transition(10L, "HOSPITAL_ADMIN", 1L, action("HOSPITAL_APPROVE")));
        assertEquals(403, error.getCode());
        verify(referralMapper, never()).updateById(any());
    }

    @Test
    void illegalTransitionIsRejected() {
        when(userMapper.selectById(10L)).thenReturn(approvedUser(10L, "HOSPITAL_ADMIN", 100L));
        when(referralMapper.selectById(1L)).thenReturn(order(1L, 100L, "COMPLETED"));
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.transition(10L, "HOSPITAL_ADMIN", 1L, action("HOSPITAL_APPROVE")));
        assertEquals(409, error.getCode());
    }

    @Test
    void expiredReferralIsMovedToTimedOut() {
        ReferralOrder expired = order(1L, 100L, "SUBMITTED");
        expired.setDeadlineAt(LocalDateTime.now().minusMinutes(1));
        when(referralMapper.selectList(any())).thenReturn(Collections.singletonList(expired));
        when(referralMapper.updateById(expired)).thenReturn(1);
        assertEquals(1, service.timeoutExpired(LocalDateTime.now()));
        assertEquals("TIMED_OUT", expired.getStatus());
        verify(historyMapper).insert(any());
    }

    @Test
    void fullReferralLifecycleCompletesInStrictOrder() {
        ReferralOrder referral = order(1L, 100L, "SUBMITTED");
        referral.setFromDoctorId(30L);
        when(referralMapper.selectById(1L)).thenReturn(referral);
        when(referralMapper.updateById(any())).thenReturn(1);
        when(userMapper.selectById(10L)).thenReturn(approvedUser(10L, "HOSPITAL_ADMIN", 100L));
        when(userMapper.selectById(20L)).thenReturn(approvedUser(20L, "DEPARTMENT_ADMIN", 100L));
        when(userMapper.selectById(30L)).thenReturn(approvedUser(30L, "DOCTOR", 100L));

        service.transition(10L, "HOSPITAL_ADMIN", 1L, action("HOSPITAL_APPROVE"));
        assertEquals("HOSPITAL_APPROVED", referral.getStatus());
        service.transition(20L, "DEPARTMENT_ADMIN", 1L, action("DEPARTMENT_APPROVE"));
        assertEquals("DEPARTMENT_APPROVED", referral.getStatus());
        service.transition(30L, "DOCTOR", 1L, action("ACCEPT"));
        assertEquals("ACCEPTED", referral.getStatus());
        service.transition(30L, "DOCTOR", 1L, action("START"));
        assertEquals("IN_EXECUTION", referral.getStatus());
        service.transition(30L, "DOCTOR", 1L, action("COMPLETE"));
        assertEquals("COMPLETED", referral.getStatus());
        assertNotNull(referral.getCompletedAt());
        verify(historyMapper, times(5)).insert(any());
    }

    @Test
    void supplementResubmitAndCancelBranchesAreEnforced() {
        ReferralOrder referral = order(1L, 100L, "SUBMITTED"); referral.setFromDoctorId(30L);
        when(referralMapper.selectById(1L)).thenReturn(referral);
        when(referralMapper.updateById(any())).thenReturn(1);
        when(userMapper.selectById(10L)).thenReturn(approvedUser(10L, "HOSPITAL_ADMIN", 100L));
        when(userMapper.selectById(30L)).thenReturn(approvedUser(30L, "DOCTOR", 200L));
        ReferralActionDTO supplement = action("REQUEST_SUPPLEMENT"); supplement.setReason("missing record");
        service.transition(10L, "HOSPITAL_ADMIN", 1L, supplement);
        assertEquals("SUPPLEMENT_REQUIRED", referral.getStatus());
        service.transition(30L, "DOCTOR", 1L, action("RESUBMIT"));
        assertEquals("SUBMITTED", referral.getStatus());
        service.transition(30L, "DOCTOR", 1L, action("CANCEL"));
        assertEquals("CANCELLED", referral.getStatus());
    }

    private static ReferralActionDTO action(String value) {
        ReferralActionDTO dto = new ReferralActionDTO(); dto.setAction(value); return dto;
    }
    private static User approvedUser(Long id, String role, Long hospitalId) {
        User user = new User(); user.setId(id); user.setRole(role); user.setHospitalId(hospitalId);
        user.setApprovalStatus("APPROVED"); user.setEnabled(1); return user;
    }
    private static ReferralOrder order(Long id, Long hospitalId, String status) {
        ReferralOrder order = new ReferralOrder(); order.setId(id); order.setToHospitalId(hospitalId);
        order.setStatus(status); order.setVersion(0L); return order;
    }
}
