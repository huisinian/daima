package com.referral.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import java.time.LocalDate;

@Data
public class ReferralReceptionDTO {
    @NotBlank(message = "receptionType is required")
    private String receptionType;
    private String department;
    private LocalDate appointmentDate;
    private String timeSlot;
    private String bedNo;
    private String initialOrder;
}
