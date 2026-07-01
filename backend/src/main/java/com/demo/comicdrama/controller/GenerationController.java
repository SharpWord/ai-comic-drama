package com.demo.comicdrama.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.dto.ApiResponse;
import com.demo.comicdrama.entity.*;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.UserMapper;
import com.demo.comicdrama.security.CurrentUserId;
import com.demo.comicdrama.service.CharacterService;
import com.demo.comicdrama.service.GenerationOrchestrator;
import com.demo.comicdrama.service.StoryboardService;
import com.demo.comicdrama.service.VideoComposeService;
import com.demo.comicdrama.service.ai.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/generation")
public class GenerationController {

    private final GenerationOrchestrator generationOrchestrator;
    private final ChapterMapper chapterMapper;
    private final GenerationTaskMapper generationTaskMapper;
    private final CharacterService characterService;
    private final CharacterImageGenerator characterImageGenerator;
    private final SceneVideoGenerator sceneVideoGenerator;
    private final StoryboardService storyboardService;
    private final VideoComposeService videoComposeService;
    private final UserMapper userMapper;

    public GenerationController(GenerationOrchestrator generationOrchestrator,
                                ChapterMapper chapterMapper,
                                GenerationTaskMapper generationTaskMapper,
                                CharacterService characterService,
                                CharacterImageGenerator characterImageGenerator,
                                SceneVideoGenerator sceneVideoGenerator,
                                StoryboardService storyboardService,
                                VideoComposeService videoComposeService,
                                UserMapper userMapper) {
        this.generationOrchestrator = generationOrchestrator;
        this.chapterMapper = chapterMapper;
        this.generationTaskMapper = generationTaskMapper;
        this.characterService = characterService;
        this.characterImageGenerator = characterImageGenerator;
        this.sceneVideoGenerator = sceneVideoGenerator;
        this.storyboardService = storyboardService;
        this.videoComposeService = videoComposeService;
        this.userMapper = userMapper;
    }

    // ===== AI 解析 =====

    @PostMapping("/parse/{chapterId}")
    public ApiResponse<?> parseStory(@PathVariable Long chapterId, @RequestBody Map<String, String> body,
                                      @CurrentUserId Long userId) {
        String storyText = body.get("storyText");
        Long projectId = body.containsKey("projectId") ? Long.valueOf(body.get("projectId")) : null;
        AiProviderAdapter adapter = buildAdapter(userId);
        return generationOrchestrator.startParseOnly(projectId, chapterId, storyText, adapter);
    }

    // ===== 人物形象 =====

    @PostMapping("/character/{characterId}/image")
    public ApiResponse<Map<String, String>> generateCharacterImage(
            @PathVariable Long characterId, @RequestBody Map<String, Object> body,
            @CurrentUserId Long userId) {
        AiProviderAdapter adapter = buildAdapter(userId);
        Long projectId = body.containsKey("projectId") ? Long.valueOf(body.get("projectId").toString()) : null;
        characterImageGenerator.generateCharacterImages(characterId, projectId, adapter);
        return ApiResponse.success(Map.of("characterId", String.valueOf(characterId), "status", "GENERATING"));
    }

    @PostMapping("/characters/{projectId}/images")
    public ApiResponse<Map<String, String>> generateAllCharacterImages(
            @PathVariable Long projectId, @CurrentUserId Long userId) {
        AiProviderAdapter adapter = buildAdapter(userId);
        characterImageGenerator.generateAllCharacterImages(projectId, adapter);
        return ApiResponse.success(Map.of("projectId", String.valueOf(projectId), "status", "GENERATING"));
    }

    // ===== 视频 =====

    @PostMapping("/scene/{sceneId}/video")
    public ApiResponse<Map<String, String>> generateSceneVideo(
            @PathVariable Long sceneId, @RequestBody Map<String, Object> body,
            @CurrentUserId Long userId) {
        AiProviderAdapter adapter = buildAdapter(userId);
        Long projectId = body.containsKey("projectId") ? Long.valueOf(body.get("projectId").toString()) : null;
        sceneVideoGenerator.generateSceneVideo(sceneId, projectId, adapter);
        return ApiResponse.success(Map.of("sceneId", String.valueOf(sceneId), "status", "GENERATING"));
    }

    @PostMapping("/scenes/{chapterId}/videos")
    public ApiResponse<Map<String, String>> generateAllSceneVideos(
            @PathVariable Long chapterId, @RequestBody Map<String, Object> body,
            @CurrentUserId Long userId) {
        AiProviderAdapter adapter = buildAdapter(userId);
        Long projectId = body.containsKey("projectId") ? Long.valueOf(body.get("projectId").toString()) : null;
        sceneVideoGenerator.generateAllSceneVideos(chapterId, projectId, adapter);
        return ApiResponse.success(Map.of("chapterId", String.valueOf(chapterId), "status", "GENERATING"));
    }

    @PostMapping("/chapter/{chapterId}/compose")
    public ApiResponse<Map<String, String>> composeChapterVideo(@PathVariable Long chapterId) {
        if (!VideoComposeService.isFfmpegAvailable()) {
            return ApiResponse.error(500, "服务器未安装 FFmpeg，无法合成视频。请运行: winget install ffmpeg");
        }
        videoComposeService.composeChapterVideo(chapterId);
        return ApiResponse.success(Map.of("chapterId", String.valueOf(chapterId), "status", "COMPOSING"));
    }

    @GetMapping("/ffmpeg/status")
    public ApiResponse<Map<String, Boolean>> ffmpegStatus() {
        return ApiResponse.success(Map.of("available", VideoComposeService.isFfmpegAvailable()));
    }

    // ===== 查询 =====

    @GetMapping("/showcase/{projectId}")
    public ApiResponse<Map<String, Object>> showcase(@PathVariable Long projectId) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("characters", characterService.listByProject(projectId));
        List<Map<String, Object>> cs = new ArrayList<>();
        for (Chapter ch : chapterMapper.selectList(
                new LambdaQueryWrapper<Chapter>().eq(Chapter::getProjectId, projectId).orderByAsc(Chapter::getChapterOrder))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("chapter", ch);
            List<StoryboardScene> scenes = storyboardService.listByChapter(ch.getId());
            m.put("scenes", scenes);
            m.put("completedVideos", scenes.stream().filter(sc -> "COMPLETED".equals(sc.getStatus()) && sc.getVideoUrl() != null).count());
            cs.add(m);
        }
        s.put("chapters", cs);
        return ApiResponse.success(s);
    }

    @GetMapping("/characters/{projectId}")
    public ApiResponse<?> listCharacters(@PathVariable Long projectId) {
        return ApiResponse.success(characterService.listByProject(projectId));
    }

    @GetMapping("/task/{taskId}")
    public ApiResponse<GenerationTask> getTask(@PathVariable Long taskId) {
        GenerationTask t = generationTaskMapper.selectById(taskId);
        return t == null ? ApiResponse.error(404, "任务不存在") : ApiResponse.success(t);
    }

    @GetMapping("/styles")
    public ApiResponse<?> styles() {
        return ApiResponse.success(StylePreset.options());
    }

    @GetMapping("/providers")
    public ApiResponse<?> providers() {
        return ApiResponse.success(ProviderRegistry.getByCategory());
    }

    // ===== 工具 =====

    private AiProviderAdapter buildAdapter(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("请先登录");
        boolean hasText = user.getTextApiKey() != null && !user.getTextApiKey().isBlank();
        boolean hasImage = user.getImageApiKey() != null && !user.getImageApiKey().isBlank();
        boolean hasVideo = user.getVideoApiKey() != null && !user.getVideoApiKey().isBlank();
        if (!hasText && !hasImage && !hasVideo) {
            throw new RuntimeException("请先设置 AI 配置（右上角设置Key）");
        }
        return new AiProviderAdapter(
                user.getTextProvider(),
                user.getTextApiKey(),
                user.getTextBaseUrl(),
                user.getTextModel(),
                user.getImageProvider(),
                user.getImageApiKey(),
                user.getImageModel(),
                user.getVideoProvider(),
                user.getVideoApiKey(),
                user.getVideoModel());
    }
}
