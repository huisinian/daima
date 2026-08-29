package com.referral.controller;

import com.referral.common.Result;
import com.referral.dto.ReferralDTO;
import com.referral.dto.ReferralActionDTO;
import com.referral.service.ReferralService;
import com.referral.service.ReferralWorkflowService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/referrals")
@RequiredArgsConstructor
@Api(tags = "转诊管理")
public class ReferralController {

    private final ReferralService referralService;
    private final ReferralWorkflowService workflowService;

    @PostMapping("/create")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("发起转诊")
    public Result<?> create(@Valid @RequestBody ReferralDTO dto, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(referralService.createReferral(userId, dto));
    }

    @PostMapping("/recommend")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("急诊智能推荐预览(R-NSGA-III)")
    public Result<?> recommend(@RequestBody ReferralDTO dto) {
        return Result.success(referralService.previewRecommend(dto));
    }

    @PostMapping("/accept/{orderNo}")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("接收转诊")
    public Result<?> accept(@PathVariable String orderNo, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        ReferralActionDTO dto = new ReferralActionDTO();
        dto.setAction("ACCEPT");
        return Result.success(workflowService.transitionByOrderNo(userId, role(auth), orderNo, dto));
    }

    @GetMapping("/my/{patientId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ApiOperation("患者查看自己的转诊记录")
    public Result<?> myReferrals(@PathVariable Long patientId, Authentication auth) {
        Long currentUserId = (Long) auth.getPrincipal();
        if (!currentUserId.equals(patientId) && !"SUPERVISOR".equals(auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""))) {
            return Result.error(403, "无权查看其他用户的转诊记录");
        }
        return Result.success(referralService.getMyReferrals(patientId));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('DOCTOR','HOSPITAL_ADMIN','DEPARTMENT_ADMIN')")
    @ApiOperation("待接收转诊列表")
    public Result<?> pending(Authentication auth) {
        return Result.success(referralService.getPendingReferrals((Long) auth.getPrincipal()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('PATIENT')")
    public Result<?> myReferrals(Authentication auth) {
        return Result.success(referralService.getMyReferralsByUserId((Long) auth.getPrincipal()));
    }

    @PostMapping("/{orderId}/actions")
    @PreAuthorize("hasAnyRole('DOCTOR','PATIENT','HOSPITAL_ADMIN','DEPARTMENT_ADMIN','SUPERVISOR')")
    public Result<?> transition(@PathVariable Long orderId, @Valid @RequestBody ReferralActionDTO dto,
                                Authentication auth) {
        return Result.success(workflowService.transition((Long) auth.getPrincipal(), role(auth), orderId, dto));
    }

    @GetMapping("/{orderId}/history")
    @PreAuthorize("isAuthenticated()")
    public Result<?> history(@PathVariable Long orderId, Authentication auth) {
        return Result.success(workflowService.history((Long) auth.getPrincipal(), role(auth), orderId));
    }

    private String role(Authentication auth) {
        return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }
}
