package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.FaceRecognitionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/face")
@RequiredArgsConstructor
@Api(tags = "人脸识别")
@PreAuthorize("hasRole('PATIENT')")
public class FaceController {

    private final FaceRecognitionService faceService;

    @PostMapping("/register")
    @ApiOperation("注册人脸")
    public Result<?> register(@RequestBody Map<String, String> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String image = body.get("faceImageBase64");
        boolean ok = faceService.registerFace(userId, image);
        return ok ? Result.success("人脸注册成功") : Result.error("人脸注册失败");
    }

    @PostMapping("/verify")
    @ApiOperation("人脸验证(活体检测+比对)")
    public Result<?> verify(@RequestBody Map<String, String> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String image = body.get("faceImageBase64");
        FaceRecognitionService.FaceVerifyResult result = faceService.verifyFace(userId, image);
        if (result.success) {
            return Result.success(Map.of("success", true, "message", result.message, "isLive", result.isLive));
        }
        return Result.error(403, result.message);
    }
}
