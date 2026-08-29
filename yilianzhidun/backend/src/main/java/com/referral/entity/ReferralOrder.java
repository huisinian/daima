package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("referral_order")
public class ReferralOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long fromDoctorId;
    private Long fromHospitalId;
    private Long toDoctorId;
    private Long toHospitalId;
    private Long patientId;
    private Long recordId;
    private String referralType;
    private String status;
    private String reason;
    private String diagnosis;
    private String qrCode;
    private Integer qrUsed;
    private String chainTxHash;
    private Double gpsLatitude;
    private Double gpsLongitude;
    private String emergencyCategory;
    private String recommendHospitals;
    private LocalDateTime submittedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private LocalDateTime deadlineAt;
    private String returnReason;
    @Version
    private Long version;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
