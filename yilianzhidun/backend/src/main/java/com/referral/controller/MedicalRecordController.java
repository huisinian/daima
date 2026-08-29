package com.referral.controller;

import com.referral.common.Result;
import com.referral.dto.FaceVerifyDTO;
import com.referral.dto.MedicalRecordDTO;
import com.referral.dto.ScanAuthDTO;
import com.referral.service.MedicalRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/records")
@RequiredArgsConstructor
@Api(tags = "病历管理")
public class MedicalRecordController {

    private final MedicalRecordService recordService;

    @PostMapping("/upload")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("上传病历(医生/患者)")
    public Result<?> upload(@Valid @RequestBody MedicalRecordDTO dto, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(recordService.uploadRecord(userId, dto));
    }

    @PostMapping("/{recordId}/request")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("申请查看病历-第一步:获取挑战码")
    public Result<?> requestView(@PathVariable Long recordId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(recordService.requestViewRecord(userId, recordId));
    }

    @PostMapping("/verify-face")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("第二步:人脸识别验证")
    public Result<?> verifyFace(@RequestParam String sessionId, @Valid @RequestBody FaceVerifyDTO dto,
                                Authentication auth) {
        return Result.success(recordService.verifyFace((Long) auth.getPrincipal(), sessionId, dto));
    }

    @PostMapping("/scan-auth")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("第三步:扫码授权(SM2验签)")
    public Result<?> scanAuth(@RequestParam String sessionId, @Valid @RequestBody ScanAuthDTO dto,
                              Authentication auth) {
        return Result.success(recordService.scanAuthorize((Long) auth.getPrincipal(), sessionId, dto));
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    @ApiOperation("患者查看自己的病历列表")
    public Result<?> patientRecords(@PathVariable Long patientId, Authentication auth) {
        Long currentUserId = (Long) auth.getPrincipal();
        if (!currentUserId.equals(patientId) && !"SUPERVISOR".equals(auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""))) {
            return Result.error(403, "无权查看其他患者的病历");
        }
        return Result.success(recordService.getPatientRecords(patientId));
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('DOCTOR')")
    @ApiOperation("医生查看所有病历列表(加密状态)")
    public Result<?> allRecords(Authentication auth) {
        return Result.success(recordService.getRecordsForDoctor((Long) auth.getPrincipal()));
    }

    @GetMapping("/{recordId}/signature")
    @PreAuthorize("hasAnyRole('DOCTOR','SUPERVISOR')")
    @ApiOperation("查看病历的 TLRS 溯源环签名(完整结构+验签)")
    public Result<?> recordSignature(@PathVariable Long recordId, Authentication auth) {
        String role = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return Result.success(recordService.getRecordSignature((Long) auth.getPrincipal(), role, recordId));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('PATIENT')")
    public Result<?> myRecords(Authentication auth) {
        return Result.success(recordService.getPatientRecordSummaries((Long) auth.getPrincipal()));
    }

    @GetMapping("/{recordId}/content")
    @PreAuthorize("hasRole('PATIENT')")
    @ApiOperation("患者查看本人病历明文")
    public Result<?> viewOwnContent(@PathVariable Long recordId, Authentication auth) {
        return Result.success(recordService.viewOwnRecord((Long) auth.getPrincipal(), recordId));
    }
}
