package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.entity.*;
import com.referral.exception.BusinessException;
import com.referral.mapper.*;
import com.referral.util.KeyEncryptionUtil;
import com.referral.util.RingSignatureUtil;
import com.referral.util.SM3Util;
import com.referral.util.SM4Util;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupervisorService {

    private final OperationLogMapper logMapper;
    private final MedicalRecordMapper recordMapper;
    private final ReferralOrderMapper referralMapper;
    private final UserMapper userMapper;
    private final PatientMapper patientMapper;
    private final TraceRequestMapper traceRequestMapper;
    private final BlockchainService blockchainService;

    // 溯源接口限流(防 DoS 批量溯源): 每申请人 60 秒内最多 3 次
    private final Map<Long, List<Long>> rateLimiter = new ConcurrentHashMap<>();
    private static final int RATE_LIMIT = 3;
    private static final long RATE_WINDOW_MS = 60_000L;

    // ==================== 链上交易 / 日志 ====================

    public List<Map<String, Object>> getChainTransactions() {
        List<Map<String, Object>> txs = new ArrayList<>();

        List<MedicalRecord> records = recordMapper.selectList(
                new LambdaQueryWrapper<MedicalRecord>().isNotNull(MedicalRecord::getChainTxHash));
        for (MedicalRecord r : records) {
            Map<String, Object> tx = new HashMap<>();
            tx.put("txHash", r.getChainTxHash());
            tx.put("type", "EHR_UPLOAD");
            tx.put("recordId", r.getId());
            tx.put("sm3Hash", r.getSm3Hash());
            tx.put("time", r.getCreateTime());
            txs.add(tx);
        }

        List<ReferralOrder> referrals = referralMapper.selectList(
                new LambdaQueryWrapper<ReferralOrder>().isNotNull(ReferralOrder::getChainTxHash));
        for (ReferralOrder ro : referrals) {
            Map<String, Object> tx = new HashMap<>();
            tx.put("txHash", ro.getChainTxHash());
            tx.put("type", "REFERRAL");
            tx.put("orderNo", ro.getOrderNo());
            tx.put("status", ro.getStatus());
            tx.put("time", ro.getCreateTime());
            txs.add(tx);
        }

        return txs;
    }

    public List<Map<String, Object>> getOperationLogs() {
        List<OperationLog> logs = logMapper.selectList(
                new LambdaQueryWrapper<OperationLog>().orderByDesc(OperationLog::getCreateTime));
        return logs.stream().map(log -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", log.getId());
            m.put("userId", log.getUserId());
            User user = userMapper.selectById(log.getUserId());
            m.put("userName", user != null ? user.getRealName() : "未知");
            m.put("operationType", log.getOperationType());
            m.put("targetType", log.getTargetType());
            m.put("targetId", log.getTargetId());
            m.put("chainTxHash", log.getChainTxHash());
            m.put("linkableTag", log.getLinkableTag());
            m.put("hasRingSignature", log.getRingSignature() != null);
            m.put("createTime", log.getCreateTime());
            return m;
        }).collect(Collectors.toList());
    }

    /** 直接按日志ID溯源(快捷工具, 保留) */
    public Map<String, Object> traceRingSignature(Long logId) {
        OperationLog log = logMapper.selectById(logId);
        if (log == null || log.getRingSignature() == null) {
            throw new BusinessException("该操作无环签名记录");
        }
        String signerFingerprint = RingSignatureUtil.trace(log.getRingSignature(), getDoctorRing());
        User signer = matchSigner(signerFingerprint);

        Map<String, Object> result = new HashMap<>();
        result.put("logId", logId);
        result.put("operationType", log.getOperationType());
        result.put("ringSignature", log.getRingSignature());
        result.put("linkableTag", log.getLinkableTag());
        result.put("tracedDoctor", signer != null ? signer.getRealName() : "溯源失败");
        result.put("tracedUserId", signer != null ? signer.getId() : null);
        return result;
    }

    // ==================== 溯源双人审批 ====================

    @Transactional
    public Map<String, Object> submitTraceRequest(Long applicantId, Long targetRecordId, String reason) {
        checkRateLimit(applicantId);
        MedicalRecord record = recordMapper.selectById(targetRecordId);
        if (record == null) {
            throw new BusinessException("目标病历不存在");
        }
        TraceRequest req = new TraceRequest();
        req.setApplicantId(applicantId);
        req.setTargetRecordId(targetRecordId);
        req.setReason(reason);
        req.setStatus("PENDING");
        req.setTraceUsed(0);
        traceRequestMapper.insert(req);

        Map<String, Object> result = new HashMap<>();
        result.put("id", req.getId());
        result.put("status", "PENDING");
        return result;
    }

    public List<Map<String, Object>> getTraceRequests() {
        List<TraceRequest> list = traceRequestMapper.selectList(
                new LambdaQueryWrapper<TraceRequest>().orderByDesc(TraceRequest::getCreateTime));
        return list.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("applicantName", userName(r.getApplicantId()));
            m.put("targetRecordId", r.getTargetRecordId());
            m.put("reason", r.getReason());
            m.put("status", r.getStatus());
            m.put("approver1", userName(r.getApprover1Id()));
            m.put("approver2", userName(r.getApprover2Id()));
            m.put("credentialExpireTime", r.getCredentialExpireTime());
            m.put("tracedDoctor", r.getTracedDoctor());
            m.put("traceUsed", r.getTraceUsed());
            m.put("chainTxHash", r.getChainTxHash());
            m.put("createTime", r.getCreateTime());
            boolean expired = r.getCredentialExpireTime() != null
                    && r.getCredentialExpireTime().isBefore(LocalDateTime.now());
            m.put("credentialValid", "APPROVED".equals(r.getStatus()) && !expired && r.getTraceUsed() == 0);
            return m;
        }).collect(Collectors.toList());
    }

    /** 双人交叉审批 */
    @Transactional
    public Map<String, Object> approveTraceRequest(Long approverId, Long requestId) {
        TraceRequest req = traceRequestMapper.selectById(requestId);
        if (req == null) {
            throw new BusinessException("溯源申请不存在");
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new BusinessException("该申请状态为" + req.getStatus() + ", 无需重复审批");
        }
        if (approverId.equals(req.getApplicantId())) {
            throw new BusinessException("申请人不能审批自己提交的溯源申请");
        }
        LocalDateTime now = LocalDateTime.now();
        if (req.getApprover1Id() == null) {
            req.setApprover1Id(approverId);
            req.setApprover1Time(now);
            traceRequestMapper.updateById(req);
            Map<String, Object> result = new HashMap<>();
            result.put("status", "PENDING");
            result.put("message", "第一位审批人已通过, 等待第二位交叉审批");
            return result;
        }
        if (approverId.equals(req.getApprover1Id())) {
            throw new BusinessException("需由不同监管人员进行双人交叉审批");
        }
        // 第二位审批通过 -> 生成 5 小时时效临时解密凭证
        req.setApprover2Id(approverId);
        req.setApprover2Time(now);
        req.setStatus("APPROVED");
        req.setCredentialToken(UUID.randomUUID().toString().replace("-", ""));
        req.setCredentialExpireTime(now.plusHours(5));
        traceRequestMapper.updateById(req);

        Map<String, Object> result = new HashMap<>();
        result.put("status", "APPROVED");
        result.put("credentialExpireTime", req.getCredentialExpireTime());
        result.put("message", "双人审批通过, 已生成5小时时效临时解密凭证");
        return result;
    }

    /** 使用临时凭证调用 Trace 函数, 溯源签名医生身份 */
    @Transactional
    public Map<String, Object> executeTrace(Long supervisorId, Long requestId) {
        checkRateLimit(supervisorId);
        TraceRequest req = traceRequestMapper.selectById(requestId);
        if (req == null) {
            throw new BusinessException("溯源申请不存在");
        }
        if (!"APPROVED".equals(req.getStatus())) {
            throw new BusinessException("申请未通过双人审批, 无法溯源");
        }
        if (req.getTraceUsed() != null && req.getTraceUsed() == 1) {
            throw new BusinessException("临时凭证已使用, 单份审批仅可查询单条记录");
        }
        if (req.getCredentialExpireTime() == null || req.getCredentialExpireTime().isBefore(LocalDateTime.now())) {
            req.setStatus("EXPIRED");
            traceRequestMapper.updateById(req);
            throw new BusinessException("临时凭证已过期(5小时时效), 请重新申请");
        }

        // 定位目标病历对应的环签名操作日志
        OperationLog signLog = logMapper.selectOne(
                new LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getTargetType, "MEDICAL_RECORD")
                        .eq(OperationLog::getTargetId, req.getTargetRecordId())
                        .isNotNull(OperationLog::getRingSignature)
                        .orderByDesc(OperationLog::getCreateTime)
                        .last("limit 1"));
        if (signLog == null) {
            throw new BusinessException("该病历无可溯源的 TLRS 环签名");
        }

        // 使用监管陷门执行 Trace
        String fingerprint = RingSignatureUtil.trace(signLog.getRingSignature(), getDoctorRing());
        User signer = matchSigner(fingerprint);

        // 全流程上链存证 + 记录可链接标签
        String linkableTag = RingSignatureUtil.extractLinkableTag(signLog.getRingSignature());
        String chainData = "TRACE:" + requestId + ":" + req.getTargetRecordId() + ":"
                + req.getApplicantId() + ":" + req.getApprover1Id() + ":" + req.getApprover2Id();
        String txHash = blockchainService.uploadToChain(SM3Util.hash(chainData), "TRACE");

        req.setTracedDoctor(signer != null ? signer.getRealName() : "溯源失败");
        req.setTracedUserId(signer != null ? signer.getId() : null);
        req.setLinkableTag(linkableTag);
        req.setChainTxHash(txHash);
        req.setTraceUsed(1);
        traceRequestMapper.updateById(req);

        // 溯源操作本身写入审计日志
        OperationLog auditLog = new OperationLog();
        auditLog.setUserId(supervisorId);
        auditLog.setOperationType("TRACE_EXECUTE");
        auditLog.setTargetType("MEDICAL_RECORD");
        auditLog.setTargetId(req.getTargetRecordId());
        auditLog.setChainTxHash(txHash);
        auditLog.setLinkableTag(linkableTag);
        logMapper.insert(auditLog);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("requestId", requestId);
        result.put("targetRecordId", req.getTargetRecordId());
        result.put("tracedDoctor", req.getTracedDoctor());
        result.put("tracedUserId", req.getTracedUserId());
        result.put("linkableTag", linkableTag);
        result.put("chainTxHash", txHash);
        return result;
    }

    // ==================== 可链接性校验工具 ====================

    public Map<String, Object> checkLinkability(String tag1, String tag2) {
        boolean same = RingSignatureUtil.isSameTag(tag1, tag2);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tag1", tag1);
        result.put("tag2", tag2);
        result.put("sameSigner", same);
        result.put("message", same ? "两组签名标签一致, 判定为同一医生操作" : "两组签名标签不同, 非同一医生");
        return result;
    }

    // ==================== 全域用户管理 ====================

    public List<Map<String, Object>> getAllUsers() {
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>().orderByAsc(User::getId));
        return users.stream().map(u -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("realName", u.getRealName());
            m.put("role", u.getRole());
            m.put("phone", u.getPhone());
            m.put("enabled", u.getEnabled());
            Patient p = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, u.getId()));
            m.put("hasKeyPair", p != null && p.getPublicKey() != null);
            m.put("publicKeyFingerprint", p != null && p.getPublicKey() != null
                    ? SM3Util.hash(p.getPublicKey()).substring(0, 16) : null);
            return m;
        }).collect(Collectors.toList());
    }

    @Transactional
    public Map<String, Object> toggleUser(Long userId) {
        User u = userMapper.selectById(userId);
        if (u == null) {
            throw new BusinessException("用户不存在");
        }
        u.setEnabled(u.getEnabled() != null && u.getEnabled() == 1 ? 0 : 1);
        userMapper.updateById(u);
        Map<String, Object> result = new HashMap<>();
        result.put("id", userId);
        result.put("enabled", u.getEnabled());
        return result;
    }

    // ==================== 区块链管理 ====================

    public List<Map<String, Object>> getContracts() {
        List<Map<String, Object>> contracts = new ArrayList<>();

        long ehrCount = recordMapper.selectCount(
                new LambdaQueryWrapper<MedicalRecord>().isNotNull(MedicalRecord::getChainTxHash));
        contracts.add(contract("EHRStorage.sol", "存储病历 SM3 哈希", ehrCount,
                "0x" + SM3Util.hash("EHRStorage").substring(0, 40)));

        long refCount = referralMapper.selectCount(
                new LambdaQueryWrapper<ReferralOrder>().isNotNull(ReferralOrder::getChainTxHash));
        contracts.add(contract("ReferralContract.sol", "记录转诊状态流转", refCount,
                "0x" + SM3Util.hash("ReferralContract").substring(0, 40)));

        long logCount = logMapper.selectCount(
                new LambdaQueryWrapper<OperationLog>().isNotNull(OperationLog::getChainTxHash));
        contracts.add(contract("OperationLogContract.sol", "存储 TLRS 签名与操作流水", logCount,
                "0x" + SM3Util.hash("OperationLogContract").substring(0, 40)));

        return contracts;
    }

    private Map<String, Object> contract(String name, String desc, long txCount, String address) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("description", desc);
        m.put("txCount", txCount);
        m.put("address", address);
        m.put("status", "DEPLOYED");
        return m;
    }

    /** SM3 哈希一键比对: 重算病历明文哈希与存证哈希是否一致 */
    public Map<String, Object> compareHash(Long recordId) {
        MedicalRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException("病历不存在");
        }
        String recomputed;
        try {
            byte[] sm4Key = KeyEncryptionUtil.decryptKey(record.getSm4Key());
            byte[] iv = Hex.decode(record.getIv());
            String plaintext = SM4Util.decrypt(record.getEncryptedContent(), sm4Key, iv);
            recomputed = SM3Util.hash(plaintext);
        } catch (Exception e) {
            recomputed = "解密失败";
        }
        boolean match = record.getSm3Hash() != null && record.getSm3Hash().equals(recomputed);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("recordId", recordId);
        result.put("storedHash", record.getSm3Hash());
        result.put("recomputedHash", recomputed);
        result.put("chainTxHash", record.getChainTxHash());
        result.put("match", match);
        result.put("message", match ? "哈希一致, 数据完整未被篡改" : "哈希不一致, 数据疑似被篡改!");
        return result;
    }

    /** 批量 TLRS 验签 */
    public Map<String, Object> batchVerify() {
        List<OperationLog> logs = logMapper.selectList(
                new LambdaQueryWrapper<OperationLog>().isNotNull(OperationLog::getRingSignature));
        List<Map<String, Object>> details = new ArrayList<>();
        int valid = 0;
        for (OperationLog l : logs) {
            boolean ok = RingSignatureUtil.tlrVerify(l.getRingSignature());
            if (ok) valid++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("logId", l.getId());
            m.put("operationType", l.getOperationType());
            m.put("linkableTag", l.getLinkableTag());
            m.put("valid", ok);
            details.add(m);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", logs.size());
        result.put("valid", valid);
        result.put("invalid", logs.size() - valid);
        result.put("details", details);
        return result;
    }

    // ==================== 内部工具 ====================

    private void checkRateLimit(Long userId) {
        long now = System.currentTimeMillis();
        rateLimiter.compute(userId, (k, v) -> {
            List<Long> list = v == null ? new ArrayList<>() : new ArrayList<>(v);
            list.removeIf(t -> now - t > RATE_WINDOW_MS);
            list.add(now);
            return list;
        });
        if (rateLimiter.get(userId).size() > RATE_LIMIT) {
            throw new BusinessException(429, "溯源请求过于频繁, 已触发限流(防批量 DoS 溯源)");
        }
    }

    private List<String> getDoctorRing() {
        return userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR"))
                .stream()
                .map(u -> {
                    Patient p = patientMapper.selectOne(
                            new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, u.getId()));
                    return p != null && p.getPublicKey() != null ? p.getPublicKey() : "UNKNOWN";
                })
                .collect(Collectors.toList());
    }

    private User matchSigner(String fingerprint) {
        if (fingerprint == null) return null;
        for (User u : userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR"))) {
            Patient p = patientMapper.selectOne(
                    new LambdaQueryWrapper<Patient>().eq(Patient::getUserId, u.getId()));
            if (p != null && p.getPublicKey() != null) {
                String fp = SM3Util.hash(p.getPublicKey()).substring(0, 16);
                if (fingerprint.equals(fp)) {
                    return u;
                }
            }
        }
        return null;
    }

    private String userName(Long userId) {
        if (userId == null) return null;
        User u = userMapper.selectById(userId);
        return u != null ? u.getRealName() : null;
    }
}
