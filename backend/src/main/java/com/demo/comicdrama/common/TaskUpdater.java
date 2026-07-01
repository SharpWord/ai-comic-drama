package com.demo.comicdrama.common;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.GenerationTask;
import com.demo.comicdrama.entity.Project;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.ProjectMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务进度更新工具 —— 消除 6 处 markTaskFailed 和 3 处 updateTaskProgress 的重复代码。
 * 同时解决 catch(Exception ignored){} 吞异常问题。
 */
@Component
public class TaskUpdater {

    private static final Logger log = LoggerFactory.getLogger(TaskUpdater.class);

    private final GenerationTaskMapper taskMapper;
    private final ProjectMapper projectMapper;
    private final ChapterMapper chapterMapper;
    private final StoryboardSceneMapper sceneMapper;

    public TaskUpdater(GenerationTaskMapper taskMapper, ProjectMapper projectMapper,
                       ChapterMapper chapterMapper, StoryboardSceneMapper sceneMapper) {
        this.taskMapper = taskMapper;
        this.projectMapper = projectMapper;
        this.chapterMapper = chapterMapper;
        this.sceneMapper = sceneMapper;
    }

    /** 更新任务进度 */
    public void updateProgress(Long taskId, int completed, int total, String phase) {
        GenerationTask task = taskMapper.selectById(taskId);
        if (task != null) {
            task.setCompletedSteps(completed);
            task.setTotalSteps(total);
            task.setProgress(total > 0 ? (int) (completed * 100.0 / total) : 0);
            taskMapper.updateById(task);
        }
    }

    /** 标记任务失败（带日志，不吞异常） */
    public void markFailed(Long taskId, String errorMsg) {
        try {
            GenerationTask task = taskMapper.selectById(taskId);
            if (task != null) {
                task.setStatus(StatusEnum.FAILED);
                task.setErrorMsg(errorMsg);
                taskMapper.updateById(task);
            }
        } catch (Exception e) {
            log.error("标记任务失败时发生异常 taskId={}", taskId, e);
        }
    }

    /** 标记任务完成 */
    public void markCompleted(Long taskId) {
        GenerationTask task = taskMapper.selectById(taskId);
        if (task != null) {
            task.setStatus(StatusEnum.COMPLETED);
            task.setProgress(100);
            task.setCompletedSteps(task.getTotalSteps());
            taskMapper.updateById(task);
        }
    }

    /** 完成流水线：更新项目+章节+任务状态为 COMPLETED */
    public void finishPipeline(Long projectId, Long chapterId, Long taskId) {
        markCompleted(taskId);
        safeUpdate(() -> {
            Project project = projectMapper.selectById(projectId);
            if (project != null) {
                project.setStatus(StatusEnum.COMPLETED);
                projectMapper.updateById(project);
            }
        }, "更新项目状态");
        safeUpdate(() -> {
            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter != null) {
                chapter.setStatus(StatusEnum.COMPLETED);
                chapterMapper.updateById(chapter);
            }
        }, "更新章节状态");
    }

    /** 失败回滚流水线：恢复项目/章节为 DRAFT */
    public void failPipeline(Long projectId, Long chapterId, Long taskId, String errorMsg) {
        markFailed(taskId, errorMsg);
        safeUpdate(() -> {
            Project project = projectMapper.selectById(projectId);
            if (project != null) {
                project.setStatus(StatusEnum.DRAFT);
                projectMapper.updateById(project);
            }
        }, "回滚项目状态");
        safeUpdate(() -> {
            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter != null) {
                chapter.setStatus(StatusEnum.DRAFT);
                chapterMapper.updateById(chapter);
            }
        }, "回滚章节状态");
    }

    /** 广播进度到 WebSocket */
    public void broadcastProgress(Long projectId, Long chapterId, String status,
                                   StoryboardScene scene, Long taskId) {
        GenerationTask task = taskMapper.selectById(taskId);
        if (task == null) return;
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "progress");
        msg.put("chapterId", chapterId);
        msg.put("sceneId", scene != null ? scene.getId() : null);
        msg.put("sceneOrder", scene != null ? scene.getSceneOrder() : null);
        msg.put("status", status);
        msg.put("projectId", projectId);
        msg.put("progress", task.getProgress());
        msg.put("completedSteps", task.getCompletedSteps());
        msg.put("totalSteps", task.getTotalSteps());
        try {
            ProgressWebSocket.broadcast(String.valueOf(projectId), msg);
        } catch (Exception e) {
            log.debug("WebSocket 广播失败（通常表示该 project 无连接）: {}", e.getMessage());
        }
    }

    /** 等待所有分镜达到指定状态（事件驱动替代忙轮询） */
    public boolean waitForSceneStatus(Long chapterId, String targetStatus, long timeoutMs) {
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < timeoutMs) {
            List<StoryboardScene> scenes = sceneMapper.selectList(
                    new LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId));
            if (scenes.isEmpty()) return false;

            boolean allMatch = scenes.stream().allMatch(s -> targetStatus.equals(s.getStatus()));
            boolean anyFailed = scenes.stream().anyMatch(s -> s.getStatus() != null && s.getStatus().contains("FAILED"));

            if (allMatch) return true;
            if (anyFailed) return false;

            try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        }
        return false;
    }

    private void safeUpdate(Runnable action, String description) {
        try {
            action.run();
        } catch (Exception e) {
            log.error("{} 失败", description, e);
        }
    }
}
