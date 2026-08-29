package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.InpatientService;
import com.referral.service.NurseService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/nurse")
@RequiredArgsConstructor
@Api(tags = "护士工作台")
@PreAuthorize("hasRole('NURSE')")
public class NurseController {

    private final NurseService nurseService;
    private final InpatientService inpatientService;

    @GetMapping("/stats")
    @ApiOperation("护士仪表盘统计")
    public Result<?> stats(Authentication auth) {
        return Result.success(nurseService.getStats((Long) auth.getPrincipal()));
    }

    @GetMapping("/tasks")
    @ApiOperation("今日任务清单")
    public Result<?> tasks(Authentication auth) {
        return Result.success(nurseService.getTasks((Long) auth.getPrincipal()));
    }

    @GetMapping("/patient/lookup")
    @ApiOperation("患者身份查询")
    public Result<?> lookup(@RequestParam(required = false) String idCard,
                            @RequestParam(required = false) Long patientId, Authentication auth) {
        Map<String, Object> result = nurseService.lookupPatient(idCard, patientId);
        inpatientService.ensurePatientAccess((Long) auth.getPrincipal(),
                Long.valueOf(result.get("patientId").toString()));
        return Result.success(result);
    }

    @PostMapping("/verify-face")
    @ApiOperation("协助患者人脸核验")
    public Result<?> verifyFace(@RequestBody Map<String, Object> body, Authentication auth) {
        Long nurseId = (Long) auth.getPrincipal();
        Long patientUserId = Long.valueOf(body.get("patientUserId").toString());
        inpatientService.ensurePatientUserAccess(nurseId, patientUserId);
        String image = body.get("faceImageBase64") != null
                ? body.get("faceImageBase64").toString()
                : body.get("faceImage") != null ? body.get("faceImage").toString() : null;
        return Result.success(nurseService.verifyPatientFace(nurseId, patientUserId, image));
    }

    @GetMapping("/inpatients")
    @ApiOperation("住院患者列表")
    public Result<?> inpatients(Authentication auth) {
        return Result.success(inpatientService.getInpatients((Long) auth.getPrincipal()));
    }

    @GetMapping("/orders/{patientId}")
    @ApiOperation("查看患者医嘱")
    public Result<?> orders(@PathVariable Long patientId, Authentication auth) {
        return Result.success(inpatientService.getOrders((Long) auth.getPrincipal(), patientId));
    }

    @GetMapping("/nursing/{patientId}")
    @ApiOperation("查看护理记录")
    public Result<?> nursing(@PathVariable Long patientId, Authentication auth) {
        return Result.success(inpatientService.getNursingRecords((Long) auth.getPrincipal(), patientId));
    }

    @PostMapping("/nursing")
    @ApiOperation("录入护理记录")
    public Result<?> createNursing(@RequestBody Map<String, Object> body, Authentication auth) {
        Long nurseId = (Long) auth.getPrincipal();
        Long patientId = Long.valueOf(body.get("patientId").toString());
        inpatientService.ensurePatientAccess(nurseId, patientId);
        String bedNo = body.get("bedNo") != null ? body.get("bedNo").toString() : null;
        String content = body.get("content") != null ? body.get("content").toString() : null;
        String temperature = body.get("temperature") != null ? body.get("temperature").toString() : null;
        String bloodPressure = body.get("bloodPressure") != null ? body.get("bloodPressure").toString() : null;
        String heartRate = body.get("heartRate") != null ? body.get("heartRate").toString() : null;
        return Result.success(nurseService.createNursingRecord(
                nurseId, patientId, bedNo, content, temperature, bloodPressure, heartRate));
    }

    @PutMapping("/order/{orderId}/execute")
    @ApiOperation("执行医嘱")
    public Result<?> executeOrder(@PathVariable Long orderId, Authentication auth) {
        Long nurseId = (Long) auth.getPrincipal();
        inpatientService.ensureOrderAccess(nurseId, orderId);
        return Result.success(nurseService.executeOrder(nurseId, orderId));
    }

    @PutMapping("/order/{orderId}/complete")
    @ApiOperation("完成医嘱")
    public Result<?> completeOrder(@PathVariable Long orderId, Authentication auth) {
        Long nurseId = (Long) auth.getPrincipal();
        inpatientService.ensureOrderAccess(nurseId, orderId);
        return Result.success(nurseService.completeOrder(nurseId, orderId));
    }

    @GetMapping("/referrals/{patientId}")
    @ApiOperation("患者转诊记录(只读)")
    public Result<?> referrals(@PathVariable Long patientId, Authentication auth) {
        inpatientService.ensurePatientAccess((Long) auth.getPrincipal(), patientId);
        return Result.success(nurseService.getReferrals(patientId));
    }

    @GetMapping("/authorizations/{patientId}")
    @ApiOperation("患者病历授权(只读)")
    public Result<?> authorizations(@PathVariable Long patientId, Authentication auth) {
        inpatientService.ensurePatientAccess((Long) auth.getPrincipal(), patientId);
        return Result.success(nurseService.getAuthorizations(patientId));
    }
}
