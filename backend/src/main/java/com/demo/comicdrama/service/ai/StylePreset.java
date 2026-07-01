package com.demo.comicdrama.service.ai;

import cn.hutool.core.util.StrUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一风格预设 —— 图片和视频共享同一套风格定义。
 * 每种风格的 prompt 标签会同时注入 CogView-4（图片）和 CogVideoX（视频）。
 */
public enum StylePreset {

    JAPANESE("japanese", "日漫",
            "Japanese anime style, cel shaded, clean linework, vivid colors, anime character design",
            "Japanese anime style, cel shaded animation, fluid motion, vibrant colors, 2D anime"),

    CHINESE("chinese", "国漫",
            "Chinese donghua style, guochao art, ink wash influence, elegant flowing lines, refined colors",
            "Chinese donghua animation, guochao cinematic, flowing ink wash movement, elegant"),

    REALISTIC("realistic", "写实",
            "photorealistic, detailed skin texture, realistic lighting, cinematic portrait, 8K quality",
            "photorealistic cinematic, realistic motion, natural lighting, film grain, 4K"),

    CYBERPUNK("cyberpunk", "赛博朋克",
            "cyberpunk, neon lights, dystopian sci-fi, holographic displays, dark rainy streets, futuristic",
            "cyberpunk animation, neon glow, futuristic city, sci-fi dystopia, high tech, low life"),

    INK("ink", "水墨",
            "traditional Chinese ink wash painting, watercolor, brush strokes, misty atmosphere, zen aesthetic, minimal",
            "Chinese ink wash animation, flowing watercolor, brush stroke motion, ethereal mist, poetic"),

    AMERICAN("american", "美漫",
            "American comic book style, bold outlines, Ben-Day dots, superhero aesthetic, dramatic shading",
            "American comic animation, pop art style, bold colors, dynamic action, comic book framing"),

    GHIBLI("ghibli", "吉卜力",
            "Studio Ghibli style, soft watercolor background, warm lighting, whimsical, hand-drawn, nostalgic",
            "Studio Ghibli animation, soft painterly motion, warm atmosphere, hand-drawn fluid, magical realism"),

    CHIBI("chibi", "Q版",
            "chibi art style, super deformed, cute, big head small body, kawaii, pastel colors, adorable",
            "chibi animation, kawaii, cute cartoon motion, bouncy, playful, soft pastel colors"),

    PIXEL("pixel", "像素",
            "pixel art, 16-bit retro style, crisp pixels, game sprite, nostalgic, limited palette",
            "pixel art animation, 16-bit retro game, sprite animation, nostalgic indie game cinematic");

    private final String code;
    private final String label;
    private final String imageTag;
    private final String videoTag;

    StylePreset(String code, String label, String imageTag, String videoTag) {
        this.code = code;
        this.label = label;
        this.imageTag = imageTag;
        this.videoTag = videoTag;
    }

    public String getCode() { return code; }
    public String getLabel() { return label; }
    public String getImageTag() { return imageTag; }
    public String getVideoTag() { return videoTag; }

    /** 根据项目 style 字段获取预设，找不到返回日漫 */
    public static StylePreset fromCode(String code) {
        if (StrUtil.isBlank(code)) return JAPANESE;
        for (StylePreset sp : values()) {
            if (sp.code.equalsIgnoreCase(code)) return sp;
        }
        // 支持中文名匹配
        for (StylePreset sp : values()) {
            if (sp.label.equals(code)) return sp;
        }
        return JAPANESE;
    }

    /** 返回前端可用的风格列表 */
    public static List<Map<String, String>> options() {
        return java.util.Arrays.stream(values()).map(sp -> {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("code", sp.code);
            m.put("label", sp.label);
            return m;
        }).toList();
    }
}
