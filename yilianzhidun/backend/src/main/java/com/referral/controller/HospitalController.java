package com.referral.controller;

import com.referral.common.Result;
import com.referral.entity.Hospital;
import com.referral.service.OrganizationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hospitals")
@RequiredArgsConstructor
@Api(tags = "医院管理")
public class HospitalController {

    private final OrganizationService organizationService;

    @GetMapping
    @ApiOperation("获取所有医院列表")
    public Result<List<Hospital>> list(Authentication auth) {
        return Result.success(organizationService.approvedHospitals());
    }
}
