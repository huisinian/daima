package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("hospital")
public class Hospital {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String level;
    private String specialties;
    private Double latitude;
    private Double longitude;
    private String address;
    private Integer waitingCount;
    private Double cureRate;
    private Integer bedTotal;
    private Integer bedAvailable;
    private String phone;
    private String code;
    private String status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
