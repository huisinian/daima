package com.referral.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class ReferralActionDTO {
    @NotBlank(message = "action is required")
    private String action;
    private String reason;
    private Long toHospitalId;
    private Long toDoctorId;
}
