package com.referral.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.Map;

@Data
public class EmergencyReportDTO {
    @NotBlank(message = "主诉不能为空")
    @Size(max = 1000, message = "主诉不能超过1000字")
    private String chiefComplaint;
    private String aiAssessment;
    private String selectedHospital;
    private List<String> handoffFacts;
    private Map<String, String> vitals;
}
