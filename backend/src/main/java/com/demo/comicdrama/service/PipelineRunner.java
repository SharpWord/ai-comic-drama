package com.demo.comicdrama.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.entity.GenerationTask;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.service.ai.AudioGenerator;
import com.demo.comicdrama.service.ai.ImageGenerator;
import com.demo.comicdrama.service.ai.ScriptGenerator;
import com.demo.comicdrama.service.ai.VideoComposer;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class PipelineRunner {

    private final ProjectMapper projectMapper;
    private final ChapterMapper chapterMapper;
    private final StoryboardSceneMapper storyboardSceneMapper;
    private final GenerationTaskMapper generationTaskMapper;
    private final ScriptGenerator scriptGenerator;
    private final ImageGenerator imageGenerator;
    private final AudioGenerator audioGenerator;
    private final VideoComposer videoComposer;
    private final TaskUpdater taskUpdater;

    public PipelineRunner(ProjectMapper projectMapper, ChapterMapper chapterMapper,
                          StoryboardSceneMapper storyboardSceneMapper, GenerationTaskMapper generationTaskMapper,
                          ScriptGenerator scriptGenerator, ImageGenerator imageGenerator,
                          AudioGenerator audioGenerator, VideoComposer videoComposer,
                          TaskUpdater taskUpdater) {
        this.projectMapper = projectMapper;
        this.chapterMapper = chapterMapper;
        this.storyboardSceneMapper = storyboardSceneMapper;
        this.generationTaskMapper = generationTaskMapper;
        this.scriptGenerator = scriptGenerator;
        this.imageGenerator = imageGenerator;
        this.audioGenerator = audioGenerator;
        this.videoComposer = videoComposer;
        this.taskUpdater = taskUpdater;
    }

    @Async
    public void runPipeline(Long projectId, Long chapterId, Long taskId, String outline, String style) {
        try {
            long existingScenes = storyboardSceneMapper.selectCount(
                    new LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId));

            if (existingScenes == 0 && outline != null && !outline.isBlank()) {
                scriptGenerator.generateScript(outline, style, chapterId);
            }

            GenerationTask task = generationTaskMapper.selectById(taskId);
            long sceneCount = storyboardSceneMapper.selectCount(
                    new LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId));
            if (task != null && sceneCount > 0) {
                task.setTotalSteps((int) sceneCount * 2 + 1);
                generationTaskMapper.updateById(task);
            }

            imageGenerator.generateImages(chapterId, taskId);
            taskUpdater.waitForSceneStatus(chapterId, StatusEnum.SCENE_IMAGE_DONE, 300000);

            audioGenerator.generateAudio(chapterId, taskId);
            taskUpdater.waitForSceneStatus(chapterId, StatusEnum.SCENE_AUDIO_DONE, 300000);

            videoComposer.composeVideo(chapterId, taskId);

            Project project = projectMapper.selectById(projectId);
            if (project != null) {
                project.setStatus(StatusEnum.COMPLETED);
                projectMapper.updateById(project);
            }
        } catch (Exception e) {
            taskUpdater.failPipeline(projectId, chapterId, taskId, e.getMessage());
        }
    }
}
