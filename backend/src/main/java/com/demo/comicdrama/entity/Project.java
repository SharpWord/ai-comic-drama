package com.demo.comicdrama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("project")
public class Project {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private String description;
    /** 剧情大纲 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String outline;
    /** 风格描述: 日漫/美漫/写实/水墨 */
    private String style;
    /** 状态: DRAFT/GENERATING/COMPLETED */
    private String status;
    /** 封面图URL */
    private String coverUrl;
    /** 最终视频URL */
    private String videoUrl;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
