package com.demo.comicdrama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("generation_task")
public class GenerationTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long chapterId;
    /** 任务类型: SCRIPT/IMAGE/AUDIO/VIDEO */
    private String taskType;
    /** 任务状态: PENDING/RUNNING/COMPLETED/FAILED */
    private String status;
    /** 进度 0-100 */
    private Integer progress;
    /** 总步骤数 */
    private Integer totalSteps;
    /** 已完成步骤数 */
    private Integer completedSteps;
    /** 错误信息 */
    private String errorMsg;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
