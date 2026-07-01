package com.demo.comicdrama.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("story_character")
public class StoryCharacter {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long projectId;
    private Long chapterId;

    /** 角色名 */
    private String name;

    /** 角色标签：主角/配角/反派等 */
    private String role;

    /** 性别 */
    private String gender;

    /** 年龄/年龄范围 */
    private String age;

    /** 外貌描述 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String appearance;

    /** 性格特征 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String personality;

    /** 背景故事 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String background;

    /** 角色关系（JSON: 与其他角色的关系） */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String relationships;

    /** 头像图片URL */
    private String avatarUrl;

    /** AI 文生图 prompt */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String imagePrompt;

    /** 角色台词风格描述 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String speechStyle;

    /** 状态 */
    private String status;

    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
