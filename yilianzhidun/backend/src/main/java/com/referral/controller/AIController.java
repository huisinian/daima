package com.referral.controller;

import com.referral.common.Result;
import com.referral.dto.EmergencyAssessmentDTO;
import com.referral.dto.EmergencyReportDTO;
import com.referral.entity.OperationLog;
import com.referral.mapper.OperationLogMapper;
import com.referral.service.AiServiceClient;
import com.referral.service.BlockchainService;
import com.referral.service.EmergencyAgentService;
import com.referral.util.SM3Util;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Api(tags = "AI助手")
public class AIController {

    private final AiServiceClient aiServiceClient;
    private final OperationLogMapper logMapper;
    private final BlockchainService blockchainService;
    private final EmergencyAgentService emergencyAgentService;

    @GetMapping("/debug")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ApiOperation("调试配置")
    public Result<?> debugConfig() {
        return Result.success(aiServiceClient.getDebugInfo());
    }

    @PostMapping("/qa")
    @ApiOperation("医疗智能问答(支持多轮对话)")
    @SuppressWarnings("unchecked")
    public Result<?> qa(@RequestBody Map<String, Object> body, Authentication auth) {
        Object messages = body.get("messages");
        String answer;
        if (messages instanceof List) {
            answer = aiServiceClient.chat((List<Map<String, String>>) messages);
        } else {
            Object q = body.get("question");
            answer = aiServiceClient.medicalQA(q != null ? q.toString() : "");
        }
        logAiAction(auth, "AI_QA");
        return Result.success(Map.of("answer", answer));
    }

    @PostMapping("/summary")
    @ApiOperation("生成转诊摘要")
    public Result<?> summary(@RequestBody Map<String, String> body, Authentication auth) {
        String content = body.get("content");
        logAiAction(auth, "AI_SUMMARY");
        return Result.success(Map.of("summary", aiServiceClient.generateReferralSummary(content)));
    }

    @PostMapping("/draft")
    @ApiOperation("根据主诉生成标准化病历草稿")
    public Result<?> draft(@RequestBody Map<String, String> body, Authentication auth) {
        String complaint = body.get("complaint");
        logAiAction(auth, "AI_DRAFT");
        return Result.success(Map.of("draft", aiServiceClient.generateMedicalDraft(complaint)));
    }

    @PostMapping("/emergency/analyze")
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR','NURSE')")
    @ApiOperation("AI急救病情分析（辅助分诊）")
    public Result<?> analyzeEmergency(@Valid @RequestBody EmergencyAssessmentDTO dto, Authentication auth) {
        logAiAction(auth, "AI_EMERGENCY_ANALYSIS");
        return Result.success(emergencyAgentService.analyze(dto));
    }

    @PostMapping("/emergency/recommend")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("R-NSGA-III医院推荐与AI解释")
    public Result<?> recommendEmergency(@Valid @RequestBody EmergencyAssessmentDTO dto, Authentication auth) {
        logAiAction(auth, "AI_EMERGENCY_RECOMMEND");
        return Result.success(emergencyAgentService.recommend(dto));
    }

    @PostMapping("/emergency/report")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("生成急救转诊报告草稿")
    public Result<?> emergencyReport(@Valid @RequestBody EmergencyReportDTO dto, Authentication auth) {
        logAiAction(auth, "AI_EMERGENCY_REPORT");
        return Result.success(emergencyAgentService.generateReport(dto));
    }

    @GetMapping("/emergency/cockpit")
    @PreAuthorize("hasAnyRole('DOCTOR','NURSE','HOSPITAL_ADMIN','DEPARTMENT_ADMIN','SUPERVISOR')")
    @ApiOperation("AI急救驾驶舱")
    public Result<?> emergencyCockpit(Authentication auth) {
        return Result.success(emergencyAgentService.cockpit((Long) auth.getPrincipal(), role(auth)));
    }

    /** AI 交互行为生成操作日志并上链, 防止隐私数据泄露 */
    private void logAiAction(Authentication auth, String type) {
        try {
            Long userId = (Long) auth.getPrincipal();
            String txHash = blockchainService.uploadToChain(SM3Util.hash(type + userId + System.currentTimeMillis()), "AI_LOG");
            OperationLog log = new OperationLog();
            log.setUserId(userId);
            log.setOperationType(type);
            log.setTargetType("AI_SERVICE");
            log.setChainTxHash(txHash);
            logMapper.insert(log);
        } catch (Exception ignore) {
        }
    }

    private String role(Authentication auth) {
        return auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
    }
}
