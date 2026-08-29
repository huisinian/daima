package com.referral.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
@Data @TableName("medical_attachment")
public class MedicalAttachment {
 @TableId(type=IdType.AUTO) private Long id;
 private String ownerType; private Long ownerId; private Long patientId; private Long uploaderId;
 private String originalName; private String contentType; private Long plainSize; private String objectKey;
 private String encryptedDataKey; private String iv; private String sm3Hash; private String status;
 @TableField(fill=FieldFill.INSERT) private LocalDateTime createTime;
}
