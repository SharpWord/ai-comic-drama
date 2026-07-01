package com.demo.comicdrama.service.ai;

import com.demo.comicdrama.common.StatusEnum;
import com.demo.comicdrama.common.TaskUpdater;
import com.demo.comicdrama.entity.Chapter;
import com.demo.comicdrama.entity.GenerationTask;
import com.demo.comicdrama.entity.StoryboardScene;
import com.demo.comicdrama.mapper.ChapterMapper;
import com.demo.comicdrama.mapper.GenerationTaskMapper;
import com.demo.comicdrama.mapper.StoryboardSceneMapper;
import com.demo.comicdrama.websocket.ProgressWebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 文生视频流水线 —— 逐分镜调用文生视频 API，最后 FFmpeg 拼接。
 *
 * 流程：
 *   剧本(已有) → 逐分镜提交文生视频任务 → 轮询等待完成 → 下载视频片段 → FFmpeg拼接 → 最终 MP4
 */
@Service
@ConditionalOnProperty(name = "app.ai-mode", havingValue = "real")
public class TextToVideoPipeline {

    private static final Logger log = LoggerFactory.getLogger(TextToVideoPipeline.class);

    private final StoryboardSceneMapper sceneMapper;
    private final ChapterMapper chapterMapper;
    private final AIVideoGenerator videoGenerator;
    private final TaskUpdater taskUpdater;
    private final GenerationTaskMapper taskMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${app.output-dir:./output}")
    private String outputDir;

    public TextToVideoPipeline(StoryboardSceneMapper sceneMapper,
                               ChapterMapper chapterMapper,
                               AIVideoGenerator videoGenerator,
                               TaskUpdater taskUpdater,
                               GenerationTaskMapper taskMapper) {
        this.sceneMapper = sceneMapper;
        this.chapterMapper = chapterMapper;
        this.videoGenerator = videoGenerator;
        this.taskUpdater = taskUpdater;
        this.taskMapper = taskMapper;
    }

    /**
     * 执行端到端文生视频流程。
     * 调用方应在 @Async 线程中调用此方法。
     */
    public void execute(Long projectId, Long chapterId, Long taskId) {
        try {
            // 1. 获取分镜列表
            List<StoryboardScene> scenes = sceneMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StoryboardScene>()
                            .eq(StoryboardScene::getChapterId, chapterId)
                            .orderByAsc(StoryboardScene::getSceneOrder));

            if (scenes.isEmpty()) {
                throw new RuntimeException("该章节没有分镜，请先生成剧本");
            }

            int totalScenes = scenes.size();
            // 保留已有的 totalSteps（如果有），避免覆盖 FullPipelineOrchestrator 设置的步骤
            GenerationTask task = taskMapper.selectById(taskId);
            int existingTotal = task != null && task.getTotalSteps() != null ? task.getTotalSteps() : 0;
            if (existingTotal <= 0) {
                taskUpdater.updateProgress(taskId, 0, totalScenes * 2, StatusEnum.SCENE_GENERATING_VIDEO);
            }

            // 2. 逐分镜提交文生视频任务
            File clipsDir = new File(outputDir, "chapter_" + chapterId + "_clips");
            if (!clipsDir.exists()) clipsDir.mkdirs();

            Map<Integer, String> taskIdMap = new LinkedHashMap<>(); // sceneOrder → apiTaskId
            Map<Integer, String> clipPathMap = new LinkedHashMap<>(); // sceneOrder → localClipPath

            for (StoryboardScene scene : scenes) {
                scene.setStatus(StatusEnum.SCENE_GENERATING_VIDEO);
                sceneMapper.updateById(scene);

                try {
                    String apiTaskId = videoGenerator.submitVideoTask(scene, chapterId);
                    taskIdMap.put(scene.getSceneOrder(), apiTaskId);
                    log.info("分镜 {} 视频任务已提交: apiTaskId={}", scene.getSceneOrder(), apiTaskId);
                } catch (Exception e) {
                    log.error("分镜 {} 提交视频任务失败: {}", scene.getSceneOrder(), e.getMessage());
                    scene.setStatus(StatusEnum.SCENE_VIDEO_FAILED);
                    sceneMapper.updateById(scene);
                }

                taskUpdater.updateProgress(taskId, taskIdMap.size(), totalScenes, StatusEnum.SCENE_GENERATING_VIDEO);
                taskUpdater.broadcastProgress(projectId, chapterId, StatusEnum.SCENE_GENERATING_VIDEO, scene, taskId);
            }

            // 3. 轮询等待所有任务完成并下载（并行轮询，实时更新进度）
            long pollStart = System.currentTimeMillis();
            long maxWaitMs = 600_000; // 10 分钟超时
            Set<Integer> pendingOrders = new LinkedHashSet<>(taskIdMap.keySet());

            while (!pendingOrders.isEmpty() && System.currentTimeMillis() - pollStart < maxWaitMs) {
                Iterator<Integer> it = pendingOrders.iterator();
                while (it.hasNext()) {
                    int sceneOrder = it.next();
                    String apiTaskId = taskIdMap.get(sceneOrder);

                    AIVideoGenerator.VideoTaskResult result = videoGenerator.getTaskResult(apiTaskId);

                    if (StatusEnum.API_SUCCESS.equals(result.getStatus())) {
                        String localPath = new File(clipsDir, "clip_" + sceneOrder + ".mp4").getAbsolutePath();
                        String downloaded = videoGenerator.downloadVideo(result.getVideoUrl(), localPath);
                        if (downloaded != null) {
                            clipPathMap.put(sceneOrder, downloaded);
                        }

                        // 更新分镜状态
                        StoryboardScene scene = scenes.stream()
                                .filter(s -> s.getSceneOrder() == sceneOrder).findFirst().orElse(null);
                        if (scene != null) {
                            scene.setStatus(clipPathMap.containsKey(sceneOrder) ? StatusEnum.SCENE_VIDEO_DONE : StatusEnum.SCENE_VIDEO_FAILED);
                            sceneMapper.updateById(scene);
                        }

                        it.remove();
                        int completed = taskIdMap.size() - pendingOrders.size();
                        taskUpdater.updateProgress(taskId, totalScenes + completed, totalScenes * 2,
                                "GENERATING_VIDEO(" + completed + "/" + taskIdMap.size() + ")");
                        taskUpdater.broadcastProgress(projectId, chapterId, "VIDEO_GENERATING", scene, taskId);
                        log.info("分镜 {} 视频已下载 ({}/{})", sceneOrder, completed, taskIdMap.size());

                    } else if (StatusEnum.API_FAILED.equals(result.getStatus())) {
                        log.error("分镜 {} 视频生成失败: {}", sceneOrder, result.getErrorMsg());
                        StoryboardScene scene = scenes.stream()
                                .filter(s -> s.getSceneOrder() == sceneOrder).findFirst().orElse(null);
                        if (scene != null) {
                            scene.setStatus(StatusEnum.SCENE_VIDEO_FAILED);
                            sceneMapper.updateById(scene);
                        }
                        it.remove();
                        int completed = taskIdMap.size() - pendingOrders.size();
                        taskUpdater.updateProgress(taskId, totalScenes + completed, totalScenes * 2,
                                "GENERATING_VIDEO(" + completed + "/" + taskIdMap.size() + ")");
                    }
                }

                if (!pendingOrders.isEmpty()) {
                    // 告知前端当前在等待哪些分镜
                    String waitingInfo = "等待API:分镜" + pendingOrders.stream()
                            .map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
                    taskUpdater.broadcastProgress(projectId, chapterId, waitingInfo, null, taskId);
                    Thread.sleep(4000); // 每 4 秒轮询一次
                }
            }

            if (!pendingOrders.isEmpty()) {
                log.warn("部分分镜视频生成超时: {}", pendingOrders);
            }

            // 4. FFmpeg 拼接所有视频片段
            if (clipPathMap.isEmpty()) {
                throw new RuntimeException("所有分镜视频生成均失败");
            }

            File chapterDir = new File(outputDir, "chapter_" + chapterId);
            if (!chapterDir.exists()) chapterDir.mkdirs();

            File concatList = new File(chapterDir, "concat_list.txt");
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                    new FileOutputStream(concatList), StandardCharsets.UTF_8))) {
                for (int i = 1; i <= totalScenes; i++) {
                    String path = clipPathMap.get(i);
                    if (path != null) {
                        pw.println("file '" + path.replace("\\", "/") + "'");
                    }
                }
            }

            File outputMp4 = new File(chapterDir, "chapter_" + chapterId + ".mp4");
            log.info("开始拼接视频: {} 个片段", clipPathMap.size());
            runFfmpegConcat(concatList, outputMp4);

            // 清理临时文件
            concatList.delete();
            for (File f : clipsDir.listFiles()) f.delete();
            clipsDir.delete();

            // 5. 更新章节状态
            Chapter chapter = chapterMapper.selectById(chapterId);
            if (chapter != null) {
                chapter.setVideoUrl("/output/chapter_" + chapterId + "/chapter_" + chapterId + ".mp4");
                chapter.setStatus(StatusEnum.COMPLETED);
                chapterMapper.updateById(chapter);
            }

            taskUpdater.markCompleted(taskId);

            // WebSocket 推送完成
            Map<String, Object> msg = new HashMap<>();
            msg.put("type", "video_complete");
            msg.put("chapterId", chapterId);
            msg.put("projectId", projectId);
            msg.put("videoUrl", "/output/chapter_" + chapterId + "/chapter_" + chapterId + ".mp4");
            msg.put("progress", 100);
            ProgressWebSocket.broadcast(String.valueOf(projectId), msg);

            log.info("文生视频流水线完成: chapterId={} videoUrl={}", chapterId, msg.get("videoUrl"));

        } catch (Exception e) {
            log.error("文生视频流水线失败", e);
            taskUpdater.markFailed(taskId, e.getMessage());
        }
    }

    private void runFfmpegConcat(File concatList, File outputMp4) throws Exception {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-y",
                "-f", "concat", "-safe", "0",
                "-i", concatList.getAbsolutePath(),
                "-c", "copy",
                outputMp4.getAbsolutePath()
        );

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            while (reader.readLine() != null) { /* consume */ }
        }
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("FFmpeg 拼接失败，退出码: " + exitCode);
        }
    }
}
