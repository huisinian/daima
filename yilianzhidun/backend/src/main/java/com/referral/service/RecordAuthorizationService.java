package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.Hospital;
import com.referral.entity.OperationLog;
import com.referral.entity.Patient;
import com.referral.entity.RecordAuthorization;
import com.referral.exception.BusinessException;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.OperationLogMapper;
import com.referral.mapper.PatientMapper;
import com.referral.mapper.RecordAuthorizationMapper;
import com.referral.util.SM3Util;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecordAuthorizationService {

    private final RecordAuthorizationMapper authMapper;
    private final PatientMapper patientMapper;
    private final HospitalMapper hospitalMapper;
    private final OperationLogMapper logMapper;
    private final BlockchainService blockchainService;

    private Long resolvePatientId(Long userId) {
        Patient p = patientMapper.selectOne(
                new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, userId));
        if (p == null) {
            throw new BusinessException("患者信息不存在");
        }
        return p.getId();
    }

    @Transactional
    public Map<String, Object> createAuthorization(Long userId, Long hospitalId, Long recordId) {
        Long patientId = resolvePatientId(userId);
        Hospital hospital = hospitalMapper.selectById(hospitalId);
        if (hospital == null) {
            throw new BusinessException("医院不存在");
        }

        RecordAuthorization auth = new RecordAuthorization();
        auth.setPatientId(patientId);
        auth.setHospitalId(hospitalId);
        auth.setRecordId(recordId);
        auth.setStatus("ACTIVE");
        String txHash = blockchainService.uploadToChain(
                SM3Util.hash("AUTH:" + patientId + ":" + hospitalId + ":" + recordId), "AUTHORIZATION");
        auth.setChainTxHash(txHash);
        authMapper.insert(auth);

        saveLog(userId, "GRANT_AUTH", auth.getId(), txHash);

        Map<String, Object> result = new HashMap<>();
        result.put("id", auth.getId());
        result.put("chainTxHash", txHash);
        result.put("status", "ACTIVE");
        return result;
    }

    @Transactional
    public Map<String, Object> revokeAuthorization(Long userId, Long authId) {
        Long patientId = resolvePatientId(userId);
        RecordAuthorization auth = authMapper.selectById(authId);
        if (auth == null || !auth.getPatientId().equals(patientId)) {
            throw new BusinessException("授权记录不存在");
        }
        auth.setStatus("REVOKED");
        String txHash = blockchainService.uploadToChain(
                SM3Util.hash("REVOKE:" + authId), "AUTHORIZATION_REVOKE");
        auth.setChainTxHash(txHash);
        authMapper.updateById(auth);

        saveLog(userId, "REVOKE_AUTH", authId, txHash);

        Map<String, Object> result = new HashMap<>();
        result.put("id", authId);
        result.put("chainTxHash", txHash);
        result.put("status", "REVOKED");
        return result;
    }

    public List<Map<String, Object>> getMyAuthorizations(Long userId) {
        Long patientId = resolvePatientId(userId);
        List<RecordAuthorization> list = authMapper.selectList(
                new LambdaQueryWrapper<RecordAuthorization>()
                        .eq(RecordAuthorization::getPatientId, patientId)
                        .orderByDesc(RecordAuthorization::getCreateTime));
        return list.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("hospitalId", a.getHospitalId());
            Hospital h = hospitalMapper.selectById(a.getHospitalId());
            m.put("hospitalName", h != null ? h.getName() : "未知医院");
            m.put("recordId", a.getRecordId());
            m.put("status", a.getStatus());
            m.put("chainTxHash", a.getChainTxHash());
            m.put("createTime", a.getCreateTime());
            return m;
        }).collect(Collectors.toList());
    }

    private void saveLog(Long userId, String opType, Long targetId, String txHash) {
        OperationLog log = new OperationLog();
        log.setUserId(userId);
        log.setOperationType(opType);
        log.setTargetType("RECORD_AUTHORIZATION");
        log.setTargetId(targetId);
        log.setChainTxHash(txHash);
        logMapper.insert(log);
    }
}
