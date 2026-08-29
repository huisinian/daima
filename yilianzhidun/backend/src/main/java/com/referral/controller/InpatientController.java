package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.InpatientService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/inpatient")
@RequiredArgsConstructor
@Api(tags = "住院管理")
@PreAuthorize("hasAnyRole('DOCTOR','NURSE')")
public class InpatientController {

    private final InpatientService inpatientService;

    @GetMapping("/list")
    @ApiOperation("住院患者列表")
    public Result<?> list(Authentication auth) {
        return Result.success(inpatientService.getInpatients((Long) auth.getPrincipal()));
    }

    @PostMapping("/order")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("开具住院医嘱")
    public Result<?> createOrder(@RequestBody Map<String, Object> body, Authentication auth) {
        Long doctorId = (Long) auth.getPrincipal();
        Long patientId = Long.valueOf(body.get("patientId").toString());
        String bedNo = body.get("bedNo") != null ? body.get("bedNo").toString() : null;
        String content = body.get("content") != null ? body.get("content").toString() : null;
        return Result.success(inpatientService.createOrder(doctorId, patientId, bedNo, content));
    }

    @GetMapping("/orders/{patientId}")
    @ApiOperation("查看住院医嘱")
    public Result<?> orders(@PathVariable Long patientId, Authentication auth) {
        return Result.success(inpatientService.getOrders((Long) auth.getPrincipal(), patientId));
    }

    @GetMapping("/nursing/{patientId}")
    @ApiOperation("查看护理记录")
    public Result<?> nursing(@PathVariable Long patientId, Authentication auth) {
        return Result.success(inpatientService.getNursingRecords((Long) auth.getPrincipal(), patientId));
    }
}
