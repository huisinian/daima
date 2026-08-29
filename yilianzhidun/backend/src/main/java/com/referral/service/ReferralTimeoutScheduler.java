package com.referral.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.time.LocalDateTime;

@Slf4j
@Component
@ConditionalOnProperty(name = "referral.timeout-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class ReferralTimeoutScheduler {
    private final ReferralWorkflowService workflowService;

    @Scheduled(fixedDelayString = "${referral.timeout-scan-ms:60000}")
    public void scan() {
        int count = workflowService.timeoutExpired(LocalDateTime.now());
        if (count > 0) log.info("Marked {} referrals as timed out", count);
    }
}
