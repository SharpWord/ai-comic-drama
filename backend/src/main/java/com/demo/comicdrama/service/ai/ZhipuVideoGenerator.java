package com.demo.comicdrama.service.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.demo.comicdrama.entity.StoryboardScene;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;

/**
 * 智谱 AI CogVideoX 文生视频实现。
 * API 文档: https://open.bigmodel.cn/dev/api/video/cogvideox
 */
@Service
@ConditionalOnProperty(name = "app.ai-mode", havingValue = "real")
public class ZhipuVideoGenerator implements AIVideoGenerator {

    private static final Logger log = LoggerFactory.getLogger(ZhipuVideoGenerator.class);

    private static final String SUBMIT_URL = "https://open.bigmodel.cn/api/paas/v4/videos/generations";
    private static final String RESULT_URL = "https://open.bigmodel.cn/api/paas/v4/async-result/";
    private static final long POLL_INTERVAL_MS = 5000;
    private static final long MAX_WAIT_MS = 600_000; // 10 分钟超时

    @Value("${ai.zhipu.api-key:}")
    private String apiKey;

    @Value("${ai.zhipu.model:cogvideox-flash}")
    private String model;

    @Override
    public String submitVideoTask(StoryboardScene scene, Long chapterId) {
        if (StrUtil.isBlank(apiKey)) {
            throw new RuntimeException("智谱 API Key 未配置，请在 application.yml 中设置 ai.zhipu.api-key");
        }

        String prompt = buildPrompt(scene);

        JSONObject body = JSONUtil.createObj()
                .set("model", model)
                .set("prompt", prompt);

        log.info("提交文生视频任务: model={} prompt={}", model, StrUtil.sub(prompt, 0, 80));

        try (HttpResponse resp = HttpRequest.post(SUBMIT_URL)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(body.toString())
                .timeout(30000)
                .execute()) {

            if (resp.getStatus() != 200) {
                String errMsg = StrUtil.format("提交失败 HTTP {}: {}", resp.getStatus(), resp.body());
                log.error(errMsg);
                throw new RuntimeException(errMsg);
            }

            JSONObject result = JSONUtil.parseObj(resp.body());
            String taskId = result.getStr("id");
            log.info("任务已提交: taskId={}", taskId);
            return taskId;

        } catch (Exception e) {
            log.error("提交文生视频任务异常", e);
            throw new RuntimeException("提交文生视频任务失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String queryTaskStatus(String taskId) {
        VideoTaskResult result = getTaskResult(taskId);
        return result.getStatus();
    }

    @Override
    public VideoTaskResult getTaskResult(String taskId) {
        try (HttpResponse resp = HttpRequest.get(RESULT_URL + taskId)
                .header("Authorization", "Bearer " + apiKey)
                .timeout(15000)
                .execute()) {

            if (resp.getStatus() != 200) {
                return VideoTaskResult.failed("查询失败 HTTP " + resp.getStatus());
            }

            JSONObject result = JSONUtil.parseObj(resp.body());
            String taskStatus = result.getStr("task_status");

            switch (taskStatus.toUpperCase()) {
                case "SUCCESS":
                    String videoUrl = result.getByPath("video_result[0].url", String.class);
                    if (StrUtil.isBlank(videoUrl)) {
                        return VideoTaskResult.failed("生成成功但未获取到视频 URL");
                    }
                    return VideoTaskResult.success(videoUrl);
                case "FAIL":
                case "FAILED":
                    return VideoTaskResult.failed("视频生成失败");
                case "PROCESSING":
                default:
                    return VideoTaskResult.processing();
            }

        } catch (Exception e) {
            log.error("查询任务状态异常 taskId={}", taskId, e);
            return VideoTaskResult.failed("查询异常: " + e.getMessage());
        }
    }

    @Override
    public String downloadVideo(String videoUrl, String savePath) {
        try {
            File file = new File(savePath);
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            log.info("开始下载视频: {} -> {}", videoUrl, savePath);

            // Hutool 大文件下载
            long size = HttpRequest.get(videoUrl)
                    .timeout(120000)
                    .execute()
                    .writeBody(file);

            log.info("视频下载完成: {} ({} bytes)", savePath, size);
            return savePath;

        } catch (Exception e) {
            log.error("下载视频失败: {}", videoUrl, e);
            return null;
        }
    }

    /**
     * 轮询等待视频生成完成，完成后自动下载。
     *
     * @return 本地视频文件路径，失败返回 null
     */
    public String waitAndDownload(String taskId, String savePath) {
        long startTime = System.currentTimeMillis();

        while (System.currentTimeMillis() - startTime < MAX_WAIT_MS) {
            VideoTaskResult result = getTaskResult(taskId);

            if ("SUCCESS".equals(result.getStatus())) {
                return downloadVideo(result.getVideoUrl(), savePath);
            }
            if ("FAILED".equals(result.getStatus())) {
                log.error("视频生成失败: {}", result.getErrorMsg());
                return null;
            }

            try {
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }

        log.error("视频生成超时 ({}ms)", MAX_WAIT_MS);
        return null;
    }

    /**
     * 根据分镜信息构建视频生成提示词。
     * 智谱 CogVideoX 推荐中文描述 + 画面风格词。
     */
    private String buildPrompt(StoryboardScene scene) {
        StringBuilder sb = new StringBuilder();
        if (StrUtil.isNotBlank(scene.getImagePrompt())) {
            sb.append(scene.getImagePrompt());
        } else if (StrUtil.isNotBlank(scene.getSceneDescription())) {
            sb.append(scene.getSceneDescription());
        }
        // 追加动态描述提示，让生成结果有动作感
        sb.append("，画面有动态感，电影级光影，4K画质");
        return sb.toString();
    }
}
