package com.referral.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.common.Result;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.User;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.UserMapper;
import com.referral.util.SM3Util;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
@Api(tags = "医生端-环签名管理")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorController {

    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final OperationLogMapper logMapper;

    @GetMapping("/ring")
    @ApiOperation("查看本院医生公钥环集合")
    public Result<?> ringSet() {
        List<User> doctors = userMapper.selectList(
                new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR"));
        List<Map<String, Object>> ring = doctors.stream().map(d -> {
            Patient p = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, d.getId()));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("userId", d.getId());
            m.put("name", d.getRealName());
            String pk = p != null ? p.getPublicKey() : null;
            m.put("publicKey", pk);
            m.put("fingerprint", pk != null ? SM3Util.hash(pk).substring(0, 16) : "-");
            return m;
        }).collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ringSize", ring.size());
        result.put("members", ring);
        return Result.success(result);
    }

    @GetMapping("/signatures")
    @ApiOperation("查看本人环签名记录")
    public Result<?> mySignatures(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        List<OperationLog> logs = logMapper.selectList(
                new LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getUserId, userId)
                        .isNotNull(OperationLog::getRingSignature)
                        .orderByDesc(OperationLog::getCreateTime));
        List<Map<String, Object>> data = logs.stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("operationType", l.getOperationType());
            m.put("targetType", l.getTargetType());
            m.put("targetId", l.getTargetId());
            m.put("linkableTag", l.getLinkableTag());
            m.put("chainTxHash", l.getChainTxHash());
            m.put("createTime", l.getCreateTime());
            return m;
        }).collect(Collectors.toList());
        return Result.success(data);
    }
}
