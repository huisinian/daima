package com.referral.controller;

import com.referral.common.Result;
import com.referral.entity.Department;
import com.referral.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/organization")
@RequiredArgsConstructor
public class OrganizationController {
    private final OrganizationService service;

    @GetMapping("/hospitals")
    public Result<?> hospitals() { return Result.success(service.approvedHospitals()); }

    @GetMapping("/hospitals/all")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Result<?> allHospitals() { return Result.success(service.allHospitals()); }

    @PostMapping("/hospitals")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Result<?> createHospital(@RequestBody com.referral.entity.Hospital hospital) {
        return Result.success(service.createHospital(hospital));
    }

    @GetMapping("/hospitals/{hospitalId}/departments")
    public Result<?> departments(@PathVariable Long hospitalId) { return Result.success(service.departments(hospitalId)); }

    @GetMapping("/departments/all")
    @PreAuthorize("hasRole('HOSPITAL_ADMIN')")
    public Result<?> allDepartments(Authentication auth) {
        return Result.success(service.allDepartments((Long) auth.getPrincipal()));
    }

    @PostMapping("/hospitals/{hospitalId}/approval")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Result<?> approveHospital(@PathVariable Long hospitalId, @RequestBody Map<String, Boolean> body) {
        return Result.success(service.approveHospital(hospitalId, Boolean.TRUE.equals(body.get("approved"))));
    }

    @PostMapping("/departments")
    @PreAuthorize("hasRole('HOSPITAL_ADMIN')")
    public Result<?> createDepartment(@RequestBody Department department, Authentication auth) {
        return Result.success(service.createDepartment((Long) auth.getPrincipal(), department));
    }

    @PostMapping("/departments/{departmentId}/approval")
    @PreAuthorize("hasRole('HOSPITAL_ADMIN')")
    public Result<?> approveDepartment(@PathVariable Long departmentId, @RequestBody Map<String, Boolean> body,
                                       Authentication auth) {
        return Result.success(service.approveDepartment((Long) auth.getPrincipal(), departmentId,
                Boolean.TRUE.equals(body.get("approved"))));
    }

    @PostMapping("/staff/{userId}/approval")
    @PreAuthorize("hasRole('HOSPITAL_ADMIN')")
    public Result<?> approveStaff(@PathVariable Long userId, @RequestBody Map<String, Object> body,
                                  Authentication auth) {
        Object department = body.get("departmentId");
        Long departmentId = department == null ? null : Long.valueOf(department.toString());
        return Result.success(service.approveStaff((Long) auth.getPrincipal(), userId, departmentId,
                Boolean.TRUE.equals(body.get("approved"))));
    }

    @PostMapping("/staff/{userId}/assignment")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Result<?> assignStaff(@PathVariable Long userId, @RequestBody Map<String, Object> body) {
        return Result.success(service.assignStaffRole(userId, Long.valueOf(body.get("hospitalId").toString()),
                body.get("role").toString()));
    }

    @GetMapping("/staff/pending")
    @PreAuthorize("hasRole('HOSPITAL_ADMIN')")
    public Result<?> pendingStaff(Authentication auth) {
        return Result.success(service.pendingStaff((Long) auth.getPrincipal()));
    }
}
