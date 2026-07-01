package com.demo.comicdrama.service.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.entity.StoryCharacter;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.CharacterMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

@Service
public class SceneVideoGenerator {

    private static final Logger log = LoggerFactory.getLogger(SceneVideoGenerator.class);

    @Autowired(required = false)
    private StoryboardSceneMapper storyboardSceneMapper;
    @Autowired(required = false)
    private CharacterMapper characterMapper;
    @Autowired(required = false)
    private ProjectMapper projectMapper;

    /** 服务器公网地址（图生视频需要公开可访问的角色参考图 URL），默认空则跳过图生视频 */
    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    @Async
    public void generateSceneVideo(Long sceneId, Long projectId, AiProviderAdapter adapter) {
        if (storyboardSceneMapper == null) return;
        StoryboardScene scene = storyboardSceneMapper.selectById(sceneId);
        if (scene == null) return;
        try {
            if (adapter == null) throw new RuntimeException("请先设置 AI 配置");
            StylePreset style = getProjectStyle(projectId);
            String sceneDir = "output/scenes/" + sceneId;
            Files.createDirectories(Paths.get(sceneDir));
            StoryCharacter character = findCharacter(projectId, scene.getCharacterName());
            log.info("视频生成: sceneId={} 风格={}", sceneId, style.getLabel());

            // ▼▼▼ 角色一致性 ▼▼▼
            long seed = computeCharacterSeed(character, projectId);
            String charRefUrl  = resolvePublicImageUrl(character);
            String prompt = buildVideoPromptWithIdentity(scene, character, style);
            log.info("视频 seed={} refImage={} prompt前60字={}", seed,
                    charRefUrl != null ? charRefUrl.substring(Math.max(0, charRefUrl.length() - 30)) : "无",
                    prompt.substring(0, Math.min(60, prompt.length())));

            String taskId = adapter.videoSubmit(prompt, seed, charRefUrl);
            log.info("视频 taskId={}", taskId);

            String videoUrl = null;
            long start = System.currentTimeMillis();
            for (int i = 0; i < 60; i++) {
                Thread.sleep(5000);
                String status = adapter.videoPoll(taskId);
                long elapsed = (System.currentTimeMillis() - start) / 1000;
                log.info("视频 #{}/60: {}  elapsed={}s", i + 1, status, elapsed);
                if (status != null && status.startsWith("http")) {
                    videoUrl = status; break;
                } else if ("FAIL".equalsIgnoreCase(status)) {
                    throw new RuntimeException("CogVideoX 生成失败");
                }
            }
            if (videoUrl == null) throw new RuntimeException("视频超时");

            String videoFile = sceneDir + "/scene_" + scene.getId() + ".mp4";
            HttpResponse dl = HttpRequest.get(videoUrl).timeout(120000).execute();
            Files.write(Paths.get(videoFile), dl.bodyBytes());

            scene.setVideoUrl("/output/scenes/" + scene.getId() + "/scene_" + scene.getId() + ".mp4");
            scene.setStatus(StatusEnum.COMPLETED);
            storyboardSceneMapper.updateById(scene);
            broadcast(projectId, "scene_video_done", sceneId);
            log.info("视频完成: sceneId={}", sceneId);
        } catch (Exception e) {
            log.error("视频失败: sceneId={}", sceneId, e);
            scene.setStatus(StatusEnum.FAILED);
            storyboardSceneMapper.updateById(scene);
            broadcast(projectId, "scene_video_failed", sceneId, e.getMessage());
        }
    }

    private StoryCharacter findCharacter(Long projectId, String name) {
        if (characterMapper == null || StrUtil.isBlank(name)) return null;
        try {
            List<StoryCharacter> chars = characterMapper.selectList(
                    new LambdaQueryWrapper<StoryCharacter>()
                            .eq(StoryCharacter::getProjectId, projectId)
                            .eq(StoryCharacter::getName, name));
            if (!chars.isEmpty()) return chars.get(0);
            chars = characterMapper.selectList(
                    new LambdaQueryWrapper<StoryCharacter>()
                            .eq(StoryCharacter::getProjectId, projectId)
                            .like(StoryCharacter::getName, name));
            return chars.isEmpty() ? null : chars.get(0);
        } catch (Exception e) { return null; }
    }

    /**
     * 构建增强视频 prompt，包含完整角色身份块（用于跨分镜一致性）。
     */
    private String buildVideoPromptWithIdentity(StoryboardScene scene, StoryCharacter character, StylePreset style) {
        StringBuilder p = new StringBuilder();

        // === 角色身份块（固定描述，同角色所有分镜一致） ===
        if (character != null) {
            p.append("[Character Identity] ");
            if (StrUtil.isNotBlank(character.getName())) p.append(character.getName()).append(": ");
            if (StrUtil.isNotBlank(character.getGender())) p.append(character.getGender()).append(", ");
            if (StrUtil.isNotBlank(character.getAge())) p.append(character.getAge()).append(", ");
            if (StrUtil.isNotBlank(character.getAppearance())) p.append(character.getAppearance()).append(", ");
            if (StrUtil.isNotBlank(character.getPersonality())) p.append(character.getPersonality()).append(", ");
            // imagePrompt 通常是最精确的视觉描述，放在身份块末尾
            if (StrUtil.isNotBlank(character.getImagePrompt())) p.append(character.getImagePrompt()).append(", ");
            p.append("consistent character design, same face and outfit across all scenes. ");
        }

        // === 分镜动作描述 ===
        if (StrUtil.isNotBlank(scene.getSceneDescription())) p.append(scene.getSceneDescription()).append(", ");
        if (StrUtil.isNotBlank(scene.getImagePrompt())) p.append(scene.getImagePrompt()).append(", ");

        // === 风格标签 ===
        p.append(style.getVideoTag());

        String r = p.toString();
        return r.length() > 300 ? r.substring(0, 297) + "..." : r;
    }

    /**
     * 为每个角色计算确定性种子（基于角色名 + 项目 ID 的哈希）。
     * 同一角色的所有分镜视频使用相同种子，大幅提升外观一致性。
     */
    private long computeCharacterSeed(StoryCharacter character, Long projectId) {
        if (character == null || StrUtil.isBlank(character.getName())) return -1;
        String key = projectId + "_" + character.getName().trim();
        // 取 hashCode 的低 63 位（seed 通常要求正数）
        return Math.abs((long) key.hashCode()) & 0x7FFFFFFFFFFFFFFFL;
    }

    /**
     * 将本地角色参考图路径转换为公网 URL（供 CogVideoX 图生视频使用）。
     * 需配置 app.public-base-url，否则返回 null（跳过图生视频，仅用 seed+prompt）。
     */
    private String resolvePublicImageUrl(StoryCharacter character) {
        if (character == null || StrUtil.isBlank(character.getAvatarUrl())) return null;
        if (StrUtil.isBlank(publicBaseUrl)) return null;

        try {
            // avatarUrl 格式: {"front":"/output/characters/1/front_view.png", ...}
            var json = JSONUtil.parseObj(character.getAvatarUrl());
            String frontPath = json.getStr("front");
            if (StrUtil.isBlank(frontPath)) return null;

            String base = publicBaseUrl.endsWith("/")
                    ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
            return base + frontPath;
        } catch (Exception e) {
            log.warn("解析角色参考图失败: {}", e.getMessage());
            return null;
        }
    }

    private StylePreset getProjectStyle(Long projectId) {
        if (projectMapper == null || projectId == null) return StylePreset.JAPANESE;
        Project p = projectMapper.selectById(projectId);
        return p != null ? StylePreset.fromCode(p.getStyle()) : StylePreset.JAPANESE;
    }

    private void broadcast(Long projectId, String type, Long sceneId) {
        broadcast(projectId, type, sceneId, null);
    }
    private void broadcast(Long projectId, String type, Long sceneId, String error) {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type); m.put("projectId", projectId); m.put("sceneId", sceneId);
        if (error != null) m.put("error", error);
        ProgressWebSocket.broadcast(String.valueOf(projectId), m);
    }

    @Async
    public void generateAllSceneVideos(Long chapterId, Long projectId, AiProviderAdapter adapter) {
        if (storyboardSceneMapper == null) return;
        List<StoryboardScene> scenes = storyboardSceneMapper.selectList(
                new LambdaQueryWrapper<StoryboardScene>()
                        .eq(StoryboardScene::getChapterId, chapterId)
                        .orderByAsc(StoryboardScene::getSceneOrder));
        for (StoryboardScene s : scenes) {
            generateSceneVideo(s.getId(), projectId, adapter);
        }
    }
}
