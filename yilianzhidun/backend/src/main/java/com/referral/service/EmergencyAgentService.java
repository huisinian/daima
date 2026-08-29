package com.referral.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.referral.dto.EmergencyAssessmentDTO;
import com.referral.dto.EmergencyReportDTO;
import com.referral.dto.ReferralDTO;
import com.referral.entity.ReferralOrder;
import com.referral.entity.User;
import com.referral.mapper.ReferralOrderMapper;
import com.referral.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 急救转诊智能体编排层。只编排既有能力，不替代医生诊断，也不直接改变转诊状态。
 */
@Service
@RequiredArgsConstructor
public class EmergencyAgentService {
    public static final String DISCLAIMER = "AI结果仅用于急救转诊辅助，不构成诊断或治疗意见；医院选择、病历交接和转诊执行必须由有资质医务人员确认。";

    private static final List<String> RED_FLAGS = Arrays.asList(
            "胸痛", "呼吸困难", "意识障碍", "昏迷", "抽搐", "大出血", "偏瘫", "言语不清", "紫绀", "休克");

    private final ReferralService referralService;
    private final AiServiceClient aiServiceClient;
    private final ReferralOrderMapper referralOrderMapper;
    private final UserMapper userMapper;

    public Map<String, Object> analyze(EmergencyAssessmentDTO dto) {
        String combined = normalize(dto.getChiefComplaint()) + " " +
                Optional.ofNullable(dto.getSymptoms()).orElse(Collections.emptyList()).stream()
                        .map(this::normalize).collect(Collectors.joining(" "));
        List<String> matched = RED_FLAGS.stream().filter(combined::contains).collect(Collectors.toList());
        String triageLevel = matched.isEmpty() ? inferTriageFromVitals(dto.getVitals()) : "I";
        boolean call120 = "I".equals(triageLevel) || "II".equals(triageLevel);

        List<String> actions = new ArrayList<>();
        if (call120) {
            actions.add("立即拨打120并保持电话畅通");
            actions.add("避免自行驾车或延误等待AI结果");
        } else {
            actions.add("持续观察生命体征和症状变化");
            actions.add("由医务人员完成进一步分诊评估");
        }
        actions.add("准备既往病史、用药史、过敏史及近期检查资料");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("triageLevel", triageLevel);
        result.put("risk", riskName(triageLevel));
        result.put("redFlags", matched);
        result.put("call120", call120);
        result.put("recommendedActions", actions);
        result.put("departmentHint", departmentHint(combined));
        result.put("requiresHumanConfirmation", true);
        result.put("disclaimer", DISCLAIMER);
        result.put("generatedAt", LocalDateTime.now());
        return result;
    }

    public Map<String, Object> recommend(EmergencyAssessmentDTO dto) {
        ReferralDTO referral = new ReferralDTO();
        referral.setEmergencyCategory(Optional.ofNullable(dto.getEmergencyCategory()).orElse("急诊医学"));
        referral.setGpsLatitude(dto.getGpsLatitude());
        referral.setGpsLongitude(dto.getGpsLongitude());
        Map<String, Object> schedule = referralService.previewRecommend(referral);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> hospitals = (List<Map<String, Object>>) schedule.getOrDefault("recommended", Collections.emptyList());
        List<Map<String, Object>> explained = new ArrayList<>();
        for (Map<String, Object> hospital : hospitals) {
            Map<String, Object> item = new LinkedHashMap<>(hospital);
            item.put("explanation", explainHospital(hospital));
            item.put("decision", "待医生确认");
            explained.add(item);
        }
        schedule.put("recommended", explained);
        schedule.put("algorithm", "R-NSGA-III");
        schedule.put("requiresHumanConfirmation", true);
        schedule.put("disclaimer", DISCLAIMER);
        return schedule;
    }

    public Map<String, Object> generateReport(EmergencyReportDTO dto) {
        String facts = Optional.ofNullable(dto.getHandoffFacts()).orElse(Collections.emptyList())
                .stream().map(this::normalize).collect(Collectors.joining("；"));
        String content = "主诉：" + normalize(dto.getChiefComplaint()) +
                "\n生命体征：" + Optional.ofNullable(dto.getVitals()).orElse(Collections.emptyMap()) +
                "\nAI辅助评估：" + normalize(dto.getAiAssessment()) +
                "\n拟转入医院：" + normalize(dto.getSelectedHospital()) +
                "\n交接要点：" + facts;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("report", aiServiceClient.generateReferralSummary(content));
        result.put("status", "DRAFT_REQUIRES_CLINICIAN_CONFIRMATION");
        result.put("confirmationChecklist", Arrays.asList("核对患者身份", "核对生命体征", "核对用药与过敏史", "确认接收医院和科室", "由医务人员签署"));
        result.put("disclaimer", DISCLAIMER);
        return result;
    }

    public Map<String, Object> cockpit(Long actorId, String role) {
        User actor = userMapper.selectById(actorId);
        List<ReferralOrder> orders;
        if ("SUPERVISOR".equals(role)) {
            orders = referralOrderMapper.selectList(null);
        } else if (actor != null && actor.getHospitalId() != null) {
            orders = referralOrderMapper.selectList(new LambdaQueryWrapper<ReferralOrder>()
                    .and(q -> q.eq(ReferralOrder::getFromHospitalId, actor.getHospitalId())
                            .or().eq(ReferralOrder::getToHospitalId, actor.getHospitalId())));
        } else {
            orders = Collections.emptyList();
        }
        List<ReferralOrder> emergency = orders.stream()
                .filter(o -> "EMERGENCY".equals(o.getReferralType())).collect(Collectors.toList());
        Map<String, Long> stages = emergency.stream().collect(Collectors.groupingBy(
                o -> Optional.ofNullable(o.getStatus()).orElse("UNKNOWN"), LinkedHashMap::new, Collectors.counting()));
        long active = emergency.stream().filter(o -> !Arrays.asList("COMPLETED", "CANCELLED").contains(o.getStatus())).count();
        long timedOut = emergency.stream().filter(o -> "TIMED_OUT".equals(o.getStatus())).count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activeEmergency", active);
        result.put("timedOut", timedOut);
        result.put("completed", stages.getOrDefault("COMPLETED", 0L));
        result.put("stageDistribution", stages);
        result.put("agentStages", Arrays.asList("AI病情分析", "智能推荐医院", "可信病历交接", "转诊追踪"));
        result.put("aiMode", "ASSISTIVE");
        result.put("disclaimer", DISCLAIMER);
        return result;
    }

    private String inferTriageFromVitals(Map<String, String> vitals) {
        if (vitals == null) return "III";
        try {
            double spo2 = Double.parseDouble(vitals.getOrDefault("spo2", "100").replace("%", ""));
            double systolic = Double.parseDouble(vitals.getOrDefault("systolicBloodPressure", "120"));
            if (spo2 < 90 || systolic < 80) return "I";
            if (spo2 < 94 || systolic < 90) return "II";
        } catch (NumberFormatException ignore) {
            return "III";
        }
        return "III";
    }

    private String riskName(String level) {
        if ("I".equals(level)) return "危重";
        if ("II".equals(level)) return "高危";
        return "需尽快评估";
    }

    private String departmentHint(String text) {
        if (text.contains("胸痛") || text.contains("心悸")) return "胸痛中心/心血管急诊";
        if (text.contains("偏瘫") || text.contains("言语不清")) return "卒中中心/神经急诊";
        if (text.contains("外伤") || text.contains("出血")) return "创伤中心/急诊外科";
        if (text.contains("呼吸困难")) return "呼吸急诊/急诊医学科";
        return "急诊医学科";
    }

    private String explainHospital(Map<String, Object> hospital) {
        Object scores = hospital.get("scores");
        return "综合专科匹配、候诊压力、历史救治质量和交通可达性形成候选结果" +
                (scores == null ? "。" : "，多目标评分为 " + scores + "。") + "最终接收能力须由医院人工确认。";
    }

    private String normalize(String value) {
        return value == null ? "未提供" : value.trim().replaceAll("[\\r\\n]+", " ");
    }
}
