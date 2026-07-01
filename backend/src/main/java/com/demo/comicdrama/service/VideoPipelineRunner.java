package com.demo.comicdrama.service;

import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.service.ai.TextToVideoPipeline;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 文生视频异步执行器 —— 解决 @Async 自调用不生效问题。
 * 通过注入调用，确保 Spring AOP 代理正确拦截 @Async。
 */
@Service
public class VideoPipelineRunner {

    private final ProjectMapper projectMapper;
    private final ChapterMapper chapterMapper;
    private final GenerationTaskMapper taskMapper;
    private final TextToVideoPipeline textToVideoPipeline;
    private final TaskUpdater taskUpdater;

    public VideoPipelineRunner(ProjectMapper projectMapper, ChapterMapper chapterMapper,
                               GenerationTaskMapper taskMapper,
                               @Autowired(required = false) TextToVideoPipeline textToVideoPipeline,
                               TaskUpdater taskUpdater) {
        this.projectMapper = projectMapper;
        this.chapterMapper = chapterMapper;
        this.taskMapper = taskMapper;
        this.textToVideoPipeline = textToVideoPipeline;
        this.taskUpdater = taskUpdater;
    }

    @Async
    public void runVideoPipeline(Long projectId, Long chapterId, Long taskId) {
        if (textToVideoPipeline == null) {
            taskUpdater.markFailed(taskId, "文生视频流水线未初始化（当前为 mock 模式）");
            return;
        }
        try {
            textToVideoPipeline.execute(projectId, chapterId, taskId);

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
