package com.demo.comicdrama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("storyboard_scene")
public class StoryboardScene {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chapterId;
    /** 分镜序号 */
    private Integer sceneOrder;
    /** 场景描述 */
    private String sceneDescription;
    /** 角色名称 */
    private String characterName;
    /** 角色对话 */
    private String dialogue;
    /** 旁白 */
    private String narration;
    /** 生成的画面图片URL */
    private String imageUrl;
    /** 生成的配音音频URL */
    private String audioUrl;
    /** 生成的分镜视频URL */
    private String videoUrl;
    /** 画面持续时间(秒) */
    private Double duration;
    /** 状态: PENDING/GENERATING_IMAGE/IMAGE_DONE/GENERATING_AUDIO/AUDIO_DONE/COMPLETED/FAILED */
    private String status;
    /** 生成的图片prompt */
    private String imagePrompt;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
