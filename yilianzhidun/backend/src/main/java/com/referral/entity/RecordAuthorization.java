package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("record_authorization")
public class RecordAuthorization {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long hospitalId;
    private Long recordId;
    private String status;
    private String chainTxHash;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
