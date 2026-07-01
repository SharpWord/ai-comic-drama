package com.demo.comicdrama.service.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.entity.StoryCharacter;
import com.demo.comicdrama.mapper.CharacterMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 角色三视图生成服务 —— 通过 AiProviderAdapter 调用 CogView-4。
 * 含限速+重试。不降级。
 */
@Service
public class CharacterImageGenerator {

    private static final Logger log = LoggerFactory.getLogger(CharacterImageGenerator.class);

    @Autowired
    private CharacterMapper characterMapper;

    @Autowired
    private ProjectMapper projectMapper;

    @Async
    public void generateCharacterImages(Long characterId, Long projectId, AiProviderAdapter adapter) {
        StoryCharacter character = characterMapper.selectById(characterId);
        if (character == null) return;
        try {
            if (adapter == null) {
                throw new RuntimeException("请先设置 AI 配置");
            }
            StylePreset style = getProjectStyle(projectId);
            String charDir = "output/characters/" + characterId;
            Files.createDirectories(Paths.get(charDir));

            log.info("CogView-4 生成三视图: {} 风格={}", character.getName(), style.getLabel());

            // 三个视图并行生成（原来串行 75秒 → 并行 ~30秒）
            CompletableFuture<String> frontFuture = CompletableFuture.supplyAsync(() -> {
                try { return callCogView(buildViewPrompt(character, "front", style), charDir + "/front_view.png", adapter); }
                catch (Exception e) { throw new RuntimeException("正面视图失败: " + e.getMessage(), e); }
            });
            CompletableFuture<String> sideFuture = CompletableFuture.supplyAsync(() -> {
                try { return callCogView(buildViewPrompt(character, "side", style), charDir + "/side_view.png", adapter); }
                catch (Exception e) { throw new RuntimeException("侧面视图失败: " + e.getMessage(), e); }
            });
            CompletableFuture<String> backFuture = CompletableFuture.supplyAsync(() -> {
                try { return callCogView(buildViewPrompt(character, "back", style), charDir + "/back_view.png", adapter); }
                catch (Exception e) { throw new RuntimeException("背面视图失败: " + e.getMessage(), e); }
            });

            // 等待全部完成（最多 120 秒）
            CompletableFuture.allOf(frontFuture, sideFuture, backFuture).get(120, TimeUnit.SECONDS);
            String frontUrl = frontFuture.get();
            String sideUrl  = sideFuture.get();
            String backUrl  = backFuture.get();

            String viewsJson = String.format("{\"front\":\"%s\",\"side\":\"%s\",\"back\":\"%s\"}", frontUrl, sideUrl, backUrl);
            character.setAvatarUrl(viewsJson);
            character.setStatus(StatusEnum.COMPLETED);
            characterMapper.updateById(character);

            sendMessage(projectId, "character_image_done", Map.of("characterId", characterId, "avatarUrl", viewsJson));
            log.info("三视图完成: {}", character.getName());
        } catch (Exception e) {
            log.error("三视图失败: {}", characterId, e);
            character.setStatus(StatusEnum.FAILED);
            character.setAvatarUrl(e.getMessage());
            characterMapper.updateById(character);
            sendMessage(projectId, "character_image_failed", Map.of("characterId", characterId, "error", e.getMessage()));
        }
    }

    private String callCogView(String prompt, String filePath, AiProviderAdapter adapter) throws Exception {
        String imageUrl = adapter.image(prompt, "1024x1024");
        File outputFile = new File(filePath);
        outputFile.getParentFile().mkdirs();
        HttpResponse downloadResp = HttpRequest.get(imageUrl).timeout(30000).execute();
        Files.write(Paths.get(filePath), downloadResp.bodyBytes());
        log.info("图片下载: {}", filePath);
        return "/output/characters/" + getCharId(filePath) + "/" + new File(filePath).getName();
    }

    private String buildViewPrompt(StoryCharacter character, String view, StylePreset style) {
        String appearance = character.getAppearance() != null ? character.getAppearance() : "";
        String imagePrompt = character.getImagePrompt() != null ? character.getImagePrompt() : "";
        String gender = character.getGender() != null ? character.getGender() : "";
        String viewDesc = switch (view) {
            case "front" -> "front view, facing camera";
            case "side"  -> "side profile view, looking left";
            case "back"  -> "back view, facing away from camera";
            default      -> "front view";
        };
        return (imagePrompt.isEmpty() ? appearance : imagePrompt)
                + ", " + viewDesc
                + ", full body character design, " + gender
                + ", " + style.getImageTag();
    }

    private StylePreset getProjectStyle(Long projectId) {
        if (projectMapper == null || projectId == null) return StylePreset.JAPANESE;
        Project project = projectMapper.selectById(projectId);
        return project != null ? StylePreset.fromCode(project.getStyle()) : StylePreset.JAPANESE;
    }

    private String getCharId(String path) {
        String n = path.replace('\\', '/');
        int i = n.indexOf("/characters/");
        if (i < 0) return "unknown";
        String r = n.substring(i + "/characters/".length());
        int s = r.indexOf('/');
        return s > 0 ? r.substring(0, s) : r;
    }

    private void sendMessage(Long projectId, String type, Map<String, Object> data) {
        Map<String, Object> msg = new HashMap<>(data);
        msg.put("type", type);
        msg.put("projectId", projectId);
        ProgressWebSocket.broadcast(String.valueOf(projectId), msg);
    }

    @Async
    public void generateAllCharacterImages(Long projectId, AiProviderAdapter adapter) {
        List<StoryCharacter> chars = characterMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StoryCharacter>()
                        .eq(StoryCharacter::getProjectId, projectId));
        for (StoryCharacter ch : chars) {
            generateCharacterImages(ch.getId(), projectId, adapter);
        }
    }
}
