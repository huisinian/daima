package com.referral.controller;

import com.referral.common.Result;
import com.referral.dto.LoginDTO;
import com.referral.dto.RegisterDTO;
import com.referral.service.AuthService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Api(tags = "认证管理")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @ApiOperation("用户登录")
    public Result<?> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    @PostMapping("/register")
    @ApiOperation("患者注册")
    public Result<?> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.success(authService.register(dto));
    }

    @PostMapping("/sign")
    @PreAuthorize("hasRole('PATIENT')")
    @ApiOperation("SM2签名挑战码(患者扫码授权)")
    public Result<?> sign(@RequestBody Map<String, String> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String challenge = body.get("challenge");
        return Result.success(authService.signChallenge(userId, challenge));
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    @ApiOperation("修改登录密码")
    public Result<?> changePassword(@RequestBody Map<String, String> body, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        authService.changePassword(userId, body.get("oldPassword"), body.get("newPassword"));
        return Result.success("密码修改成功");
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public Result<?> logout(@RequestHeader(value = "Authorization", required = false) String authorization,
                            Authentication auth) {
        String token = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7) : null;
        authService.logout((Long) auth.getPrincipal(), token);
        return Result.success("Logged out");
    }
}
