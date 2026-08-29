package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("referral_status_history")
public class ReferralStatusHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long referralId;
    private String fromStatus;
    private String toStatus;
    private String action;
    private Long operatorId;
    private String operatorRole;
    private String reason;
    private LocalDateTime createTime;
}
