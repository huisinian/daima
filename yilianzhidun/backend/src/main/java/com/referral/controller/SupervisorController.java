package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.SupervisorService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/supervisor")
@RequiredArgsConstructor
@Api(tags = "监管端")
@PreAuthorize("hasRole('SUPERVISOR')")
public class SupervisorController {

    private final SupervisorService supervisorService;

    @GetMapping("/transactions")
    @ApiOperation("查看所有链上交易")
    public Result<?> transactions() {
        return Result.success(supervisorService.getChainTransactions());
    }

    @GetMapping("/logs")
    @ApiOperation("查看操作日志")
    public Result<?> logs() {
        return Result.success(supervisorService.getOperationLogs());
    }

    @GetMapping("/trace/{logId}")
    @ApiOperation("按日志ID快捷溯源")
    public Result<?> trace(@PathVariable Long logId) {
        return Result.success(supervisorService.traceRingSignature(logId));
    }

    // ===== 溯源双人审批 =====

    @PostMapping("/trace-request")
    @ApiOperation("提交溯源申请")
    public Result<?> submitTraceRequest(@RequestBody Map<String, Object> body, Authentication auth) {
        Long applicantId = (Long) auth.getPrincipal();
        Long targetRecordId = Long.valueOf(body.get("targetRecordId").toString());
        String reason = body.get("reason") != null ? body.get("reason").toString() : "";
        return Result.success(supervisorService.submitTraceRequest(applicantId, targetRecordId, reason));
    }

    @GetMapping("/trace-requests")
    @ApiOperation("溯源申请列表")
    public Result<?> traceRequests() {
        return Result.success(supervisorService.getTraceRequests());
    }

    @PostMapping("/trace-request/{id}/approve")
    @ApiOperation("双人交叉审批")
    public Result<?> approve(@PathVariable Long id, Authentication auth) {
        Long approverId = (Long) auth.getPrincipal();
        return Result.success(supervisorService.approveTraceRequest(approverId, id));
    }

    @PostMapping("/trace-request/{id}/execute")
    @ApiOperation("使用临时凭证执行 Trace")
    public Result<?> execute(@PathVariable Long id, Authentication auth) {
        Long supervisorId = (Long) auth.getPrincipal();
        return Result.success(supervisorService.executeTrace(supervisorId, id));
    }

    @PostMapping("/linkability")
    @ApiOperation("可链接性校验(判定是否同一医生)")
    public Result<?> linkability(@RequestBody Map<String, String> body) {
        return Result.success(supervisorService.checkLinkability(body.get("tag1"), body.get("tag2")));
    }

    // ===== 全域用户管理 =====

    @GetMapping("/users")
    @ApiOperation("全域用户列表")
    public Result<?> users() {
        return Result.success(supervisorService.getAllUsers());
    }

    @PostMapping("/users/{id}/toggle")
    @ApiOperation("启用/禁用用户")
    public Result<?> toggleUser(@PathVariable Long id) {
        return Result.success(supervisorService.toggleUser(id));
    }

    // ===== 区块链管理 =====

    @GetMapping("/contracts")
    @ApiOperation("三大智能合约信息")
    public Result<?> contracts() {
        return Result.success(supervisorService.getContracts());
    }

    @PostMapping("/compare-hash")
    @ApiOperation("SM3 哈希一键比对")
    public Result<?> compareHash(@RequestBody Map<String, Object> body) {
        Long recordId = Long.valueOf(body.get("recordId").toString());
        return Result.success(supervisorService.compareHash(recordId));
    }

    @PostMapping("/batch-verify")
    @ApiOperation("批量 TLRS 验签")
    public Result<?> batchVerify() {
        return Result.success(supervisorService.batchVerify());
    }
}
