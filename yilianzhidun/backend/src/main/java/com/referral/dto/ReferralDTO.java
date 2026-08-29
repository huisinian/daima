package com.referral.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;

@Data
public class ReferralDTO {
    @NotNull(message = "患者ID不能为空")
    private Long patientId;
    @NotNull(message = "recordId is required")
    private Long recordId;
    @NotNull(message = "接收医院ID不能为空")
    private Long toHospitalId;
    private Long toDoctorId;
    @NotNull(message = "转诊类型不能为空")
    private String referralType;
    private String reason;
    private String diagnosis;
    private Double gpsLatitude;
    private Double gpsLongitude;
    private String emergencyCategory;
}
