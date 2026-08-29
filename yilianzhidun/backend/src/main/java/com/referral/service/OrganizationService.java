package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.Department;
import com.referral.entity.Hospital;
import com.referral.entity.User;
import com.referral.exception.BusinessException;
import com.referral.mapper.DepartmentMapper;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrganizationService {
    private final HospitalMapper hospitalMapper;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;

    public List<Hospital> approvedHospitals() {
        return hospitalMapper.selectList(new LambdaQueryWrapper<Hospital>().eq(Hospital::getStatus, "APPROVED"));
    }

    public List<Hospital> allHospitals() { return hospitalMapper.selectList(null); }

    @Transactional
    public Hospital createHospital(Hospital hospital) {
        hospital.setId(null);
        hospital.setStatus("PENDING");
        hospitalMapper.insert(hospital);
        return hospital;
    }

    @Transactional
    public Hospital approveHospital(Long hospitalId, boolean approved) {
        Hospital hospital = hospitalMapper.selectById(hospitalId);
        if (hospital == null) throw new BusinessException(404, "Hospital not found");
        hospital.setStatus(approved ? "APPROVED" : "REJECTED");
        hospitalMapper.updateById(hospital);
        return hospital;
    }

    @Transactional
    public Department createDepartment(Long adminId, Department department) {
        User admin = requireHospitalAdmin(adminId);
        department.setId(null);
        department.setHospitalId(admin.getHospitalId());
        department.setStatus("PENDING");
        departmentMapper.insert(department);
        return department;
    }

    @Transactional
    public Department approveDepartment(Long adminId, Long departmentId, boolean approved) {
        User admin = requireHospitalAdmin(adminId);
        Department department = departmentMapper.selectById(departmentId);
        if (department == null) throw new BusinessException(404, "Department not found");
        if (!admin.getHospitalId().equals(department.getHospitalId())) throw new BusinessException(403, "Department is outside hospital scope");
        department.setStatus(approved ? "APPROVED" : "REJECTED");
        departmentMapper.updateById(department);
        return department;
    }

    @Transactional
    public User approveStaff(Long adminId, Long userId, Long departmentId, boolean approved) {
        User admin = requireHospitalAdmin(adminId);
        User staff = userMapper.selectById(userId);
        if (staff == null) throw new BusinessException(404, "Staff not found");
        if (!admin.getHospitalId().equals(staff.getHospitalId())) {
            throw new BusinessException(403, "Staff is outside hospital scope");
        }
        if (departmentId != null) {
            Department department = departmentMapper.selectById(departmentId);
            if (department == null || !admin.getHospitalId().equals(department.getHospitalId()) || !"APPROVED".equals(department.getStatus())) {
                throw new BusinessException(400, "Department is not approved for this hospital");
            }
        }
        staff.setHospitalId(admin.getHospitalId());
        staff.setDepartmentId(departmentId);
        staff.setApprovalStatus(approved ? "APPROVED" : "REJECTED");
        userMapper.updateById(staff);
        return staff;
    }

    @Transactional
    public User assignStaffRole(Long userId, Long hospitalId, String role) {
        if (!Arrays.asList("HOSPITAL_ADMIN", "DEPARTMENT_ADMIN", "DOCTOR", "NURSE").contains(role)) {
            throw new BusinessException(400, "Unsupported organization role");
        }
        User user = userMapper.selectById(userId);
        Hospital hospital = hospitalMapper.selectById(hospitalId);
        if (user == null) throw new BusinessException(404, "User not found");
        if (hospital == null || !"APPROVED".equals(hospital.getStatus())) throw new BusinessException(400, "Hospital is not approved");
        user.setRole(role);
        user.setHospitalId(hospitalId);
        user.setDepartmentId(null);
        user.setApprovalStatus("PENDING");
        userMapper.updateById(user);
        return user;
    }

    public List<User> pendingStaff(Long adminId) {
        User admin = requireHospitalAdmin(adminId);
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getHospitalId, admin.getHospitalId())
                .eq(User::getApprovalStatus, "PENDING"));
    }

    public List<Department> departments(Long hospitalId) {
        return departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                .eq(Department::getHospitalId, hospitalId).eq(Department::getStatus, "APPROVED"));
    }

    public List<Department> allDepartments(Long adminId) {
        User admin = requireHospitalAdmin(adminId);
        return departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                .eq(Department::getHospitalId, admin.getHospitalId()));
    }

    private User requireHospitalAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || !"HOSPITAL_ADMIN".equals(user.getRole()) || user.getHospitalId() == null
                || !"APPROVED".equals(user.getApprovalStatus())) {
            throw new BusinessException(403, "Approved hospital administrator required");
        }
        return user;
    }
}
