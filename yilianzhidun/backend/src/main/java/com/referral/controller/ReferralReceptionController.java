package com.referral.controller;

import com.referral.common.Result;
import com.referral.dto.ReferralReceptionDTO;
import com.referral.service.ReferralReceptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/referrals")
@RequiredArgsConstructor
public class ReferralReceptionController {
    private final ReferralReceptionService service;

    @PostMapping("/{referralId}/reception")
    @PreAuthorize("hasRole('DOCTOR')")
    public Result<?> confirm(@PathVariable Long referralId, @Valid @RequestBody ReferralReceptionDTO dto,
                             Authentication auth) {
        return Result.success(service.confirm((Long) auth.getPrincipal(), referralId, dto));
    }
}
