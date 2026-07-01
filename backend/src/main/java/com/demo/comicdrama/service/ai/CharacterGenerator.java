package com.demo.comicdrama.service.ai;

import cn.hutool.json.JSONArray;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * AI 角色生成服务 —— 通过 AiProviderAdapter 调用（支持智谱 / OpenAI 兼容）。
 * 不降级，失败直接报错。
 */
@Service
public class CharacterGenerator {

    private static final Logger log = LoggerFactory.getLogger(CharacterGenerator.class);

    private static final String SYSTEM_PROMPT =
            "你是一个专业的漫剧角色设计师。根据用户提供的故事文本，提取所有角色并生成详细设定。\n" +
            "返回格式必须是纯JSON数组，每个角色包含以下字段：\n" +
            "- name: 角色姓名\n" +
            "- role: 角色定位（主角/配角/反派/导师/恋人/伙伴等）\n" +
            "- gender: 性别（男/女）\n" +
            "- age: 年龄描述（如\"20岁\"、\"60岁\"、\"未知\"）\n" +
            "- appearance: 外貌描述（50字以内）\n" +
            "- personality: 性格描述（30字以内）\n" +
            "- background: 背景故事（80字以内）\n" +
            "- relationships: 与其他角色的关系（30字以内，无则填\"无\"）\n" +
            "- imagePrompt: 用于AI绘画的英文提示词（20个单词以内）\n" +
            "- speechStyle: 说话风格（10字以内，如\"热血坚定\"、\"沉稳睿智\"）\n\n" +
            "只返回JSON数组，不要包含任何其他文字或markdown格式。";

    /**
     * @param storyText  故事文本
     * @param adapter    AI 适配器（已封装限速+重试+多厂商）
     */
    public String generateCharacters(String storyText, AiProviderAdapter adapter) {
        log.info("AI生成角色，厂商={} 模型={} 故事长度={}",
                adapter.getProvider(), adapter.getTextModel(),
                storyText != null ? storyText.length() : 0);

        if (adapter == null) {
            throw new RuntimeException("AI 适配器未配置，请先在右上角设置 API Key");
        }

        try {
            String content = adapter.chat(SYSTEM_PROMPT, storyText, 0.7, 4096);
            content = extractJsonArray(content);
            JSONArray arr = cn.hutool.json.JSONUtil.parseArray(content);
            if (arr == null || arr.isEmpty()) {
                throw new RuntimeException("API 返回了空角色数组");
            }
            log.info("AI角色生成成功: {} 个角色", arr.size());
            return content;
        } catch (Exception e) {
            log.error("角色生成失败", e);
            throw new RuntimeException("角色生成失败: " + e.getMessage(), e);
        }
    }

    private String extractJsonArray(String content) {
        if (content == null || content.isEmpty()) return "[]";
        content = content.trim();
        content = content.replaceAll("^```(?:json)?\\s*", "");
        content = content.replaceAll("\\s*```$", "");
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return content.substring(start, end + 1);
        }
        return content;
    }
}
