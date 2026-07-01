package com.demo.comicdrama.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.dto.ApiResponse;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.GenerationTask;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.entity.User;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.mapper.UserMapper;
import com.demo.comicdrama.service.ai.AiProviderAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class GenerationOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(GenerationOrchestrator.class);

    private final ProjectMapper projectMapper;
    private final ChapterMapper chapterMapper;
    private final StoryboardSceneMapper storyboardSceneMapper;
    private final GenerationTaskMapper generationTaskMapper;
    private final TaskUpdater taskUpdater;
    private final FullPipelineOrchestrator fullPipelineOrchestrator;
    private final UserMapper userMapper;

    public GenerationOrchestrator(ProjectMapper projectMapper, ChapterMapper chapterMapper,
                                  StoryboardSceneMapper storyboardSceneMapper,
                                  GenerationTaskMapper generationTaskMapper,
                                  TaskUpdater taskUpdater,
                                  FullPipelineOrchestrator fullPipelineOrchestrator,
                                  UserMapper userMapper) {
        this.projectMapper = projectMapper;
        this.chapterMapper = chapterMapper;
        this.storyboardSceneMapper = storyboardSceneMapper;
        this.generationTaskMapper = generationTaskMapper;
        this.taskUpdater = taskUpdater;
        this.fullPipelineOrchestrator = fullPipelineOrchestrator;
        this.userMapper = userMapper;
    }

    public ApiResponse<?> startParseOnly(Long projectId, Long chapterId, String storyText,
                                          AiProviderAdapter adapter) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) return ApiResponse.error(404, "项目不存在");
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) return ApiResponse.error(404, "章节不存在");
        if (storyText == null || storyText.isBlank()) return ApiResponse.error(400, "故事文本不能为空");
        if (adapter == null) return ApiResponse.error(400, "请先在右上角设置 AI 配置");

        log.info("AI解析 projectId={} chapterId={} provider={}", projectId, chapterId, adapter.getProvider());

        GenerationTask task = new GenerationTask();
        task.setProjectId(projectId); task.setChapterId(chapterId);
        task.setTaskType("PARSE"); task.setStatus(StatusEnum.RUNNING);
        task.setProgress(0); task.setTotalSteps(16); task.setCompletedSteps(0);
        generationTaskMapper.insert(task);

        project.setStatus(StatusEnum.GENERATING); projectMapper.updateById(project);
        chapter.setStatus(StatusEnum.GENERATING); chapterMapper.updateById(chapter);

        fullPipelineOrchestrator.executeParseOnly(projectId, chapterId, task.getId(), storyText, adapter);
        return ApiResponse.success(task);
    }

    public String getUserTextApiKey(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null ? user.getTextApiKey() : null;
    }
}
