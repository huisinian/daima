package com.referral.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.common.Result;
import com.referral.entity.OperationLog;
import com.referral.mapper.OperationLogMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
@Api(tags = "操作日志")
public class LogController {

    private final OperationLogMapper logMapper;

    @GetMapping("/my")
    @ApiOperation("查询本人操作审计日志")
    public Result<?> myLogs(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        List<OperationLog> logs = logMapper.selectList(
                new LambdaQueryWrapper<OperationLog>()
                        .eq(OperationLog::getUserId, userId)
                        .orderByDesc(OperationLog::getCreateTime));
        List<?> data = logs.stream().map(l -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("operationType", l.getOperationType());
            m.put("targetType", l.getTargetType());
            m.put("targetId", l.getTargetId());
            m.put("chainTxHash", l.getChainTxHash());
            m.put("linkableTag", l.getLinkableTag());
            m.put("createTime", l.getCreateTime());
            return m;
        }).collect(Collectors.toList());
        return Result.success(data);
    }
}
