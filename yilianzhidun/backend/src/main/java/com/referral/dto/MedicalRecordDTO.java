package com.referral.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class MedicalRecordDTO {
    @NotNull(message = "患者ID不能为空")
    private Long patientId;
    @NotBlank(message = "病历类型不能为空")
    private String recordType;
    @NotBlank(message = "病历内容不能为空")
    private String content;
}
