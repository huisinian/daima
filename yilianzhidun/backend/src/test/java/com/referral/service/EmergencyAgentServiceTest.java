package com.referral.service;

import com.referral.dto.EmergencyAssessmentDTO;
import com.referral.mapper.ReferralOrderMapper;
import com.referral.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class EmergencyAgentServiceTest {
    private EmergencyAgentService service;

    @BeforeEach
    void setUp() {
        service = new EmergencyAgentService(
                mock(ReferralService.class), mock(AiServiceClient.class),
                mock(ReferralOrderMapper.class), mock(UserMapper.class));
    }

    @Test
    void redFlagMustEscalateWithoutWaitingForLlm() {
        EmergencyAssessmentDTO dto = new EmergencyAssessmentDTO();
        dto.setChiefComplaint("突发胸痛并伴有呼吸困难");
        dto.setSymptoms(Arrays.asList("大汗", "胸闷"));

        Map<String, Object> result = service.analyze(dto);

        assertThat(result.get("triageLevel")).isEqualTo("I");
        assertThat(result.get("call120")).isEqualTo(true);
        @SuppressWarnings("unchecked")
        List<String> redFlags = (List<String>) result.get("redFlags");
        assertThat(redFlags).contains("胸痛", "呼吸困难");
        assertThat(result.get("requiresHumanConfirmation")).isEqualTo(true);
    }

    @Test
    void dangerousVitalsMustEscalateEvenWithoutKeyword() {
        EmergencyAssessmentDTO dto = new EmergencyAssessmentDTO();
        dto.setChiefComplaint("全身乏力");
        Map<String, String> vitals = new HashMap<>();
        vitals.put("spo2", "88%");
        vitals.put("systolicBloodPressure", "76");
        dto.setVitals(vitals);

        Map<String, Object> result = service.analyze(dto);

        assertThat(result.get("triageLevel")).isEqualTo("I");
        assertThat(result.get("call120")).isEqualTo(true);
    }

    @Test
    void routineSymptomsRemainAssistiveAndRequireConfirmation() {
        EmergencyAssessmentDTO dto = new EmergencyAssessmentDTO();
        dto.setChiefComplaint("轻度头晕半小时，意识清楚");

        Map<String, Object> result = service.analyze(dto);

        assertThat(result.get("triageLevel")).isEqualTo("III");
        assertThat(result.get("requiresHumanConfirmation")).isEqualTo(true);
        assertThat(result.get("disclaimer").toString()).contains("不构成诊断");
    }
}
