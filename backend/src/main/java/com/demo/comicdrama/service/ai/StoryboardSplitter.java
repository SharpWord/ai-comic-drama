package com.demo.comicdrama.service.ai;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * AI 分镜拆分服务 —— 通过 AiProviderAdapter 调用（支持智谱 / OpenAI 兼容）。
 * 不降级，失败直接报错。
 */
@Service
public class StoryboardSplitter {

    private static final Logger log = LoggerFactory.getLogger(StoryboardSplitter.class);

    private static final String SYSTEM_PROMPT =
            "你是一个专业的漫剧编剧。根据用户提供的故事文本和角色列表，将故事拆分为分镜脚本。\n" +
            "每个分镜代表一个画面或一个关键情节节点，包含角色对白和画面描述。\n" +
            "返回格式必须是纯JSON数组，每个分镜包含以下字段：\n" +
            "- sceneOrder: 分镜序号（从1开始的整数）\n" +
            "- sceneDescription: 场景描述（一句话，30字以内）\n" +
            "- characterName: 该分镜主要说话的角色姓名（必须来自角色列表）\n" +
            "- dialogue: 角色对白（直接引语，不含角色名前缀，如需要可跨两句）\n" +
            "- narration: 旁白描述（20字以内，如无旁白则为空字符串）\n" +
            "- imagePrompt: 用于AI生成该分镜画面的英文提示词（15个单词以内）\n" +
            "- duration: 该分镜预计持续秒数（3.0~8.0之间的小数）\n\n" +
            "要求：\n" +
            "1. 分镜数量为6~10个，覆盖故事的主要情节\n" +
            "2. 对白必须贴合角色的speechStyle（说话风格）\n" +
            "3. 分镜之间要有逻辑连贯性\n" +
            "只返回JSON数组，不要包含任何其他文字或markdown格式。";

    /**
     * @param storyText      故事文本
     * @param charactersJson 角色列表 JSON
     * @param sceneCount     目标分镜数
     * @param adapter        AI 适配器
     */
    public String splitToStoryboard(String storyText, String charactersJson, int sceneCount,
                                     AiProviderAdapter adapter) {
        log.info("AI拆分分镜，厂商={} 模型={} 目标数量={}",
                adapter.getProvider(), adapter.getTextModel(), sceneCount);

        if (adapter == null) {
            throw new RuntimeException("AI 适配器未配置，请先在右上角设置 API Key");
        }

        String userPrompt = "故事文本：\n" + storyText + "\n\n角色列表：\n" + charactersJson;

        try {
            String content = adapter.chat(SYSTEM_PROMPT, userPrompt, 0.8, 4096);
            content = extractJsonArray(content);
            JSONArray arr = JSONUtil.parseArray(content);
            if (arr == null || arr.isEmpty()) {
                throw new RuntimeException("API 返回了空分镜数组");
            }
            log.info("AI分镜生成成功: {} 个分镜", arr.size());
            return content;
        } catch (Exception e) {
            log.error("分镜拆分失败", e);
            throw new RuntimeException("分镜拆分失败: " + e.getMessage(), e);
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
