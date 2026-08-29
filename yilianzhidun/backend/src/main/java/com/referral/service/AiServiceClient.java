package com.referral.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class AiServiceClient {

    @Value("${ai-service.mock-enabled:false}")
    private boolean mockEnabled;

    @Value("${ai-service.deepseek.api-key:}")
    private String deepseekApiKey;

    @Value("${ai-service.deepseek.base-url:https://api.deepseek.com}")
    private String deepseekBaseUrl;

    @Value("${ai-service.deepseek.model:deepseek-chat}")
    private String deepseekModel;

    private static final String MEDICAL_SYSTEM_PROMPT =
            "你是一位专业的医疗助手，请用中文简洁、分点回答医疗相关问题。" +
            "涉及诊断或用药时需提醒以线下专科医生意见为准；如不确定请明确说明。";

    private final RestTemplate restTemplate;

    public AiServiceClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(60000);
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * 医疗智能问答(单轮)
     */
    public String medicalQA(String question) {
        try {
            if (useRealLlm()) {
                return callDeepSeek(MEDICAL_SYSTEM_PROMPT, question, 1024);
            }
        } catch (Exception e) {
            log.warn("DeepSeek调用失败，使用智能回答: {}", e.getMessage());
        }
        // 使用智能Mock回答（用于演示）
        return mockMedicalQA(question);
    }

    /**
     * 医疗智能问答(多轮对话)
     * @param history 对话历史,每项含 role(user/assistant) 与 content,按时间顺序
     */
    public String chat(List<Map<String, String>> history) {
        if (history == null || history.isEmpty()) {
            return "请输入您的问题。";
        }
        try {
            if (useRealLlm()) {
                return callDeepSeek(history, 1024);
            }
        } catch (Exception e) {
            log.warn("DeepSeek调用失败，使用智能回答: {}", e.getMessage());
        }
        // 使用智能Mock回答（用于演示）
        String lastUserMessage = lastUserMessage(history);
        return mockMedicalQA(lastUserMessage);
    }

    private String lastUserMessage(List<Map<String, String>> history) {
        for (int i = history.size() - 1; i >= 0; i--) {
            if ("user".equals(history.get(i).get("role"))) {
                return history.get(i).get("content");
            }
        }
        return history.get(history.size() - 1).get("content");
    }

    /**
     * 生成转诊摘要
     */
    public String generateReferralSummary(String medicalContent) {
        try {
            if (useRealLlm()) {
                return callDeepSeek(
                        "你是一位医疗文书专家，请根据病历内容生成简洁规范的转诊摘要(200字以内)，突出主诉、关键检查结果与转诊建议。",
                        "请根据以下病历生成转诊摘要：\n" + medicalContent, 512);
            }
        } catch (Exception e) {
            log.warn("DeepSeek摘要调用失败，使用智能摘要: {}", e.getMessage());
        }
        // 智能Mock摘要
        return mockSummary(medicalContent);
    }

    /**
     * 根据患者主诉生成标准化病历草稿
     */
    public String generateMedicalDraft(String complaint) {
        try {
            if (useRealLlm()) {
                return callDeepSeek(
                        "你是一位资深临床医生, 请根据患者主诉生成结构化电子病历草稿, 使用如下小节: " +
                                "【主诉】【现病史】【既往史】【体格检查】【初步诊断】【处理建议】, 内容专业、简洁。",
                        "患者主诉: " + complaint, 800);
            }
        } catch (Exception e) {
            log.warn("DeepSeek病历草稿调用失败, 使用智能草稿: {}", e.getMessage());
        }
        return mockDraft(complaint);
    }

    /**
     * 紧急转诊医院推荐(加权评分法, 保留作为备用/对照; 主流程已改用 R-NSGA-III)
     */
    public List<Map<String, Object>> recommendHospitals(List<Map<String, Object>> hospitals,
                                                         String emergencyCategory,
                                                         double lat, double lng) {
        return weightedScoringRecommend(hospitals, emergencyCategory, lat, lng);
    }

    public Map<String, Object> getDebugInfo() {
        return Map.of(
                "mockEnabled", mockEnabled,
                "credentialConfigured", deepseekApiKey != null && !deepseekApiKey.trim().isEmpty(),
                "baseUrl", deepseekBaseUrl,
                "model", deepseekModel,
                "useRealLlmResult", useRealLlm()
        );
    }

    private boolean useRealLlm() {
        boolean isMockDisabled = !mockEnabled;
        boolean hasApiKey = deepseekApiKey != null && !deepseekApiKey.trim().isEmpty() && !deepseekApiKey.trim().startsWith("sk-xxx");
        log.debug("AI provider readiness: mockEnabled={}, configured={}", mockEnabled, hasApiKey);
        return isMockDisabled && hasApiKey;
    }

    /**
     * 调用 DeepSeek (system + 单轮 user)
     */
    private String callDeepSeek(String systemPrompt, String userPrompt, int maxTokens) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", userPrompt));
        return callDeepSeek(messages, maxTokens);
    }

    /**
     * 调用 DeepSeek (OpenAI 兼容 /chat/completions),传入完整 messages
     */
    @SuppressWarnings("unchecked")
    private String callDeepSeek(List<Map<String, String>> messages, int maxTokens) {
        log.info("=== 调用DeepSeek API ===");
        log.info("API地址: {}", deepseekBaseUrl);
        log.info("Model: {}", deepseekModel);
        log.info("是否使用真实LLM: {}", useRealLlm());

        if (!useRealLlm()) {
            log.warn("未启用真实LLM或API Key为空，使用Mock模式");
            log.warn("当前配置: mockEnabled={}, apiKey.isEmpty={}", mockEnabled, deepseekApiKey == null || deepseekApiKey.trim().isEmpty());
            throw new IllegalStateException("未配置DeepSeek API Key，无法使用真实模型");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(deepseekApiKey);

            Map<String, Object> reqBody = new HashMap<>();
            reqBody.put("model", deepseekModel);
            reqBody.put("messages", messages);
            reqBody.put("max_tokens", maxTokens);
            reqBody.put("temperature", 0.7);
            reqBody.put("stream", false);

            log.info("请求Message条数: {}", messages.size());
            log.debug("AI请求消息条数: {}", messages.size());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(reqBody, headers);
            Map<String, Object> resp = restTemplate.postForObject(
                    deepseekBaseUrl + "/chat/completions", entity, Map.class);

            log.info("API响应状态: {}", resp != null ? "成功" : "空响应");

            if (resp == null || resp.get("choices") == null) {
                throw new IllegalStateException("DeepSeek返回为空");
            }
            List<Map<String, Object>> choices = (List<Map<String, Object>>) resp.get("choices");
            if (choices.isEmpty()) {
                throw new IllegalStateException("DeepSeek无返回内容");
            }
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String content = (String) message.get("content");
            log.info("成功获取回复，长度: {} 字符", content != null ? content.length() : 0);
            return content != null ? content.trim() : "";
        } catch (Exception e) {
            log.error("DeepSeek API调用失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    private List<Map<String, Object>> weightedScoringRecommend(List<Map<String, Object>> hospitals,
                                                                String emergencyCategory,
                                                                double lat, double lng) {
        for (Map<String, Object> h : hospitals) {
            double score = 0;
            // 专科匹配(模拟)
            Object specs = h.get("specialties");
            if (specs != null && specs.toString().contains(emergencyCategory)) {
                score += 0.3 * 100;
            }
            // 候诊人数(越少越好)
            Object waiting = h.get("waitingCount");
            if (waiting != null) {
                double w = Double.parseDouble(waiting.toString());
                score += 0.2 * Math.max(0, 100 - w);
            }
            // 治愈率
            Object cureRate = h.get("cureRate");
            if (cureRate != null) {
                score += 0.3 * Double.parseDouble(cureRate.toString()) * 100;
            }
            // 距离(越近越好)
            Object hl = h.get("latitude");
            Object ho = h.get("longitude");
            if (hl != null && ho != null) {
                double dist = Math.sqrt(
                        Math.pow(Double.parseDouble(hl.toString()) - lat, 2) +
                                Math.pow(Double.parseDouble(ho.toString()) - lng, 2)) * 111000;
                score += 0.2 * Math.max(0, 100 - dist / 1000);
            }
            h.put("score", Math.round(score * 100.0) / 100.0);
        }
        hospitals.sort((a, b) -> Double.compare(
                (Double) b.get("score"), (Double) a.get("score")));
        return hospitals.size() > 3 ? hospitals.subList(0, 3) : hospitals;
    }

    private String mockMedicalQA(String question) {
        // 改进的Mock回答，更像真实AI
        if (question.contains("高血压") || question.contains("血压")) {
            return "高血压患者日常注意事项：\n\n" +
                    "📌 **饮食控制**\n" +
                    "- 每日食盐摄入量不超过6克\n" +
                    "- 减少腌制食品、酱菜、加工肉类摄入\n" +
                    "- 增加新鲜蔬菜、水果、全谷物摄入\n\n" +
                    "📌 **生活方式**\n" +
                    "- 每周至少150分钟中等强度有氧运动\n" +
                    "- 戒烟限酒，控制体重在正常范围\n" +
                    "- 保证充足睡眠，避免熬夜\n\n" +
                    "📌 **用药与监测**\n" +
                    "- 遵医嘱规律服药，不可自行停药或减量\n" +
                    "- 每日定时监测血压并记录\n\n" +
                    "⚠️ 温馨提示：以上建议仅供参考，具体诊疗方案请遵医嘱。";
        }
        if (question.contains("糖尿病") || question.contains("血糖")) {
            return "糖尿病管理建议：\n\n" +
                    "📌 **饮食管理**\n" +
                    "- 控制碳水化合物总摄入量，优先选择低升糖指数食物\n" +
                    "- 定时定量进餐，避免暴饮暴食\n" +
                    "- 增加膳食纤维摄入，每日蔬菜不少于500克\n\n" +
                    "📌 **血糖监测**\n" +
                    "- 每日监测空腹及餐后2小时血糖\n" +
                    "- 定期检测糖化血红蛋白(HbA1c)\n\n" +
                    "📌 **运动建议**\n" +
                    "- 餐后1小时进行适量有氧运动\n" +
                    "- 避免空腹运动防止低血糖\n\n" +
                    "⚠️ 温馨提示：如有不适请及时就医，以上建议仅供参考。";
        }
        if (question.contains("感冒") || question.contains("发烧") || question.contains("发热")) {
            return "感冒发烧居家护理建议：\n\n" +
                    "📌 **发热处理**\n" +
                    "- 体温38.5℃以下优先物理降温（温水擦浴）\n" +
                    "- 超过38.5℃可服用退烧药，注意用药间隔\n" +
                    "- 多饮水，防止脱水\n\n" +
                    "📌 **居家护理**\n" +
                    "- 保证充足休息，避免劳累\n" +
                    "- 清淡饮食，易消化食物为主\n" +
                    "- 保持室内空气流通\n\n" +
                    "📌 **就医指征**\n" +
                    "- 持续高热超过3天\n" +
                    "- 伴有剧烈咳嗽、呼吸困难\n" +
                    "- 出现意识改变或其他严重症状\n\n" +
                    "⚠️ 温馨提示：如症状加重请及时就医。";
        }
        if (question.contains("你好") || question.contains("hi") || question.contains("hello")) {
            return "您好！我是您的智能医疗助手 👋\n\n" +
                    "我可以为您提供以下服务：\n" +
                    "• 常见疾病健康咨询\n" +
                    "• 用药指导建议\n" +
                    "• 就诊前准备建议\n" +
                    "• 医疗报告简要解读\n\n" +
                    "请问有什么可以帮助您的吗？\n\n" +
                    "⚠️ 免责声明：本AI提供的建议仅供参考，不能替代专业医生的诊断和治疗。";
        }

        // 默认回答
        return "关于「" + question + "」的健康建议：\n\n" +
                "📌 建议您：\n" +
                "1. 保持良好的生活习惯，规律作息\n" +
                "2. 均衡饮食，保证营养摄入\n" +
                "3. 适度运动，增强体质\n" +
                "4. 保持良好心态\n\n" +
                "📌 如您有具体症状，建议：\n" +
                "- 记录症状出现时间、频率及程度\n" +
                "- 携带相关检查报告到医院专科就诊\n" +
                "- 遵医嘱进行检查和治疗\n\n" +
                "⚠️ 温馨提示：本建议仅供参考，具体诊疗方案请以专业医生意见为准。";
    }

    private String mockDraft(String complaint) {
        return "【主诉】" + complaint + "\n" +
                "【现病史】患者自述上述症状, 起病情况及演变需进一步问诊补充。\n" +
                "【既往史】无特殊, 待核实。\n" +
                "【体格检查】一般情况可, 生命体征平稳(具体数值待测量)。\n" +
                "【初步诊断】结合主诉, 考虑相关系统疾病, 待辅助检查明确。\n" +
                "【处理建议】1. 完善相关检查; 2. 对症支持治疗; 3. 必要时专科会诊或转诊。\n" +
                "(本草稿由 AI 生成, 仅供医生参考, 最终以医生诊断为准)";
    }

    private String mockSummary(String content) {
        String brief = content.length() > 80 ? content.substring(0, 80) : content;
        return "【转诊摘要】\n" +
                "患者经初步评估，目前主要情况：" + brief + "...\n\n" +
                "📋 转诊建议：\n" +
                "1. 建议转至相关专科进一步诊治\n" +
                "2. 完善相关辅助检查\n" +
                "3. 注意监测病情变化\n" +
                "4. 不适随诊";
    }
}
