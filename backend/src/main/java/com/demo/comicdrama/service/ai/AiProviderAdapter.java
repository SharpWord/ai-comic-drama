package com.demo.comicdrama.service.ai;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

/**
 * 多厂商 AI 适配器 —— 支持 14 种文本 + 4 种图片 + 4 种视频厂商。
 * 文本类全部走 OpenAI 兼容格式，图片/视频目前仅智谱（扩展预留接口）。
 */
public class AiProviderAdapter {

    private final String provider;
    private final String textApiKey;
    private final String imageApiKey;
    private final String videoApiKey;
    private final String textModel;
    private final String imageProvider;
    private final String imageModel;
    private final String videoProvider;
    private final String videoModel;

    // 实际使用的 baseUrl（从注册表补全）
    private final String textBaseUrl;

    // 智谱原生端点
    private static final String ZHIPU_IMAGE_URL = "https://open.bigmodel.cn/api/paas/v4/images/generations";
    private static final String ZHIPU_VIDEO_URL = "https://open.bigmodel.cn/api/paas/v4/videos/generations";
    private static final String ZHIPU_VIDEO_RESULT = "https://open.bigmodel.cn/api/paas/v4/async-result/";

    /**
     * @param textProvider  文本厂商 code
     * @param textApiKey    文本厂商 API Key
     * @param customBaseUrl 自定义 Base URL（空则从注册表补全）
     * @param customModel   自定义模型名（空则从注册表补全）
     * @param imageProvider 图片厂商 code
     * @param imageApiKey   图片厂商 API Key
     * @param imageModel    图片模型名
     * @param videoProvider 视频厂商 code
     * @param videoApiKey   视频厂商 API Key
     * @param videoModel    视频模型名
     */
    public AiProviderAdapter(String textProvider, String textApiKey, String customBaseUrl, String customModel,
                              String imageProvider, String imageApiKey, String imageModel,
                              String videoProvider, String videoApiKey, String videoModel) {
        this.textApiKey = textApiKey != null ? textApiKey : "";
        this.imageApiKey = imageApiKey != null ? imageApiKey : "";
        this.videoApiKey = videoApiKey != null ? videoApiKey : "";

        ProviderRegistry.ProviderInfo textInfo = ProviderRegistry.findTextByCode(
                textProvider != null ? textProvider : "zhipu");
        this.provider = textInfo != null ? textInfo.code() : "zhipu";
        this.textBaseUrl = resolveUrl(customBaseUrl, textInfo);
        this.textModel = resolveModel(customModel, textInfo);

        ProviderRegistry.ProviderInfo imgInfo = ProviderRegistry.findByCode(
                imageProvider != null ? imageProvider : "zhipu-img");
        this.imageProvider = imgInfo != null ? imgInfo.code() : "zhipu-img";
        this.imageModel = (imageModel != null && !imageModel.isBlank())
                ? imageModel : (imgInfo != null ? imgInfo.defaultModel() : "cogview-4");

        ProviderRegistry.ProviderInfo vidInfo = ProviderRegistry.findByCode(
                videoProvider != null ? videoProvider : "zhipu-video");
        this.videoProvider = vidInfo != null ? vidInfo.code() : "zhipu-video";
        this.videoModel = (videoModel != null && !videoModel.isBlank())
                ? videoModel : (vidInfo != null ? vidInfo.defaultModel() : "cogvideox-flash");
    }

    // ===== 文本（所有厂商：OpenAI 兼容格式） =====

    public String chat(String systemPrompt, String userPrompt, double temperature, int maxTokens) throws Exception {
        JSONObject body = JSONUtil.createObj()
                .set("model", textModel)
                .set("temperature", temperature)
                .set("max_tokens", maxTokens);
        var msgs = JSONUtil.createArray();
        msgs.add(JSONUtil.createObj().set("role", "system").set("content", systemPrompt));
        msgs.add(JSONUtil.createObj().set("role", "user").set("content", userPrompt));
        body.set("messages", msgs);

        // 所有文本厂商均使用 OpenAI 兼容 /v1/chat/completions
        String url = buildChatUrl();
        String respBody = ApiCallHelper.postWithRetry(url, textApiKey, body.toString(), 120000);
        JSONObject respJson = JSONUtil.parseObj(respBody);
        var choices = respJson.getJSONArray("choices");
        if (choices != null && !choices.isEmpty()) {
            return choices.getJSONObject(0).getJSONObject("message").getStr("content");
        }
        throw new RuntimeException("chat 返回空 choices: " + respBody.substring(0, Math.min(200, respBody.length())));
    }

    // ===== 图片（仅智谱 CogView-4 目前全功能接入；其他厂商代码已预留） =====

    public String image(String prompt, String size) throws Exception {
        if (!"zhipu-img".equals(imageProvider)) {
            throw new RuntimeException("图片生成目前仅完整支持智谱 CogView-4。" +
                    imageProvider + " 代码已预留，需接入对应厂商 API。");
        }
        JSONObject body = JSONUtil.createObj()
                .set("model", imageModel)
                .set("prompt", prompt)
                .set("size", size != null ? size : "1024x1024");
        String respBody = ApiCallHelper.postWithRetry(ZHIPU_IMAGE_URL, imageApiKey, body.toString(), 60000);
        return JSONUtil.parseObj(respBody).getJSONArray("data").getJSONObject(0).getStr("url");
    }

    // ===== 视频（仅智谱 CogVideoX 目前全功能接入） =====

    /**
     * 提交视频生成任务。
     * @param prompt    文本提示词
     * @param seed      确定性种子（同角色用同 seed 保一致性，-1 表示随机）
     * @param imageUrl  可选角色参考图（CogVideoX 标准版支持图生视频）
     */
    public String videoSubmit(String prompt, long seed, String imageUrl) throws Exception {
        if (!"zhipu-video".equals(videoProvider)) {
            throw new RuntimeException("视频生成目前仅完整支持智谱 CogVideoX。" +
                    videoProvider + " 代码已预留，需接入对应厂商 API。");
        }
        JSONObject body = JSONUtil.createObj()
                .set("model", videoModel)
                .set("prompt", prompt)
                .set("size", "960x960")
                .set("duration", 5);
        if (seed >= 0) {
            body.set("seed", seed);
        }
        if (imageUrl != null && !imageUrl.isBlank()) {
            body.set("image_url", imageUrl);
        }
        String respBody = ApiCallHelper.postWithRetry(ZHIPU_VIDEO_URL, videoApiKey, body.toString(), 60000);
        return JSONUtil.parseObj(respBody).getStr("id");
    }

    /** 兼容旧调用：无 seed 无参考图 */
    public String videoSubmit(String prompt) throws Exception {
        return videoSubmit(prompt, -1, null);
    }

    public String videoPoll(String taskId) throws Exception {
        String respBody = ApiCallHelper.getWithRetry(ZHIPU_VIDEO_RESULT + taskId, videoApiKey, 30000);
        JSONObject json = JSONUtil.parseObj(respBody);
        String status = json.getStr("task_status", json.getStr("status"));
        if ("SUCCESS".equalsIgnoreCase(status)) {
            var vr = json.getJSONArray("video_result");
            if (vr != null && !vr.isEmpty()) return vr.getJSONObject(0).getStr("url");
        }
        return status;
    }

    // ===== 内部 =====

    private String buildChatUrl() {
        // 智谱原生端点格式不同，其余全是 OpenAI 兼容
        if ("zhipu".equals(provider)) {
            return textBaseUrl + "/chat/completions";
        }
        String base = textBaseUrl.endsWith("/") ? textBaseUrl.substring(0, textBaseUrl.length() - 1) : textBaseUrl;
        if (!base.endsWith("/v1") && !base.endsWith("/v2") && !base.endsWith("/v3") && !base.endsWith("/v4")) {
            base += "/v1";
        }
        return base + "/chat/completions";
    }

    private static String resolveUrl(String custom, ProviderRegistry.ProviderInfo info) {
        if (custom != null && !custom.isBlank()) return custom;
        return info != null ? info.baseUrl() : "https://open.bigmodel.cn/api/paas/v4";
    }

    private static String resolveModel(String custom, ProviderRegistry.ProviderInfo info) {
        if (custom != null && !custom.isBlank()) return custom;
        return info != null ? info.defaultModel() : "glm-4-flash";
    }

    // ===== 查询 =====

    public String getProvider() { return provider; }
    public String getTextModel() { return textModel; }
    public String getImageProvider() { return imageProvider; }
    public String getVideoProvider() { return videoProvider; }
}
