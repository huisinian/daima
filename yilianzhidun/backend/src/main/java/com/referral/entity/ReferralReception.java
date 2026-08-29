package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("referral_reception")
public class ReferralReception {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long referralId;
    private String receptionType;
    private Long appointmentId;
    private Long inpatientOrderId;
    private Long confirmedBy;
    private String status;
    private LocalDateTime confirmedAt;
    private LocalDateTime createTime;
}
