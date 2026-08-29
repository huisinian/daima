package com.referral.service;

import com.referral.entity.Department;
import com.referral.entity.User;
import com.referral.exception.BusinessException;
import com.referral.mapper.DepartmentMapper;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrganizationAccessControlTest {
    private DepartmentMapper departments;
    private UserMapper users;
    private OrganizationService service;

    @BeforeEach
    void setUp() {
        departments = mock(DepartmentMapper.class); users = mock(UserMapper.class);
        service = new OrganizationService(mock(HospitalMapper.class), departments, users);
    }

    @Test
    void crossHospitalDepartmentApprovalIsRejected() {
        when(users.selectById(1L)).thenReturn(admin(1L, 10L));
        Department foreign = new Department(); foreign.setId(7L); foreign.setHospitalId(20L); foreign.setStatus("PENDING");
        when(departments.selectById(7L)).thenReturn(foreign);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.approveDepartment(1L, 7L, true));
        assertEquals(403, ex.getCode()); verify(departments, never()).updateById(any());
    }

    @Test
    void unassignedOrForeignStaffCannotBeClaimedByHospitalAdmin() {
        when(users.selectById(1L)).thenReturn(admin(1L, 10L));
        User unassigned = new User(); unassigned.setId(2L); unassigned.setRole("DOCTOR");
        when(users.selectById(2L)).thenReturn(unassigned);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.approveStaff(1L, 2L, null, true));
        assertEquals(403, ex.getCode()); verify(users, never()).updateById(unassigned);
    }

    @Test
    void ownHospitalStaffCanBeApprovedIntoApprovedDepartment() {
        when(users.selectById(1L)).thenReturn(admin(1L, 10L));
        User staff = new User(); staff.setId(2L); staff.setRole("DOCTOR"); staff.setHospitalId(10L);
        when(users.selectById(2L)).thenReturn(staff);
        Department own = new Department(); own.setId(7L); own.setHospitalId(10L); own.setStatus("APPROVED");
        when(departments.selectById(7L)).thenReturn(own);
        assertEquals("APPROVED", service.approveStaff(1L, 2L, 7L, true).getApprovalStatus());
        verify(users).updateById(staff);
    }

    private User admin(Long id, Long hospitalId) {
        User u = new User(); u.setId(id); u.setRole("HOSPITAL_ADMIN"); u.setHospitalId(hospitalId);
        u.setApprovalStatus("APPROVED"); u.setEnabled(1); return u;
    }
}
