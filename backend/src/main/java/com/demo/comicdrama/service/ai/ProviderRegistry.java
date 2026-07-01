package com.demo.comicdrama.service.ai;

import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 厂商注册表 —— 分类管理所有支持的 AI 服务商。
 * 文本类全部走 OpenAI 兼容格式，图片/视频类各自独立接入。
 */
public class ProviderRegistry {

    public enum Category { TEXT, IMAGE, VIDEO }

    public record ProviderInfo(
            String code,
            String name,
            String nameEn,
            Category category,
            List<Category> capabilities,
            String baseUrl,
            String defaultModel,
            List<String> models,
            String apiKeyGuide,
            String website
    ) {}

    private static final List<ProviderInfo> ALL = new ArrayList<>();

    // 启动时预计算的分类缓存，避免每次请求重复 Stream 过滤
    private static final Map<String, List<ProviderInfo>> CACHED_BY_CATEGORY = new LinkedHashMap<>();
    private static List<ProviderInfo> CACHED_TEXT;
    private static List<ProviderInfo> CACHED_IMAGE;
    private static List<ProviderInfo> CACHED_VIDEO;
    private static Map<String, ProviderInfo> CACHED_BY_CODE;

    static {
        // ========== 文本生成 ==========
        register(Category.TEXT);

        // 智谱
        register("zhipu", "智谱 AI", "Zhipu AI",
                "https://open.bigmodel.cn/api/paas/v4",
                "glm-4-flash",
                List.of("glm-4-flash", "glm-4-plus", "glm-4", "glm-3-turbo"),
                "https://open.bigmodel.cn/", "https://open.bigmodel.cn/");

        // OpenAI
        register("openai", "OpenAI", "OpenAI",
                "https://api.openai.com",
                "gpt-4o-mini",
                List.of("gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-3.5-turbo"),
                "https://platform.openai.com/", "https://openai.com/");

        // DeepSeek
        register("deepseek", "DeepSeek", "DeepSeek",
                "https://api.deepseek.com",
                "deepseek-chat",
                List.of("deepseek-chat", "deepseek-reasoner"),
                "https://platform.deepseek.com/", "https://deepseek.com/");

        // 硅基流动 (SiliconFlow)
        register("siliconflow", "硅基流动", "SiliconFlow",
                "https://api.siliconflow.cn",
                "deepseek-ai/DeepSeek-V3",
                List.of("deepseek-ai/DeepSeek-V3", "deepseek-ai/DeepSeek-R1",
                        "Qwen/Qwen2.5-72B-Instruct", "Pro/Llama-3.3-70B-Instruct"),
                "https://cloud.siliconflow.cn/", "https://siliconflow.cn/");

        // 阿里百炼
        register("dashscope", "阿里百炼", "DashScope",
                "https://dashscope.aliyuncs.com/compatible-mode",
                "qwen-plus",
                List.of("qwen-max", "qwen-plus", "qwen-turbo", "qwen2.5-72b-instruct"),
                "https://bailian.console.aliyun.com/", "https://dashscope.aliyun.com/");

        // 百度千帆
        register("qianfan", "百度千帆", "Qianfan",
                "https://qianfan.baidubce.com/v2",
                "ernie-speed-128k",
                List.of("ernie-4.0-turbo-128k", "ernie-speed-128k", "ernie-lite-8k"),
                "https://console.bce.baidu.com/qianfan/", "https://yiyan.baidu.com/");

        // 月之暗面 Kimi
        register("moonshot", "月之暗面", "Moonshot",
                "https://api.moonshot.cn",
                "moonshot-v1-8k",
                List.of("moonshot-v1-8k", "moonshot-v1-32k", "moonshot-v1-128k"),
                "https://platform.moonshot.cn/", "https://kimi.moonshot.cn/");

        // 阶跃星辰
        register("stepfun", "阶跃星辰", "StepFun",
                "https://api.stepfun.com",
                "step-1-8k",
                List.of("step-1-8k", "step-1-32k", "step-1-128k", "step-2-16k"),
                "https://platform.stepfun.com/", "https://stepfun.com/");

        // 零一万物
        register("lingyi", "零一万物", "01.AI",
                "https://api.lingyiwanwu.com",
                "yi-large",
                List.of("yi-large", "yi-medium", "yi-spark"),
                "https://platform.lingyiwanwu.com/", "https://www.lingyiwanwu.com/");

        // MiniMax (海螺AI)
        register("minimax", "MiniMax", "MiniMax",
                "https://api.minimax.chat/v1",
                "abab6.5s-chat",
                List.of("abab7-chat", "abab6.5s-chat"),
                "https://platform.minimaxi.com/", "https://hailuoai.com/");

        // 字节豆包 (火山引擎)
        register("volcengine", "字节豆包", "Volcengine",
                "https://ark.cn-beijing.volces.com/api/v3",
                "doubao-pro-32k",
                List.of("doubao-pro-32k", "doubao-pro-128k", "doubao-lite-32k"),
                "https://console.volcengine.com/ark/", "https://www.volcengine.com/");

        // 腾讯混元
        register("hunyuan", "腾讯混元", "Hunyuan",
                "https://api.hunyuan.cloud.tencent.com/v1",
                "hunyuan-standard",
                List.of("hunyuan-pro", "hunyuan-standard", "hunyuan-lite"),
                "https://console.cloud.tencent.com/hunyuan/", "https://hunyuan.tencent.com/");

        // Together AI
        register("together", "Together AI", "Together",
                "https://api.together.xyz",
                "meta-llama/Llama-3.3-70B-Instruct-Turbo",
                List.of("meta-llama/Llama-3.3-70B-Instruct-Turbo",
                        "mistralai/Mixtral-8x7B-Instruct-v0.1",
                        "Qwen/Qwen2.5-72B-Instruct"),
                "https://api.together.ai/", "https://together.ai/");

        // Groq
        register("groq", "Groq", "Groq",
                "https://api.groq.com/openai",
                "llama-3.3-70b-versatile",
                List.of("llama-3.3-70b-versatile", "mixtral-8x7b-32768", "gemma2-9b-it"),
                "https://console.groq.com/", "https://groq.com/");

        // ========== 图片生成 ==========
        register(Category.IMAGE);

        register("zhipu-img", "智谱 CogView", "CogView",
                null, "cogview-4",
                List.of("cogview-4", "cogview-3", "cogview-3-flash"),
                "https://open.bigmodel.cn/", "https://open.bigmodel.cn/");

        register("openai-img", "OpenAI DALL·E", "DALL·E",
                null, "dall-e-3",
                List.of("dall-e-3", "dall-e-2"),
                "https://platform.openai.com/", "https://openai.com/");

        register("stability-img", "Stability AI", "Stable Diffusion",
                null, "stable-diffusion-xl-1024-v1-0",
                List.of("stable-diffusion-xl-1024-v1-0", "stable-diffusion-3.5-large"),
                "https://platform.stability.ai/", "https://stability.ai/");

        register("dashscope-img", "阿里通义万相", "Tongyi Wanxiang",
                null, "wanx-v1",
                List.of("wanx-v1", "wanx2.1-t2i-turbo"),
                "https://bailian.console.aliyun.com/", "https://tongyi.aliyun.com/");

        // ========== 视频生成 ==========
        register(Category.VIDEO);

        register("zhipu-video", "智谱 CogVideoX", "CogVideoX",
                null, "cogvideox-flash",
                List.of("cogvideox-flash", "cogvideox"),
                "https://open.bigmodel.cn/", "https://open.bigmodel.cn/");

        register("kling-video", "快手可灵", "Kling",
                null, "kling-v1",
                List.of("kling-v1", "kling-v1-5"),
                "https://kling.kuaishou.com/", "https://kling.kuaishou.com/");

        register("dashscope-video", "阿里通义万相", "Tongyi Video",
                null, "wanx2.1-t2v-turbo",
                List.of("wanx2.1-t2v-turbo", "wanx2.1-t2v-plus"),
                "https://bailian.console.aliyun.com/", "https://tongyi.aliyun.com/");

        register("runway-video", "Runway", "Gen-3",
                null, "gen3a_turbo",
                List.of("gen3a_turbo"),
                "https://runwayml.com/", "https://runwayml.com/");

        // 启动时预计算分类缓存
        buildCache();
    }

    private static void buildCache() {
        CACHED_TEXT  = ALL.stream().filter(p -> p.category == Category.TEXT).toList();
        CACHED_IMAGE = ALL.stream().filter(p -> p.category == Category.IMAGE).toList();
        CACHED_VIDEO = ALL.stream().filter(p -> p.category == Category.VIDEO).toList();
        for (Category cat : Category.values()) {
            CACHED_BY_CATEGORY.put(cat.name(), ALL.stream()
                    .filter(p -> p.category == cat).toList());
        }
        CACHED_BY_CODE = ALL.stream().collect(Collectors.toMap(ProviderInfo::code, p -> p,
                (a, b) -> a, LinkedHashMap::new));
    }

    // ===== 查询（使用启动缓存，O(1) 访问） =====

    /** 按分类获取所有厂商 */
    public static Map<String, List<ProviderInfo>> getByCategory() {
        return CACHED_BY_CATEGORY;
    }

    /** 获取文本类厂商列表 */
    public static List<ProviderInfo> getText() {
        return CACHED_TEXT;
    }

    /** 获取图片类厂商列表 */
    public static List<ProviderInfo> getImage() {
        return CACHED_IMAGE;
    }

    /** 获取视频类厂商列表 */
    public static List<ProviderInfo> getVideo() {
        return CACHED_VIDEO;
    }

    /** 根据 code 查找 */
    public static ProviderInfo findByCode(String code) {
        return CACHED_BY_CODE.get(code);
    }

    /** 根据 code 查找文本类 */
    public static ProviderInfo findTextByCode(String code) {
        ProviderInfo p = CACHED_BY_CODE.get(code);
        return p != null && p.category == Category.TEXT ? p : null;
    }

    // ===== 内部 =====

    /** 待注册的分类标记 */
    private static Category pendingCategory = null;

    private static void register(Category cat) {
        pendingCategory = cat;
    }

    private static void register(String code, String name, String nameEn,
                                  String baseUrl, String defaultModel, List<String> models,
                                  String apiKeyGuide, String website) {
        ALL.add(new ProviderInfo(code, name, nameEn, pendingCategory,
                List.of(pendingCategory), baseUrl, defaultModel, models, apiKeyGuide, website));
    }
}
