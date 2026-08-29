package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("trace_request")
public class TraceRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long applicantId;
    private Long targetRecordId;
    private String reason;
    private String status;
    private Long approver1Id;
    private LocalDateTime approver1Time;
    private Long approver2Id;
    private LocalDateTime approver2Time;
    private String credentialToken;
    private LocalDateTime credentialExpireTime;
    private String tracedDoctor;
    private Long tracedUserId;
    private Integer traceUsed;
    private String linkableTag;
    private String chainTxHash;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
