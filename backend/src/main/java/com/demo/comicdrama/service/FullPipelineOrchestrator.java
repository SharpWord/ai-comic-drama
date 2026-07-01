package com.demo.comicdrama.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.StoryCharacter;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.CharacterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.service.ai.AiProviderAdapter;
import com.demo.comicdrama.service.ai.CharacterGenerator;
import com.demo.comicdrama.service.ai.StoryboardSplitter;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class FullPipelineOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(FullPipelineOrchestrator.class);

    private final TaskUpdater taskUpdater;
    private final CharacterGenerator characterGenerator;
    private final StoryboardSplitter storyboardSplitter;
    private final CharacterMapper characterMapper;
    private final StoryboardSceneMapper storyboardSceneMapper;
    private final ChapterMapper chapterMapper;

    public FullPipelineOrchestrator(TaskUpdater taskUpdater,
                                    CharacterGenerator characterGenerator,
                                    StoryboardSplitter storyboardSplitter,
                                    CharacterMapper characterMapper,
                                    StoryboardSceneMapper storyboardSceneMapper,
                                    ProjectMapper projectMapper,
                                    ChapterMapper chapterMapper,
                                    GenerationTaskMapper generationTaskMapper) {
        this.taskUpdater = taskUpdater;
        this.characterGenerator = characterGenerator;
        this.storyboardSplitter = storyboardSplitter;
        this.characterMapper = characterMapper;
        this.storyboardSceneMapper = storyboardSceneMapper;
        this.chapterMapper = chapterMapper;
    }

    @Async
    public void executeParseOnly(Long projectId, Long chapterId, Long taskId,
                                  String storyText, AiProviderAdapter adapter) {
        try {
            log.info("[Parse] 开始 projectId={} chapterId={} provider={}",
                    projectId, chapterId, adapter.getProvider());

            taskUpdater.updateProgress(taskId, 0, 1, "AI 正在解析角色...");
            taskUpdater.broadcastProgress(projectId, chapterId, "AI 正在分析故事，识别角色...", null, taskId);

            String charactersJson = characterGenerator.generateCharacters(storyText, adapter);
            JSONArray characterArr = JSONUtil.parseArray(charactersJson);
            int charCount = characterArr.size();

            taskUpdater.broadcastProgress(projectId, chapterId, "AI 正在拆分分镜剧本...", null, taskId);
            String scenesJson = storyboardSplitter.splitToStoryboard(storyText, charactersJson, 6, adapter);
            JSONArray sceneArr = JSONUtil.parseArray(scenesJson);
            int sceneCount = sceneArr.size();

            int totalSteps = 2 + charCount + sceneCount + 1;
            taskUpdater.updateProgress(taskId, 2, totalSteps,
                    "已解析: " + charCount + "个角色, " + sceneCount + "个分镜");

            int step = 2, savedChars = 0;
            for (int i = 0; i < charCount; i++) {
                try {
                    JSONObject obj = characterArr.getJSONObject(i);
                    StoryCharacter c = new StoryCharacter();
                    c.setProjectId(projectId); c.setChapterId(chapterId);
                    c.setName(notNull(obj.getStr("name"), "角色" + (i + 1)));
                    c.setRole(notNull(obj.getStr("role"), "配角"));
                    c.setGender(notNull(obj.getStr("gender"), "未知"));
                    c.setAge(notNull(obj.getStr("age"), "未知"));
                    c.setAppearance(notNull(obj.getStr("appearance"), ""));
                    c.setPersonality(notNull(obj.getStr("personality"), ""));
                    c.setBackground(notNull(obj.getStr("background"), ""));
                    c.setSpeechStyle(notNull(obj.getStr("speechStyle"), "沉稳"));
                    c.setImagePrompt(notNull(obj.getStr("imagePrompt"), "anime character portrait"));
                    c.setSortOrder(i + 1);
                    c.setStatus(StatusEnum.DRAFT);
                    characterMapper.insert(c);
                    savedChars++;
                } catch (Exception e) { log.warn("保存角色{}失败", i + 1, e); }
                step++;
                taskUpdater.updateProgress(taskId, step, totalSteps, "保存角色 " + (i + 1) + "/" + charCount);
            }

            int savedScenes = 0;
            for (int i = 0; i < sceneCount; i++) {
                try {
                    JSONObject obj = sceneArr.getJSONObject(i);
                    StoryboardScene s = new StoryboardScene();
                    s.setChapterId(chapterId);
                    Integer order = obj.getInt("sceneOrder", i + 1);
                    if (order == null || order < 1) order = i + 1;
                    s.setSceneOrder(order);
                    s.setSceneDescription(notNull(obj.getStr("sceneDescription"), "第" + order + "幕"));
                    s.setCharacterName(notNull(obj.getStr("characterName"), ""));
                    s.setDialogue(notNull(obj.getStr("dialogue"), ""));
                    s.setNarration(notNull(obj.getStr("narration"), ""));
                    s.setImagePrompt(notNull(obj.getStr("imagePrompt"), "anime scene " + order));
                    Double dur = obj.getDouble("duration");
                    s.setDuration(dur != null && dur > 0 ? dur : 5.0);
                    s.setStatus(StatusEnum.PENDING);
                    storyboardSceneMapper.insert(s);
                    savedScenes++;
                } catch (Exception e) { log.warn("保存分镜{}失败", i + 1, e); }
                step++;
                taskUpdater.updateProgress(taskId, step, totalSteps, "保存分镜 " + (i + 1) + "/" + sceneCount);
            }

            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter != null) { chapter.setStatus(StatusEnum.DRAFT); chapterMapper.updateById(chapter); }
            taskUpdater.markCompleted(taskId);

            Map<String, Object> msg = new HashMap<>();
            msg.put("type", "parse_complete");
            msg.put("chapterId", chapterId);
            msg.put("projectId", projectId);
            msg.put("characters", savedChars);
            msg.put("scenes", savedScenes);
            ProgressWebSocket.broadcast(String.valueOf(projectId), msg);

            log.info("[Parse] 完成 projectId={} chars={} scenes={}", projectId, savedChars, savedScenes);
        } catch (Exception e) {
            log.error("[Parse] 失败 projectId={}", projectId, e);
            taskUpdater.failPipeline(projectId, chapterId, taskId, e.getMessage());
        }
    }

    private String notNull(String val, String defaultVal) {
        return val != null && !val.isEmpty() ? val : defaultVal;
    }
}
