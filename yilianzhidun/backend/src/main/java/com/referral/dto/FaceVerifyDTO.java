package com.referral.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;

@Data
public class FaceVerifyDTO {
    @NotNull(message = "用户ID不能为空")
    private Long userId;
    @NotNull(message = "人脸图片数据不能为空")
    private String faceImageBase64;
}
