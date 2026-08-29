package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("nursing_record")
public class NursingRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long nurseId;
    private String bedNo;
    private String content;
    private String temperature;
    private String bloodPressure;
    private String heartRate;
    private LocalDateTime recordTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
