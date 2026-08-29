package com.referral.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.common.Result;
import com.referral.entity.Hospital;
import com.referral.entity.ReferralOrder;
import com.referral.entity.User;
import com.referral.mapper.HospitalMapper;
import com.referral.mapper.MedicalRecordMapper;
import com.referral.mapper.ReferralOrderMapper;
import com.referral.mapper.UserMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Api(tags = "仪表盘")
public class DashboardController {

    private final UserMapper userMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final ReferralOrderMapper referralOrderMapper;
    private final HospitalMapper hospitalMapper;

    @GetMapping("/stats")
    @ApiOperation("获取仪表盘统计数据")
    public Result<Map<String, Object>> getStats(Authentication auth) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("patients", userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getRole, "PATIENT")));
        stats.put("doctors", userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getRole, "DOCTOR")));
        stats.put("records", medicalRecordMapper.selectCount(null));
        stats.put("referrals", referralOrderMapper.selectCount(null));
        stats.put("emergencyReferrals", referralOrderMapper.selectCount(
                new LambdaQueryWrapper<ReferralOrder>().eq(ReferralOrder::getReferralType, "EMERGENCY")));
        return Result.success(stats);
    }

    @GetMapping("/monitor")
    @ApiOperation("转诊监控大屏聚合数据")
    public Result<Map<String, Object>> monitor() {
        Map<String, Object> result = new LinkedHashMap<>();
        List<ReferralOrder> referrals = referralOrderMapper.selectList(null);

        long emergency = referrals.stream().filter(r -> "EMERGENCY".equals(r.getReferralType())).count();
        long normal = referrals.size() - emergency;
        result.put("total", referrals.size());
        result.put("emergency", emergency);
        result.put("normal", normal);

        // 状态分布
        Map<String, Long> statusMap = new LinkedHashMap<>();
        for (ReferralOrder r : referrals) {
            statusMap.merge(r.getStatus() == null ? "UNKNOWN" : r.getStatus(), 1L, Long::sum);
        }
        result.put("statusDistribution", statusMap);

        // 近6个月转诊量
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        LinkedHashMap<String, Long> monthly = new LinkedHashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 5; i >= 0; i--) {
            monthly.put(now.minusMonths(i).format(fmt), 0L);
        }
        for (ReferralOrder r : referrals) {
            if (r.getCreateTime() != null) {
                String key = r.getCreateTime().format(fmt);
                if (monthly.containsKey(key)) {
                    monthly.merge(key, 1L, Long::sum);
                }
            }
        }
        result.put("monthly", monthly);

        // 各医院接诊负载
        List<Hospital> hospitals = hospitalMapper.selectList(null);
        List<Map<String, Object>> hospitalLoad = new ArrayList<>();
        for (Hospital h : hospitals) {
            long load = referrals.stream()
                    .filter(r -> h.getId().equals(r.getToHospitalId())).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", h.getName());
            m.put("referralLoad", load);
            m.put("waitingCount", h.getWaitingCount());
            m.put("cureRate", h.getCureRate());
            m.put("bedAvailable", h.getBedAvailable());
            hospitalLoad.add(m);
        }
        result.put("hospitalLoad", hospitalLoad);

        return Result.success(result);
    }
}
