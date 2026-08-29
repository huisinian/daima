package com.referral.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.Map;

@Data
public class EmergencyAssessmentDTO {
    @NotBlank(message = "主诉不能为空")
    @Size(max = 1000, message = "主诉不能超过1000字")
    private String chiefComplaint;
    private List<String> symptoms;
    private Map<String, String> vitals;
    private String emergencyCategory;
    private Double gpsLatitude;
    private Double gpsLongitude;
}
