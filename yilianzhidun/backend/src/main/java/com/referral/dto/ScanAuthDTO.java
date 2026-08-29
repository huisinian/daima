package com.referral.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class ScanAuthDTO {
    @NotBlank(message = "签名数据不能为空")
    private String signature;
    @NotBlank(message = "随机挑战码不能为空")
    private String challenge;
    @NotBlank(message = "患者ID不能为空")
    private String patientId;
}
