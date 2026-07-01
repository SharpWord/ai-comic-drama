package com.demo.comicdrama.service.ai;

import com.demo.comicdrama.entity.StoryboardScene;

/**
 * AI 文生视频接口。
 * 每种视频生成服务（智谱 CogVideoX、可灵、通义万相 等）实现此接口。
 */
public interface AIVideoGenerator {

    /**
     * 提交文生视频任务，返回异步任务 ID。
     *
     * @param scene     分镜信息（含描述、提示词）
     * @param chapterId 章节 ID（用于文件命名）
     * @return 异步任务 ID
     */
    String submitVideoTask(StoryboardScene scene, Long chapterId);

    /**
     * 查询视频生成任务状态。
     *
     * @param taskId 异步任务 ID
     * @return 状态：PENDING / PROCESSING / SUCCESS / FAILED
     */
    String queryTaskStatus(String taskId);

    /**
     * 获取生成结果。SUCCESS 时返回视频下载 URL，FAILED 时返回错误信息。
     *
     * @param taskId 异步任务 ID
     * @return 结果对象
     */
    VideoTaskResult getTaskResult(String taskId);

    /**
     * 下载视频到本地文件。
     *
     * @param videoUrl 视频下载 URL
     * @param savePath 本地保存路径
     * @return 成功返回本地文件路径，失败返回 null
     */
    String downloadVideo(String videoUrl, String savePath);

    /** 任务结果 */
    class VideoTaskResult {
        private String status;      // SUCCESS / FAILED / PROCESSING
        private String videoUrl;    // 视频下载 URL
        private String errorMsg;    // 失败时的错误信息

        public static VideoTaskResult success(String videoUrl) {
            VideoTaskResult r = new VideoTaskResult();
            r.status = "SUCCESS";
            r.videoUrl = videoUrl;
            return r;
        }

        public static VideoTaskResult processing() {
            VideoTaskResult r = new VideoTaskResult();
            r.status = "PROCESSING";
            return r;
        }

        public static VideoTaskResult failed(String errorMsg) {
            VideoTaskResult r = new VideoTaskResult();
            r.status = "FAILED";
            r.errorMsg = errorMsg;
            return r;
        }

        public String getStatus() { return status; }
        public String getVideoUrl() { return videoUrl; }
        public String getErrorMsg() { return errorMsg; }
    }
}
