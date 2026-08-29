package com.referral.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("inpatient_order")
public class InpatientOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long doctorId;
    private String bedNo;
    private String orderContent;
    private LocalDate orderDate;
    private String status;
    private Long executorId;
    private LocalDateTime executeTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
