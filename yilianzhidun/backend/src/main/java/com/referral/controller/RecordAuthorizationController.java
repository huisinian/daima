package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.RecordAuthorizationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/authorizations")
@RequiredArgsConstructor
@Api(tags = "病历授权")
@PreAuthorize("hasRole('PATIENT')")
public class RecordAuthorizationController {

    private final RecordAuthorizationService authService;

    @PostMapping("/create")
    @ApiOperation("向指定医院开放病历访问权限")
    public Result<?> create(@RequestBody Map<String, Object> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Long hospitalId = Long.valueOf(body.get("hospitalId").toString());
        Long recordId = body.get("recordId") != null ? Long.valueOf(body.get("recordId").toString()) : null;
        return Result.success(authService.createAuthorization(userId, hospitalId, recordId));
    }

    @PostMapping("/{id}/revoke")
    @ApiOperation("撤销病历授权")
    public Result<?> revoke(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(authService.revokeAuthorization(userId, id));
    }

    @GetMapping("/my")
    @ApiOperation("查询我的授权记录")
    public Result<?> my(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(authService.getMyAuthorizations(userId));
    }
}
