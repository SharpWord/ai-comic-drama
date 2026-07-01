package com.demo.comicdrama.common;

/**
 * 状态枚举 —— 统一管理项目/章节/任务/分镜的所有状态。
 * 替换全局 53 处硬编码字符串。
 */
public final class StatusEnum {

    private StatusEnum() {}

    /** 项目/章节状态 */
    public static final String DRAFT = "DRAFT";
    public static final String GENERATING = "GENERATING";
    public static final String COMPLETED = "COMPLETED";
    public static final String FAILED = "FAILED";

    /** 生成任务状态 */
    public static final String RUNNING = "RUNNING";
    public static final String PENDING = "PENDING";

    /** 任务类型 */
    public static final String TASK_TYPE_VIDEO = "VIDEO";
    public static final String TASK_TYPE_TEXT_TO_VIDEO = "TEXT_TO_VIDEO";

    /** 分镜状态 */
    public static final String SCENE_GENERATING_IMAGE = "GENERATING_IMAGE";
    public static final String SCENE_GENERATING_AUDIO = "GENERATING_AUDIO";
    public static final String SCENE_GENERATING_VIDEO = "GENERATING_VIDEO";
    public static final String SCENE_IMAGE_DONE = "IMAGE_DONE";
    public static final String SCENE_AUDIO_DONE = "AUDIO_DONE";
    public static final String SCENE_VIDEO_DONE = "VIDEO_DONE";
    public static final String SCENE_VIDEO_FAILED = "VIDEO_FAILED";

    /** API 异步任务结果状态 */
    public static final String API_SUCCESS = "SUCCESS";
    public static final String API_PROCESSING = "PROCESSING";
    public static final String API_FAILED = "FAILED";
}
