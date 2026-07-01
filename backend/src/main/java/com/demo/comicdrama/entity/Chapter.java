package com.demo.comicdrama.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("chapter")
public class Chapter {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private String title;
    /** 章节描述/概要 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String description;
    private Integer chapterOrder;
    /** 章节状态 */
    private String status;
    /** 该章节合成的视频URL */
    private String videoUrl;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
