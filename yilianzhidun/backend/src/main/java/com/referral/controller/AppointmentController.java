package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.AppointmentService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@Api(tags = "门诊预约叫号")
@PreAuthorize("hasRole('DOCTOR')")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping("/today")
    @ApiOperation("查看当日预约患者")
    public Result<?> today(Authentication auth) {
        Long doctorId = (Long) auth.getPrincipal();
        return Result.success(appointmentService.getTodayAppointments(doctorId));
    }

    @PostMapping("/{id}/call")
    @ApiOperation("一键叫号")
    public Result<?> call(@PathVariable Long id, Authentication auth) {
        Long doctorId = (Long) auth.getPrincipal();
        return Result.success(appointmentService.call(doctorId, id));
    }

    @PostMapping("/{id}/finish")
    @ApiOperation("完成接诊")
    public Result<?> finish(@PathVariable Long id, Authentication auth) {
        Long doctorId = (Long) auth.getPrincipal();
        return Result.success(appointmentService.finish(doctorId, id));
    }
}
