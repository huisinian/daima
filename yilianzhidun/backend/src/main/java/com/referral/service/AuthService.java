package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.dto.LoginDTO;
import com.referral.dto.RegisterDTO;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.exception.BusinessException;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import com.referral.security.JwtUtil;
import com.referral.security.TokenSessionStore;
import com.referral.util.KeyEncryptionUtil;
import com.referral.util.SM2Util;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenSessionStore tokenSessionStore;

    public Map<String, Object> login(LoginDTO dto) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getEnabled() == 0) {
            throw new BusinessException(403, "账号已被禁用");
        }
        if (!"PATIENT".equals(user.getRole()) && !"APPROVED".equals(user.getApprovalStatus())) {
            throw new BusinessException(403, "Organization membership is not approved");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        tokenSessionStore.activate(jwtUtil.getTokenId(token), user.getId(), jwtUtil.getRemainingTtlMillis(token));

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("role", user.getRole());
        return result;
    }

    @Transactional
    public Map<String, Object> register(RegisterDTO dto) {
        User exist = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (exist != null) {
            throw new BusinessException("用户名已存在");
        }
        if (!dto.getRole().equals("PATIENT")) {
            throw new BusinessException("仅支持患者注册");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setRole(dto.getRole());
        user.setApprovalStatus("APPROVED");
        user.setPhone(dto.getPhone());
        userMapper.insert(user);

        // 生成SM2密钥对
        KeyPair keyPair = SM2Util.generateKeyPair();
        Patient patient = new Patient();
        patient.setUserId(user.getId());
        patient.setPublicKey(SM2Util.publicKeyToString(keyPair.getPublic()));
        // 加密私钥后存储 (KEK加密保护私钥)
        String plainPrivateKey = SM2Util.privateKeyToString(keyPair.getPrivate());
        patient.setPrivateKey(KeyEncryptionUtil.encryptKeyString(plainPrivateKey));
        patientMapper.insert(patient);

        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        return result;
    }

    /**
     * 修改登录密码
     */
    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("新密码长度不能少于6位");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
        tokenSessionStore.revokeAll(userId);
    }

    public void logout(Long userId, String token) {
        if (token != null && jwtUtil.validateToken(token)) {
            tokenSessionStore.revoke(jwtUtil.getTokenId(token), userId);
        }
    }

    /**
     * SM2签名挑战码，用于患者扫码授权
     */
    public Map<String, Object> signChallenge(Long userId, String challenge) {
        if (challenge == null || challenge.trim().isEmpty()) {
            throw new BusinessException("挑战码不能为空");
        }
        challenge = challenge.trim();
        Patient patient = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        if (patient == null) {
            throw new BusinessException("患者信息不存在");
        }
        try {
            // 先解密加密的私钥
            String decryptedPrivateKey = KeyEncryptionUtil.decryptKeyString(patient.getPrivateKey());
            java.security.PrivateKey privateKey = SM2Util.privateKeyFromString(decryptedPrivateKey);
            String signature = SM2Util.sign(challenge, privateKey);

            Map<String, Object> result = new HashMap<>();
            result.put("signature", signature);
            result.put("publicKey", patient.getPublicKey());
            result.put("challenge", challenge);
            return result;
        } catch (Exception e) {
            throw new BusinessException("签名失败: " + e.getMessage());
        }
    }
}
